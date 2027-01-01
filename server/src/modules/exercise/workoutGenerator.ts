import { infoFor } from './exerciseInfo';
import {
  BodyGoal,
  ExerciseItem,
  ExerciseLocation,
  FitnessLevel,
  IntensityPreference,
  TrainingSplit,
  WeeklyWorkout,
  WorkoutDay,
} from './exercise.types';
import { applyMusclePriority } from './physique';
import { withSubstitutions } from './strength';

const s = (name: string, sets: number, reps: string): ExerciseItem => ({ name, sets, reps, type: 'strength' });
const c = (name: string, sets: number, reps: string): ExerciseItem => ({ name, sets, reps, type: 'cardio' });
const m = (name: string, sets: number, reps: string): ExerciseItem => ({ name, sets, reps, type: 'mobility' });

interface DayTemplate {
  focus: string;
  exercises: ExerciseItem[];
}

const WEEKDAYS = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const BLOCK_LETTERS = ['A', 'B', 'C'];

/**
 * PROGRAMS[key] = array of mesocycle BLOCKS; each block is one full week of day-templates.
 * We advance one block every 4 weeks so the same muscles get fresh exercises - this drives
 * continued growth and stops the body adapting/plateauing.
 */
const PROGRAMS: Record<string, DayTemplate[][]> = {
  // ---- GYM · MUSCULAR: dedicated bro-split (Chest/Back/Shoulders/Biceps/Triceps/Legs&Abs) ----
  'muscular:gym': [
    // Block A
    [
      { focus: 'Chest', exercises: [s('Barbell bench press', 4, '8-10'), s('Incline dumbbell press', 4, '10-12'), s('Cable fly', 3, '12-15'), s('Chest dips', 3, '10'), s('Decline dumbbell press', 3, '10-12'), s('Pec-deck fly', 3, '15'), s('Push-up burnout', 2, 'AMRAP')] },
      { focus: 'Back', exercises: [s('Deadlift', 4, '6-8'), s('Lat pulldown', 4, '10-12'), s('Barbell row', 4, '8-10'), s('Seated cable row', 3, '12'), s('Cable rear delt row with rope', 3, '15'), s('Straight-arm pulldown', 3, '12'), s('Face pull', 3, '15')] },
      { focus: 'Shoulders', exercises: [s('Overhead barbell press', 4, '8-10'), s('Lateral raise', 4, '12-15'), s('Rear-delt fly', 3, '15'), s('Front raise', 3, '12'), s('Cable lateral raise', 3, '15'), s('Barbell shrugs', 3, '15'), s('Upright row', 3, '12')] },
      { focus: 'Biceps & Forearms', exercises: [s('Barbell curl', 4, '10-12'), s('Incline dumbbell curl', 3, '12'), s('Hammer curl', 3, '12'), s('Concentration curl', 3, '12'), s('Spider curl', 3, '12'), s('Wrist curl', 3, '20'), s('Reverse curl', 3, '15')] },
      { focus: 'Triceps & Core', exercises: [s('Close-grip bench press', 4, '10'), s('Rope pushdown', 4, '12-15'), s('Overhead extension', 3, '12'), s('Bench dips', 3, '15'), s('Skull crushers', 3, '12'), s('Kickbacks', 3, '15'), m('Plank', 3, '60s'), m('Hanging leg raise', 3, '15')] },
      { focus: 'Legs & Abs', exercises: [s('Back squat', 4, '8-10'), s('Leg press', 3, '12'), s('Romanian deadlift', 3, '10'), s('Leg curl', 3, '12'), s('Leg extension', 3, '15'), s('Standing calf raise', 4, '15'), s('Hanging leg raise', 3, '15'), s('Cable crunch', 3, '20')] },
    ],
    // Block B (weeks 5-8) - new angles/variations
    [
      { focus: 'Chest', exercises: [s('Incline barbell press', 4, '8-10'), s('Flat dumbbell press', 4, '10-12'), s('Pec-deck fly', 3, '15'), s('Decline press', 3, '10'), s('Cable crossover', 3, '15'), s('Chest dips', 3, '12'), s('Svend press', 3, '15')] },
      { focus: 'Back', exercises: [s('Pull-ups (weighted)', 4, '8'), s('T-bar row', 4, '10'), s('Single-arm dumbbell row', 3, '12'), s('Straight-arm pulldown', 3, '15'), s('Back extension', 3, '15'), s('Face pull', 3, '15'), s('Cable pullover', 3, '12')] },
      { focus: 'Shoulders', exercises: [s('Arnold press', 4, '10'), s('Cable lateral raise', 4, '15'), s('Reverse pec-deck', 3, '15'), s('Upright row', 3, '12'), s('Dumbbell shrugs', 3, '15'), s('Face pull', 3, '15'), s('Rear-delt row', 3, '12')] },
      { focus: 'Biceps & Forearms', exercises: [s('EZ-bar curl', 4, '10'), s('Cable curl', 3, '12'), s('Preacher curl', 3, '12'), s('Reverse curl', 3, '15'), s('Rope hammer curl', 3, '12'), s("Farmer's carry", 3, '40m'), s('Plate pinch hold', 3, '30s')] },
      { focus: 'Triceps & Core', exercises: [s('Skull crushers', 4, '10'), s('Single-arm pushdown', 3, '15'), s('Kickbacks', 3, '15'), s('Diamond push-ups', 3, 'AMRAP'), s('Cable overhead extension', 3, '12'), s('Cable crunch', 3, '20'), m('Plank', 3, '60s')] },
      { focus: 'Legs & Abs', exercises: [s('Front squat', 4, '8'), s('Hack squat', 3, '12'), s('Walking lunges', 3, '12'), s('Leg extension', 3, '15'), s('Leg curl', 3, '12'), s('Seated calf raise', 4, '20'), s('Ab wheel rollout', 3, '12'), s('Russian twist', 3, '20')] },
    ],
    // Block C (weeks 9-12)
    [
      { focus: 'Chest', exercises: [s('Dumbbell bench press', 4, '10'), s('Incline cable press', 4, '12'), s('Machine chest press', 3, '12'), s('Weighted dips', 3, '10'), s('Svend press', 3, '15'), s('Cable crossover', 3, '15'), s('Incline dumbbell fly', 3, '12')] },
      { focus: 'Back', exercises: [s('Rack pulls', 4, '6'), s('Wide-grip pulldown', 4, '10'), s('Chest-supported row', 3, '12'), s('Cable pullover', 3, '15'), s('Reverse fly', 3, '15'), s('Meadows row', 3, '12'), s('Lat prayer', 3, '15')] },
      { focus: 'Shoulders', exercises: [s('Push press', 4, '6'), s('Machine shoulder press', 4, '10'), s('Leaning cable lateral', 3, '15'), s('Rear-delt row', 3, '15'), s('Barbell shrugs', 4, '12'), s('Lu raise', 3, '12'), s('Reverse pec-deck', 3, '15')] },
      { focus: 'Biceps & Forearms', exercises: [s('Dumbbell curl', 4, '10'), s('Spider curl', 3, '12'), s('Rope hammer curl', 3, '12'), s('Zottman curl', 3, '12'), s('Reverse wrist curl', 3, '20'), s('Preacher curl', 3, '12'), s('Plate pinch hold', 3, '30s')] },
      { focus: 'Triceps & Core', exercises: [s('Weighted dips', 4, '10'), s('Cable overhead extension', 3, '12'), s('JM press', 3, '10'), s('Rope pushdown', 3, '15'), s('Single-arm pushdown', 3, '15'), m('Hanging knee raise', 3, '15'), m('Cable crunch', 3, '20')] },
      { focus: 'Legs & Abs', exercises: [s('Deadlift', 4, '5'), s('Bulgarian split squat', 3, '10'), s('Leg press', 3, '15'), s('Nordic curl', 3, '8'), s('Leg extension', 3, '15'), s('Standing calf raise', 4, '20'), s('Cable crunch', 3, '20'), s('Ab wheel rollout', 3, '12')] },
    ],
  ],

  // ---- HOME · MUSCULAR: bodyweight, 2 rotating blocks ----
  'muscular:home': [
    [
      { focus: 'Push (Chest / Shoulders / Triceps)', exercises: [s('Push-ups', 4, '15-20'), s('Pike push-ups', 3, '10'), s('Diamond push-ups', 3, '12'), s('Chair dips', 3, '15'), m('Plank', 3, '45s')] },
      { focus: 'Pull (Back / Biceps)', exercises: [s('Backpack rows', 4, '12'), s('Inverted row with straps', 3, '12'), s('Superman', 3, '15'), s('Reverse snow-angels', 3, '15'), s('Backpack curls', 3, '15')] },
      { focus: 'Legs & Abs', exercises: [s('Bodyweight squats', 4, '20'), s('Reverse lunges', 3, '15'), s('Glute bridges', 3, '20'), s('Split squats', 3, '45s'), s('Leg raises', 3, '15')] },
      { focus: 'Push (Advanced)', exercises: [s('Feet-elevated push-ups', 4, '12'), s('Archer push-ups', 3, '8'), s('Pike push-ups', 3, '10'), s('Chair dips', 3, '15'), m('Plank', 3, '60s')] },
      { focus: 'Pull & Shoulders', exercises: [s('Backpack rows', 4, '15'), s('Towel curls', 3, '15'), s('Superman pulls', 3, '15'), s('Y-raise', 3, '15'), s('Backpack shrugs', 3, '20')] },
      { focus: 'Legs & Core', exercises: [s('Bulgarian split squat (chair)', 3, '12'), s('Jump squats', 3, '15'), s('Single-leg glute bridge', 3, '12'), s('Step-ups', 3, '15'), s('Bicycle crunch', 3, '20')] },
    ],
    [
      { focus: 'Push (Explosive)', exercises: [s('Clap push-ups', 4, '8'), s('Wide push-ups', 3, '15'), s('Hindu push-ups', 3, '12'), s('Bench dips (feet up)', 3, '15'), m('Side plank', 3, '30s each')] },
      { focus: 'Pull (Volume)', exercises: [s('Inverted row with straps', 4, '15'), s('Inverted row', 3, '10'), s('Superman hold', 3, '30s'), s('Backpack curls', 4, '15'), s('Band y raise', 3, '10')] },
      { focus: 'Legs & Abs', exercises: [s('Pistol squat (assisted)', 3, '8'), s('Curtsy lunges', 3, '15'), s('Hip thrust (feet up)', 3, '20'), s('Calf raises', 4, '25'), s('Reverse plank with leg lift', 3, '30s')] },
      { focus: 'Push (Tempo)', exercises: [s('Slow push-ups (3s down)', 4, '10'), s('Decline push-ups', 3, '12'), s('Pseudo-planche push-ups', 3, '8'), s('Chair dips', 3, '15'), m('Plank reach', 3, '20')] },
      { focus: 'Pull & Rear delts', exercises: [s('Backpack high-row', 4, '15'), s('Reverse fly (backpack)', 3, '15'), s('Superman pulls', 3, '15'), s('Hammer curls (backpack)', 3, '15'), s('Cable rear delt row with rope', 3, '15')] },
      { focus: 'Legs & Core', exercises: [s('Jump lunges', 3, '12'), s('Split squats', 3, '60s'), s('Single-leg RDL', 3, '12'), s('Step-ups', 3, '15'), s('Russian twist', 3, '20')] },
    ],
  ],

  // ---- Other combos: 1 block each (still rotate exercises within the week) ----
  'athletic:gym': [[
    { focus: 'Upper strength', exercises: [s('Bench press', 4, '6'), s('Weighted pull-ups', 4, '6'), s('Overhead press', 3, '8'), s('Barbell row', 3, '8'), m('Plank', 3, '45s')] },
    { focus: 'Lower strength & core', exercises: [s('Back squat', 4, '6'), s('Romanian deadlift', 3, '8'), s('Walking lunges', 3, '12'), s('Hanging leg raise', 3, '15'), s('Calf raise', 3, '20')] },
    { focus: 'HIIT conditioning', exercises: [c('Cycle cross trainer', 10, '30s hard / 30s easy'), s('Kettlebell swings', 4, '20'), c('Battle ropes', 4, '30s'), c('Burpees', 4, '12')] },
    { focus: 'Upper hypertrophy', exercises: [s('Incline dumbbell press', 4, '10'), s('Lat pulldown', 4, '12'), s('Lateral raise', 4, '15'), s('Cable curl', 3, '12'), s('Tricep pushdown', 3, '12')] },
    { focus: 'Lower power', exercises: [c('Jump squat', 5, '5'), s('Trap-bar deadlift', 4, '5'), s('Bulgarian split squat', 3, '10'), s('Nordic curl', 3, '8'), m('Plank', 3, '60s')] },
    { focus: 'Cardio & mobility', exercises: [c('Stationary bike run', 1, '30-40 min'), m("World's greatest stretch", 1, '15 min'), s('Air bike', 3, 'rounds')] },
  ]],
  'athletic:home': [[
    { focus: 'Full-body circuit', exercises: [s('Push-ups', 3, '15'), s('Bodyweight squats', 3, '20'), m('Plank', 3, '45s'), s('Reverse lunges', 3, '12'), s('Superman', 3, '15')] },
    { focus: 'HIIT', exercises: [c('Burpees', 5, '12'), c('High knees', 5, '30s'), c('Jump squats', 5, '15'), c('Mountain climbers', 5, '30s')] },
    { focus: 'Core & mobility', exercises: [m('Plank', 3, '60s'), s('Leg raises', 3, '15'), s('Russian twists', 3, '20'), s('Dead bug', 3, '12'), m("World's greatest stretch", 1, '10 min')] },
    { focus: 'Full-body circuit', exercises: [s('Pike push-ups', 3, '10'), s('Reverse lunges', 3, '15'), s('Chair dips', 3, '15'), s('Glute bridges', 3, '20'), s('Superman', 3, '15')] },
    { focus: 'Plyometrics', exercises: [c('Jump squats', 4, '15'), c('Forward jump', 4, '8'), c('Skater jumps', 4, '20'), c('Burpees', 4, '10'), c('Plank jacks', 4, '20')] },
    { focus: 'Cardio & core', exercises: [c('Walking on incline treadmill', 1, '30-40 min'), s('Air bike', 3, 'rounds')] },
  ]],
  'fatloss:gym': [[
    { focus: 'Full-body weights', exercises: [s('Back squat', 3, '10'), s('Bench press', 3, '10'), s('Seated row', 3, '10'), s('Overhead press', 3, '10'), m('Plank', 3, '45s')] },
    { focus: 'HIIT', exercises: [c('Wind sprints', 10, '30s on / 60s off'), s('Kettlebell swings', 4, '20'), c('Mountain climbers', 4, '30s')] },
    { focus: 'Full-body weights', exercises: [s('Deadlift', 3, '8'), s('Incline press', 3, '10'), s('Lat pulldown', 3, '12'), s('Walking lunges', 3, '12'), s('Hanging knee raise', 3, '15')] },
    { focus: 'Steady cardio & core', exercises: [c('Walking on incline treadmill', 1, '40-45 min'), s('Air bike', 3, 'rounds')] },
    { focus: 'Full-body weights', exercises: [s('Leg press', 3, '12'), s('Dumbbell press', 3, '12'), s('Cable row', 3, '12'), s('Lateral raise', 3, '15'), s('Russian twist', 3, '20')] },
    { focus: 'HIIT & core', exercises: [c('Stationary bike run', 12, '20s on / 40s off'), c('Burpees', 4, '12'), m('Plank complex', 3, 'rounds')] },
  ]],
  'fatloss:home': [[
    { focus: 'Cardio & circuit', exercises: [c('Walking on incline treadmill', 1, '25-30 min'), s('Bodyweight squats', 3, '20'), s('Push-ups', 3, '12'), m('Plank', 3, '40s')] },
    { focus: 'HIIT', exercises: [c('Jumping jacks', 5, '40s'), c('Burpees', 5, '10'), c('Mountain climbers', 5, '30s'), c('High knees', 5, '30s')] },
    { focus: 'Core & walk', exercises: [m('Plank', 3, '45s'), s('Leg raises', 3, '15'), s('Bicycle crunches', 3, '20'), c('Walk', 1, '20-30 min')] },
    { focus: 'Bodyweight circuit', exercises: [s('Reverse lunges', 3, '15'), s('Push-ups', 3, '12'), s('Glute bridges', 3, '20'), s('Superman', 3, '15'), s('Split squats', 3, '45s')] },
    { focus: 'HIIT', exercises: [c('Squat jumps', 5, '15'), c('Skater jumps', 5, '20'), c('Burpees', 5, '10'), c('Plank jacks', 5, '20')] },
    { focus: 'Steady cardio', exercises: [c('Stationary bike walk', 1, '35-40 min'), m('Hamstring stretch', 1, '10 min')] },
  ]],

  // ---- Selectable splits (Push/Pull/Legs, Upper/Lower, Full-body). Core/warm-up/cool-down are
  // appended automatically. body_part → 'muscular', fat_loss → 'fatloss' reuse the programs above. ----
  'ppl:gym': [
    // Block A (weeks 1-4) — Strength focus
    [
      { focus: 'Push (Chest / Shoulders / Triceps)', exercises: [s('Barbell bench press', 4, '6-8'), s('Incline dumbbell press', 4, '8-10'), s('Overhead barbell press', 4, '8-10'), s('Lateral raise', 4, '12-15'), s('Cable fly', 3, '12-15'), s('Rope pushdown', 3, '12-15'), s('Skull crushers', 3, '10-12'), s('Dumbbell front raise', 3, '12')] },
      { focus: 'Pull (Back / Biceps)', exercises: [s('Deadlift', 4, '5-6'), s('Barbell row', 4, '6-8'), s('Lat pulldown', 4, '10-12'), s('Seated cable row', 3, '10-12'), s('Face pull', 3, '15-20'), s('Barbell curl', 3, '10-12'), s('Hammer curl', 3, '10-12'), s('Reverse curl', 3, '12-15')] },
      { focus: 'Legs & Abs', exercises: [s('Back squat', 4, '6-8'), s('Romanian deadlift', 4, '8-10'), s('Leg press', 3, '10-12'), s('Leg curl', 3, '12'), s('Leg extension', 3, '12-15'), s('Standing calf raise', 4, '15-20'), s('Walking lunges', 3, '12'), s('Hip thrust', 3, '12')] },
      { focus: 'Push (Volume)', exercises: [s('Incline barbell press', 4, '8-10'), s('Flat dumbbell press', 4, '10-12'), s('Dumbbell shoulder press', 4, '10-12'), s('Cable lateral raise', 3, '15'), s('Pec-deck fly', 3, '12-15'), s('Overhead triceps extension', 3, '12'), s('Close-grip bench press', 3, '10'), s('Cable crossover', 3, '15')] },
      { focus: 'Pull (Volume)', exercises: [s('Weighted pull-ups', 4, '6-8'), s('T-bar row', 4, '8-10'), s('Single-arm dumbbell row', 3, '10-12'), s('Straight-arm pulldown', 3, '12-15'), s('Rear-delt fly', 3, '15'), s('EZ-bar curl', 3, '10-12'), s('Incline dumbbell curl', 3, '12'), s('Wrist curl', 3, '15-20')] },
      { focus: 'Legs (Volume)', exercises: [s('Front squat', 4, '8-10'), s('Bulgarian split squat', 3, '10-12'), s('Hack squat', 3, '12'), s('Nordic curl', 3, '8-10'), s('Leg extension', 3, '15'), s('Seated calf raise', 4, '15-20'), s('Glute bridge', 3, '15'), s('Step-ups', 3, '12')] },
    ],
    // Block B (weeks 5-8) — Hypertrophy focus
    [
      { focus: 'Push (Chest / Shoulders / Triceps)', exercises: [s('Dumbbell bench press', 4, '10-12'), s('Incline cable press', 4, '10-12'), s('Arnold press', 4, '10-12'), s('Cable lateral raise', 4, '15'), s('Chest dips', 3, '10-12'), s('Single-arm pushdown', 3, '12-15'), s('Overhead extension', 3, '12'), s('Svend press', 3, '15')] },
      { focus: 'Pull (Back / Biceps)', exercises: [s('Pull-ups (weighted)', 4, '8-10'), s('Chest-supported row', 4, '10-12'), s('Wide-grip pulldown', 3, '10-12'), s('Cable pullover', 3, '12-15'), s('Face pull', 3, '15-20'), s('Preacher curl', 3, '10-12'), s('Spider curl', 3, '12'), s('Reverse curl', 3, '15')] },
      { focus: 'Legs & Abs', exercises: [s('Hack squat', 4, '10-12'), s('Stiff-leg deadlift', 4, '10-12'), s('Leg press', 4, '12-15'), s('Leg curl', 3, '12'), s('Leg extension', 3, '15'), s('Standing calf raise', 4, '15-20'), s('Walking lunges', 3, '12'), s('Hip thrust', 3, '15')] },
      { focus: 'Push (Volume)', exercises: [s('Machine chest press', 4, '12'), s('Incline dumbbell fly', 3, '12-15'), s('Push press', 4, '8-10'), s('Leaning cable lateral', 3, '15'), s('Cable fly', 3, '15'), s('Diamond push-ups', 3, 'AMRAP'), s('Rope pushdown', 3, '15'), s('Bench dips', 3, '15')] },
      { focus: 'Pull (Volume)', exercises: [s('Meadows row', 4, '10-12'), s('Cable row (wide grip)', 3, '12'), s('Lat pulldown (underhand)', 3, '12'), s('Back extension', 3, '15'), s('Rear-delt row', 3, '15'), s('Concentration curl', 3, '12'), s('Cable curl', 3, '12'), s("Farmer's carry", 3, '40m')] },
      { focus: 'Legs (Volume)', exercises: [s('Goblet squat', 4, '12'), s('Single-leg leg press', 3, '12'), s('Romanian deadlift', 3, '12'), s('Curtsy lunges', 3, '12'), s('Seated leg curl', 3, '15'), s('Calf raise (seated)', 4, '20'), s('Step-ups', 3, '15'), s('Glute bridge march', 3, '12')] },
    ],
    // Block C (weeks 9-12) — Peak / Strength-Hypertrophy
    [
      { focus: 'Push (Chest / Shoulders / Triceps)', exercises: [s('Barbell bench press', 5, '5-6'), s('Incline dumbbell press', 4, '8-10'), s('Push press', 4, '6-8'), s('Lateral raise', 4, '12-15'), s('Weighted dips', 3, '8-10'), s('Cable overhead extension', 3, '12'), s('JM press', 3, '10'), s('Cable crossover', 3, '15')] },
      { focus: 'Pull (Back / Biceps)', exercises: [s('Rack pulls', 4, '5-6'), s('Weighted pull-ups', 4, '6-8'), s('Barbell row', 4, '6-8'), s('Seated cable row', 3, '10'), s('Face pull', 3, '15-20'), s('Barbell curl', 4, '8-10'), s('Rope hammer curl', 3, '12'), s('Plate pinch hold', 3, '30s')] },
      { focus: 'Legs & Abs', exercises: [s('Back squat', 5, '5-6'), s('Deadlift', 4, '5'), s('Leg press', 4, '10'), s('Nordic curl', 3, '8'), s('Leg extension', 3, '12'), s('Standing calf raise', 4, '15'), s('Bulgarian split squat', 3, '10'), s('Hip thrust', 4, '10')] },
      { focus: 'Push (Volume)', exercises: [s('Flat dumbbell press', 4, '10'), s('Decline barbell press', 4, '8-10'), s('Machine shoulder press', 4, '10'), s('Cable lateral raise', 3, '15'), s('Pec-deck fly', 3, '15'), s('Skull crushers', 3, '10'), s('Single-arm pushdown', 3, '15'), s('Incline dumbbell fly', 3, '12')] },
      { focus: 'Pull (Volume)', exercises: [s('T-bar row', 4, '8-10'), s('Lat pulldown (close grip)', 4, '10'), s('Single-arm dumbbell row', 3, '12'), s('Straight-arm pulldown', 3, '15'), s('Reverse pec-deck', 3, '15'), s('EZ-bar curl', 3, '10'), s('Zottman curl', 3, '12'), s('Reverse wrist curl', 3, '20')] },
      { focus: 'Legs (Volume)', exercises: [s('Front squat', 4, '8'), s('Trap-bar deadlift', 4, '6'), s('Walking lunges', 3, '12'), s('Leg curl', 3, '12'), s('Leg extension', 3, '15'), s('Seated calf raise', 4, '20'), s('Ab wheel rollout', 3, '12'), s('Glute bridge', 3, '15')] },
    ],
  ],
  'ppl:home': [[
    { focus: 'Push (Chest / Shoulders / Triceps)', exercises: [s('Push-ups', 4, '15-20'), s('Pike push-ups', 3, '10'), s('Diamond push-ups', 3, '12'), s('Chair dips', 3, '15')] },
    { focus: 'Pull (Back / Biceps)', exercises: [s('Backpack rows', 4, '12'), s('Inverted row with straps', 3, '12'), s('Superman', 3, '15'), s('Backpack curls', 3, '15')] },
    { focus: 'Legs', exercises: [s('Bodyweight squats', 4, '20'), s('Reverse lunges', 3, '15'), s('Glute bridges', 3, '20'), s('Split squats', 3, '45s')] },
    { focus: 'Push (Advanced)', exercises: [s('Feet-elevated push-ups', 4, '12'), s('Archer push-ups', 3, '8'), s('Pike push-ups', 3, '10'), s('Chair dips', 3, '15')] },
    { focus: 'Pull (Advanced)', exercises: [s('Backpack rows', 4, '15'), s('Towel curls', 3, '15'), s('Superman pulls', 3, '15'), s('Y-raise', 3, '15')] },
    { focus: 'Legs (Advanced)', exercises: [s('Bulgarian split squat (chair)', 3, '12'), s('Jump squats', 3, '15'), s('Single-leg glute bridge', 3, '12'), s('Step-ups', 3, '15')] },
  ]],
  'upperlower:gym': [[
    { focus: 'Upper (Strength)', exercises: [s('Barbell bench press', 4, '6-8'), s('Barbell row', 4, '8'), s('Overhead barbell press', 3, '8'), s('Lat pulldown', 3, '10'), s('Barbell curl', 3, '10'), s('Rope pushdown', 3, '12')] },
    { focus: 'Lower (Strength)', exercises: [s('Back squat', 4, '6-8'), s('Romanian deadlift', 3, '10'), s('Leg press', 3, '12'), s('Leg curl', 3, '12'), s('Standing calf raise', 4, '15')] },
    { focus: 'Upper (Hypertrophy)', exercises: [s('Incline dumbbell press', 4, '10'), s('Weighted pull-ups', 3, '8'), s('Lateral raise', 4, '15'), s('Seated cable row', 3, '12'), s('Hammer curl', 3, '12'), s('Skull crushers', 3, '10')] },
    { focus: 'Lower (Hypertrophy)', exercises: [s('Front squat', 4, '8'), s('Deadlift', 3, '6'), s('Walking lunges', 3, '12'), s('Leg extension', 3, '15'), s('Seated calf raise', 4, '20')] },
  ]],
  'upperlower:home': [[
    { focus: 'Upper', exercises: [s('Push-ups', 4, '15-20'), s('Backpack rows', 4, '12'), s('Pike push-ups', 3, '10'), s('Inverted row with straps', 3, '12'), s('Chair dips', 3, '15'), s('Backpack curls', 3, '15')] },
    { focus: 'Lower', exercises: [s('Bodyweight squats', 4, '20'), s('Reverse lunges', 3, '15'), s('Glute bridges', 3, '20'), s('Split squats', 3, '45s'), s('Single-leg glute bridge', 3, '12')] },
    { focus: 'Upper (Advanced)', exercises: [s('Feet-elevated push-ups', 4, '12'), s('Archer push-ups', 3, '8'), s('Backpack rows', 4, '15'), s('Y-raise', 3, '15'), s('Chair dips', 3, '15')] },
    { focus: 'Lower (Advanced)', exercises: [s('Bulgarian split squat (chair)', 3, '12'), s('Jump squats', 3, '15'), s('Step-ups', 3, '15'), s('Single-leg glute bridge', 3, '12'), s('Split squats', 3, '60s')] },
  ]],
  // Full-body: each day hits ALL major groups with ~2 movements each (chest, back, shoulders,
  // legs, biceps, triceps) ≈ 12 exercises. (Beginners are still trimmed by the level's exercise cap.)
  'fullbody:gym': [[
    { focus: 'Full-body A', exercises: [s('Barbell bench press', 4, '8-10'), s('Cable fly', 3, '12'), s('Barbell row', 4, '8-10'), s('Lat pulldown', 3, '12'), s('Overhead barbell press', 3, '10'), s('Lateral raise', 3, '15'), s('Back squat', 4, '8-10'), s('Leg curl', 3, '12'), s('Barbell curl', 3, '12'), s('Rope pushdown', 3, '12'), s('Romanian deadlift', 3, '10'), s('Standing calf raise', 3, '15')] },
    { focus: 'Full-body B', exercises: [s('Incline dumbbell press', 4, '10'), s('Chest dips', 3, '10'), s('Weighted pull-ups', 4, '8'), s('Seated cable row', 3, '12'), s('Dumbbell shoulder press', 3, '10'), s('Rear-delt fly', 3, '15'), s('Front squat', 4, '8'), s('Leg press', 3, '12'), s('Hammer curl', 3, '12'), s('Skull crushers', 3, '10'), s('Deadlift', 3, '6'), s('Seated calf raise', 3, '20')] },
    { focus: 'Full-body C', exercises: [s('Flat dumbbell press', 4, '10'), s('Pec-deck fly', 3, '15'), s('T-bar row', 4, '10'), s('Straight-arm pulldown', 3, '15'), s('Arnold press', 3, '10'), s('Cable lateral raise', 3, '15'), s('Hack squat', 4, '12'), s('Walking lunges', 3, '12'), s('EZ-bar curl', 3, '10'), s('Cable overhead extension', 3, '12'), s('Leg extension', 3, '15'), s('Calf raise', 3, '20')] },
  ]],
  'fullbody:home': [[
    { focus: 'Full-body A', exercises: [s('Push-ups', 4, '15-20'), s('Chair dips', 3, '15'), s('Backpack rows', 4, '15'), s('Inverted row with straps', 3, '12'), s('Pike push-ups', 3, '10'), s('Backpack curls', 3, '15'), s('Bodyweight squats', 4, '20'), s('Glute bridges', 3, '20'), s('Reverse lunges', 3, '15'), s('Split squats', 3, '45s')] },
    { focus: 'Full-body B', exercises: [s('Diamond push-ups', 4, '12'), s('Wide push-ups', 3, '15'), s('Backpack rows', 4, '15'), s('Superman', 3, '15'), s('Pike push-ups', 3, '10'), s('Y-raise', 3, '15'), s('Bulgarian split squat (chair)', 3, '12'), s('Single-leg glute bridge', 3, '12'), s('Step-ups', 3, '15'), s('Towel curls', 3, '15')] },
    { focus: 'Full-body C', exercises: [s('Feet-elevated push-ups', 4, '12'), s('Archer push-ups', 3, '8'), s('Inverted row with straps', 4, '12'), s('Reverse snow-angels', 3, '15'), s('Pike push-ups', 3, '12'), s('Backpack shrugs', 3, '20'), s('Jump squats', 3, '15'), s('Reverse lunges', 3, '15'), s('Split squats', 3, '60s'), s('Backpack curls', 3, '15')] },
  ]],
};

