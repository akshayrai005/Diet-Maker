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
import { CONDITIONS, STEAMED_FOODS, MILLETS, PROTEIN_SOURCES, checkFoodScience, generateHealthEnhancements } from './healthScience';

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

    const { computeAndSaveForUser } = await import('../nutrition/calc.service');
    const [dietPlan, freshCalc] = await Promise.all([
      prisma.dietPlan.findFirst({ where: { userId: req.user!.id }, orderBy: { createdAt: 'desc' } }),
      computeAndSaveForUser(req.user!.id),
    ]);

    const calc = freshCalc as {
      dailyKcal: number; tdee: number; bmr: number;
      proteinG: number; fatG: number; carbG: number; fiberG: number; waterMl: number;
      bodyFatEstimate: number; safeWeeklyDeltaKg: number;
    };
    const waterMl = calc.waterMl ?? 2500;

    // Get today's meals from the latest diet plan, or generate smart defaults
    const planDays = dietPlan?.days as Array<{ dayIndex: number; meals: any[] }> | null;
    const todayDow = localToday(offset).getUTCDay();
    let todayMeals = planDays?.find(d => d.dayIndex === todayDow)?.meals ?? [];

    // Fallback: generate personalized meals from profile when no diet plan exists
    if (todayMeals.length === 0) {
      const isNonveg = profile.dietType === 'nonveg';
      const targetProtein = calc.proteinG || 130;
      const targetKcal = calc.dailyKcal || 2100;
      const perMeal = Math.round(targetKcal / 6);
      const perMealProtein = Math.round(targetProtein / 6);
      todayMeals = [
        { slot: 'wakeup', kcal: 50, proteinG: 5, items: [
          { name: 'Warm water with lemon', grams: 300 },
          { name: 'Soaked almonds (6-8)', grams: 15 },
        ]},
        { slot: 'breakfast', kcal: Math.round(perMeal * 1.2), proteinG: Math.round(perMealProtein * 1.5), items: [
          { name: isNonveg ? 'Boiled eggs (3-4)' : 'Paneer bhurji (low oil)', grams: isNonveg ? 200 : 150 },
          { name: 'Oats with flaxseed + chia', grams: 80 },
          { name: 'Whey protein (1 scoop)', grams: 30 },
        ]},
        { slot: 'midmorning', kcal: Math.round(perMeal * 0.6), proteinG: Math.round(perMealProtein * 0.8), items: [
          { name: 'Roasted chana / makhana', grams: 40 },
          { name: 'Seasonal fruit (guava/apple/papaya)', grams: 150 },
        ]},
        { slot: 'lunch', kcal: Math.round(perMeal * 1.4), proteinG: Math.round(perMealProtein * 1.5), items: [
          { name: isNonveg ? 'Grilled chicken breast' : 'Tofu / soya chunks curry', grams: isNonveg ? 150 : 120 },
          { name: 'Millet roti (jowar/bajra) (2)', grams: 80 },
          { name: 'Dal / rajma / chole', grams: 150 },
          { name: 'Steamed sabzi + curd', grams: 200 },
        ]},
        { slot: 'eveningsnack', kcal: Math.round(perMeal * 0.8), proteinG: Math.round(perMealProtein * 1.0), items: [
          { name: 'Boiled soya chunks / sprouts', grams: 80 },
          { name: 'Green tea', grams: 200 },
        ]},
        { slot: 'dinner', kcal: Math.round(perMeal * 1.0), proteinG: Math.round(perMealProtein * 1.2), items: [
          { name: isNonveg ? 'Grilled fish / chicken' : 'Paneer tikka (dry)', grams: isNonveg ? 150 : 120 },
          { name: 'Steamed vegetables / salad', grams: 200 },
          { name: 'Millet roti (1) or brown rice (small)', grams: 40 },
        ]},
        { slot: 'bedtime', kcal: 80, proteinG: 5, items: [
          { name: 'Haldi milk (turmeric + black pepper)', grams: 200 },
          { name: 'Isabgol (1 tsp) in warm water', grams: 5 },
        ]},
      ];
    }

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
      const EXERCISE_LIMITING = new Set(['heart_disease', 'spinal_injury', 'joint_replacement', 'herniated_disc', 'osteoporosis']);
      const medicalCaution = ((s as any).conditions ?? []).some((c: string) => EXERCISE_LIMITING.has(c)) || profile.reducedMobility;
      const plan = generateWeeklyWorkout(goal as any, location as any, {
        fitnessLevel: level as any, split: split as any,
        startDate: localSunday(offset), today: localToday(offset),
        under18: ageFromDob(s.dob) < 18,
        medicalCaution,
        intensityPreference: (s as any).intensityPreference,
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
      prisma.weeklyCheckin.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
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
        day.kcalEaten += log.kcal ?? 0;
        day.proteinG += (log as any).proteinG ?? 0;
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
      if (day) {
        day.sleepHours = ci.sleepHours ?? day.sleepHours;
        day.moodScore = ci.energy ?? day.moodScore;
        day.soreness = ci.pain ?? day.soreness;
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
      prisma.weeklyCheckin.findMany({ where: { userId, createdAt: { gte: sixWeeksAgo } }, orderBy: { createdAt: 'asc' } }),
    ]);

    const result = checkDeloadNeeded(
      exerciseLogs.map(l => ({ exerciseName: l.exerciseName, sets: l.sets, reps: l.reps, weightKg: l.weightKg, performedAt: l.createdAt.toISOString() })),
      checkIns.map(c => ({ createdAt: c.createdAt.toISOString(), soreness: c.pain })),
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
      if (log.exerciseName) names.add(log.exerciseName);
    }
    res.json({ exerciseNames: Array.from(names).sort() });
  }),
);

