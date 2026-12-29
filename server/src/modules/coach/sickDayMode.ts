/**
 * Sick Day Mode — adjusts training, nutrition, and schedule based on illness.
 * Uses the evidence-based "Neck Check Rule" from sports medicine.
 */

export type SymptomLocation = 'above_neck' | 'below_neck' | 'fever';
export type SickSeverity = 'mild' | 'moderate' | 'severe';

export interface SickDayPlan {
  canTrain: boolean;
  trainingAdvice: string;
  volumeMultiplier: number;
  intensityMultiplier: number;
  maxDurationMin: number;
  exerciseRestrictions: string[];
  allowedExercises: string[];
  nutritionPlan: SickNutrition;
  recoveryTips: string[];
  whenToSeeDoctor: string[];
  returnProtocol: ReturnProtocol;
}

export interface SickNutrition {
  calorieAdjustment: string;
  proteinTarget: string;
  hydrationTarget: string;
  eatMore: string[];
  avoid: string[];
  supplements: string[];
  meals: SickMeal[];
}

export interface SickMeal {
  time: string;
  meal: string;
  why: string;
}

export interface ReturnProtocol {
  waitDays: number;
  rampDays: number;
  steps: string[];
}

export function generateSickDayPlan(
  symptomLocation: SymptomLocation,
  daysSick: number,
  hasFever: boolean,
  bodyWeightKg: number,
): SickDayPlan {
  if (hasFever || symptomLocation === 'fever') {
    return feverPlan(daysSick, bodyWeightKg);
  }
  if (symptomLocation === 'below_neck') {
    return belowNeckPlan(daysSick, bodyWeightKg);
  }
  return aboveNeckPlan(daysSick, bodyWeightKg);
}

function aboveNeckPlan(daysSick: number, bw: number): SickDayPlan {
  return {
    canTrain: true,
    trainingAdvice: 'Light training OK — symptoms are above the neck only. Keep it easy.',
    volumeMultiplier: 0.5,
    intensityMultiplier: 0.5,
    maxDurationMin: 30,
    exerciseRestrictions: [
      'No heavy compounds (squat, deadlift, bench press)',
      'No HIIT or intense cardio',
      'No training if you feel dizzy or lightheaded',
      'Stop immediately if symptoms worsen during workout',
    ],
    allowedExercises: [
      'Machine exercises (chest press, lat pulldown, leg press)',
      'Light dumbbells — isolation work only',
      'Walking (20-30 min)',
      'Light stretching and mobility',
      'Band work (face pulls, pull-aparts)',
    ],
    nutritionPlan: sickNutrition(bw, 'mild'),
    recoveryTips: [
      'Sleep 8-9 hours minimum',
      'Wash hands frequently — gyms are germ hotspots',
      'Use your own towel, don\'t share equipment without wiping',
      'Hot shower after training',
      'Ginger-turmeric-honey tea 2-3x per day',
    ],
    whenToSeeDoctor: [
      'If symptoms last more than 7 days',
      'If symptoms move below the neck (cough, chest tightness)',
      'If fever develops',
    ],
    returnProtocol: {
      waitDays: 0,
      rampDays: daysSick <= 3 ? 1 : 3,
      steps: daysSick <= 3
        ? ['Resume normal training once symptoms clear']
        : ['Day 1: 70% volume/intensity', 'Day 2: 85%', 'Day 3: Full training'],
    },
  };
}

function belowNeckPlan(daysSick: number, bw: number): SickDayPlan {
  return {
    canTrain: false,
    trainingAdvice: 'FULL REST — symptoms below the neck mean your body is fighting hard. Training will slow recovery and risk complications.',
    volumeMultiplier: 0,
    intensityMultiplier: 0,
    maxDurationMin: 0,
    exerciseRestrictions: [
      'NO weight training of any kind',
      'NO cardio (even walking)',
      'NO stretching if body aches are present',
    ],
    allowedExercises: [
      'Very light walk to bathroom/kitchen only',
      'Gentle breathing exercises if no chest congestion',
    ],
    nutritionPlan: sickNutrition(bw, 'moderate'),
    recoveryTips: [
      'Stay in bed as much as possible',
      'Sleep 9-10 hours + naps',
      'Steam inhalation for congestion (eucalyptus or plain)',
      'Hot water gargle with salt for sore throat',
      'Keep room humidity up — dry air worsens cough',
      'Hot turmeric milk (haldi doodh) before bed',
    ],
    whenToSeeDoctor: [
      'Difficulty breathing or chest pain',
      'Symptoms worsening after day 3',
      'Fever above 102°F (39°C)',
      'Blood in mucus or cough',
      'Severe body aches preventing sleep',
    ],
    returnProtocol: {
      waitDays: 1,
      rampDays: daysSick <= 5 ? 4 : 7,
      steps: [
        'Wait 24 hours symptom-free before any exercise',
        'Day 1 back: Light walk (20 min) only — assess how you feel',
        'Day 2: Machine work at 50% volume, 60% weight',
        'Day 3: 65% volume, 75% weight',
        'Day 4-5: 80% volume, 85% weight',
        'Day 6+: Resume normal if feeling good',
      ],
    },
  };
}