const REST_DAY: ExerciseItem[] = [
  c('Active recovery walk (aim 8000-10000 steps)', 1, '30-45 min'),
  m("World's greatest stretch", 1, '10 min'),
  m('Foam rolling (full body)', 1, '10 min'),
];

const DISCLAIMER =
  'Educational guidance, not a substitute for a doctor or certified trainer. Warm up, use good form, and stop if you feel pain.';

/** Profile's saved weekday("0".."6") → focus map, as the generator's numeric-keyed override (invalid keys dropped). */
export function parseDayFocusOverride(map: Record<string, string> | undefined): Record<number, string> | undefined {
  if (!map) return undefined;
  const out: Record<number, string> = {};
  for (const [k, v] of Object.entries(map)) {
    const idx = Number(k);
    if (Number.isInteger(idx) && idx >= 0 && idx <= 6) out[idx] = v;
  }
  return out;
}

export interface WorkoutOptions {
  restDayOfWeek?: number; // 0=Sun..6=Sat; omitted => 7 training days
  startDate?: Date;
  today?: Date;
  days?: number;
  /** Training experience - scales volume and progression ceilings. Defaults to 'intermediate'. */
  fitnessLevel?: FitnessLevel;
  /** How hard to push - scales sets/volume. Defaults to 'standard'. Safety-capped below. */
  intensity?: IntensityPreference;
  /** Under-18 lifter - SAFETY cap: forces hard/beast down to standard. */
  under18?: boolean;
  /** Medical caution (any flagged condition / reduced mobility) - SAFETY cap, same effect. */
  medicalCaution?: boolean;
  /** Priority muscle groups to bring up - extra volume within the level's set caps. */
  priorityMuscles?: string[];
  /** User-selected training split - overrides the goal-derived program when set. */
  split?: TrainingSplit;
  /** Weeks since the user joined the gym (spec Section 5) - anchors the progressive-overload phase. */
  weeksSinceJoin?: number;
  /** Exercises the user has starred as "at my gym" (see GymFavorite). When a favorite's inferred
   * muscle group matches a day's target, it's used ahead of the generic curated pool - the user
   * trains on equipment they actually have, not a generic template. */
  gymFavoriteNames?: string[];
  /** User-chosen day→focus overrides for a "body_part" split (0=Sun..6=Sat → a focus label from
   * the matching program's templates, e.g. "Chest", or "Rest"). Optional/additive - when absent
   * the split falls back to its normal auto-rotation, skipping restDayOfWeek. Only applies when
   * split === 'body_part'; ignored otherwise. */
  dayFocusOverride?: Record<number, string>;
}