coachRouter.get(
  '/coach/exercise-history/:name',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const name = decodeURIComponent(req.params.name!);
    const logs = await prisma.exerciseLog.findMany({
      where: { userId: req.user!.id },
      orderBy: { createdAt: 'asc' },
    });
    const entries = logs
      .filter(l => l.exerciseName === name)
      .map(l => ({
        date: l.createdAt.toISOString().slice(0, 10),
        sets: l.sets ?? 1,
        reps: l.reps ?? 0,
        weightKg: l.weightKg ?? 0,
      }));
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
      prisma.weeklyCheckin.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.exerciseLog.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.foodLog.findMany({ where: { userId, createdAt: { gte: weekAgo } }, orderBy: { createdAt: 'asc' } }),
      prisma.calcResultSnapshot.findFirst({ where: { userId }, orderBy: { createdAt: 'desc' } }),
    ]);

    const calc = (calcSnap?.result ?? {}) as { dailyKcal?: number; proteinG?: number };

    const sleepData: SleepData[] = checkIns.map(c => ({
      date: c.createdAt.toISOString().slice(0, 10),
      hoursSlept: c.sleepHours ?? 7,
    }));

    const workouts: WorkoutData[] = exerciseLogs.map(l => ({
      date: l.createdAt.toISOString().slice(0, 10),
      muscleGroups: [l.focus ?? 'unknown'],
      volume: (l.sets ?? 1) * (l.reps ?? 0) * (l.weightKg ?? 0),
      intensity: (l as any).rpe ?? 7,
    }));

    const nutritionData: NutritionData[] = (() => {
      const byDate = new Map<string, { kcal: number; protein: number }>();
      for (const log of foodLogs) {
        const date = log.createdAt.toISOString().slice(0, 10);
        const existing = byDate.get(date) ?? { kcal: 0, protein: 0 };
        existing.kcal += log.kcal ?? 0;
        existing.protein += (log as any).proteinG ?? 0;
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

// ─── Health Science endpoints ────────────────────────────────────────

/** Get condition-specific science (biology, diet rules, mechanisms). */
coachRouter.get(
  '/coach/health-science/:conditionId',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const condition = CONDITIONS[req.params.conditionId as keyof typeof CONDITIONS];
    if (!condition) throw new HttpError(404, `Unknown condition: ${req.params.conditionId}`);
    res.json(condition);
  }),
);

/** List all supported conditions with brief info. */
coachRouter.get(
  '/coach/health-science',
  requireAuth,
  asyncHandler(async (_req: AuthedRequest, res) => {
    const list = Object.values(CONDITIONS).map(c => ({
      id: c.id, name: c.name, biology: c.biology.slice(0, 200) + '...',
    }));
    res.json(list);
  }),
);

/** Food science checker — search a food and get biology-based verdict. */
coachRouter.post(
  '/coach/food-check',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const { food } = req.body as { food: string };
    if (!food) throw new HttpError(400, 'food is required');
    const userId = req.user!.id;
    const profile = await prisma.profile.findUnique({ where: { userId } });
    let conditions: string[] = [];
    if (profile?.sensitiveEnc) {
      const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
      conditions = s.conditions ?? [];
    }
    const result = checkFoodScience(food, conditions);
    if (!result) {
      res.json({ food, verdict: 'unknown', science: 'Not in our science database yet. AI estimation available.', conditionNotes: [] });
      return;
    }
    res.json(result);
  }),
);

/** Health-enhanced daily schedule additions (bedtime routine, supplements, meal modifiers). */
coachRouter.get(
  '/coach/health-enhancements',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const userId = req.user!.id;
    const profile = await prisma.profile.findUnique({ where: { userId } });
    let conditions: string[] = [];
    if (profile?.sensitiveEnc) {
      const s = decryptJson<SensitiveData>(profile.sensitiveEnc);
      conditions = s.conditions ?? [];
    }
    const enhancements = generateHealthEnhancements(conditions);
    res.json(enhancements);
  }),
);