function feverPlan(daysSick: number, bw: number): SickDayPlan {
  return {
    canTrain: false,
    trainingAdvice: '⚠️ ZERO EXERCISE WITH FEVER. Risk of myocarditis (heart inflammation). Your body temperature is already elevated — exercise raises it further, which is dangerous.',
    volumeMultiplier: 0,
    intensityMultiplier: 0,
    maxDurationMin: 0,
    exerciseRestrictions: ['ABSOLUTELY NO TRAINING', 'No walking beyond basic needs', 'No stretching'],
    allowedExercises: ['Rest only'],
    nutritionPlan: sickNutrition(bw, 'severe'),
    recoveryTips: [
      'Complete bed rest',
      'Monitor temperature every 4 hours',
      'Paracetamol/Crocin as needed (not on empty stomach)',
      'Cold compress on forehead if temperature >102°F',
      'Sponge bath with lukewarm water if very high fever',
      'Sleep as much as possible',
      'Keep someone informed — don\'t handle high fever alone',
      'ORS if sweating heavily',
    ],
    whenToSeeDoctor: [
      'Fever above 103°F (39.4°C)',
      'Fever lasting more than 3 days',
      'Severe headache, stiff neck, or confusion',
      'Chest pain or difficulty breathing',
      'Rash developing with fever',
      'Inability to keep fluids down',
    ],
    returnProtocol: {
      waitDays: 2,
      rampDays: 7,
      steps: [
        'Must be fever-free for 24 hours WITHOUT medication',
        'Day 1 back: 20-minute easy walk ONLY',
        'Day 2: If walk was fine, light machine work at 40% volume',
        'Day 3: 50% volume, 60% weight, compounds with light weight',
        'Day 4-5: 65% volume, 75% weight',
        'Day 6-7: 80% volume, 85% weight',
        'Week 2: Resume normal training',
        'If ANY symptoms return, stop immediately and rest 48 hours',
      ],
    },
  };
}

function sickNutrition(bw: number, severity: SickSeverity): SickNutrition {
  const proteinG = Math.round(bw * 1.6);
  const waterL = severity === 'severe' ? 4 : severity === 'moderate' ? 3.5 : 3;
  return {
    calorieAdjustment: severity === 'severe'
      ? 'Eat at maintenance even if not hungry — fever raises BMR by 7% per degree'
      : 'Eat at maintenance — don\'t cut calories while sick',
    proteinTarget: `${proteinG}g minimum (${(1.6).toFixed(1)}g/kg) — immune system needs amino acids`,
    hydrationTarget: `${waterL}L+ per day — dehydration slows recovery dramatically`,
    eatMore: [
      'Warm turmeric milk (haldi doodh) — anti-inflammatory',
      'Ginger + honey + lemon tea — soothes throat, anti-bacterial',
      'Chicken soup / bone broth — electrolytes + easy protein',
      'Light khichdi with ghee — easy to digest, complete protein',
      'Fruits: guava, amla, orange, papaya — vitamin C + enzymes',
      'Curd/buttermilk — probiotics for gut immunity',
      'Warm dal water (dal ka paani) — protein + easy on stomach',
      'Boiled vegetables — fiber + micronutrients',
    ],
    avoid: [
      'Dairy if congested (may thicken mucus)',
      'Fried/heavy food — hard to digest when sick',
      'Cold drinks and ice cream',
      'Alcohol — suppresses immune function',
      'Caffeine excess — dehydrates',
      'Spicy food if stomach is upset',
      'Sugar — suppresses white blood cell function for hours',
      'Protein shakes with milk — use water if taking whey',
    ],
    supplements: [
      `Vitamin C: 500-1000mg/day (or eat 2 amla/day)`,
      `Zinc: 15-30mg/day — take within 24h of symptoms (can shorten cold by 1-2 days)`,
      `Vitamin D3: 2000-4000 IU/day`,
      `Tulsi/Holy Basil tea — traditional immunity booster`,
      severity === 'severe' ? 'ORS packets if dehydrated from fever/sweating' : 'Electrolytes: pinch of salt + lemon in warm water',
    ],
    meals: [
      { time: '7:00 AM', meal: 'Warm lemon-honey-ginger water + soaked almonds (5)', why: 'Hydration + vitamin C + gentle start' },
      { time: '8:30 AM', meal: 'Light moong dal khichdi with ghee + curd', why: 'Easy protein + probiotics + healthy fat' },
      { time: '11:00 AM', meal: 'Fruit plate: papaya + guava + orange', why: 'Vitamin C + digestive enzymes' },
      { time: '1:00 PM', meal: 'Chicken soup (or dal soup) + 1 roti + boiled vegetables', why: 'Protein + electrolytes + micronutrients' },
      { time: '4:00 PM', meal: 'Turmeric milk + 2 boiled eggs', why: 'Anti-inflammatory + protein' },
      { time: '7:00 PM', meal: 'Light dal + rice + buttermilk', why: 'Easy digestion + probiotics' },
      { time: '9:30 PM', meal: 'Warm tulsi-ginger tea + honey', why: 'Immunity + sleep aid' },
    ],
  };
}