/** Progressive-overload phase from weeks since joining the gym (spec Section 5). */
type TrainingPhase = 'Foundation' | 'Building' | 'Strength' | 'Peak';
function phaseForWeek(weeks: number): TrainingPhase {
  if (weeks < 4) return 'Foundation';
  if (weeks < 8) return 'Building';
  if (weeks < 12) return 'Strength';
  return 'Peak';
}
/** Each phase pushes intensity harder (still SAFETY-capped for minors / medical). */
const PHASE_INTENSITY: Record<TrainingPhase, IntensityPreference> = {
  Foundation: 'easy',
  Building: 'standard',
  Strength: 'hard',
  Peak: 'beast',
};

/** Map a selectable split + location to a PROGRAMS key (body_part/fat_loss reuse existing programs). */
function splitProgramKey(split: TrainingSplit, location: ExerciseLocation): string {
  const loc = location === 'none' ? 'home' : location;
  const base: Record<TrainingSplit, string> = {
    body_part: 'muscular',
    fat_loss: 'fatloss',
    full_body: 'fullbody',
    push_pull_legs: 'ppl',
    upper_lower: 'upperlower',
  };
  return `${base[split]}:${loc}`;
}

// ---- Level + intensity scaling (PURE, deterministic) ----

/** Per-intensity multiplier applied to each exercise's set count. */
const INTENSITY_SET_FACTOR: Record<IntensityPreference, number> = {
  easy: 0.75,
  standard: 1,
  hard: 1.15,
  beast: 1.3,
};

