/**
 * Weekly Review Engine — analyses last 7 days and reshapes next week.
 * Pure functions, no DB calls — the route gathers data and passes it in.
 */

export interface DayLog {
  date: string;
  kcalEaten: number;
  proteinG: number;
  workoutDone: boolean;
  workoutMinutes: number;
  waterMl: number;
  sleepHours: number;
  steps: number;
  moodScore: number; // 1-5
  soreness: number;  // 1-5
}

export interface WeeklyTarget {
  dailyKcal: number;
  proteinG: number;
  waterMl: number;
  workoutsPerWeek: number;
  sleepHoursTarget: number;
  stepsTarget: number;
}

export interface WeeklyScore {
  overall: number;        // 0-100
  grade: string;          // A+ to F
  nutrition: number;      // 0-100
  training: number;       // 0-100
  recovery: number;       // 0-100
  consistency: number;    // 0-100
}

export interface Adjustment {
  area: 'nutrition' | 'training' | 'recovery' | 'hydration';
  action: string;
  reason: string;
  priority: 'high' | 'medium' | 'low';
}

export interface NextWeekPlan {
  calorieAdjustment: number;
  proteinAdjustmentG: number;
  volumeMultiplier: number;
  intensityMultiplier: number;
  restDaysRecommended: number;
  focusAreas: string[];
  adjustments: Adjustment[];
}

export interface WeeklyReviewResult {
  scores: WeeklyScore;
  highlights: string[];
  warnings: string[];
  nextWeek: NextWeekPlan;
  streakDays: number;
  bestDay: string | null;
  worstDay: string | null;
}

function avg(arr: number[]): number {
  return arr.length ? arr.reduce((a, b) => a + b, 0) / arr.length : 0;
}

function pct(actual: number, target: number): number {
  if (target <= 0) return 100;
  return Math.min(100, Math.round((actual / target) * 100));
}

function grade(score: number): string {
  if (score >= 95) return 'A+';
  if (score >= 90) return 'A';
  if (score >= 85) return 'A-';
  if (score >= 80) return 'B+';
  if (score >= 75) return 'B';
  if (score >= 70) return 'B-';
  if (score >= 65) return 'C+';
  if (score >= 60) return 'C';
  if (score >= 50) return 'D';
  return 'F';
}

