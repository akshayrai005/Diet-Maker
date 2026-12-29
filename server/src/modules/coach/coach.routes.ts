import { Router } from 'express';
import { asyncHandler } from '../../lib/asyncHandler';
import { requireAuth, type AuthedRequest } from '../../middleware/auth';
import { localToday, tzOffsetMin } from '../../lib/tz';
import { prisma } from '../../lib/prisma';
import { decryptJson } from '../../lib/crypto';
import { HttpError } from '../../middleware/error';
import type { SensitiveData } from '../profile/profile.schemas';
import { gatherUserContext } from '../rating/context';
import { buildCoachBrief } from './coach.brief';
import { generateDailySchedule, type Occupation } from './dailySchedule';
import { generateComebackPlan } from './comebackProtocol';
import { generateSickDayPlan, type SymptomLocation } from './sickDayMode';
import { enrichExercise } from './advancedTechniques';
import { generateFemaleWorkout, generateFemaleDiet, type FemaleProfile } from './femaleProtocol';

export const coachRouter = Router();

/** One deterministic 4-pillar daily brief (rules-safe). Numbers come from the server, never an LLM. */
coachRouter.get(
  '/coach/today',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const offsetMin = tzOffsetMin(req);
    const now = new Date();
    const [ctx, user] = await Promise.all([
      gatherUserContext(req.user!.id, offsetMin, now),
      prisma.user.findUnique({ where: { id: req.user!.id }, select: { firstName: true } }),
    ]);

    // Local hour for the greeting - pure input to the templated brief.
    const localHour = new Date(now.getTime() + offsetMin * 60_000).getUTCHours();
    const calorieRemaining = ctx.target ? Math.round(ctx.target.dailyKcal - ctx.today.kcal) : null;

    const brief = buildCoachBrief({
      firstName: user?.firstName ?? null,
      hour: localHour,
      overall: ctx.rating.overall,
      grade: ctx.rating.grade,
      biggestLever: ctx.rating.biggestLever.message,
      adherenceTopActions: ctx.adherence.topActions,
      streakDays: ctx.loggingStreakDays,
      todayWorkoutScheduled: ctx.todayWorkoutScheduled,
      rest: ctx.rest,
      todayFocus: ctx.todayFocus,
      todayWorkoutDone: ctx.todayWorkoutDone,
      todayWellnessDone: ctx.todayWellnessDone,
      weightDeltaKg: ctx.weightDeltaKg,
      projection: ctx.projection,
      calorieRemaining,
    });

    res.json({ brief, rating: ctx.rating });
  }),
);

coachRouter.get(
  '/coach/schedule',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const profile = await prisma.profile.findUnique({ where: { userId: req.user!.id } });
    if (!profile || !profile.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
    const user = await prisma.user.findUnique({ where: { id: req.user!.id }, select: { firstName: true } });
    const offset = tzOffsetMin(req);

    const [dietPlan, calcSnap] = await Promise.all([
      prisma.dietPlan.findFirst({ where: { userId: req.user!.id }, orderBy: { createdAt: 'desc' } }),
      prisma.calcResultSnapshot.findFirst({ where: { userId: req.user!.id }, orderBy: { createdAt: 'desc' } }),
    ]);

    const calc = (calcSnap?.result ?? {}) as {
      dailyKcal?: number; tdee?: number; bmr?: number;
      proteinG?: number; fatG?: number; carbG?: number; fiberG?: number; waterMl?: number;
      bodyFatEstimate?: number; safeWeeklyDeltaKg?: number;
    };
    const waterMl = calc.waterMl ?? 2500;

    // Get today's meals from the latest diet plan
    const planDays = dietPlan?.days as Array<{ dayIndex: number; meals: any[] }> | null;
    const todayDow = localToday(offset).getUTCDay();
    const todayMeals = planDays?.find(d => d.dayIndex === todayDow)?.meals ?? [];

    // Build today's workout inline from the generator (same logic as /exercise-plan, lightweight).
    let todayWorkout: any = null;
    try {
      const { generateWeeklyWorkout } = await import('../exercise/workoutGenerator');
      const { localSunday } = await import('../../lib/tz');
      const { defaultTrainingSplit } = await import('../exercise/splitSuggestion');
      const { ageFromDob } = await import('../nutrition/calc.service');
      const goal = s.bodyGoal ?? (profile.goal === 'gain' ? 'muscular' : profile.goal === 'maintain' ? 'athletic' : 'fatloss');
      const location = s.exerciseLocation ?? 'home';
      const level = s.fitnessLevel ?? 'intermediate';
      const split = (s as any).trainingSplit ?? defaultTrainingSplit(goal as any, s.gymMembershipMonths);
      const plan = generateWeeklyWorkout(goal as any, location as any, {
        fitnessLevel: level as any, split: split as any,
        startDate: localSunday(offset), today: localToday(offset),
        under18: ageFromDob(s.dob) < 18,
        priorityMuscles: (s as any).priorityMuscles,
      });
      todayWorkout = plan.days.find(d => d.label?.startsWith('Today')) ?? null;
    } catch { /* exercise plan not available yet */ }

    const trainingTime = (s as { trainingTime?: 'morning' | 'afternoon' | 'evening' | 'night' }).trainingTime ?? 'morning';

    const schedule = generateDailySchedule({
      occupation: (s.occupation ?? 'desk') as Occupation,
      trainingTime,
      trainingDay: todayWorkout as any,
      meals: todayMeals as any[],
      waterMl,
      sleepTargetH: 8,
    });

    // Personalized greeting
    const now = new Date(Date.now() + offset * 60_000);
    const hour = now.getUTCHours();
    const greeting = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
    const firstName = user?.firstName ?? 'champ';

    res.json({
      schedule,
      greeting: `${greeting}, ${firstName}!`,
      message: `Here's your complete plan for today. ${todayWorkout && !todayWorkout.rest
        ? `Today is ${todayWorkout.focus} day — give it your all! 💪`
        : 'Today is rest & recovery — stay active with a walk and hit your nutrition targets.'}`,
      firstName,
      macros: {
        dailyKcal: calc.dailyKcal ?? 0,
        proteinG: calc.proteinG ?? 0,
        fatG: calc.fatG ?? 0,
        carbG: calc.carbG ?? 0,
        fiberG: calc.fiberG ?? 0,
        waterMl: calc.waterMl ?? 2500,
        tdee: calc.tdee ?? 0,
        bmr: calc.bmr ?? 0,
        bodyFatPct: calc.bodyFatEstimate ?? 0,
      },
      physique: {
        currentWeightKg: s.currentWeightKg,
        targetWeightKg: s.targetWeightKg,
        waistCm: s.waistCm,
        targetWaistCm: s.targetWaistCm,
        heightCm: profile.heightCm,
      },
    });
  }),
);

