/**
 * Female-specific training + nutrition protocols.
 * Home-focused (bodyweight + resistance bands + dumbbells).
 * Period-aware training cycle adjustments.
 */

export interface FemaleProfile {
  bodyWeightKg: number;
  heightCm: number;
  age: number;
  goal: 'fatloss' | 'toning' | 'strength';
  fitnessLevel: 'beginner' | 'intermediate' | 'advanced';
  equipment: 'none' | 'bands' | 'bands_dumbbells';
  cycleDay?: number; // 1-28, optional
}

export interface FemaleWorkoutDay {
  focus: string;
  exercises: FemaleExercise[];
  duration: string;
  cycleNote?: string;
  warmup: string[];
  cooldown: string[];
}

export interface FemaleExercise {
  name: string;
  sets: number;
  reps: string;
  cue: string;
  equipment: string;
  targetMuscle: string;
  modification?: string;
}

export interface FemaleDietPlan {
  dailyKcal: number;
  proteinG: number;
  carbG: number;
  fatG: number;
  meals: FemaleMeal[];
  tips: string[];
  avoid: string[];
}

export interface FemaleMeal {
  time: string;
  slot: string;
  meal: string;
  kcal: number;
  proteinG: number;
}

// ---- Period-aware cycle phases ----
type CyclePhase = 'menstrual' | 'follicular' | 'ovulatory' | 'luteal';

function getCyclePhase(cycleDay: number): CyclePhase {
  if (cycleDay <= 5) return 'menstrual';
  if (cycleDay <= 13) return 'follicular';
  if (cycleDay <= 16) return 'ovulatory';
  return 'luteal';
}

function getCycleAdjustment(phase: CyclePhase): { volumeMult: number; intensityMult: number; note: string } {
  switch (phase) {
    case 'menstrual': return {
      volumeMult: 0.6, intensityMult: 0.6,
      note: 'Days 1-5: Go easy on yourself. Light movement is fine — walking, yoga, stretching. If you feel up to it, light bodyweight is OK. Skip if cramps are bad. Focus on iron-rich foods (spinach, dates, jaggery).',
    };
    case 'follicular': return {
      volumeMult: 1.0, intensityMult: 1.0,
      note: 'Days 6-13: Your STRONGEST phase! Estrogen rises = more energy, better recovery. Push hard. Try new exercises. This is when you make the most progress.',
    };
    case 'ovulatory': return {
      volumeMult: 1.1, intensityMult: 1.0,
      note: 'Days 14-16: Peak energy! Great time for challenging workouts and testing personal bests. Stay hydrated — body temp runs slightly higher.',
    };
    case 'luteal': return {
      volumeMult: 0.85, intensityMult: 0.85,
      note: 'Days 17-28: Energy dips. Cravings increase (this is normal — hormones). Moderate intensity. Focus on steady-state over HIIT. Extra 100-200 kcal/day is fine. Don\'t fight your body.',
    };
  }
}

// ---- Home workout programs ----

const HOME_LOWER_BODY: FemaleExercise[] = [
  { name: 'Glute bridge', sets: 3, reps: '15', cue: 'Squeeze glutes HARD at top. Hold 2 sec. Slow lower. Keep feet hip-width.', equipment: 'none', targetMuscle: 'Glutes' },
  { name: 'Bodyweight squat', sets: 3, reps: '15', cue: 'Feet shoulder-width, toes slightly out. Sit back like sitting in a chair. Chest up. Full depth.', equipment: 'none', targetMuscle: 'Quads + Glutes' },
  { name: 'Reverse lunge', sets: 3, reps: '12/leg', cue: 'Step BACK (not forward — safer on knees). Lower until back knee almost touches floor. Push through front heel.', equipment: 'none', targetMuscle: 'Glutes + Quads' },
  { name: 'Donkey kicks', sets: 3, reps: '15/leg', cue: 'On all fours. Kick one leg back and UP. Squeeze glute at top. Don\'t arch lower back.', equipment: 'none', targetMuscle: 'Glutes' },
  { name: 'Fire hydrants', sets: 3, reps: '15/leg', cue: 'On all fours. Lift knee out to the side. Keep 90° bend. Squeeze outer glute.', equipment: 'none', targetMuscle: 'Outer Glutes' },
  { name: 'Sumo squat', sets: 3, reps: '15', cue: 'Wide stance, toes turned out 45°. Squat deep. Squeeze inner thighs at top. Hold a water bottle for extra weight.', equipment: 'none', targetMuscle: 'Inner Thighs + Glutes' },
  { name: 'Wall sit', sets: 3, reps: '30-45 sec', cue: 'Back flat against wall. Thighs parallel to floor. Hold. Burn means it\'s working.', equipment: 'none', targetMuscle: 'Quads' },
  { name: 'Single-leg glute bridge', sets: 3, reps: '10/leg', cue: 'One leg extended. Drive through planted heel. Squeeze at top. This is advanced — builds strong glutes.', equipment: 'none', targetMuscle: 'Glutes' },
];

