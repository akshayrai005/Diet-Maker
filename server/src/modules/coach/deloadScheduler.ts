/**
 * Deload auto-scheduler — detects when the user needs a recovery week.
 *
 * Triggers:
 *  1. Every 4–6 consecutive training weeks (configurable)
 *  2. 3+ high-soreness check-ins in the last 10 days
 *  3. No PR in any tracked lift for 3+ weeks (plateau)
 *
 * Deload week = 50 % volume, 70 % intensity for one week.
 */

export interface ExerciseLogEntry {
  exerciseName: string;
  sets?: number | null;
  reps?: number | null;
  weightKg?: number | null;
  performedAt: string; // ISO date
}

export interface CheckInEntry {
  createdAt: string;
  soreness?: number | null; // 1-5 scale
}

export interface DeloadExercise {
  name: string;
  sets: number;
  reps: string;
  intensityPct: number;
  note: string;
}

export interface DeloadWeekPlan {
  days: { dayLabel: string; focus: string; exercises: DeloadExercise[] }[];
  durationWeeks: number;
  volumePct: number;
  intensityPct: number;
}

export interface DeloadResult {
  needed: boolean;
  reason: string;
  consecutiveWeeks: number;
  highSorenessDays: number;
  weeksSinceLastPR: number;
  deloadWeekPlan: DeloadWeekPlan | null;
}

const MS_PER_DAY = 86_400_000;
const MS_PER_WEEK = 7 * MS_PER_DAY;

function countConsecutiveTrainingWeeks(logs: ExerciseLogEntry[]): number {
  if (logs.length === 0) return 0;
  const now = Date.now();
  let weeks = 0;
  for (let w = 0; w < 52; w++) {
    const weekStart = now - (w + 1) * MS_PER_WEEK;
    const weekEnd = now - w * MS_PER_WEEK;
    const hasLog = logs.some((l) => {
      const t = new Date(l.performedAt).getTime();
      return t >= weekStart && t < weekEnd;
    });
    if (hasLog) weeks++;
    else break;
  }
  return weeks;
}

function countHighSorenessDays(checkIns: CheckInEntry[], windowDays = 10): number {
  const cutoff = Date.now() - windowDays * MS_PER_DAY;
  return checkIns.filter((c) => {
    const t = new Date(c.createdAt).getTime();
    return t >= cutoff && (c.soreness ?? 0) >= 4;
  }).length;
}

function weeksSinceLastPR(logs: ExerciseLogEntry[]): number {
  if (logs.length === 0) return 99;
  const byExercise = new Map<string, { maxWeight: number; maxDate: number }>();
  for (const l of logs) {
    if (!l.weightKg || !l.reps) continue;
    const key = l.exerciseName.toLowerCase();
    const t = new Date(l.performedAt).getTime();
    const existing = byExercise.get(key);
    if (!existing) {
      byExercise.set(key, { maxWeight: l.weightKg, maxDate: t });
    } else if (l.weightKg > existing.maxWeight) {
      existing.maxWeight = l.weightKg;
      existing.maxDate = t;
    }
  }
  if (byExercise.size === 0) return 99;
  let latestPR = 0;
  for (const v of byExercise.values()) {
    if (v.maxDate > latestPR) latestPR = v.maxDate;
  }
  return Math.floor((Date.now() - latestPR) / MS_PER_WEEK);
}

