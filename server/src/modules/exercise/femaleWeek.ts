import type { ExerciseItem, WeeklyWorkout, WorkoutDay } from './exercise.types';
import { generateFemaleWorkout, type FemaleExercise, type FemaleProfile } from '../coach/femaleProtocol';
import { annotate } from './workoutGenerator';

const CARDIO_MOVE = /mountain climber|jumping jack|high knee|skater|burpee|squat jump|jog|march|flutter|jump/i;

function toItem(e: FemaleExercise): ExerciseItem {
  const a = annotate(e.name);
  const out: ExerciseItem = {
    name: e.name,
    sets: e.sets,
    reps: e.reps,
    type: CARDIO_MOVE.test(e.name) ? 'cardio' : 'strength',
    equipment: e.equipment === 'none' ? 'bodyweight' : e.equipment,
  };
  if (e.cue) out.cue = e.cue;
  const mg = e.targetMuscle || a.muscleGroup;
  if (mg) out.muscleGroup = mg;
  if (e.modification) out.substitutions = [e.modification];
  if (a.info) out.info = a.info;
  return out;
}

/** "March in place: 1 min" -> a mobility item. */
function toMobility(line: string): ExerciseItem {
  const i = line.indexOf(':');
  const name = (i > 0 ? line.slice(0, i) : line).trim();
  const reps = (i > 0 ? line.slice(i + 1) : '').trim() || '1 round';
  return { name, sets: 1, reps, type: 'mobility' };
}

/**
 * Replaces the generic week's training days with the female protocol (no-equipment when
 * profile.equipment is 'none'), keeping the week's dates, Today/Tomorrow labels and rest days.
 */
export function applyFemaleProtocol(base: WeeklyWorkout, profile: FemaleProfile): WeeklyWorkout {
  const proto = generateFemaleWorkout(profile).filter((d) => d.exercises.length > 0);
  if (proto.length === 0) return base;
  let i = 0;
  const days = base.days.map((d): WorkoutDay => {
    if (d.rest) return d;
    const p = proto[i++ % proto.length]!;
    const { cardio: _cardio, ...rest } = d;
    return {
      ...rest,
      focus: p.focus,
      exercises: p.exercises.map(toItem),
      warmup: p.warmup.map(toMobility),
      core: [],
      cooldown: p.cooldown.map(toMobility),
    };
  });
  const note = profile.equipment === 'none'
    ? 'Home plan for women - no equipment needed (a chair is enough). Built for fat loss and toning without a gym.'
    : base.note;
  return { ...base, days, note };
}