/** Get steamed/boiled food database with full nutrition science. */
coachRouter.get(
  '/coach/steamed-foods',
  requireAuth,
  asyncHandler(async (_req: AuthedRequest, res) => {
    res.json(STEAMED_FOODS);
  }),
);

/** Get millet database with nutrition science. */
coachRouter.get(
  '/coach/millets',
  requireAuth,
  asyncHandler(async (_req: AuthedRequest, res) => {
    res.json(MILLETS);
  }),
);

/** Get protein sources with absorption science. */
coachRouter.get(
  '/coach/protein-sources',
  requireAuth,
  asyncHandler(async (_req: AuthedRequest, res) => {
    res.json(PROTEIN_SOURCES);
  }),
);

/** Elite athlete diet patterns — researched from documented interviews. */
coachRouter.get(
  '/coach/elite-diets',
  requireAuth,
  asyncHandler(async (_req: AuthedRequest, res) => {
    res.json(ELITE_DIETS);
  }),
);

/**
 * Elite athlete diet research data.
 * Sources: documented interviews, sports nutritionist breakdowns,
 * published meal plans from athlete social media/books.
 */
const ELITE_DIETS = {
  viratKohli: {
    name: 'Virat Kohli',
    sport: 'Cricket (International)',
    dietType: 'Vegetarian since 2018 (pescatarian occasionally)',
    philosophy: '90% steamed/boiled, zero sugar, zero maida, zero fried food. Food is fuel, not entertainment.',
    dailyCalories: '2800-3200 kcal (match days: 3500+)',
    proteinTarget: '140-160g/day',
    mealFrequency: '5-6 meals/day, every 2.5-3 hours',
    mealPattern: [
      { time: '07:00', meal: 'Warm water + soaked almonds + green tea', science: 'Fasted-state green tea: EGCG activates thermogenesis via norepinephrine pathway. Almonds provide slow-release energy from monounsaturated fats.' },
      { time: '08:00', meal: 'Boiled eggs (when eating eggs) or tofu scramble + whole grain toast + avocado', science: 'Complete amino acids from eggs trigger mTOR for muscle maintenance. Avocado oleic acid for anti-inflammatory recovery.' },
      { time: '10:30', meal: 'Protein shake + banana or seasonal fruit', science: 'Mid-morning protein prevents muscle catabolism. Banana potassium (422mg) prevents cramping during training.' },
      { time: '13:00', meal: 'Steamed vegetables + grilled chicken/fish/paneer + brown rice or quinoa + dal', science: 'Peak protein meal. Steaming preserves 90% of water-soluble vitamins vs boiling (which leaches 60% of vitamin C). Quinoa: complete protein (all 9 essential amino acids) + 5g fiber/cup.' },
      { time: '16:30', meal: 'Pre-workout: sweet potato + green smoothie', science: 'Sweet potato glycogen loading: complex carbs take 2-3h to fully absorb → sustained energy during evening training. Smoothie antioxidants (vitamin C, polyphenols) reduce exercise-induced oxidative stress.' },
      { time: '20:00', meal: 'Light dinner: steamed fish/tofu + sautéed vegetables + millet/quinoa', science: 'Light dinner = faster gastric emptying → better sleep quality. Fish omega-3 (EPA/DHA) reduces delayed-onset muscle soreness (DOMS) by 35%.' },
      { time: '22:00', meal: 'Warm turmeric milk (no sugar)', science: 'Curcumin anti-inflammatory: inhibits COX-2 and 5-LOX → reduces muscle inflammation. Casein from milk provides 7-hour slow amino acid release during sleep → anti-catabolic.' },
    ],
    keyPrinciples: [
      'Zero sugar — not even jaggery or honey in excess. Sugar creates inflammation → slower recovery.',
      'Zero fried food — oil oxidation at high temperatures creates HNE (4-hydroxynonenal), a toxic aldehyde.',
      'Zero maida — refined flour spikes insulin 3x faster than whole wheat → promotes fat storage.',
      '90% steamed/boiled/grilled — preserves nutrients, eliminates trans fat from cooking oil.',
      'Hydration: 4-5 liters/day minimum — elite athletes lose 1-2L sweat/hour during training.',
      'No cheat meals — consistency > occasional indulgence for sustained performance.',
    ],
    cookingBreakdown: {
      steamed: '40%', boiled: '25%', grilled: '20%', rawSalad: '10%', sauteedMinimalOil: '5%', fried: '0%',
    },
  },
  naturalBodybuilder: {
    name: 'Indian Natural Bodybuilder Pattern',
    sport: 'Natural Bodybuilding (Drug-free)',
    dietType: 'Non-vegetarian (high protein focus)',
    philosophy: 'Eat for muscle, not for taste. Protein every 3 hours. Caloric surplus for bulking (+300-500), deficit for cutting (-500).',
    dailyCalories: 'Bulk: 2800-3200 kcal | Cut: 1800-2200 kcal',
    proteinTarget: '1.6-2.2g per kg bodyweight (120-170g for 77kg)',
    mealFrequency: '6 meals/day, every 2.5-3 hours',
    mealPattern: [
      { time: '06:00', meal: '4-6 boiled egg whites + 2 whole eggs + oats with banana', science: 'Morning leucine spike: 2 whole eggs (2g leucine) + 4 whites (additional 4.4g protein without fat). Oats beta-glucan: slow carb release for 3-4 hour energy. Cooked oats have 25% higher protein digestibility than raw.' },
      { time: '08:30', meal: 'Chicken breast (150g grilled) + brown rice + dal + salad', science: 'Chicken breast: 31g protein/100g, 165 kcal, lowest fat of any meat. Grilling at 180°C preserves amino acids better than deep frying (which destroys 10-15% of lysine through Maillard reaction).' },
      { time: '11:00', meal: 'Soya chunks (50g dry) + millet roti + curd', science: 'Soya: 52g protein/100g dry = most protein-dense vegetarian food. Rehydrated: 18g/100g. Meta-analysis of 41 studies: soy does NOT lower testosterone at dietary intake. Curd probiotics: Lactobacillus aids protein absorption.' },
      { time: '14:00', meal: 'Fish (200g) or paneer (150g) + brown rice + vegetables', science: 'Fish: highest biological value protein (94/100). Omega-3 from fish oil activates PPARδ → increases muscle fatty acid oxidation → improves body composition during cutting.' },
      { time: '17:00', meal: 'Pre-workout: banana + peanut butter + whey shake', science: 'Pre-workout protein + carb: muscle glycogen loading + circulating amino acids → 22% more muscle protein synthesis during training (Journal of ISSN, 2017). Peanut butter: arginine → nitric oxide → vasodilation → better pump.' },
      { time: '20:00', meal: 'Post-workout: whey isolate 30g + boiled eggs (2) + sweet potato', science: 'Anabolic window: muscle GLUT4 transporters upregulated for 2-4h post-exercise. Whey peaks blood amino acids in 60-90 min → maximizes MPS. Sweet potato replenishes muscle glycogen 50% faster than white rice post-exercise.' },
    ],
    keyPrinciples: [
      'Protein every 3 hours — maintains positive nitrogen balance for 24/7 muscle protein synthesis.',
      'Boiled/grilled > fried by 10:1 ratio — bodybuilders eat fried food maybe 1 meal per week (cheat meal).',
      '80% of cooking is boiled or steamed — chicken breast is ALWAYS boiled or grilled, never fried for competition prep.',
      'Egg whites are boiled, never fried — oil adds 120 kcal per tbsp that provides zero muscle benefit.',
      'Meal prep Sundays: batch cook chicken, boil eggs, cook rice/millet for the week.',
      'Water: 3-4 liters/day — 1% dehydration = 5% strength loss.',
    ],
    cookingBreakdown: {
      boiled: '45%', grilled: '25%', steamed: '15%', rawSalad: '10%', sauteedMinimalOil: '5%', fried: '0% (comp prep) / 5% (offseason)',
    },
  },
  keyInsight: {
    summary: 'Both elite cricketers and natural bodybuilders eat 80-90% boiled/steamed/grilled food. Fried food is essentially 0% during serious training. The difference: athletes focus on anti-inflammatory foods (turmeric, omega-3, antioxidants), while bodybuilders focus on protein timing and leucine threshold.',
    forYourGoal: 'Your goal (muscle gain + fat loss + abs) = hybrid approach: bodybuilder protein frequency (every 3h, 120-140g total) + Kohli-style zero sugar/maida/fried discipline + steamed vegetable volume for micronutrients and satiety.',
    cookingRatio: 'Target cooking method ratio: 85% boiled/steamed, 10% grilled/raw salad, 5% minimal-oil sautée, 0% deep fried.',
    proteinSources: [
      { source: 'Morning eggs (4 boiled)', protein: 26, method: 'boiled' },
      { source: 'Soya chunks (50g dry) in lunch', protein: 26, method: 'boiled' },
      { source: 'Dal + millet roti', protein: 15, method: 'boiled/cooked' },
      { source: 'Whey post-workout (1 scoop)', protein: 25, method: 'shake' },
      { source: 'Paneer/tofu (100g) in dinner', protein: 18, method: 'steamed/grilled' },
      { source: 'Curd (200g)', protein: 7, method: 'raw' },
    ],
    totalProtein: '117-120g from these sources alone, hitting your 120-140g target with room for extra from vegetables and snacks.',
  },
};