function buildDeloadPlan(): DeloadWeekPlan {
  return {
    durationWeeks: 1,
    volumePct: 50,
    intensityPct: 70,
    days: [
      {
        dayLabel: 'Monday',
        focus: 'Upper Body (light)',
        exercises: [
          { name: 'Bench Press', sets: 2, reps: '8-10', intensityPct: 70, note: 'Focus on form, no grinding reps' },
          { name: 'Dumbbell Row', sets: 2, reps: '10-12', intensityPct: 65, note: 'Slow eccentric, squeeze at top' },
          { name: 'Lateral Raise', sets: 2, reps: '12-15', intensityPct: 60, note: 'Light weight, full ROM' },
          { name: 'Face Pull', sets: 2, reps: '15', intensityPct: 60, note: 'Band or cable, prehab focus' },
        ],
      },
      {
        dayLabel: 'Tuesday',
        focus: 'Active Recovery',
        exercises: [
          { name: 'Walking', sets: 1, reps: '20-30 min', intensityPct: 50, note: 'Brisk walk, not a jog' },
          { name: 'Foam Rolling', sets: 1, reps: '10 min', intensityPct: 30, note: 'Full body, hold tight spots' },
          { name: 'Stretching', sets: 1, reps: '10 min', intensityPct: 30, note: 'Focus on hips, shoulders, hamstrings' },
        ],
      },
      {
        dayLabel: 'Wednesday',
        focus: 'Lower Body (light)',
        exercises: [
          { name: 'Goblet Squat', sets: 2, reps: '10-12', intensityPct: 65, note: 'Light DB, full depth' },
          { name: 'Romanian Deadlift', sets: 2, reps: '10', intensityPct: 65, note: 'Stretch hamstrings, no ego weight' },
          { name: 'Leg Curl', sets: 2, reps: '12-15', intensityPct: 60, note: 'Slow controlled reps' },
          { name: 'Calf Raise', sets: 2, reps: '15-20', intensityPct: 60, note: 'Full stretch at bottom' },
        ],
      },
      {
        dayLabel: 'Thursday',
        focus: 'Rest',
        exercises: [
          { name: 'Complete Rest', sets: 0, reps: '-', intensityPct: 0, note: 'Sleep 8+ hours, eat at maintenance' },
        ],
      },
      {
        dayLabel: 'Friday',
        focus: 'Full Body (light)',
        exercises: [
          { name: 'Pull-up / Lat Pulldown', sets: 2, reps: '8-10', intensityPct: 65, note: 'Bodyweight or light' },
          { name: 'Dumbbell Press', sets: 2, reps: '10', intensityPct: 65, note: 'Incline or flat, light' },
          { name: 'Lunge', sets: 2, reps: '10/leg', intensityPct: 60, note: 'Bodyweight or light DB' },
          { name: 'Plank', sets: 2, reps: '30-45s', intensityPct: 50, note: 'Core stability, breathe' },
        ],
      },
      {
        dayLabel: 'Weekend',
        focus: 'Active Recovery',
        exercises: [
          { name: 'Light Cardio', sets: 1, reps: '20-30 min', intensityPct: 50, note: 'Walk, swim, cycle — enjoy it' },
          { name: 'Mobility Work', sets: 1, reps: '15 min', intensityPct: 30, note: 'Hip openers, shoulder dislocates, ankle circles' },
        ],
      },
    ],
  };
}

export function checkDeloadNeeded(
  exerciseLogs: ExerciseLogEntry[],
  checkIns: CheckInEntry[],
  deloadEveryWeeks = 5,
): DeloadResult {
  const consecutive = countConsecutiveTrainingWeeks(exerciseLogs);
  const soreness = countHighSorenessDays(checkIns);
  const prWeeks = weeksSinceLastPR(exerciseLogs);

  const reasons: string[] = [];
  if (consecutive >= deloadEveryWeeks) reasons.push(`${consecutive} consecutive training weeks (recommend deload every ${deloadEveryWeeks})`);
  if (soreness >= 3) reasons.push(`${soreness} high-soreness days in the last 10 days`);
  if (prWeeks >= 3 && consecutive >= 3) reasons.push(`No PR in ${prWeeks} weeks — possible plateau`);

  const needed = reasons.length > 0;
  return {
    needed,
    reason: needed ? reasons.join('; ') : 'You\'re progressing well — keep pushing!',
    consecutiveWeeks: consecutive,
    highSorenessDays: soreness,
    weeksSinceLastPR: prWeeks,
    deloadWeekPlan: needed ? buildDeloadPlan() : null,
  };
}