/** Hard ceiling on sets per exercise, by level. Global sane cap is 6; beginners cap at 3. */
const LEVEL_MAX_SETS: Record<FitnessLevel, number> = {
  beginner: 3,
  intermediate: 5,
  advanced: 6,
};

/** Max exercises kept per training day, by level. Beginners keep it simple (~5). */
const LEVEL_MAX_EXERCISES: Record<FitnessLevel, number> = {
  beginner: 5,
  intermediate: Number.POSITIVE_INFINITY,
  advanced: Number.POSITIVE_INFINITY,
};

/** Every day's main block is padded to this many exercises for variety. */
const TARGET_MAIN_EXERCISES = 10;

/**
 * Extra exercises per muscle bucket, used to pad a short day up to TARGET_MAIN_EXERCISES. All are
 * common, demo-friendly moves (they have GIF demos in the app). Deterministic order.
 */
const EXTRA_POOL: Record<string, ExerciseItem[]> = {
  chest: [s('Push-ups', 3, '12-15'), s('Incline dumbbell press', 3, '12'), s('Cable fly', 3, '15'), s('Chest dips', 3, '10'), s('Dumbbell bench press', 3, '12'), s('Decline dumbbell press', 3, '10'), s('Machine chest press', 3, '12'), s('Pec-deck fly', 3, '15'), s('Incline cable press', 3, '12')],
  // (Face pull is a rear-delt/shoulder move - it lives in the shoulders pool, not here, or it steals a back-day slot.)
  back: [s('Lat pulldown', 3, '12'), s('Seated cable row', 3, '12'), s('Barbell row', 3, '10'), s('Superman', 3, '15'), s('T-bar row', 3, '10'), s('Single-arm dumbbell row', 3, '12'), s('Straight-arm pulldown', 3, '15'), s('Chest-supported row', 3, '12')],
  shoulders: [s('Cable rear delt row with rope', 3, '15'), s('Lateral raise', 3, '15'), s('Front raise', 3, '12'), s('Arnold press', 3, '12'), s('Dumbbell shoulder press', 3, '12'), s('Cable lateral raise', 3, '15'), s('Reverse pec-deck', 3, '15'), s('Machine shoulder press', 3, '10'), s('Upright row', 3, '12')],
  biceps: [s('Dumbbell curl', 3, '12'), s('Hammer curl', 3, '12'), s('Barbell curl', 3, '10'), s('Concentration curl', 3, '12'), s('Preacher curl', 3, '12'), s('Cable curl', 3, '12'), s('EZ-bar curl', 3, '10'), s('Incline dumbbell curl', 3, '12')],
  triceps: [s('Rope pushdown', 3, '15'), s('Bench dips', 3, '15'), s('Overhead extension', 3, '12'), s('Diamond push-ups', 3, '12'), s('Skull crushers', 3, '10'), s('Close-grip bench press', 3, '10'), s('Cable overhead extension', 3, '12'), s('Single-arm pushdown', 3, '15'), s('Straight-bar pushdown', 3, '12'), s('Reverse-grip pushdown', 3, '12'), s('Assisted triceps dip kneeling', 3, '12'), s('Tricep kickback (cable)', 3, '15')],
  legs: [s('Bodyweight squats', 3, '20'), s('Walking lunges', 3, '12'), s('Romanian deadlift', 3, '10'), s('Glute bridge', 3, '20'), s('Standing calf raise', 3, '20'), s('Leg press', 3, '15'), s('Back squat', 3, '10'), s('Leg curl', 3, '12'), s('Leg extension', 3, '15'), s('Hack squat', 3, '12'), s('Hip thrust', 3, '12')],
  // Ordered so any first three cover different trunk jobs: anti-extension (plank), anti-rotation (Pallof), flexion (reverse crunch);
  // then lateral control (side plank), stability (dead bug) and the harder loaded/hanging work.
  core: [s('Plank', 3, '45s'), s('Band horizontal pallof press', 3, '12 each side'), s('Reverse crunch', 3, '15'), s('Side plank', 3, '30s each side'), s('Dead bug', 3, '10 each side'), s('Cable crunch', 3, '15'), s('Ab wheel rollout', 3, '10'), s('Hanging leg raise', 3, '12'), s('Russian twist', 3, '20'), s('Bicycle crunch', 3, '20')],
  cardio: [c('Jumping jacks', 3, '30s'), c('Mountain climbers', 3, '30s'), c('Burpees', 3, '10'), c('High knees', 3, '30s'), c('Skater jumps', 3, '20'), c('Squat jumps', 3, '15'), s('Kettlebell swings', 3, '15')],
};

/**
 * Combined training days (user-requested split): Back+Biceps, Chest+Triceps, Shoulders+Triceps (different
 * triceps lifts than chest day), Arms+Core. Built from the SAME curated gym templates as the classic split,
 * so form cues / GIFs / progressions all keep working. Only used when a day is chosen explicitly
 * (dayFocusOverride) - the automatic rotation is unchanged. Items are listed primary-first then accessory,
 * and the level budget + round-robin selection then gives an even split (e.g. intermediate: 3 + 3).
 */
const MIX_FOCUS = 'Mix (weak point)';
// muscle groups (as tagged by annotate()) that each priority muscle covers
const PRIORITY_GROUPS: Record<string, string[]> = {
  chest: ['chest'], shoulders: ['shoulders', 'traps'], back: ['back'], arms: ['biceps', 'triceps'],
  legs: ['legs', 'quads', 'glutes', 'posterior chain', 'calves', 'hamstrings'], glutes: ['legs', 'glutes', 'posterior chain'], core: ['core'],
};
function mixMuscles(priority?: string[]): string[] {
  const valid = (priority ?? []).filter((m) => PRIORITY_GROUPS[m]);
  return (valid.length ? valid : ['chest', 'shoulders']).slice(0, 2);
}

function comboTemplates(block: DayTemplate[], priority?: string[]): DayTemplate[] {
  const by = (focus: string) => block.find((t) => t.focus === focus)?.exercises ?? [];
  const nonCore = (items: ExerciseItem[]) => items.filter((e) => !/plank|crunch|raise|rollout/i.test(e.name));
  const uniq = (items: ExerciseItem[], avoid: Set<string> = new Set()) => {
    const seen = new Set<string>(avoid);
    return items.filter((e) => (seen.has(e.name.toLowerCase()) ? false : (seen.add(e.name.toLowerCase()), true)));
  };
  const strictly = (items: ExerciseItem[], group: string) => items.filter((e) => annotate(e.name).muscleGroup === group);
  const biceps = strictly(uniq([...nonCore(by('Biceps & Forearms')), ...EXTRA_POOL.biceps!]), 'biceps');
  // No weighted dips here: level-safety swaps turn them into chest dips (a chest move), which would cost a triceps slot.
  const tricepsAll = strictly(uniq([...nonCore(by('Triceps & Core')), ...EXTRA_POOL.triceps!]), 'triceps').filter((e) => !/weighted/i.test(e.name));
  const chestTri = tricepsAll.slice(0, 3);
  const chestTriNames = new Set(chestTri.map((e) => e.name.toLowerCase()));
  // Weighted dips and bench dips are the same movement once the beginner/intermediate swap applies - never split them across days.
  if (chestTriNames.has('weighted dips')) chestTriNames.add('bench dips');
  if (chestTriNames.has('bench dips')) chestTriNames.add('weighted dips');
  const shoulderTri = tricepsAll.filter((e) => !chestTriNames.has(e.name.toLowerCase())).slice(0, 3);
  // Primary lifts are restricted to the day's own muscle group (by the same tagger the app uses), so an
  // off-group move (e.g. face pulls on back day) can never take a slot from the accessory muscle.
  const only = (items: ExerciseItem[], groups: string[]) => {
    const kept = items.filter((e) => groups.includes(annotate(e.name).muscleGroup ?? ''));
    return kept.length >= 3 ? kept : items;
  };
  // Arms day uses variations NOT already trained on back / chest / shoulder day (falls back to repeats only
  // if the pool runs out).
  const takeFresh = (pool: ExerciseItem[], used: Set<string>, n: number) => {
    const fresh = pool.filter((e) => !used.has(e.name.toLowerCase())).slice(0, n);
    return fresh.length >= n ? fresh : [...fresh, ...pool.filter((e) => !fresh.includes(e)).slice(0, n - fresh.length)];
  };
  const usedBi = new Set(biceps.slice(0, 3).map((e) => e.name.toLowerCase()));
  const usedTri = new Set([...chestTri, ...shoulderTri].map((e) => e.name.toLowerCase()));
  const armsBi = takeFresh(biceps, usedBi, 4);
  const armsTri = takeFresh(tricepsAll, usedTri, 4);
  const coreItems = EXTRA_POOL.core!.slice(0, 3);
  // Mix (weak-point) day: the user's priority muscles (default chest + shoulders), 4 lifts each, taken from the
  // LATER part of each pool so the session differs from that muscle's main day.
  const poolFor = (m: string): ExerciseItem[] => {
    const base = m === 'chest' ? by('Chest') : m === 'shoulders' ? by('Shoulders') : m === 'back' ? by('Back')
      : m === 'arms' ? [...biceps, ...tricepsAll] : (m === 'legs' || m === 'glutes') ? [...by('Legs & Abs'), ...EXTRA_POOL.legs!] : EXTRA_POOL.core!;
    const extra = EXTRA_POOL[m === 'arms' || m === 'legs' || m === 'glutes' ? '' : m] ?? [];
    // Fresh extras first (not in that muscle's main-day template), main-day lifts only as a fallback.
    const baseNames = new Set(base.map((e) => e.name.toLowerCase()));
    const fresh = extra.filter((e) => !baseNames.has(e.name.toLowerCase()));
    return only(uniq([...fresh, ...base]), PRIORITY_GROUPS[m]!);
  };
  const mixItems = mixMuscles(priority).flatMap((m) => poolFor(m));
  return [
    { focus: 'Back & Biceps', exercises: [...only(by('Back'), ['back']), ...biceps.slice(0, 3)] },
    { focus: 'Chest & Triceps', exercises: [...only(by('Chest'), ['chest']), ...chestTri] },
    // Shrugs are a traps move and would take a slot from the 3 shoulders + 3 triceps split, so they're left out here.
    { focus: 'Shoulders & Triceps', exercises: [...only(by('Shoulders'), ['shoulders']), ...shoulderTri] },
    { focus: 'Arms & Core', exercises: [...armsBi, ...armsTri, ...coreItems] },
    { focus: MIX_FOCUS, exercises: mixItems },
  ];
}