const HOME_UPPER_BODY: FemaleExercise[] = [
  { name: 'Push-ups (knee or full)', sets: 3, reps: '10-15', cue: 'Hands shoulder-width. Full range — chest to floor. If full push-ups are hard, start on knees. Progress to full.', equipment: 'none', targetMuscle: 'Chest + Triceps', modification: 'Start on knees, progress to toes' },
  { name: 'Tricep dips (chair)', sets: 3, reps: '12', cue: 'Hands on chair edge behind you. Lower until elbows at 90°. Push back up. Keep back close to chair.', equipment: 'chair', targetMuscle: 'Triceps' },
  { name: 'Diamond push-ups', sets: 2, reps: '8-10', cue: 'Hands together forming a diamond. Elbows tucked. Targets triceps (back of arms). Start on knees if needed.', equipment: 'none', targetMuscle: 'Triceps' },
  { name: 'Arm circles', sets: 3, reps: '30 sec each direction', cue: 'Arms straight out to sides. Small circles for 30 sec forward, 30 sec backward. Burns the shoulders.', equipment: 'none', targetMuscle: 'Shoulders' },
  { name: 'Superman holds', sets: 3, reps: '10 (hold 3 sec each)', cue: 'Lie face down. Lift arms and legs off floor simultaneously. Hold 3 sec. Builds back strength.', equipment: 'none', targetMuscle: 'Lower Back' },
  { name: 'Plank shoulder taps', sets: 3, reps: '10/side', cue: 'Push-up position. Tap opposite shoulder with hand. Keep hips STILL — no rotation. Core and shoulder stability.', equipment: 'none', targetMuscle: 'Core + Shoulders' },
];

const HOME_CORE: FemaleExercise[] = [
  { name: 'Plank', sets: 3, reps: '30-60 sec', cue: 'Forearms on ground. Body straight line. Squeeze glutes, brace abs. Don\'t let hips sag.', equipment: 'none', targetMuscle: 'Full Core' },
  { name: 'Bicycle crunches', sets: 3, reps: '20', cue: 'Hands behind head (don\'t pull neck). Twist elbow to opposite knee. Slow and controlled.', equipment: 'none', targetMuscle: 'Obliques + Abs' },
  { name: 'Leg raises', sets: 3, reps: '12', cue: 'Lie flat. Legs together, raise to 90°. Lower SLOWLY (3 sec). Lower back stays pressed to floor.', equipment: 'none', targetMuscle: 'Lower Abs' },
  { name: 'Dead bug', sets: 3, reps: '10/side', cue: 'On back. Opposite arm and leg extend out. Keep lower back pressed to floor. Slow and controlled.', equipment: 'none', targetMuscle: 'Deep Core' },
  { name: 'Mountain climbers', sets: 3, reps: '30 sec', cue: 'Push-up position. Drive knees to chest alternating. Keep hips low. Fast cardio + core.', equipment: 'none', targetMuscle: 'Core + Cardio' },
  { name: 'Flutter kicks', sets: 3, reps: '30 sec', cue: 'Lie flat, hands under hips. Legs 6 inches off floor. Small fast kicks. Lower back stays down.', equipment: 'none', targetMuscle: 'Lower Abs' },
];