// ---- Comeback Protocol ----
coachRouter.get(
  '/coach/comeback',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const profile = await prisma.profile.findUnique({ where: { userId: req.user!.id } });
    if (!profile || !profile.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
    const level = s.fitnessLevel ?? 'intermediate';

    // Find days since last exercise log
    const lastLog = await prisma.exerciseLog.findFirst({
      where: { userId: req.user!.id },
      orderBy: { createdAt: 'desc' },
      select: { createdAt: true },
    });
    const daysOff = lastLog
      ? Math.floor((Date.now() - new Date(lastLog.createdAt).getTime()) / 86400000)
      : 30; // no logs = treat as long break

    const plan = generateComebackPlan(daysOff, level);
    res.json(plan);
  }),
);

// ---- Sick Day Mode ----
coachRouter.post(
  '/coach/sick-day',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const { symptomLocation, daysSick = 1, hasFever = false } = req.body as {
      symptomLocation: SymptomLocation;
      daysSick?: number;
      hasFever?: boolean;
    };
    if (!symptomLocation) throw new HttpError(400, 'symptomLocation required: above_neck | below_neck | fever');

    const profile = await prisma.profile.findUnique({ where: { userId: req.user!.id } });
    if (!profile || !profile.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
    const bw = s.currentWeightKg ?? 70;

    const plan = generateSickDayPlan(symptomLocation, daysSick, hasFever, bw);
    res.json(plan);
  }),
);

// ---- Female Home Workout + Diet ----
coachRouter.get(
  '/coach/female-plan',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const profile = await prisma.profile.findUnique({ where: { userId: req.user!.id } });
    if (!profile || !profile.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
    const { ageFromDob } = await import('../nutrition/calc.service');

    const femaleProfile: FemaleProfile = {
      bodyWeightKg: s.currentWeightKg ?? 60,
      heightCm: profile.heightCm ?? 160,
      age: ageFromDob(s.dob),
      goal: (s.bodyGoal === 'muscular' ? 'strength' : s.bodyGoal === 'fatloss' ? 'fatloss' : 'toning') as any,
      fitnessLevel: (s.fitnessLevel ?? 'beginner') as any,
      equipment: s.exerciseLocation === 'gym' ? 'bands_dumbbells' : (req.query.equipment as any) ?? 'bands',
      cycleDay: req.query.cycleDay ? parseInt(req.query.cycleDay as string) : undefined,
    };

    const workout = generateFemaleWorkout(femaleProfile);
    const diet = generateFemaleDiet(femaleProfile);
    const user = await prisma.user.findUnique({ where: { id: req.user!.id }, select: { firstName: true } });

    res.json({ workout, diet, firstName: user?.firstName ?? 'dear' });
  }),
);