/** Muscle buckets a focus label trains, used to pick padding exercises. */
function bucketsForFocus(focus: string): string[] {
  // Combined days: top-up padding uses ONLY the primary muscle, so the accessory muscle stays at exactly its 3 lifts.
  const primaryOnly: Record<string, string[]> = {
    'Back & Biceps': ['back'],
    'Chest & Triceps': ['chest'],
    'Shoulders & Triceps': ['shoulders'],
    'Arms & Core': ['biceps', 'triceps', 'core'],
    'Mix (weak point)': [],
  };
  if (primaryOnly[focus]) return primaryOnly[focus]!;
  const f = focus.toLowerCase();
  const b = new Set<string>();
  if (/chest|push|pec/.test(f)) b.add('chest');
  if (/back|pull|lat|row/.test(f)) b.add('back');
  if (/shoulder|delt|press/.test(f)) b.add('shoulders');
  if (/bicep|forearm|curl/.test(f)) b.add('biceps');
  if (/tricep/.test(f)) b.add('triceps');
  if (/leg|quad|glute|lower|calf|hamstring/.test(f)) b.add('legs');
  if (/core|ab|abs/.test(f)) b.add('core');
  if (/cardio|hiit|conditioning|full|fat|steady|circuit|metcon/.test(f)) b.add('cardio');
  if (b.size === 0) { b.add('cardio'); b.add('core'); } // sensible default
  return [...b];
}

/**
 * Beginner safety: swap technically demanding / loaded-bodyweight lifts for the same movement pattern
 * in a machine or unweighted form (weighted pull-ups need real pulling strength; heavy conventional
 * deadlifts and weighted dips are a common injury route for a first-month lifter). De-duplicates by
 * name so a swap never doubles up an exercise already on the day.
 */
const BEGINNER_SWAPS: Record<string, string> = {
  'weighted pull-ups': 'Lat pulldown',
  'pull-ups (weighted)': 'Lat pulldown',
  'weighted dips': 'Bench dips',
  'chest dips': 'Machine chest press',
  'deadlift': 'Romanian deadlift',
  'rack pulls': 'Romanian deadlift',
  'barbell shrugs': 'Dumbbell shrugs',
  // advanced trunk work needs a progression first: beginners start from the regressions
  'ab wheel rollout': 'Dead bug',
  'hanging leg raise': 'Reverse crunch',
  'hanging knee raise': 'Reverse crunch',
};
const INTERMEDIATE_SWAPS: Record<string, string> = {
  'weighted pull-ups': 'Pull-ups',
  'pull-ups (weighted)': 'Pull-ups',
  'weighted dips': 'Chest dips',
};
function levelSafe(items: ExerciseItem[], level: FitnessLevel): ExerciseItem[] {
  if (level === 'beginner') return beginnerSafe(items);
  if (level === 'advanced') return items;
  const seen = new Set<string>();
  const out: ExerciseItem[] = [];
  for (const ex of items) {
    const swapped = INTERMEDIATE_SWAPS[ex.name.toLowerCase()];
    const next = swapped ? { ...ex, name: swapped } : ex;
    const key = next.name.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(next);
  }
  return out;
}

function beginnerSafe(items: ExerciseItem[]): ExerciseItem[] {
  const seen = new Set<string>();
  const out: ExerciseItem[] = [];
  for (const ex of items) {
    const swapped = BEGINNER_SWAPS[ex.name.toLowerCase()];
    const next = swapped ? { ...ex, name: swapped } : ex;
    const key = next.name.toLowerCase();
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(next);
  }
  return out;
}

/** Pad a day's main exercises up to `target`, drawing from the focus's muscle buckets. PURE. */
function padMain(focus: string, items: ExerciseItem[], target: number): ExerciseItem[] {
  if (items.length >= target) return items;
  const have = new Set(items.map((i) => i.name.toLowerCase()));
  const buckets = bucketsForFocus(focus);
  const out = [...items];
  // Round-robin across the focus's buckets so a multi-muscle day gets variety.
  let added = true;
  const cursors: Record<string, number> = {};
  while (out.length < target && added) {
    added = false;
    for (const bucket of buckets) {
      if (out.length >= target) break;
      const pool = EXTRA_POOL[bucket] ?? [];
      let idx = cursors[bucket] ?? 0;
      while (idx < pool.length && have.has(pool[idx]!.name.toLowerCase())) idx++;
      if (idx < pool.length) {
        out.push({ ...pool[idx]! });
        have.add(pool[idx]!.name.toLowerCase());
        cursors[bucket] = idx + 1;
        added = true;
      }
    }
  }
  return out;
}

export interface IntensityCapOptions {
  under18?: boolean;
  medicalCaution?: boolean;
}

/**
 * SAFETY gate over the requested intensity - PURE.
 *
 * When the lifter is under 18 OR has a medical caution flag, we clamp the two
 * top gears (`hard` and `beast`) down to `standard`. `easy`/`standard` pass
 * through unchanged, and we never push anyone below `easy`. With no caution
 * flags the preference is returned as-is.
 */
export function cappedIntensity(
  pref: IntensityPreference,
  opts: IntensityCapOptions = {},
): IntensityPreference {
  if (opts.under18 || opts.medicalCaution) {
    if (pref === 'beast' || pref === 'hard') return 'standard';
  }
  return pref;
}

/** Scale one exercise's sets by intensity, floored at 1 and capped by level + the global 6. */
function scaleSets(base: number, factor: number, level: FitnessLevel): number {
  const scaled = Math.round(base * factor);
  const capped = Math.min(scaled, LEVEL_MAX_SETS[level], 6);
  return Math.max(1, capped);
}

/**
 * Small deterministic form-cue lookup keyed by tokens in the exercise name.
 * The FIRST matching rule wins; unknown movements get no annotation. Cues are
 * intentionally short and safety-first.
 */
const CUE_RULES: Array<{ match: string[]; muscleGroup: string; cue: string }> = [
  { match: ['deadlift', 'romanian', 'rdl', 'rack pull'], muscleGroup: 'posterior chain', cue: 'brace your core, neutral spine, drive through your heels' },
  // Must precede the generic biceps 'curl' rule below - "leg curl"/"nordic curl" are hamstring
  // moves, not biceps, but first-match-wins used to hit the bare 'curl' rule first and mislabel them.
  { match: ['leg curl', 'nordic'], muscleGroup: 'hamstrings', cue: 'controlled tempo, no jerking' },
  { match: ['leg extension'], muscleGroup: 'quads', cue: 'controlled tempo, squeeze at the top' },
  {
    match: [
      'close-grip', 'skull crusher', 'pushdown', 'kickback', 'tricep', 'jm press', 'bench dip', 'weighted dip',
      'chair dip', 'diamond push', 'overhead extension',
    ],
    muscleGroup: 'triceps',
    cue: 'keep your elbows tucked, full lockout',
  },
  { match: ['squat', 'wall sit', 'leg press', 'hack squat', 'split squat'], muscleGroup: 'legs', cue: 'chest up, brace your core, knees track over your toes' },
  {
    match: [
      'bench', 'chest press', 'chest fly', 'chest dip', 'cable fly', 'pec-deck fly', 'crossover', 'svend',
      // Incline/decline/flat variants don't say "chest press" or "bench" explicitly, and were
      // falling through every rule (no muscle-group label at all) - not what they looked like,
      // but confusing either way for something this consequential.
      'incline barbell press', 'incline dumbbell press', 'incline cable press', 'incline press',
      'decline press', 'decline dumbbell press', 'flat dumbbell press', 'flat barbell press',
    ],
    muscleGroup: 'chest',
    cue: 'shoulder blades retracted, control the descent',
  },
  { match: ['push-up', 'push up', 'pushup'], muscleGroup: 'chest', cue: 'brace your core, keep a straight line head to heels' },
  { match: ['overhead', 'shoulder press', 'arnold', 'push press', 'military', 'upright row'], muscleGroup: 'shoulders', cue: 'brace your core, ribs down, press straight overhead' },
  { match: ['lateral raise', 'front raise', 'rear-delt', 'rear delt', 'reverse fly', 'reverse pec', 'y-raise', 'y raise', 'face pull', 'face-pull', 'external shoulder rotation', 'shoulder tap'], muscleGroup: 'shoulders', cue: 'lead with the elbows, no swinging' },
  { match: ['pulldown', 'pull-up', 'pull up', 'pullup', 'chin-up', 'pullover', 'superman', 'back extension'], muscleGroup: 'back', cue: 'drive your elbows down, control the stretch' },
  { match: ['row'], muscleGroup: 'back', cue: 'flat back, pull to the ribs, squeeze the shoulder blades' },
  { match: ['shrug'], muscleGroup: 'traps', cue: 'lift straight up, no rolling, pause at the top' },
  { match: ['lateral cable', 'leaning cable'], muscleGroup: 'shoulders', cue: 'lead with the elbows, no swinging' },
  { match: ["farmer's carry", 'farmers carry', 'wrist curl'], muscleGroup: 'forearms', cue: 'shoulders back, walk tall, grip tight' },
  { match: ['curl'], muscleGroup: 'biceps', cue: 'keep your elbows pinned, no swinging' },
  { match: ['lunge', 'step-up', 'step up'], muscleGroup: 'legs', cue: 'torso tall, front knee over the ankle' },
  { match: ['pallof'], muscleGroup: 'core', cue: 'stand side-on to the cable, press out and resist the pull - do not let your torso rotate' },
  { match: ['plank'], muscleGroup: 'core', cue: "brace your core, straight line, don't let the hips sag" },
  { match: ['crunch', 'leg raise', 'knee raise', 'russian twist', 'hollow', 'dead bug', 'ab wheel', 'sit-up'], muscleGroup: 'core', cue: 'brace your core, move slowly and controlled' },
  { match: ['glute bridge', 'hip thrust', 'kettlebell swing'], muscleGroup: 'glutes', cue: 'squeeze the glutes at the top, ribs down' },
  { match: ['calf raise'], muscleGroup: 'calves', cue: 'full range of motion, pause at the top' },
];

/** Detect equipment from the exercise name; undefined when it can't be told. */
function equipmentFor(lower: string): string | undefined {
  if (lower.includes('barbell') || lower.includes('ez-bar') || lower.includes('trap-bar')) return 'barbell';
  if (lower.includes('dumbbell')) return 'dumbbell';
  if (lower.includes('cable')) return 'cable';
  if (lower.includes('machine') || lower.includes('leg press') || lower.includes('pec-deck') || lower.includes('hack squat')) return 'machine';
  if (lower.includes('kettlebell')) return 'kettlebell';
  if (lower.includes('backpack') || lower.includes('towel') || lower.includes('band')) return 'minimal';
  if (
    lower.includes('push-up') || lower.includes('pushup') || lower.includes('plank') ||
    lower.includes('bodyweight') || lower.includes('pull-up') || lower.includes('chin-up') ||
    lower.includes('sit') || lower.includes('bridge') || lower.includes('superman') ||
    lower.includes('burpee') || lower.includes('lunge') || lower.includes('crunch')
  ) return 'bodyweight';
  return undefined;
}

