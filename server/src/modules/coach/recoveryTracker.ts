/**
 * Recovery Tracker — sleep quality, muscle recovery status, calorie deficit adherence.
 * Pure functions, route gathers data.
 */

export interface SleepData { date: string; hoursSlept: number; bedtime?: string; wakeTime?: string; }
export interface WorkoutData { date: string; muscleGroups: string[]; volume: number; intensity: number; }
export interface NutritionData { date: string; kcalEaten: number; proteinG: number; targetKcal: number; targetProteinG: number; }

export interface SleepScore {
  score: number; // 0-100
  grade: string;
  avgHours: number;
  consistency: number; // 0-100 how consistent bedtime is
  debtHours: number; // cumulative sleep debt
  recommendation: string;
}

export interface MuscleGroupRecovery {
  group: string;
  lastTrained: string;
  hoursSince: number;
  status: 'fresh' | 'recovering' | 'ready' | 'overtrained';
  readyIn: number; // hours until ready
  color: string;
}

export interface DeficitAdherence {
  score: number; // 0-100
  avgDeficit: number; // kcal
  targetDeficit: number;
  daysOnTarget: number;
  daysOver: number;
  daysUnder: number;
  weeklyTrend: 'losing' | 'maintaining' | 'gaining';
  projectedWeeklyLossKg: number;
  proteinAdherence: number; // 0-100
}

export interface RecoveryReport {
  sleep: SleepScore;
  muscles: MuscleGroupRecovery[];
  deficit: DeficitAdherence;
  overallRecovery: number; // 0-100
  tips: string[];
}

const MUSCLE_RECOVERY_HOURS: Record<string, number> = {
  chest: 48, back: 48, shoulders: 48, legs: 72, biceps: 36, triceps: 36,
  forearms: 24, abs: 24, calves: 24, glutes: 48, traps: 48, core: 24,
};

function grade(s: number): string {
  if (s >= 90) return 'A'; if (s >= 80) return 'B'; if (s >= 70) return 'C'; if (s >= 60) return 'D'; return 'F';
}

function sleepScore(data: SleepData[]): SleepScore {
  if (!data.length) return { score: 50, grade: 'D', avgHours: 0, consistency: 0, debtHours: 0, recommendation: 'Start logging sleep to get personalized recommendations' };
  const hours = data.map(d => d.hoursSlept);
  const avg = hours.reduce((a, b) => a + b, 0) / hours.length;
  const target = 7.5;
  const durationScore = Math.min(100, Math.round((avg / target) * 100));
  const variance = Math.sqrt(hours.map(h => (h - avg) ** 2).reduce((a, b) => a + b, 0) / hours.length);
  const consistencyScore = Math.max(0, Math.round(100 - variance * 25));
  const debt = hours.reduce((acc, h) => acc + Math.max(0, target - h), 0);
  const score = Math.round(durationScore * 0.6 + consistencyScore * 0.4);
  let rec = '';
  if (avg < 6.5) rec = 'You need more sleep! Aim for 7-8 hours. Sleep is when muscles grow.';
  else if (avg < 7.5) rec = 'Good but could improve. Try going to bed 30 min earlier.';
  else if (variance > 1.5) rec = 'Sleep duration is good but inconsistent. Try same bedtime daily.';
  else rec = 'Excellent sleep pattern! Keep it up.';
  return { score, grade: grade(score), avgHours: Math.round(avg * 10) / 10, consistency: consistencyScore, debtHours: Math.round(debt * 10) / 10, recommendation: rec };
}

