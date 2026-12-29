/**
 * Advanced Hypertrophy Techniques — adds form cues, tempo, rest periods,
 * and intensity techniques to exercises for maximum growth even with lighter weights.
 */

export interface ExerciseTechnique {
  tempo: string;
  restSec: number;
  formCue: string;
  intensityTechnique?: string;
  gripNote?: string;
}

const EXERCISE_TECHNIQUES: Record<string, ExerciseTechnique> = {
  // CHEST
  'Barbell bench press': { tempo: '3-1-1-0', restSec: 180, formCue: 'Retract scapulae, arch slightly, feet flat. Lower to nipple line. Drive through heels.' },
  'Incline dumbbell press': { tempo: '3-1-2-0', restSec: 120, formCue: '30° incline. Squeeze DBs together at top. 3 sec lowering — feel the stretch at bottom.' },
  'Cable fly': { tempo: '2-2-1-0', restSec: 60, formCue: 'Slight bend in elbows. Squeeze chest 2 sec at peak. Slow stretch on the way back. Light weight, max squeeze.', intensityTechnique: 'Drop set: after failure, drop weight 30%, do 8 more reps' },
  'Chest dips': { tempo: '3-1-1-0', restSec: 90, formCue: 'Lean forward 30°. Lower until upper arm parallel. Don\'t bounce at bottom.' },
  'Push-up burnout': { tempo: '3-1-1-0', restSec: 60, formCue: 'Hands shoulder-width. Full range. When you fail, go to knees and keep going.', intensityTechnique: 'Mechanical drop set: fail on regular → continue on knees' },
  'Dumbbell bench press': { tempo: '3-1-2-1', restSec: 120, formCue: 'Bring DBs down to armpit level. Rotate slightly inward at top for extra squeeze.' },
  'Cable crossover': { tempo: '2-2-1-0', restSec: 60, formCue: 'Step forward. Cross hands at bottom. Hold squeeze 2 sec. Light weight, max tension.', intensityTechnique: 'Partial reps: after failure, do 10 partials in the squeezed position' },

  // BACK
  'Deadlift': { tempo: '1-1-3-1', restSec: 240, formCue: 'Brace core hard. Bar over mid-foot. Push floor away. Lock hips at top. 3 sec controlled lower.' },
  'Lat pulldown': { tempo: '2-2-1-0', restSec: 90, formCue: 'Lean back 15°. Pull to upper chest. Squeeze lats 2 sec. Slow release — feel the stretch at top.', intensityTechnique: 'Superset with straight-arm pulldown for 12 reps' },
  'Barbell row': { tempo: '2-1-2-0', restSec: 120, formCue: '45° torso angle. Pull to lower chest. Squeeze shoulder blades together 1 sec. Control the negative.' },
  'Seated cable row': { tempo: '2-2-1-0', restSec: 90, formCue: 'Sit tall. Pull handles to lower ribs. Squeeze 2 sec. Fully extend arms on release — stretch the lats.' },
  'Pull-ups (weighted)': { tempo: '2-1-3-0', restSec: 120, formCue: 'Dead hang start. Pull chin over bar. 3 sec controlled lower. Shoulder-width or neutral grip.', gripNote: 'Use neutral/parallel grip handles if wrists angled' },
  'T-bar row': { tempo: '2-1-2-0', restSec: 120, formCue: 'Hinge at hips. Pull to chest. Squeeze back hard. Don\'t use momentum.' },

  // SHOULDERS
  'Overhead barbell press': { tempo: '2-1-1-0', restSec: 150, formCue: 'Brace core. Press straight up, slightly back. Lock out overhead. Don\'t lean back excessively.' },
  'Lateral raise': { tempo: '2-2-1-0', restSec: 60, formCue: 'Slight lean forward. Lead with elbows. Pinky UP at top. 2 sec hold. LIGHT weight is better.', intensityTechnique: 'Run the rack: start at heaviest, do 8, grab lighter, do 8, repeat 3-4 times with no rest' },
  'Rear-delt fly': { tempo: '2-2-1-0', restSec: 60, formCue: 'Bent over, chest on incline bench. Lead with elbows. Squeeze 2 sec. Very light weight.' },
  'Face pulls': { tempo: '1-2-1-0', restSec: 60, formCue: 'Rope to forehead height. Pull apart AND back. External rotate at end. 2 sec hold.', intensityTechnique: 'Do 20+ reps — this is a health exercise, not ego exercise' },
  'Arnold press': { tempo: '2-1-2-1', restSec: 90, formCue: 'Start palms facing you. Rotate as you press up. 2 sec lower. Full range of motion.' },

  // BICEPS
  'Barbell curl': { tempo: '2-1-3-0', restSec: 90, formCue: 'Pin elbows to sides. Squeeze at top. 3 SEC LOWER — this is where bicep grows. No swinging.', gripNote: 'Switch to EZ bar if straight bar hurts wrists' },
  'EZ-bar curl': { tempo: '2-1-3-0', restSec: 90, formCue: 'Angled grip is joint-friendly. Pin elbows. Squeeze at top. 3 sec controlled negative.', gripNote: 'Best option for angled wrists — use the inner angle' },
  'Incline dumbbell curl': { tempo: '2-1-3-0', restSec: 90, formCue: '45° incline. Arms hanging straight. Full stretch at bottom. Slow curl up. 3 sec lower.' },
  'Hammer curl': { tempo: '2-1-3-0', restSec: 60, formCue: 'Neutral grip (palms facing each other). Builds brachialis which makes arms look WIDER. 3 sec negative.', gripNote: 'Ideal for angled wrists — natural forearm position' },
  'Concentration curl': { tempo: '2-2-3-0', restSec: 60, formCue: 'Elbow on inner thigh. Full range. 2 sec squeeze at top. 3 sec lower. Pure isolation.' },
  'Preacher curl': { tempo: '2-1-3-0', restSec: 90, formCue: 'Armpits on pad. Don\'t hyperextend at bottom. Squeeze hard at top. Slow negative.' },
  'Spider curl': { tempo: '2-2-3-0', restSec: 60, formCue: 'Chest on incline bench (face down). Arms hanging. No momentum possible. Pure bicep.' },

  // TRICEPS
  'Close-grip bench press': { tempo: '2-1-1-0', restSec: 120, formCue: 'Hands shoulder-width. Elbows tucked. Lower to lower chest. Lock out fully.' },
  'Rope pushdown': { tempo: '2-2-1-0', restSec: 60, formCue: 'Split rope at bottom. Squeeze and hold 2 sec. Slow release. Don\'t lean into it.', intensityTechnique: 'Drop set: fail → drop 30% → fail again → drop 30% → fail' },
  'Skull crushers': { tempo: '3-1-1-0', restSec: 90, formCue: 'Lower to forehead (not behind head). Keep upper arms vertical. 3 sec lowering. EZ bar preferred.', gripNote: 'Use EZ bar to protect wrists' },
  'Overhead extension': { tempo: '3-1-1-0', restSec: 90, formCue: 'Stretch hard at bottom — this is where long head grows. Control the weight. No elbow flare.' },

  // FOREARMS
  'Wrist curl': { tempo: '2-2-1-0', restSec: 45, formCue: 'Forearms on thighs. Full range — let bar roll to fingertips, then curl up. High reps (20+).' },
  'Reverse wrist curl': { tempo: '2-2-1-0', restSec: 45, formCue: 'Same position, palms down. Very light weight. Builds forearm extensors. 20+ reps.' },
  "Farmer's carry": { tempo: 'walk', restSec: 90, formCue: 'Heaviest DBs you can hold. Squeeze hard. Walk tall, shoulders back. 40m or 45 seconds.' },
  'Reverse curl': { tempo: '2-1-3-0', restSec: 60, formCue: 'Overhand grip on EZ bar. Builds brachioradialis (top of forearm). Slow negatives.', gripNote: 'EZ bar reduces wrist strain' },

  // LEGS
  'Back squat': { tempo: '3-1-1-0', restSec: 180, formCue: 'Feet shoulder-width, toes slightly out. Break at hips AND knees together. Depth: hip crease below knee. Brace core throughout.' },
  'Romanian deadlift': { tempo: '3-1-1-0', restSec: 120, formCue: 'Soft knees (not locked). Push hips BACK. Bar slides down thighs. Feel hamstring stretch. Don\'t round back.' },
  'Leg press': { tempo: '3-1-1-0', restSec: 120, formCue: 'Feet high + wide for glutes. Feet low + narrow for quads. 3 sec lower. Don\'t lock knees at top.' },
  'Leg curl': { tempo: '2-2-3-0', restSec: 60, formCue: 'Curl fully. 2 sec squeeze at top. 3 sec lowering. Don\'t lift hips off pad.' },
  'Standing calf raise': { tempo: '2-2-2-0', restSec: 45, formCue: 'Full stretch at bottom (hold 2 sec). Full squeeze at top (hold 2 sec). Slow negative. Calves need this tempo!' },
  'Walking lunges': { tempo: '2-1-1-0', restSec: 90, formCue: 'Long steps for glutes. Short steps for quads. Keep torso upright. Push through front heel.' },
  'Bulgarian split squat': { tempo: '3-1-1-0', restSec: 90, formCue: 'Rear foot on bench. Lean slightly forward. 3 sec lower. Push through front heel.' },

  // CORE / ABS
  'Hanging leg raise': { tempo: '2-2-2-0', restSec: 60, formCue: 'Posterior pelvic tilt at top (curl pelvis toward chest). Slow lower. No swinging. This is THE best ab exercise.' },
  'Cable crunch': { tempo: '2-2-1-0', restSec: 60, formCue: 'Kneel facing away. Crunch DOWN (not forward). Round upper back. Squeeze abs 2 sec. Progressive overload: add weight weekly.' },
  'Ab wheel rollout': { tempo: '3-1-2-0', restSec: 60, formCue: 'Start from knees. Roll out as far as possible without arching back. 3 sec out, 2 sec return. Deadly effective.' },
  'Plank': { tempo: 'hold', restSec: 45, formCue: 'Forearms on ground. Squeeze glutes, brace abs. PULL elbows toward toes (don\'t move). Don\'t sag or pike.' },
  'Stomach vacuum': { tempo: 'hold', restSec: 30, formCue: 'Exhale ALL air. Pull belly button to spine. Hold 20-30 sec. This shrinks your waist measurement over time.' },
  'Mountain climbers': { tempo: 'fast', restSec: 30, formCue: 'Push-up position. Drive knees to chest alternating. Keep hips low. Fast but controlled.' },
};

export function getExerciseTechnique(exerciseName: string): ExerciseTechnique | null {
  return EXERCISE_TECHNIQUES[exerciseName] ?? null;
}

export function enrichExercise(name: string, sets: number, reps: string, type: string, hasAngledWrists: boolean = false): any {
  const tech = EXERCISE_TECHNIQUES[name];
  const result: any = { name, sets, reps, type };
  if (tech) {
    result.cue = tech.formCue;
    result.tempo = tech.tempo;
    result.restSec = tech.restSec;
    if (tech.intensityTechnique) result.intensityTechnique = tech.intensityTechnique;
    if (hasAngledWrists && tech.gripNote) result.gripAdaptation = tech.gripNote;
  }
  return result;
}