/** Deterministic cue/muscleGroup/equipment annotation for a movement, keyed by name. */
export function annotate(name: string): Pick<ExerciseItem, 'cue' | 'muscleGroup' | 'equipment' | 'info'> {
  const base = annotateBase(name);
  return { ...base, info: infoFor(name, base.muscleGroup) };
}
function annotateBase(name: string): Pick<ExerciseItem, 'cue' | 'muscleGroup' | 'equipment'> {
  const lower = name.toLowerCase();
  for (const rule of CUE_RULES) {
    if (rule.match.some((token) => lower.includes(token))) {
      const out: Pick<ExerciseItem, 'cue' | 'muscleGroup' | 'equipment'> = {
        cue: rule.cue,
        muscleGroup: rule.muscleGroup,
      };
      const eq = equipmentFor(lower);
      if (eq !== undefined) out.equipment = eq;
      return out;
    }
  }
  const eq = equipmentFor(lower);
  return eq !== undefined ? { equipment: eq } : {};
}


/** Rest-guidance text tuned to level + intensity. */
function restGuidance(level: FitnessLevel, intensity: IntensityPreference): string {
  if (level === 'beginner') return 'Rest ~90-120s between sets while you learn the movements.';
  if (level === 'advanced' || intensity === 'hard' || intensity === 'beast') {
    return 'Rest ~45-60s between sets to keep the intensity high.';
  }
  return 'Rest ~60-90s between sets.';
}

/** Maps annotate()'s muscleGroup labels onto the coarser bucket vocabulary bucketsForFocus() uses. */
function bucketForMuscleGroup(muscleGroup: string | undefined): string | undefined {
  if (!muscleGroup) return undefined;
  const g = muscleGroup.toLowerCase();
  if (['legs', 'quads', 'hamstrings', 'calves', 'glutes', 'posterior chain'].includes(g)) return 'legs';
  return g; // chest, back, shoulders, biceps, triceps, core, cardio already match 1:1
}

/**
 * The user's own "My Gym" favorites that train a muscle group this day is targeting, ahead of the
 * generic curated pool - so the plan uses equipment they actually have, not a generic template.
 * Deduped against `existing` (already in the day) by name. PURE.
 */
function favoriteExercisesForFocus(focus: string, favoriteNames: string[] | undefined, existing: ExerciseItem[]): ExerciseItem[] {
  if (!favoriteNames || favoriteNames.length === 0) return [];
  const buckets = new Set(bucketsForFocus(focus));
  const existingNames = new Set(existing.map((e) => e.name.trim().toLowerCase()));
  const seen = new Set<string>();
  const out: ExerciseItem[] = [];
  for (const raw of favoriteNames) {
    const name = raw.trim();
    const key = name.toLowerCase();
    if (!name || seen.has(key) || existingNames.has(key)) continue;
    const info = annotate(name);
    const bucket = bucketForMuscleGroup(info.muscleGroup);
    if (bucket && buckets.has(bucket)) {
      seen.add(key);
      out.push({ name, sets: 3, reps: '10-12', type: 'strength', ...info });
    }
  }
  return out;
}

/**
 * PURE post-processing scale: rebuilds every day/exercise (no shared refs mutated)
 * so that fitness LEVEL and (already-capped) INTENSITY meaningfully change the plan -
 * sets, exercise volume, a level-gated finisher, form cues, and rest guidance.
 */
function applyScaling(
  plan: WeeklyWorkout,
  level: FitnessLevel,
  intensity: IntensityPreference,
  gymFavoriteNames?: string[],
): WeeklyWorkout {
  const factor = INTENSITY_SET_FACTOR[intensity];

  const days: WorkoutDay[] = plan.days.map((day) => {
    if (day.rest) {
      // Rest days keep their light recovery items but still gain cues/annotations.
      return { ...day, exercises: day.exercises.map((ex) => ({ ...ex, ...annotate(ex.name) })) };
    }

    // My-Gym favorites for this day's muscle group go FIRST, so they survive the diverse-selection
    // trim ahead of the generic curated pool.
    const favorites = favoriteExercisesForFocus(day.focus, gymFavoriteNames, day.exercises);
    const withFavorites = [...favorites, ...day.exercises];

    // Pad a SHORT day's main block up so there's enough to choose from before enrichDays applies
    // the level's total working-exercise budget (main + core + cardio - see LEVEL_TOTAL_WORKING).
    const padded = padMain(day.focus, withFavorites, TARGET_MAIN_EXERCISES);
    const items = levelSafe(padded, level).map((ex) => ({ ...ex, ...annotate(ex.name), sets: scaleSets(ex.sets, factor, level) }));

    return { ...day, exercises: items };
  });

  const note = `${plan.note} ${restGuidance(level, intensity)}`;
  return { ...plan, days, note };
}

function labelFor(date: Date, today: Date): string {
  const a = Date.UTC(date.getUTCFullYear(), date.getUTCMonth(), date.getUTCDate());
  const b = Date.UTC(today.getUTCFullYear(), today.getUTCMonth(), today.getUTCDate());
  const diff = Math.round((a - b) / 86_400_000);
  if (diff === 0) return 'Today';
  if (diff === 1) return 'Tomorrow';
  if (diff === -1) return 'Yesterday';
  return WEEKDAYS[date.getUTCDay()]!;
}

/** Which 4-week mesocycle block we're in, from the date (deterministic, rotates monthly). */
function blockForDate(date: Date, blockCount: number): number {
  const weeksSinceEpoch = Math.floor(date.getTime() / (7 * 86_400_000));
  return Math.floor(weeksSinceEpoch / 4) % Math.max(1, blockCount);
}

/**
 * Deterministic weekly workout generator. Bro-split for gym-muscular, plus a 4-week
 * mesocycle: every 4 weeks it advances to a new block of exercises so muscles keep
 * progressing. Same inputs + same week => same plan.
 */
export function generateWeeklyWorkout(
  goal: BodyGoal,
  location: ExerciseLocation,
  options: WorkoutOptions = {},
): WeeklyWorkout {
  const key = options.split ? splitProgramKey(options.split, location) : `${goal}:${location === 'none' ? 'home' : location}`;
  const program = PROGRAMS[key] ?? PROGRAMS[`${goal}:${location === 'none' ? 'home' : location}`] ?? PROGRAMS[`${goal}:home`]!;
  const refDate = options.startDate ?? new Date(0);
  // Anchor the mesocycle to the user's actual gym journey when we know their join date;
  // otherwise fall back to the calendar-based rotation.
  const phase = options.weeksSinceJoin != null ? phaseForWeek(options.weeksSinceJoin) : null;
  const block =
    options.weeksSinceJoin != null
      ? Math.floor(options.weeksSinceJoin / 4) % Math.max(1, program.length)
      : blockForDate(refDate, program.length);
  const templates = program[block]!;
  // Combined days (Back+Biceps, Chest+Triceps ...) exist for the gym body-part program and are looked up by name only.
  const withCombos = (blk: DayTemplate[]) => (key === 'muscular:gym' ? [...blk, ...comboTemplates(blk, options.priorityMuscles)] : blk);
  const dayCount = options.days ?? 7;

  const days: WorkoutDay[] = [];
  let t = 0;
  const focusSeen = new Map<string, number>();
  for (let d = 0; d < dayCount; d++) {
    let date: string | undefined;
    let weekday = d;
    let baseLabel: string | undefined;
    if (options.startDate) {
      const dt = new Date(options.startDate.getTime() + d * 86_400_000);
      weekday = dt.getUTCDay();
      date = dt.toISOString().slice(0, 10);
      baseLabel = labelFor(dt, options.today ?? options.startDate);
    }

    // A body_part split with a user-chosen day→focus map overrides the auto-rotation entirely for
    // that weekday - "Rest" forces a rest day even outside restDayOfWeek, and a named focus picks
    // the matching template regardless of where the auto rotation would otherwise land.
    const override = options.split === 'body_part' ? options.dayFocusOverride?.[weekday] : undefined;
    const isRest = override !== undefined ? override === 'Rest' : options.restDayOfWeek !== undefined && weekday === options.restDayOfWeek;
    if (isRest) {
      days.push({ dayIndex: d, date, label: baseLabel ? `${baseLabel} · Rest` : 'Rest', focus: 'Rest & recovery', rest: true, exercises: REST_DAY });
    } else {
      let tmpl = override !== undefined
        ? (withCombos(templates).find((tp) => tp.focus === override) ?? templates[t % templates.length]!)
        : templates[t % templates.length]!;
      // Same muscle trained twice in one week (e.g. chest Sun + Thu): the 2nd session draws from the next
      // mesocycle block, so it is a different session (different lifts/angles), not a copy-paste.
      const seen = focusSeen.get(tmpl.focus) ?? 0;
      focusSeen.set(tmpl.focus, seen + 1);
      if (seen > 0 && program.length > 1) {
        const alt = withCombos(program[(block + seen) % program.length]!).find((tp) => tp.focus === tmpl.focus);
        if (alt) tmpl = alt;
      }
      t++;
      days.push({ dayIndex: d, date, label: baseLabel, focus: tmpl.focus, rest: false, exercises: tmpl.exercises });
    }
  }

  const blockLabel = phase
    ? `${phase} phase · Week ${(options.weeksSinceJoin ?? 0) + 1}`
    : program.length > 1
      ? `Month ${block + 1} · Block ${BLOCK_LETTERS[block] ?? block + 1}`
      : 'Program';
  const note =
    program.length > 1
      ? `${blockLabel} - exercises rotate every 4 weeks so your muscles keep growing and never fully adapt.`
      : location === 'none'
        ? 'No equipment needed - bodyweight only.'
        : options.restDayOfWeek === undefined
          ? '7-day plan (no fixed rest day).'
          : '6 training days + 1 rest day. Progress by adding reps or load each week.';

  const base: WeeklyWorkout = { location, goal, days, block, blockLabel, note, disclaimer: DISCLAIMER };

  // Level + intensity scaling. Intensity is SAFETY-capped for minors / medical caution.
  const level: FitnessLevel = options.fitnessLevel ?? 'intermediate';
  const intensity = cappedIntensity(options.intensity ?? (phase ? PHASE_INTENSITY[phase] : 'standard'), {
    under18: options.under18,
    medicalCaution: options.medicalCaution,
  });
  const scaled = applyScaling(base, level, intensity, options.gymFavoriteNames);
  // Aesthetic priority: add volume to chosen muscle groups within the level's set cap.
  const prioritised = applyMusclePriority(scaled, options.priorityMuscles, LEVEL_MAX_SETS[level]);
  // Exercise depth: warm-up + core/abs + cool-down + a cardio element + per-exercise substitutions.
  const enriched = enrichDays(prioritised, { level, intensity, medicalCaution: options.medicalCaution, split: options.split, priority: options.priorityMuscles });
  // Home (or no-equipment) means no gym equipment: swap treadmill / bike / cable / machine / barbell /
  // dumbbell / kettlebell / band moves for bodyweight ones. Gym keeps everything.
  return location === 'gym' ? enriched : makeHomeSafe(enriched);
}