const BAND_EXERCISES: FemaleExercise[] = [
  { name: 'Banded squat', sets: 3, reps: '15', cue: 'Band above knees. Push knees OUT against band while squatting. This activates glutes 2x more than regular squat.', equipment: 'resistance band', targetMuscle: 'Glutes + Quads' },
  { name: 'Banded lateral walk', sets: 3, reps: '15/direction', cue: 'Band above knees. Quarter squat position. Step sideways. Keep tension in band. Burns outer glutes.', equipment: 'resistance band', targetMuscle: 'Outer Glutes' },
  { name: 'Banded glute kickback', sets: 3, reps: '15/leg', cue: 'Band around ankles. Kick one leg back against resistance. Squeeze glute at top.', equipment: 'resistance band', targetMuscle: 'Glutes' },
  { name: 'Band pull-apart', sets: 3, reps: '15', cue: 'Hold band in front at chest height. Pull apart until arms are straight out to sides. Squeeze upper back.', equipment: 'resistance band', targetMuscle: 'Upper Back + Rear Delts' },
  { name: 'Banded bicep curl', sets: 3, reps: '15', cue: 'Stand on band. Curl handles up. Slow negative. Light resistance = lots of reps.', equipment: 'resistance band', targetMuscle: 'Biceps' },
  { name: 'Banded overhead press', sets: 3, reps: '12', cue: 'Stand on band. Press handles overhead. Builds shoulder shape.', equipment: 'resistance band', targetMuscle: 'Shoulders' },
];

export function generateFemaleWorkout(profile: FemaleProfile): FemaleWorkoutDay[] {
  const phase = profile.cycleDay ? getCyclePhase(profile.cycleDay) : null;
  const adj = phase ? getCycleAdjustment(phase) : { volumeMult: 1, intensityMult: 1, note: '' };

  const applyAdj = (ex: FemaleExercise): FemaleExercise => ({
    ...ex,
    sets: Math.max(1, Math.round(ex.sets * adj.volumeMult)),
  });

  const hasBands = profile.equipment !== 'none';
  const bandExercises = hasBands ? BAND_EXERCISES : [];

  const warmup = [
    'March in place: 1 min',
    'Arm circles: 30 sec each direction',
    'Hip circles: 10 each direction',
    'Leg swings: 10 each leg',
    'Cat-cow stretch: 10 reps',
  ];
  const cooldown = [
    'Standing quad stretch: 30 sec each leg',
    'Seated forward fold: 30 sec',
    'Butterfly stretch: 30 sec',
    'Child\'s pose: 30 sec',
    'Deep breathing: 1 min (box breathing: 4-4-4-4)',
  ];

  const days: FemaleWorkoutDay[] = [
    {
      focus: 'Lower Body (Glutes & Legs)',
      exercises: [...HOME_LOWER_BODY.slice(0, 6), ...bandExercises.filter(e => e.targetMuscle.includes('Glute')).slice(0, 2)].map(applyAdj),
      duration: '30-35 min',
      warmup, cooldown,
      cycleNote: adj.note || undefined,
    },
    {
      focus: 'Upper Body & Arms',
      exercises: [...HOME_UPPER_BODY, ...bandExercises.filter(e => !e.targetMuscle.includes('Glute')).slice(0, 2)].map(applyAdj),
      duration: '25-30 min',
      warmup, cooldown,
      cycleNote: adj.note || undefined,
    },
    {
      focus: 'Core & Cardio',
      exercises: HOME_CORE.map(applyAdj),
      duration: '20-25 min',
      warmup, cooldown,
      cycleNote: adj.note || undefined,
    },
    { focus: 'Rest & Active Recovery', exercises: [], duration: '20 min yoga/walk', warmup: [], cooldown: ['Gentle full-body stretch: 10 min', 'Deep breathing: 5 min'], cycleNote: phase === 'menstrual' ? 'Rest is especially important during your period. Gentle yoga or walking only.' : undefined },
    {
      focus: 'Full Body Circuit',
      exercises: [
        HOME_LOWER_BODY[0], HOME_LOWER_BODY[1], HOME_UPPER_BODY[0], HOME_CORE[0],
        HOME_LOWER_BODY[3], HOME_UPPER_BODY[1], HOME_CORE[1], HOME_LOWER_BODY[5],
      ].filter((x): x is FemaleExercise => !!x).map(applyAdj),
      duration: '30-35 min',
      warmup, cooldown,
      cycleNote: adj.note || undefined,
    },
    {
      focus: 'Glute Focus + Stretching',
      exercises: [HOME_LOWER_BODY[0], HOME_LOWER_BODY[3], HOME_LOWER_BODY[4], HOME_LOWER_BODY[7], ...(hasBands ? [BAND_EXERCISES[0], BAND_EXERCISES[1], BAND_EXERCISES[2]] : [])].filter((x): x is FemaleExercise => !!x).map(applyAdj),
      duration: '25-30 min',
      warmup, cooldown,
      cycleNote: adj.note || undefined,
    },
    { focus: 'Rest & Self-care', exercises: [], duration: 'Rest day', warmup: [], cooldown: ['Foam rolling or self-massage: 10 min', 'Hot bath with Epsom salt', 'Gentle stretching: 10 min'] },
  ];

  return days;
}