function muscleRecovery(workouts: WorkoutData[], now: Date): MuscleGroupRecovery[] {
  const groups = Object.keys(MUSCLE_RECOVERY_HOURS);
  return groups.map(group => {
    const lastSession = workouts.filter(w => w.muscleGroups.some(g => g.toLowerCase().includes(group))).sort((a, b) => b.date.localeCompare(a.date))[0];
    if (!lastSession) return { group, lastTrained: 'Never', hoursSince: 999, status: 'fresh' as const, readyIn: 0, color: '#10B981' };
    const hoursSince = (now.getTime() - new Date(lastSession.date).getTime()) / 3600000;
    const recoveryTime = MUSCLE_RECOVERY_HOURS[group] ?? 48;
    const pct = hoursSince / recoveryTime;
    let status: 'fresh' | 'recovering' | 'ready' | 'overtrained';
    let color: string;
    if (pct < 0.5) { status = 'recovering'; color = '#EF4444'; }
    else if (pct < 1.0) { status = 'recovering'; color = '#FFB547'; }
    else if (pct < 2.0) { status = 'ready'; color = '#10B981'; }
    else { status = 'fresh'; color = '#38BDF8'; }
    const readyIn = Math.max(0, Math.round(recoveryTime - hoursSince));
    return { group, lastTrained: lastSession.date, hoursSince: Math.round(hoursSince), status, readyIn, color };
  });
}

function deficitAdherence(data: NutritionData[], targetDeficit: number): DeficitAdherence {
  if (!data.length) return { score: 0, avgDeficit: 0, targetDeficit, daysOnTarget: 0, daysOver: 0, daysUnder: 0, weeklyTrend: 'maintaining', projectedWeeklyLossKg: 0, proteinAdherence: 0 };
  const deficits = data.map(d => d.targetKcal - d.kcalEaten);
  const avgDef = deficits.reduce((a, b) => a + b, 0) / deficits.length;
  const tolerance = 150;
  const onTarget = data.filter(d => Math.abs(d.targetKcal - d.kcalEaten - targetDeficit) <= tolerance).length;
  const over = data.filter(d => d.kcalEaten > d.targetKcal + tolerance).length;
  const under = data.length - onTarget - over;
  const score = Math.min(100, Math.round((onTarget / data.length) * 100));
  const weeklyDeficit = avgDef * 7;
  const projectedLoss = Math.round((weeklyDeficit / 7700) * 100) / 100; // 7700 kcal = 1 kg fat
  const trend = avgDef > 200 ? 'losing' as const : avgDef < -200 ? 'gaining' as const : 'maintaining' as const;
  const proteinHits = data.filter(d => d.proteinG >= d.targetProteinG * 0.85).length;
  const proteinAdherence = Math.round((proteinHits / data.length) * 100);
  return { score, avgDeficit: Math.round(avgDef), targetDeficit, daysOnTarget: onTarget, daysOver: over, daysUnder: under, weeklyTrend: trend, projectedWeeklyLossKg: projectedLoss, proteinAdherence };
}

export function generateRecoveryReport(
  sleepData: SleepData[],
  workouts: WorkoutData[],
  nutritionData: NutritionData[],
  targetDeficit: number,
  now: Date,
): RecoveryReport {
  const sleep = sleepScore(sleepData);
  const muscles = muscleRecovery(workouts, now);
  const deficit = deficitAdherence(nutritionData, targetDeficit);
  const readyMuscles = muscles.filter(m => m.status === 'ready' || m.status === 'fresh').length;
  const muscleScore = Math.round((readyMuscles / muscles.length) * 100);
  const overallRecovery = Math.round(sleep.score * 0.4 + muscleScore * 0.3 + deficit.score * 0.3);

  const tips: string[] = [];
  if (sleep.avgHours < 7) tips.push('💤 Get more sleep — HGH peaks during deep sleep, crucial for muscle growth');
  if (sleep.consistency < 60) tips.push('🕐 Fix your sleep schedule — same bedtime ±30 min daily');
  const sore = muscles.filter(m => m.status === 'recovering');
  if (sore.length > 4) tips.push('⚠️ Many muscle groups still recovering — consider a rest day');
  if (deficit.weeklyTrend === 'gaining') tips.push('🍽️ You\'re in calorie surplus — reduce portions or add cardio if fat loss is the goal');
  if (deficit.proteinAdherence < 70) tips.push('🥩 Protein too low — add chicken breast, eggs, whey, or soya chunks');
  const fresh = muscles.filter(m => m.status === 'fresh');
  if (fresh.length > 0) tips.push(`💪 Ready to train: ${fresh.map(m => m.group).join(', ')}`);

  return { sleep, muscles, deficit, overallRecovery, tips };
}