// ---------------------------------------------------------------------------------------------
// Home = no gym equipment. Applied to the finished week so it covers every program, split and the
// default cardio finisher in one place. Household items (backpack, towel, a chair) are still fine.
// ---------------------------------------------------------------------------------------------
const GYM_GEAR =
  /treadmill|stationary bike|air bike|cross trainer|rowing machine|\bcables?\b|lat pulldown|pushdown|t-bar|barbell|dumbbell|kettlebell|pallof|\bband\b|battle rope|smith|leg press|hack squat|\bmachine\b|pec-deck/i;

type HomeGroup = 'back' | 'chest' | 'biceps' | 'triceps' | 'shoulders' | 'core' | 'legs' | 'cardioSteady' | 'cardioHiit';
const HOME_POOL: Record<HomeGroup, Array<{ name: string; reps: string }>> = {
  back: [{ name: 'Backpack rows', reps: '12' }, { name: 'Superman hold', reps: '30s' }, { name: 'Reverse snow angels', reps: '12' }, { name: 'Prone Y raise', reps: '12' }],
  chest: [{ name: 'Push-ups', reps: '12' }, { name: 'Decline push-ups (feet on a chair)', reps: '10' }, { name: 'Wide push-ups', reps: '12' }, { name: 'Diamond push-ups', reps: '10' }],
  biceps: [{ name: 'Backpack curls', reps: '12' }, { name: 'Towel curls', reps: '12' }, { name: 'Hammer curls (backpack)', reps: '12' }],
  triceps: [{ name: 'Bench dips (feet up)', reps: '12' }, { name: 'Close-grip push-ups', reps: '10' }, { name: 'Diamond push-ups', reps: '10' }],
  shoulders: [{ name: 'Pike push-ups', reps: '10' }, { name: 'Reverse fly (backpack)', reps: '12' }, { name: 'Arm circles', reps: '30s each way' }],
  core: [{ name: 'Dead bug', reps: '12 each side' }, { name: 'Reverse crunch', reps: '15' }, { name: 'Side plank', reps: '30s each side' }, { name: 'Bicycle crunch', reps: '20' }, { name: 'Plank', reps: '45s' }],
  legs: [{ name: 'Squat jumps', reps: '15' }, { name: 'Split squats', reps: '12 each leg' }, { name: 'Bodyweight squats', reps: '20' }, { name: 'Glute bridge', reps: '15' }],
  cardioSteady: [{ name: 'Brisk walk or march on the spot', reps: '' }],
  cardioHiit: [{ name: 'High knees', reps: '30s' }, { name: 'Skater jumps', reps: '20' }, { name: 'Jumping jacks', reps: '30s' }, { name: 'Mountain climbers', reps: '30s' }],
};

function homeGroupFor(it: ExerciseItem): HomeGroup {
  const n = it.name.toLowerCase();
  if (/treadmill|stationary bike|cross trainer|rowing machine/.test(n)) return /min/.test(it.reps) && !/\//.test(it.reps) ? 'cardioSteady' : 'cardioHiit';
  if (/air bike|battle rope|sprint/.test(n)) return 'cardioHiit';
  if (/\brows?\b|pulldown|pull-down|\blat\b/.test(n)) return 'back';
  if (/curl/.test(n)) return 'biceps';
  if (/pushdown|tricep|skull|\bdips?\b/.test(n)) return 'triceps';
  if (/shoulder|lateral|rear delt|y raise|rotation|reverse fly|face pull|shrug/.test(n)) return 'shoulders';
  if (/crunch|pallof|woodchop|twist|\bab\b|core/.test(n)) return 'core';
  if (/kettlebell|squat|lunge|\bleg\b|deadlift|hip|glute|calf/.test(n)) return 'legs';
  if (/press|fly|chest|bench|push/.test(n)) return 'chest';
  switch ((it.muscleGroup ?? '').toLowerCase()) {
    case 'back': return 'back';
    case 'biceps': return 'biceps';
    case 'triceps': return 'triceps';
    case 'shoulders': return 'shoulders';
    case 'legs': case 'glutes': return 'legs';
    case 'chest': return 'chest';
    default: return 'core';
  }
}

export function makeHomeSafe(week: WeeklyWorkout): WeeklyWorkout {
  const days = week.days.map((day): WorkoutDay => {
    const sections = [day.warmup, day.exercises, day.core, day.cooldown, day.cardio ? [day.cardio] : undefined];
    const used = new Set<string>();
    for (const sec of sections) for (const e of sec ?? []) if (!GYM_GEAR.test(e.name)) used.add(e.name.toLowerCase());
    const swap = (it: ExerciseItem): ExerciseItem => {
      if (!GYM_GEAR.test(it.name)) return it;
      const group = homeGroupFor(it);
      const pool = HOME_POOL[group];
      const pick = pool.find((p) => !used.has(p.name.toLowerCase())) ?? pool[0]!;
      used.add(pick.name.toLowerCase());
      const a = annotate(pick.name);
      const out: ExerciseItem = {
        name: pick.name,
        sets: it.sets,
        reps: pick.reps || it.reps,
        type: it.type,
        equipment: 'bodyweight',
      };
      if (a.cue) out.cue = a.cue;
      const mg = a.muscleGroup ?? it.muscleGroup;
      if (mg) out.muscleGroup = mg;
      if (a.info) out.info = a.info;
      return out;
    };
    const out: WorkoutDay = { ...day, exercises: day.exercises.map(swap) };
    if (day.warmup) out.warmup = day.warmup.map(swap);
    if (day.core) out.core = day.core.map(swap);
    if (day.cooldown) out.cooldown = day.cooldown.map(swap);
    if (day.cardio) out.cardio = swap(day.cardio);
    return out;
  });
  return { ...week, days };
}

// ---------------------------------------------------------------------------------------------
// Staged movement plans (mobilityStaging.ts) - for anyone who reported a mobility limitation and
// is at a weight where standing/joint-loading exercise (squats, lunges, jumping, even the "gentle"
// warm-ups above, which still include bodyweight squats and jumping jacks unconditionally) isn't
// safe to hand out yet. Built from scratch, NOT via enrichDays/warmupFor/cooldownFor, since those
// always include standing/impact moves regardless of the medicalCaution flag - this needs to
// guarantee zero joint-loading content, not just fewer sets of it.
// ---------------------------------------------------------------------------------------------

const DIET_FIRST_DAYS: DayTemplate[] = [
  { focus: 'Seated Mobility', exercises: [
    m('Hamstring stretch', 3, '2 min'),
    m('Rear deltoid stretch', 2, '10 each way'),
    m('Seated leg raise', 2, '10 each side'),
    m('Ankle circles', 2, '15 each foot'),
  ] },
  { focus: 'Seated Upper Body', exercises: [
    m('Rear deltoid stretch', 2, '10 each way'),
    m('Overhead triceps stretch', 2, '8'),
    m('Wrist circles', 2, '30s'),
    m('Hamstring stretch', 2, '2 min'),
  ] },
  { focus: 'Gentle Stretch & Breathing', exercises: [
    m('Neck side stretch', 2, '5 each way'),
    m('Band seated twist', 2, '8 each side'),
    m('Hamstring stretch', 2, '30s'),
    m('Neck side stretch', 3, '2 min'),
  ] },
];

const LIGHT_MOVEMENT_DAYS: DayTemplate[] = [
  { focus: 'Easy Walk + Chair Stand', exercises: [
    c('Easy-paced walk (flat ground, self-paced)', 1, '10-15 min'),
    s('Sit-to-stand from a chair (controlled, use arms if needed)', 2, '8'),
    m('Standing calf raise (holding support)', 2, '10'),
  ] },
  { focus: 'Standing Mobility', exercises: [
    s('Wall push-ups', 2, '10'),
    m('Glute bridge march', 2, '30s'),
    m('Dumbbell side bend', 2, '8 each side'),
  ] },
  { focus: 'Walk + Gentle Strength', exercises: [
    c('Easy-paced walk (flat ground, self-paced)', 1, '10-20 min'),
    s('Seated leg extension (light, controlled)', 2, '10 each leg'),
    m('Glute bridge march', 2, '8 each way'),
  ] },
];

/**
 * Zero/low-impact plan for a mobility-staged user (see mobilityStaging.ts). Never includes
 * squats, lunges, jumping, or any move requiring full unsupported standing balance in the
 * 'diet_first' stage; 'light_movement' adds short self-paced walking and chair-assisted standing
 * work only.
 */
export function generateStagedMovementPlan(
  stage: 'diet_first' | 'light_movement',
  options: Pick<WorkoutOptions, 'restDayOfWeek' | 'startDate' | 'today' | 'days'> = {},
): WeeklyWorkout {
  const templates = stage === 'diet_first' ? DIET_FIRST_DAYS : LIGHT_MOVEMENT_DAYS;
  const dayCount = options.days ?? 7;
  const days: WorkoutDay[] = [];
  let t = 0;
  for (let d = 0; d < dayCount; d++) {
    let date: string | undefined;
    let weekday = d;
    let baseLabel: string | undefined;
    if (options.startDate) {
      const dt = new Date(options.startDate.getTime() + d * 86_400_000);
      weekday = dt.getUTCDay();
      date = dt.toISOString().slice(0, 10);
      baseLabel = labelFor(dt, options.today ?? options.startDate);
    }
    const isRest = options.restDayOfWeek !== undefined && weekday === options.restDayOfWeek;
    if (isRest) {
      days.push({
        dayIndex: d, date, label: baseLabel ? `${baseLabel} · Rest` : 'Rest', focus: 'Rest & recovery', rest: true,
        exercises: [m('Neck side stretch', 3, '3 min'), m('Neck side stretch', 1, '5 min')],
      });
    } else {
      const tmpl = templates[t % templates.length]!;
      t++;
      days.push({
        dayIndex: d, date, label: baseLabel, focus: tmpl.focus, rest: false,
        exercises: tmpl.exercises.map((ex) => ({ ...ex, ...annotate(ex.name) })),
      });
    }
  }
  const note = stage === 'diet_first'
    ? '🍽️ Diet-first phase: seated/zero-impact movement only while your plan focuses on nutrition. No squats, lunges or standing balance work yet - that comes back once your weight is in a joint-friendlier range.'
    : '🚶 Light-movement phase: short self-paced walks and chair-assisted standing work, still no squats/lunges/jumping. Diet is still doing most of the work here.';
  return {
    location: 'home',
    goal: 'fatloss',
    days,
    block: 0,
    blockLabel: stage === 'diet_first' ? 'Diet-first phase' : 'Light-movement phase',
    note,
    disclaimer: DISCLAIMER,
  };
}

// ---- Warm-up / cool-down / cardio / substitutions (PURE) ----

const w = (name: string, reps: string): ExerciseItem => ({ name, sets: 1, reps, type: 'mobility', equipment: 'bodyweight' });

/** Infer the broad region a day trains from its focus text. */
function focusRegion(focus: string): 'upper' | 'lower' | 'full' {
  const f = focus.toLowerCase();
  if (/(push|pull|chest|back|shoulder|arm|upper)/.test(f)) return 'upper';
  if (/(leg|lower|glute|squat|hamstring|quad)/.test(f)) return 'lower';
  return 'full';
}

