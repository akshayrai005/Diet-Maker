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
import { generateWeeklyReview, type DayLog, type WeeklyTarget } from './weeklyReview';
import { checkDeloadNeeded } from './deloadScheduler';
import { generateRecoveryReport, type SleepData, type WorkoutData, type NutritionData } from './recoveryTracker';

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

// ---- Weekly Review ----
coachRouter.get(
  '/coach/weekly-review',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const userId = req.user!.id;
    const offset = tzOffsetMin(req);
    const now = new Date();
    const weekAgo = new Date(now.getTime() - 7 * 86400000);

    const profile = await prisma.profile.findUnique({ where: { userId } });
    if (!profile || !profile.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<SensitiveData>(profile.sensitiveEnc);

    const [foodLogs, exerciseLogs, checkIns, calcSnap] = await Promise.all([
      prisma.foodLog.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.exerciseLog.findMany({ where: { userId, createdAt: { gte: weekAgo } } }),
      prisma.weeklyCheckIn.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.calcResultSnapshot.findFirst({ where: { userId }, orderBy: { createdAt: 'desc' } }),
    ]);

    const calc = (calcSnap?.result ?? {}) as { dailyKcal?: number; proteinG?: number; waterMl?: number };

    // Group food logs by date
    const dayMap = new Map<string, DayLog>();
    for (let d = 0; d < 7; d++) {
      const date = new Date(weekAgo.getTime() + d * 86400000).toISOString().slice(0, 10);
      dayMap.set(date, { date, kcalEaten: 0, proteinG: 0, workoutDone: false, workoutMinutes: 0, waterMl: 0, sleepHours: 7, steps: 0, moodScore: 3, soreness: 2 });
    }
    for (const log of foodLogs) {
      const date = log.createdAt.toISOString().slice(0, 10);
      const day = dayMap.get(date);
      if (day) {
        const e = log.entry as any;
        day.kcalEaten += e?.kcal ?? 0;
        day.proteinG += e?.proteinG ?? 0;
      }
    }
    for (const log of exerciseLogs) {
      const date = log.createdAt.toISOString().slice(0, 10);
      const day = dayMap.get(date);
      if (day) { day.workoutDone = true; day.workoutMinutes += 45; }
    }
    for (const ci of checkIns) {
      const date = ci.createdAt.toISOString().slice(0, 10);
      const day = dayMap.get(date);
      const d = ci.data as any;
      if (day && d) {
        day.sleepHours = d.sleepHours ?? day.sleepHours;
        day.moodScore = d.energyLevel ?? day.moodScore;
        day.soreness = d.soreness ?? day.soreness;
      }
    }

    const days = Array.from(dayMap.values());
    const target: WeeklyTarget = {
      dailyKcal: calc.dailyKcal ?? 2000,
      proteinG: calc.proteinG ?? 120,
      waterMl: calc.waterMl ?? 2500,
      workoutsPerWeek: 5,
      sleepHoursTarget: 8,
      stepsTarget: 8000,
    };

    const review = generateWeeklyReview(days, target);
    res.json(review);
  }),
);

// ---- Deload Check ----
coachRouter.get(
  '/coach/deload-check',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const userId = req.user!.id;
    const sixWeeksAgo = new Date(Date.now() - 42 * 86400000);

    const [exerciseLogs, checkIns] = await Promise.all([
      prisma.exerciseLog.findMany({ where: { userId, createdAt: { gte: sixWeeksAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.weeklyCheckIn.findMany({ where: { userId, createdAt: { gte: sixWeeksAgo } }, orderBy: { createdAt: 'asc' } }),
    ]);

    const result = checkDeloadNeeded(
      userId,
      exerciseLogs.map(l => ({ date: l.createdAt.toISOString().slice(0, 10), entry: l.entry as any })),
      checkIns.map(c => ({ date: c.createdAt.toISOString().slice(0, 10), data: c.data as any })),
    );
    res.json(result);
  }),
);

// ---- Exercise History ----
coachRouter.get(
  '/coach/exercise-history/names',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const logs = await prisma.exerciseLog.findMany({
      where: { userId: req.user!.id },
      orderBy: { createdAt: 'desc' },
      take: 500,
    });
    const names = new Set<string>();
    for (const log of logs) {
      const e = log.entry as any;
      if (e?.exerciseName) names.add(e.exerciseName);
    }
    res.json({ exerciseNames: Array.from(names).sort() });
  }),
);

coachRouter.get(
  '/coach/exercise-history/:name',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const name = decodeURIComponent(req.params.name);
    const logs = await prisma.exerciseLog.findMany({
      where: { userId: req.user!.id },
      orderBy: { createdAt: 'asc' },
    });
    const entries = logs
      .filter(l => (l.entry as any)?.exerciseName === name)
      .map(l => {
        const e = l.entry as any;
        return {
          date: l.createdAt.toISOString().slice(0, 10),
          sets: e.sets ?? 1,
          reps: e.reps ?? 0,
          weightKg: e.weightKg ?? 0,
        };
      });
    res.json(entries);
  }),
);

// ---- Recovery Report (sleep + muscle + deficit) ----
coachRouter.get(
  '/coach/recovery',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const userId = req.user!.id;
    const now = new Date();
    const weekAgo = new Date(now.getTime() - 7 * 86400000);

    const [checkIns, exerciseLogs, foodLogs, calcSnap] = await Promise.all([
      prisma.weeklyCheckIn.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.exerciseLog.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.foodLog.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.calcResultSnapshot.findFirst({ where: { userId }, orderBy: { createdAt: 'desc' } }),
    ]);

    const calc = (calcSnap?.result ?? {}) as { dailyKcal?: number; proteinG?: number };

    const sleepData: SleepData[] = checkIns.map(c => {
      const d = c.data as any;
      return { date: c.createdAt.toISOString().slice(0, 10), hoursSlept: d?.sleepHours ?? 7 };
    });

    const workouts: WorkoutData[] = exerciseLogs.map(l => {
      const e = l.entry as any;
      return {
        date: l.createdAt.toISOString().slice(0, 10),
        muscleGroups: e?.muscleGroups ?? [e?.muscleGroup ?? 'unknown'],
        volume: (e?.sets ?? 1) * (e?.reps ?? 0) * (e?.weightKg ?? 0),
        intensity: e?.rpe ?? 7,
      };
    });

    const nutritionData: NutritionData[] = (() => {
      const byDate = new Map<string, { kcal: number; protein: number }>();
      for (const log of foodLogs) {
        const date = log.createdAt.toISOString().slice(0, 10);
        const e = log.entry as any;
        const existing = byDate.get(date) ?? { kcal: 0, protein: 0 };
        existing.kcal += e?.kcal ?? 0;
        existing.protein += e?.proteinG ?? 0;
        byDate.set(date, existing);
      }
      return Array.from(byDate.entries()).map(([date, v]) => ({
        date,
        kcalEaten: v.kcal,
        proteinG: v.protein,
        targetKcal: calc.dailyKcal ?? 2000,
        targetProteinG: calc.proteinG ?? 120,
      }));
    })();

    const report = generateRecoveryReport(sleepData, workouts, nutritionData, 500, now);
    res.json(report);
  }),
);