export function generateWeeklyReview(days: DayLog[], target: WeeklyTarget): WeeklyReviewResult {
  const n = days.length || 1;

  // --- Nutrition score ---
  const avgKcal = avg(days.map(d => d.kcalEaten));
  const avgProtein = avg(days.map(d => d.proteinG));
  const kcalAdherence = 100 - Math.abs(100 - pct(avgKcal, target.dailyKcal));
  const proteinAdherence = pct(avgProtein, target.proteinG);
  const nutritionScore = Math.round(kcalAdherence * 0.5 + proteinAdherence * 0.5);

  // --- Training score ---
  const workoutsDone = days.filter(d => d.workoutDone).length;
  const workoutAdherence = pct(workoutsDone, target.workoutsPerWeek);
  const avgWorkoutMin = avg(days.filter(d => d.workoutDone).map(d => d.workoutMinutes));
  const durationScore = Math.min(100, Math.round(avgWorkoutMin / 45 * 100));
  const trainingScore = Math.round(workoutAdherence * 0.6 + durationScore * 0.4);

  // --- Recovery score ---
  const avgSleep = avg(days.map(d => d.sleepHours));
  const sleepScore = pct(avgSleep, target.sleepHoursTarget);
  const avgSoreness = avg(days.map(d => d.soreness));
  const sorenessScore = Math.round((1 - (avgSoreness - 1) / 4) * 100);
  const avgMood = avg(days.map(d => d.moodScore));
  const moodScore = Math.round(((avgMood - 1) / 4) * 100);
  const recoveryScore = Math.round(sleepScore * 0.4 + sorenessScore * 0.3 + moodScore * 0.3);

  // --- Consistency score ---
  const daysLogged = days.filter(d => d.kcalEaten > 0).length;
  const waterDays = days.filter(d => d.waterMl >= target.waterMl * 0.8).length;
  const stepDays = days.filter(d => d.steps >= target.stepsTarget * 0.8).length;
  const consistencyScore = Math.round(
    pct(daysLogged, 7) * 0.4 +
    pct(waterDays, 7) * 0.3 +
    pct(stepDays, 7) * 0.3
  );

  const overall = Math.round(
    nutritionScore * 0.3 + trainingScore * 0.3 + recoveryScore * 0.2 + consistencyScore * 0.2
  );

  const scores: WeeklyScore = {
    overall,
    grade: grade(overall),
    nutrition: nutritionScore,
    training: trainingScore,
    recovery: recoveryScore,
    consistency: consistencyScore,
  };

  // --- Highlights & warnings ---
  const highlights: string[] = [];
  const warnings: string[] = [];

  if (workoutsDone >= target.workoutsPerWeek) highlights.push(`Hit all ${workoutsDone} workouts this week!`);
  if (avgProtein >= target.proteinG * 0.9) highlights.push(`Protein on target: avg ${Math.round(avgProtein)}g/day`);
  if (avgSleep >= 7.5) highlights.push(`Great sleep averaging ${avgSleep.toFixed(1)}h`);
  if (daysLogged >= 6) highlights.push('Consistent logging — 6+ days tracked');
  if (stepDays >= 5) highlights.push(`Active lifestyle: ${stepDays} days hit step goal`);

  if (avgProtein < target.proteinG * 0.7) warnings.push(`Protein low: ${Math.round(avgProtein)}g vs ${target.proteinG}g target`);
  if (avgSleep < 6.5) warnings.push(`Sleep deficit: averaging ${avgSleep.toFixed(1)}h — aim for ${target.sleepHoursTarget}h`);
  if (workoutsDone < target.workoutsPerWeek - 1) warnings.push(`Only ${workoutsDone}/${target.workoutsPerWeek} workouts completed`);
  if (avgSoreness > 3.5) warnings.push('High soreness — consider a deload week');
  if (avgKcal > target.dailyKcal * 1.15) warnings.push(`Overeating: avg ${Math.round(avgKcal)} kcal vs ${target.dailyKcal} target`);
  if (waterDays < 3) warnings.push('Hydration needs work — only hit target on ' + waterDays + ' days');

  // --- Next week adjustments ---
  const adjustments: Adjustment[] = [];
  let calorieAdj = 0;
  let proteinAdj = 0;
  let volumeMult = 1.0;
  let intensityMult = 1.0;
  let restDays = 2;
  const focusAreas: string[] = [];

  if (avgKcal > target.dailyKcal * 1.1) {
    calorieAdj = -Math.round((avgKcal - target.dailyKcal) * 0.5);
    adjustments.push({ area: 'nutrition', action: `Reduce daily intake by ~${Math.abs(calorieAdj)} kcal`, reason: 'Consistently over target this week', priority: 'high' });
  }
  if (avgProtein < target.proteinG * 0.8) {
    proteinAdj = Math.round(target.proteinG * 0.1);
    adjustments.push({ area: 'nutrition', action: `Add ${proteinAdj}g more protein daily`, reason: `Only averaging ${Math.round(avgProtein)}g — muscle recovery needs more`, priority: 'high' });
    focusAreas.push('protein');
  }
  if (avgSoreness > 3.5) {
    volumeMult = 0.75;
    restDays = 3;
    adjustments.push({ area: 'training', action: 'Reduce volume to 75% — take an extra rest day', reason: 'High soreness indicates recovery debt', priority: 'high' });
    focusAreas.push('recovery');
  } else if (avgSoreness < 2 && workoutsDone >= target.workoutsPerWeek) {
    volumeMult = 1.1;
    adjustments.push({ area: 'training', action: 'Increase volume by 10% — you can handle more', reason: 'Low soreness + full training week = room to grow', priority: 'medium' });
    focusAreas.push('progressive overload');
  }
  if (avgSleep < 7) {
    adjustments.push({ area: 'recovery', action: 'Aim for 30 min earlier bedtime', reason: `${avgSleep.toFixed(1)}h avg is below optimal for muscle growth`, priority: 'high' });
    focusAreas.push('sleep');
  }
  if (waterDays < 4) {
    adjustments.push({ area: 'hydration', action: 'Set water reminders every 2 hours', reason: 'Dehydration hurts performance and recovery', priority: 'medium' });
    focusAreas.push('hydration');
  }

  // Best/worst day
  const scored = days.map(d => ({
    date: d.date,
    s: (d.workoutDone ? 30 : 0) + pct(d.kcalEaten, target.dailyKcal) * 0.3 + pct(d.proteinG, target.proteinG) * 0.2 + (d.sleepHours / 8) * 20,
  }));
  scored.sort((a, b) => b.s - a.s);

  const streakDays = (() => {
    let streak = 0;
    for (let i = days.length - 1; i >= 0; i--) {
      if (days[i]!.kcalEaten > 0 || days[i]!.workoutDone) streak++;
      else break;
    }
    return streak;
  })();

  return {
    scores,
    highlights,
    warnings,
    nextWeek: {
      calorieAdjustment: calorieAdj,
      proteinAdjustmentG: proteinAdj,
      volumeMultiplier: volumeMult,
      intensityMultiplier: intensityMult,
      restDaysRecommended: restDays,
      focusAreas,
      adjustments,
    },
    streakDays,
    bestDay: scored[0]?.date ?? null,
    worstDay: scored.length > 1 ? scored[scored.length - 1]!.date : null,
  };
}