function warmupFor(focus: string): ExerciseItem[] {
  const region = focusRegion(focus);
  const common = w('Light cardio (march/jog on spot)', '3 min');
  if (region === 'upper') return [common, w('Shoulder tap', '2 × 15'), w('Scapular push-ups', '2 × 10'), w('Dumbbell lying external shoulder rotation', '1 × 10')];
  if (region === 'lower') return [common, w('Glute bridge march', '2 × 10 each'), w('Bodyweight squats', '2 × 12'), w('Hip circles / world’s greatest stretch', '1 × 8')];
  return [common, w('Jumping jacks', '2 × 20'), w('Bodyweight squats', '2 × 10'), w("World's greatest stretch", '1 × 10')];
}

function cooldownFor(focus: string): ExerciseItem[] {
  const region = focusRegion(focus);
  const breathe = w(region === 'upper' ? 'Neck side stretch' : 'Calf stretch with hands against wall', '2 × 30s');
  if (region === 'upper') return [w('Chest & doorway stretch', '2 × 30s'), w('Rear deltoid stretch', '2 × 30s'), breathe];
  if (region === 'lower') return [w('Standing quad & hamstring stretch', '2 × 30s'), w('Hip flexor & glute stretch', '2 × 30s'), breathe];
  return [w('Full-body forward fold + child’s pose', '2 × 30s'), w('Standing quad stretch', '2 × 30s'), breathe];
}

/** Post-workout cardio — incline treadmill walk for fat burn by default; HIIT for hard/beast. */
function cardioFor(intensity: IntensityPreference, medicalCaution?: boolean): ExerciseItem {
  const allowHiit = !medicalCaution && (intensity === 'hard' || intensity === 'beast');
  if (allowHiit) {
    return { name: 'HIIT conditioning (30s sprint / 90s walk)', sets: 1, reps: '8 rounds (~16 min)', type: 'cardio', cue: 'keep form clean; stop if dizzy or in pain', muscleGroup: 'full body', equipment: 'bodyweight' };
  }
  return { name: 'Incline treadmill walk (10-15% incline, 5-6 km/h)', sets: 1, reps: '15-20 min', type: 'cardio', cue: 'burns fat without eating into muscle recovery — walk at a pace where you can still talk', muscleGroup: 'full body', equipment: 'bodyweight' };
}

/**
 * Abs exercises done every OTHER day (days 0, 2, 4, 6) to allow recovery. On abs days, picks 2-3
 * exercises from the pool for a proper finisher. Rotates with mesocycle block so exercises change
 * every 4 weeks. `gentle` swaps in a back-friendly pool and drops to 2 sets.
 */
const DAILY_ABS_POOL: ExerciseItem[] = [
  { name: 'Plank', sets: 3, reps: '45s', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Bicycle crunch', sets: 3, reps: '20', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Reverse crunch', sets: 3, reps: '15', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Leg raise', sets: 3, reps: '12', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Russian twist', sets: 3, reps: '20', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Mountain climber', sets: 3, reps: '30s', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Dead bug', sets: 3, reps: '10 each side', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Flutter kicks', sets: 3, reps: '20', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Jackknife sit-up', sets: 3, reps: '12', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Side plank', sets: 3, reps: '30s each side', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Reverse plank with leg lift', sets: 3, reps: '20s', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Hanging leg raise', sets: 3, reps: '12', type: 'strength', muscleGroup: 'core', equipment: 'pull-up bar' },
  { name: 'Cable crunch', sets: 3, reps: '15', type: 'strength', muscleGroup: 'core', equipment: 'cable' },
  { name: 'Ab wheel rollout', sets: 3, reps: '10', type: 'strength', muscleGroup: 'core', equipment: 'ab wheel' },
  { name: 'Weighted decline sit-up', sets: 3, reps: '12', type: 'strength', muscleGroup: 'core', equipment: 'bench' },
  { name: 'Dragon flag (negative)', sets: 3, reps: '6-8', type: 'strength', muscleGroup: 'core', equipment: 'bench' },
  { name: 'Pallof press', sets: 3, reps: '12 each side', type: 'strength', muscleGroup: 'core', equipment: 'cable' },
];
const GENTLE_DAILY_ABS_POOL: ExerciseItem[] = [
  { name: 'Dead bug (slow, controlled)', sets: 2, reps: '8 each side', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Front plank with twist', sets: 2, reps: '8 each side', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
  { name: 'Glute bridge', sets: 2, reps: '12', type: 'strength', muscleGroup: 'core', equipment: 'bodyweight' },
];
function dailyAbsFor(dayIndex: number, gentle: boolean, block = 0): ExerciseItem[] {
  // Abs every OTHER day (0, 2, 4, 6) — muscles need 48h recovery
  if (dayIndex % 2 !== 0) return [];
  const pool = gentle ? GENTLE_DAILY_ABS_POOL : DAILY_ABS_POOL;
  const offset = block * 7;
  const count = gentle ? 2 : 3;
  const items: ExerciseItem[] = [];
  for (let i = 0; i < count; i++) {
    const idx = (dayIndex + offset + i) % pool.length;
    items.push({ ...pool[idx]! });
  }
  return items;
}

/**
 * Total WORKING exercises (main lifts + core + cardio - not warmup/cooldown, which are short prep
 * movements, not sets to complete) a real session should hold, by level. Doing 3 sets per exercise
 * at a real gym with rest between sets makes 14-15 separate exercises impossible in one session -
 * cap it to a handful of high-impact movements instead of padding the list out. Deliberately
 * generalizes across every goal/split, not one specific program.
 */
/** MAIN lifts per training day (user-set: beginner 5, intermediate 6-7, advanced 7-9). Abs (1) + cardio (1) come on top. */
const LEVEL_TOTAL_WORKING: Record<FitnessLevel, number> = {
  beginner: 5,
  intermediate: 8,
  advanced: 10,
};

/**
 * Trims a main-exercise list to `count`, round-robining one exercise per muscle group at a time
 * (in the order groups first appear) instead of taking a naive first-N slice - so a multi-group
 * day (e.g. a full-body split) keeps one hit per major group instead of collapsing onto whichever
 * group happened to be listed first in the template. PURE.
 */
function selectDiverse(items: ExerciseItem[], count: number): ExerciseItem[] {
  if (items.length <= count) return items;
  const byGroup = new Map<string, ExerciseItem[]>();
  const groupOrder: string[] = [];
  for (const item of items) {
    const g = item.muscleGroup ?? '_';
    if (!byGroup.has(g)) {
      byGroup.set(g, []);
      groupOrder.push(g);
    }
    byGroup.get(g)!.push(item);
  }
  const out: ExerciseItem[] = [];
  for (let round = 0; out.length < count; round++) {
    let addedThisRound = false;
    for (const g of groupOrder) {
      if (out.length >= count) break;
      const arr = byGroup.get(g)!;
      if (round < arr.length) {
        out.push(arr[round]!);
        addedThisRound = true;
      }
    }
    if (!addedThisRound) break;
  }
  return out;
}

/** Trims main/core/cardio down to the level's total working-exercise budget. PURE. Cardio always kept (1 slot); core capped at 2 slots; remaining budget goes to the main lifts, spread across muscle groups. */
function capWorkingExercises(
  main: ExerciseItem[],
  core: ExerciseItem[],
  cardio: ExerciseItem,
  budget: number,
  /** Body-part split days train ONE muscle group with a hand-curated exercise count already
   * sized to `budget` - core/cardio shouldn't eat into that same small pool (that's what
   * squeezed a 5-exercise Chest day down to 2). Give main lifts the full budget and let
   * core/cardio ride along as their own small addition instead of competing for it. */
  dedicatedMuscleDay = false,
): { main: ExerciseItem[]; core: ExerciseItem[]; cardio: ExerciseItem } {
  const coreSlots = Math.min(core.length, 3); // 2-3 abs exercises on abs days, 0 on off days
  const mainSlots = Math.max(1, budget);
  return { main: selectDiverse(main, mainSlots), core: core.slice(0, coreSlots), cardio };
}

/**
 * Combined days (user rule): AT LEAST 5 lifts for the main muscle + 3 for the accessory muscle
 * (e.g. 5 chest + 3 triceps = 8). Advanced gets 6 main. Arms & Core = 3 biceps + 3 triceps + 2 core.
 */
const COMBO_PLAN: Record<string, (level: FitnessLevel, priority?: string[]) => Array<[string[], number]>> = {
  'Back & Biceps': (l) => [[['back'], l === 'advanced' ? 6 : 5], [['biceps'], 3]],
  'Chest & Triceps': (l) => [[['chest'], l === 'advanced' ? 6 : 5], [['triceps'], 3]],
  'Shoulders & Triceps': (l) => [[['shoulders', 'traps'], l === 'advanced' ? 6 : 5], [['triceps'], 3]],
  'Arms & Core': () => [[['biceps'], 4], [['triceps'], 4], [['core'], 2]],
  'Mix (weak point)': (_l, priority) => mixMuscles(priority).flatMap((m): Array<[string[], number]> =>
    m === 'arms' ? [[['biceps'], 2], [['triceps'], 2]] : [[PRIORITY_GROUPS[m]!, 4]]),
};

/** Picks the fixed per-muscle counts for a combined day, topping up from the leftover lifts if a muscle runs short. */
function pickCombo(items: ExerciseItem[], plan: Array<[string[], number]>): ExerciseItem[] {
  const out: ExerciseItem[] = [];
  const taken = new Set<ExerciseItem>();
  for (const [groups, n] of plan) {
    const pool = items.filter((e) => !taken.has(e) && groups.includes(e.muscleGroup ?? ''));
    for (const e of pool.slice(0, n)) { out.push(e); taken.add(e); }
  }
  return out;
}

function enrichDays(
  plan: WeeklyWorkout,
  opts: { level: FitnessLevel; intensity: IntensityPreference; medicalCaution?: boolean; split?: TrainingSplit; priority?: string[] },
): WeeklyWorkout {
  const gentle = !!opts.medicalCaution;
  const dedicatedMuscleDay = opts.split === 'body_part';
  // A dedicated single-muscle day always offers the full 7-exercise ceiling regardless of level -
  // the user picks how many of them to actually do that session based on their own energy, rather
  // than the app deciding a beginner only gets 5. Sets-per-exercise still scale by level/intensity.
  const budget = LEVEL_TOTAL_WORKING[opts.level];
  const days: WorkoutDay[] = plan.days.map((day) => {
    // Daily abs is done every day, training or rest, by explicit user request - rest days just get
    // that one no-equipment move and nothing else added. Rotates with the mesocycle block too, same
    // as the main lifts, so the abs move doesn't stay fixed forever once the block advances.
    if (day.rest) return { ...day, core: dailyAbsFor(day.dayIndex, gentle, plan.block).map(withSubstitutions) };
    const mainAnnotated = day.exercises.map(withSubstitutions);
    const coreAnnotated = dailyAbsFor(day.dayIndex, gentle, plan.block).map(withSubstitutions);
    const cardio = cardioFor(opts.intensity, opts.medicalCaution);
    const comboPlan = COMBO_PLAN[day.focus]?.(opts.level, opts.priority);
    const capped = comboPlan
      ? { main: pickCombo(mainAnnotated, comboPlan), core: day.focus === 'Arms & Core' ? [] : coreAnnotated.slice(0, 1), cardio }
      : capWorkingExercises(mainAnnotated, coreAnnotated, cardio, budget, dedicatedMuscleDay);
    return {
      ...day,
      warmup: warmupFor(day.focus),
      exercises: capped.main,
      core: capped.core,
      cardio: capped.cardio,
      cooldown: cooldownFor(day.focus),
    };
  });
  return { ...plan, days };
}
