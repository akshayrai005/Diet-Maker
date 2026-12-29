import type { Meal, MealSlot, TrainTime } from '../food/food.types';
import type { ExerciseItem, WorkoutDay } from '../exercise/exercise.types';

export type Occupation = 'student' | 'desk' | 'on_feet' | 'homemaker' | 'other';

interface ScheduleInput {
  occupation: Occupation;
  trainingTime: TrainTime;
  trainingDay: WorkoutDay | null;
  meals: Meal[];
  waterMl: number;
  sleepTargetH: number;
}

export type BlockType =
  | 'wake' | 'hydration' | 'meal' | 'exercise' | 'warmup' | 'cooldown'
  | 'work' | 'break' | 'rest' | 'sleep' | 'supplement' | 'walk';

export interface ScheduleBlock {
  time: string;        // "06:00"
  endTime: string;     // "06:15"
  type: BlockType;
  title: string;
  detail: string;
  emoji: string;
  mealSlot?: MealSlot;
  exercises?: ExerciseItem[];
}

export interface DailySchedule {
  date: string;
  wakeTime: string;
  sleepTime: string;
  blocks: ScheduleBlock[];
  summary: {
    totalMeals: number;
    totalWaterReminders: number;
    trainingMinutes: number;
    sleepHours: number;
  };
}

const WAKE_HOURS: Record<Occupation, number> = {
  student: 6, desk: 6, on_feet: 5, homemaker: 6, other: 6,
};
const WORK_START: Record<Occupation, number> = {
  student: 8, desk: 9, on_feet: 7, homemaker: 8, other: 9,
};
const WORK_END: Record<Occupation, number> = {
  student: 15, desk: 17, on_feet: 16, homemaker: 16, other: 17,
};

const SLOT_TO_HOUR: Record<MealSlot, Record<TrainTime, number>> = {
  wakeup:       { morning: 6,  afternoon: 6,  evening: 6,  night: 6 },
  breakfast:    { morning: 7,  afternoon: 8,  evening: 8,  night: 8 },
  midmorning:   { morning: 10, afternoon: 10, evening: 10, night: 10 },
  lunch:        { morning: 13, afternoon: 13, evening: 13, night: 13 },
  eveningsnack: { morning: 16, afternoon: 16, evening: 16, night: 16 },
  dinner:       { morning: 20, afternoon: 20, evening: 19, night: 19 },
  bedtime:      { morning: 22, afternoon: 22, evening: 22, night: 22 },
};

const TRAIN_HOUR: Record<TrainTime, number> = {
  morning: 6, afternoon: 14, evening: 18, night: 20,
};

