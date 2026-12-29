import type { WeeklyWorkout } from './exercise.types';

interface DietSignal {
  targetKcal: number;
  avgLoggedKcal: number;   // average daily intake over last 7 days
  avgProteinG: number;     // average daily protein over last 7 days
  proteinTargetG: number;  // from calc
  tdee: number;
  loggedDays: number;      // how many of the last 7 days have food logs
}

export interface DietScaling {
  volumeFactor: number;        // 0.6 – 1.2, multiplied into sets
  intensityNote: string;       // shown on the plan
  fuelStatus: 'underfueled' | 'low' | 'on_track' | 'surplus';
  proteinStatus: 'low' | 'adequate' | 'high';
  recommendation: string;
}

export function assessDietForExercise(d: DietSignal): DietScaling {
  if (d.loggedDays < 2) {
    return {
      volumeFactor: 1.0,
      intensityNote: '',
      fuelStatus: 'on_track',
      proteinStatus: 'adequate',
      recommendation: 'Log your meals so your workout can adapt to your fuel.',
    };
  }

  const kcalRatio = d.avgLoggedKcal / d.targetKcal;
  const proteinRatio = d.avgProteinG / Math.max(d.proteinTargetG, 1);
  const deficitPct = (d.tdee - d.avgLoggedKcal) / d.tdee;

  let fuelStatus: DietScaling['fuelStatus'];
  let volumeFactor: number;
  let intensityNote: string;

  if (deficitPct > 0.30) {
    fuelStatus = 'underfueled';
    volumeFactor = 0.65;
    intensityNote = '⚠️ Heavy deficit — volume reduced to protect muscle. Eat more to train harder.';
  } else if (deficitPct > 0.15 || kcalRatio < 0.80) {
    fuelStatus = 'low';
    volumeFactor = 0.80;
    intensityNote = '🔋 Moderate deficit — lighter volume to match your fuel.';
  } else if (kcalRatio > 1.10) {
    fuelStatus = 'surplus';
    volumeFactor = 1.15;
    intensityNote = '💪 Calorie surplus — pushing volume to build.';
  } else {
    fuelStatus = 'on_track';
    volumeFactor = 1.0;
    intensityNote = '';
  }

  let proteinStatus: DietScaling['proteinStatus'];
  if (proteinRatio < 0.70) {
    proteinStatus = 'low';
    volumeFactor = Math.min(volumeFactor, 0.85);
    intensityNote = (intensityNote ? intensityNote + ' ' : '') +
      `🥩 Protein low (${Math.round(d.avgProteinG)}g avg vs ${Math.round(d.proteinTargetG)}g target) — recovery limited.`;
  } else if (proteinRatio >= 1.1) {
    proteinStatus = 'high';
  } else {
    proteinStatus = 'adequate';
  }

  const parts: string[] = [];
  if (fuelStatus === 'underfueled')
    parts.push(`Averaging ${Math.round(d.avgLoggedKcal)} kcal/day (target ${d.targetKcal}). Increase intake to unlock harder training.`);
  else if (fuelStatus === 'low')
    parts.push(`Eating ${Math.round(d.avgLoggedKcal)} of ${d.targetKcal} kcal — volume scaled to match.`);
  else if (fuelStatus === 'surplus')
    parts.push(`Surplus fueling (${Math.round(d.avgLoggedKcal)} kcal) — extra volume to maximize gains.`);

  if (proteinStatus === 'low')
    parts.push(`Bump protein to ${Math.round(d.proteinTargetG)}g/day for better recovery and muscle growth.`);

  return {
    volumeFactor: Math.round(volumeFactor * 100) / 100,
    intensityNote,
    fuelStatus,
    proteinStatus,
    recommendation: parts.join(' ') || 'Diet and training are aligned — keep it up!',
  };
}

export function applyDietScaling(plan: WeeklyWorkout, scaling: DietScaling): WeeklyWorkout {
  if (scaling.volumeFactor === 1.0 && !scaling.intensityNote) return plan;

  const f = scaling.volumeFactor;
  const scale = (ex: typeof plan.days[number]['exercises'][number]) => ({
    ...ex,
    sets: Math.max(1, Math.round(ex.sets * f)),
  });

  return {
    ...plan,
    note: [plan.note, scaling.intensityNote].filter(Boolean).join(' '),
    days: plan.days.map((day) =>
      day.rest ? day : {
        ...day,
        exercises: day.exercises.map(scale),
        warmup: (day.warmup ?? []).map(scale),
        core: (day.core ?? []).map(scale),
        cooldown: (day.cooldown ?? []).map(scale),
      },
    ),
  };
}