export function generateFemaleDiet(profile: FemaleProfile): FemaleDietPlan {
  const { bodyWeightKg: bw, goal } = profile;
  const bmr = 10 * bw + 6.25 * profile.heightCm - 5 * profile.age - 161; // Mifflin-St Jeor for women
  const tdee = bmr * 1.4; // light activity (home workouts)

  let dailyKcal: number;
  let proteinPerKg: number;
  if (goal === 'fatloss') {
    dailyKcal = Math.round(tdee - 400); // moderate deficit
    proteinPerKg = 2.0;
  } else if (goal === 'toning') {
    dailyKcal = Math.round(tdee - 200);
    proteinPerKg = 1.8;
  } else {
    dailyKcal = Math.round(tdee);
    proteinPerKg = 1.6;
  }
  dailyKcal = Math.max(1200, dailyKcal); // never below 1200 for women

  const proteinG = Math.round(bw * proteinPerKg);
  const proteinKcal = proteinG * 4;
  const fatG = Math.round(bw * 0.8);
  const fatKcal = fatG * 9;
  const carbG = Math.round((dailyKcal - proteinKcal - fatKcal) / 4);

  const meals: FemaleMeal[] = [
    { time: '7:00 AM', slot: 'wakeup', meal: 'Warm lemon water + 5 soaked almonds + 2 walnuts', kcal: 80, proteinG: 3 },
    { time: '8:30 AM', slot: 'breakfast', meal: 'Oats porridge with milk + banana + flaxseed (1 tbsp) + honey', kcal: 300, proteinG: 10 },
    { time: '11:00 AM', slot: 'midmorning', meal: 'Green tea + apple/guava + 5 almonds', kcal: 100, proteinG: 2 },
    { time: '1:00 PM', slot: 'lunch', meal: '2 roti + dal (1 katori) + sabzi + curd (1 katori) + salad', kcal: Math.round(dailyKcal * 0.28), proteinG: Math.round(proteinG * 0.25) },
    { time: '4:00 PM', slot: 'eveningsnack', meal: 'Roasted makhana (30g) + green tea OR sprouts chaat', kcal: 100, proteinG: 5 },
    { time: '5:30 PM', slot: 'preworkout', meal: 'Banana + 2 dates (before workout)', kcal: 80, proteinG: 1 },
    { time: '7:30 PM', slot: 'dinner', meal: 'Grilled paneer/tofu (100g) + salad + 1 roti OR khichdi + buttermilk', kcal: Math.round(dailyKcal * 0.22), proteinG: Math.round(proteinG * 0.2) },
    { time: '9:30 PM', slot: 'bedtime', meal: 'Warm turmeric milk (low-fat) + isabgol if needed', kcal: 70, proteinG: 3 },
  ];

  return {
    dailyKcal, proteinG, carbG, fatG,
    meals,
    tips: [
      `Your protein target: ${proteinG}g/day (${proteinPerKg}g per kg body weight)`,
      `Total calories: ${dailyKcal} kcal/day (${goal === 'fatloss' ? '400 kcal deficit for safe fat loss' : 'at maintenance'})`,
      'Eat MORE on follicular phase (days 6-13) — your body can handle it',
      'Eat slightly more (+100-200 kcal) on luteal phase (days 17-28) — cravings are hormonal, not weakness',
      'Iron-rich foods during/after period: spinach, dates, jaggery, pomegranate, beetroot',
      'Calcium: 1000mg/day (curd, milk, ragi, sesame seeds)',
      'Folic acid: eat green leafy vegetables daily',
      'Don\'t go below 1200 kcal/day — it crashes metabolism and hormones',
      'Water: minimum 2.5-3L/day',
      'Green tea 2x/day — boosts metabolism slightly without side effects',
    ],
    avoid: [
      'Crash diets / juice cleanses — they lose muscle, not fat',
      'Skipping meals — slows metabolism and causes overeating later',
      'Diet soda — artificial sweeteners increase cravings',
      'White sugar — replace with jaggery or honey in moderation',
      'Maida products (white bread, naan, biscuits, cakes)',
      'Excess salt — causes water retention and bloating',
      'Late night heavy meals — eat dinner before 8:30 PM',
      'Comparing with others — every body is different, focus on YOUR progress',
    ],
  };
}