function fmt(h: number, m: number = 0): string {
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

function estimateTrainingMinutes(day: WorkoutDay | null): number {
  if (!day || day.rest) return 0;
  const exCount = day.exercises.length + (day.warmup?.length ?? 0) + (day.core?.length ?? 0) + (day.cooldown?.length ?? 0);
  return Math.max(30, Math.min(90, exCount * 6 + 10));
}

export function generateDailySchedule(input: ScheduleInput): DailySchedule {
  const { occupation, trainingTime, trainingDay, meals, waterMl, sleepTargetH } = input;
  const blocks: ScheduleBlock[] = [];

  const wakeH = WAKE_HOURS[occupation];
  const sleepH = Math.max(20, 24 - sleepTargetH + wakeH > 24 ? 23 : 24 - sleepTargetH + wakeH);
  const sleepTime = fmt(sleepH >= 24 ? sleepH - 24 : sleepH);
  const workStart = WORK_START[occupation];
  const workEnd = WORK_END[occupation];
  const trainH = TRAIN_HOUR[trainingTime];
  const trainMinutes = estimateTrainingMinutes(trainingDay);
  const isTrainingDay = trainingDay != null && !trainingDay.rest;

  // Wake up
  blocks.push({
    time: fmt(wakeH, 0), endTime: fmt(wakeH, 10),
    type: 'wake', title: 'Wake Up', detail: 'Stretch, freshen up, hydrate immediately',
    emoji: '🌅',
  });

  // Morning hydration
  blocks.push({
    time: fmt(wakeH, 10), endTime: fmt(wakeH, 20),
    type: 'hydration', title: 'Morning Water',
    detail: '500ml warm water with lemon — kickstarts metabolism',
    emoji: '💧',
  });

  // Place meals at their time slots
  for (const meal of meals) {
    const mealH = SLOT_TO_HOUR[meal.slot]?.[trainingTime] ?? 12;
    const mealItems = meal.items.map(i => `${i.name} (${i.grams}g)`).join(', ');
    blocks.push({
      time: fmt(mealH, 0), endTime: fmt(mealH, 30),
      type: 'meal', title: slotLabel(meal.slot),
      detail: `${mealItems} — ${Math.round(meal.kcal)} kcal, ${Math.round(meal.proteinG)}g protein`,
      emoji: slotEmoji(meal.slot), mealSlot: meal.slot,
    });
  }

  // Training block
  if (isTrainingDay && trainingDay) {
    const warmupMin = (trainingDay.warmup?.length ?? 0) > 0 ? 10 : 5;
    // Pre-workout note
    if (trainingTime === 'morning') {
      blocks.push({
        time: fmt(trainH - 1, 30), endTime: fmt(trainH, 0),
        type: 'meal', title: 'Pre-workout snack',
        detail: 'Banana or a small energy bite — train on light fuel, not empty stomach',
        emoji: '🍌',
      });
    }

    blocks.push({
      time: fmt(trainH, 0), endTime: fmt(trainH, warmupMin),
      type: 'warmup', title: 'Warm-up',
      detail: trainingDay.warmup?.map(e => e.name).join(', ') || '5 min light cardio + dynamic stretches',
      emoji: '🔥', exercises: trainingDay.warmup,
    });

    blocks.push({
      time: fmt(trainH, warmupMin),
      endTime: fmt(trainH + Math.floor((warmupMin + trainMinutes) / 60), (warmupMin + trainMinutes) % 60),
      type: 'exercise', title: `${trainingDay.focus}`,
      detail: trainingDay.exercises.map(e => `${e.name}: ${e.sets}×${e.reps}`).join(' | '),
      emoji: '💪', exercises: trainingDay.exercises,
    });

    if (trainingDay.core && trainingDay.core.length > 0) {
      const coreStart = trainH + Math.floor((warmupMin + trainMinutes) / 60);
      const coreStartMin = (warmupMin + trainMinutes) % 60;
      blocks.push({
        time: fmt(coreStart, coreStartMin), endTime: fmt(coreStart, coreStartMin + 10),
        type: 'exercise', title: 'Core / Abs',
        detail: trainingDay.core.map(e => `${e.name}: ${e.sets}×${e.reps}`).join(' | '),
        emoji: '🎯', exercises: trainingDay.core,
      });
    }

    if (trainingDay.cooldown && trainingDay.cooldown.length > 0) {
      blocks.push({
        time: fmt(trainH + Math.ceil(trainMinutes / 60), 0),
        endTime: fmt(trainH + Math.ceil(trainMinutes / 60), 10),
        type: 'cooldown', title: 'Cool-down & Stretch',
        detail: trainingDay.cooldown.map(e => e.name).join(', '),
        emoji: '🧘', exercises: trainingDay.cooldown,
      });
    }
  } else {
    // Rest day: active recovery walk
    blocks.push({
      time: fmt(trainH, 0), endTime: fmt(trainH, 30),
      type: 'walk', title: 'Active Recovery',
      detail: '20-30 min brisk walk or light stretching — keeps metabolism active',
      emoji: '🚶',
    });
  }

  // Daily abs / core finisher — aggressive waist reduction, every day including rest days.
  const absH = isTrainingDay ? trainH + Math.ceil(trainMinutes / 60) : trainH;
  const absStartMin = isTrainingDay ? 15 : 35;
  blocks.push({
    time: fmt(absH, absStartMin), endTime: fmt(absH, absStartMin + 15),
    type: 'exercise', title: '🔥 Abs & Core Finisher',
    detail: [
      'Plank hold: 3×45s',
      'Bicycle crunches: 3×20',
      'Leg raises: 3×15',
      'Russian twists: 3×20',
      'Mountain climbers: 3×30s',
      'Dead bug: 3×12/side',
    ].join(' | '),
    emoji: '🎯',
  });

  // Work block
  if (occupation !== 'homemaker') {
    blocks.push({
      time: fmt(workStart, 0), endTime: fmt(workEnd, 0),
      type: 'work', title: occupation === 'student' ? 'College / Study' : 'Work',
      detail: 'Stay active — stand every hour, walk during breaks',
      emoji: occupation === 'student' ? '📚' : '💼',
    });
  }

  // Water reminders every 2 hours
  const waterPerReminder = Math.round(waterMl / 8);
  let waterCount = 0;
  for (let h = wakeH + 1; h < (sleepH >= 24 ? sleepH - 24 + 24 : sleepH); h += 2) {
    if (h > 23) break;
    waterCount++;
    blocks.push({
      time: fmt(h, 30), endTime: fmt(h, 35),
      type: 'hydration', title: 'Water Break',
      detail: `${waterPerReminder}ml water — stay hydrated for recovery`,
      emoji: '💧',
    });
  }

  // Evening walk (if not training in evening)
  if (trainingTime !== 'evening' && trainingTime !== 'night') {
    blocks.push({
      time: fmt(19, 0), endTime: fmt(19, 20),
      type: 'walk', title: 'Post-dinner Walk',
      detail: '15-20 min walk — aids digestion, burns extra calories',
      emoji: '🌙',
    });
  }

  // Sleep
  blocks.push({
    time: sleepTime, endTime: fmt(wakeH, 0),
    type: 'sleep', title: 'Sleep',
    detail: `${sleepTargetH}h quality sleep — muscles grow during rest, not in the gym`,
    emoji: '😴',
  });

  // Sort by time
  blocks.sort((a, b) => a.time.localeCompare(b.time));

  return {
    date: new Date().toISOString().slice(0, 10),
    wakeTime: fmt(wakeH, 0),
    sleepTime,
    blocks,
    summary: {
      totalMeals: meals.length,
      totalWaterReminders: waterCount + 1,
      trainingMinutes: isTrainingDay ? trainMinutes : 0,
      sleepHours: sleepTargetH,
    },
  };
}

function slotLabel(slot: MealSlot): string {
  switch (slot) {
    case 'wakeup': return 'Wake-up Drink';
    case 'breakfast': return 'Breakfast';
    case 'midmorning': return 'Mid-morning Snack';
    case 'lunch': return 'Lunch';
    case 'eveningsnack': return 'Evening Snack';
    case 'dinner': return 'Dinner';
    case 'bedtime': return 'Bedtime Snack';
  }
}

function slotEmoji(slot: MealSlot): string {
  switch (slot) {
    case 'wakeup': return '☕';
    case 'breakfast': return '🍳';
    case 'midmorning': return '🥜';
    case 'lunch': return '🍛';
    case 'eveningsnack': return '🍎';
    case 'dinner': return '🥗';
    case 'bedtime': return '🥛';
  }
}
