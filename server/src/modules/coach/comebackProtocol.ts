/**
 * Comeback Protocol — handles returning after 2, 4, 6+ days off.
 * Gradually ramps volume/intensity back to prevent injury and extreme DOMS.
 */

export interface ComebackPlan {
  daysOff: number;
  phase: 'ramp_back' | 'full';
  volumeMultiplier: number;
  intensityMultiplier: number;
  rampDays: number;
  dailyPlan: ComebackDay[];
  nutritionAdjustments: string[];
  warnings: string[];
  motivationalNote: string;
}

export interface ComebackDay {
  dayNumber: number;
  volumePct: number;
  intensityPct: number;
  focus: string;
  notes: string;
}

export function generateComebackPlan(daysOff: number, fitnessLevel: string): ComebackPlan {
  if (daysOff <= 1) {
    return {
      daysOff, phase: 'full', volumeMultiplier: 1.0, intensityMultiplier: 1.0,
      rampDays: 0, dailyPlan: [], nutritionAdjustments: [], warnings: [],
      motivationalNote: "You didn't miss much — pick up right where you left off! 💪",
    };
  }

  // 2-3 days off: mild ramp (1 day at 70%)
  if (daysOff <= 3) {
    return {
      daysOff, phase: 'ramp_back', volumeMultiplier: 0.7, intensityMultiplier: 0.8,
      rampDays: 1,
      dailyPlan: [
        { dayNumber: 1, volumePct: 70, intensityPct: 80, focus: 'Full body light', notes: '2 sets per exercise instead of 3-4. Use 80% of your normal weight. Focus on form and mind-muscle connection.' },
        { dayNumber: 2, volumePct: 85, intensityPct: 90, focus: 'Normal split resumes', notes: 'Add 1 set back. Still keep weight slightly lighter. Your body remembers — muscle memory is real.' },
        { dayNumber: 3, volumePct: 100, intensityPct: 100, focus: 'Full intensity', notes: 'Back to normal. You lost nothing in 2-3 days — strength is fully intact.' },
      ],
      nutritionAdjustments: [
        'Eat at maintenance calories on day 1 (not surplus)',
        'Extra 500ml water — dehydration from inactivity worsens DOMS',
        'Take 5g creatine if you stopped during break',
      ],
      warnings: ['Expect mild DOMS on day 2 — this is normal, not injury', 'Do extra dynamic warm-up (10 min instead of 5)'],
      motivationalNote: "2-3 days off? That's nothing. Research shows you lose ZERO muscle in under 2 weeks. Your body literally doesn't change. Get back in. 🔥",
    };
  }

  // 4-6 days off: moderate ramp (3 days)
  if (daysOff <= 6) {
    return {
      daysOff, phase: 'ramp_back', volumeMultiplier: 0.5, intensityMultiplier: 0.7,
      rampDays: 3,
      dailyPlan: [
        { dayNumber: 1, volumePct: 50, intensityPct: 70, focus: 'Full body — 2 exercises per muscle', notes: 'Half the volume, 70% weight. Compound movements only (squat, bench, row, press). Goal: wake up neuromuscular pathways.' },
        { dayNumber: 2, volumePct: 65, intensityPct: 80, focus: 'Upper body focus', notes: 'Add isolation work. 3 sets max per exercise. If DOMS from day 1 is bad, stick to unaffected muscles.' },
        { dayNumber: 3, volumePct: 75, intensityPct: 85, focus: 'Lower body + core', notes: 'Legs will feel it. Keep squat depth comfortable. Add abs work back.' },
        { dayNumber: 4, volumePct: 85, intensityPct: 90, focus: 'Normal split', notes: 'Almost back. Listen to your body — push if you feel good.' },
        { dayNumber: 5, volumePct: 100, intensityPct: 100, focus: 'Full intensity', notes: 'You\'re back. No more kid gloves.' },
      ],
      nutritionAdjustments: [
        'Day 1-2: eat at maintenance (don\'t cut even if on a cut)',
        'Bump protein to 2.2g/kg for the ramp week (extra recovery)',
        'BCAAs or EAAs before workout if training fasted',
        'Extra 1L water across the day',
        'Prioritize sleep (8+ hours) — recovery is where gains happen',
      ],
      warnings: [
        'DOMS will peak day 2-3 after returning — this is GOOD, it means your muscles are responding',
        'Don\'t ego lift on day 1. Drop weight, nail form.',
        'If any sharp pain (not dull soreness), STOP that exercise immediately',
      ],
      motivationalNote: "4-6 days off? Science says muscle loss starts at 2-3 WEEKS of zero activity. You lost zero muscle. Your nervous system just needs a wake-up call. By day 3 you'll feel like you never left. 💪",
    };
  }

  // 7-14 days off: significant ramp (5 days)
  if (daysOff <= 14) {
    return {
      daysOff, phase: 'ramp_back', volumeMultiplier: 0.4, intensityMultiplier: 0.6,
      rampDays: 5,
      dailyPlan: [
        { dayNumber: 1, volumePct: 40, intensityPct: 60, focus: 'Full body machine only', notes: 'Machines are safer for comeback. 2 sets × 15 reps. Light weight. Get blood flowing.' },
        { dayNumber: 2, volumePct: 50, intensityPct: 65, focus: 'Upper body — compounds', notes: 'Bench press, rows, OHP. 3 sets × 12. 65% of your max.' },
        { dayNumber: 3, volumePct: 55, intensityPct: 70, focus: 'Lower body — compounds', notes: 'Squat (light), leg press, RDL. The DOMS will be intense day 4-5.' },
        { dayNumber: 4, volumePct: 65, intensityPct: 75, focus: 'Push muscles', notes: 'Chest, shoulders, triceps. Add first isolation exercises back.' },
        { dayNumber: 5, volumePct: 75, intensityPct: 80, focus: 'Pull muscles', notes: 'Back, biceps, forearms. Can increase weight if day 4 felt easy.' },
        { dayNumber: 6, volumePct: 85, intensityPct: 90, focus: 'Legs + core', notes: 'Push closer to normal volume. Core work: planks, leg raises.' },
        { dayNumber: 7, volumePct: 100, intensityPct: 100, focus: 'Full intensity', notes: 'Week 2 starts at full power. Muscle memory has kicked in.' },
      ],
      nutritionAdjustments: [
        'Eat at maintenance for entire ramp week',
        'Protein: 2.2-2.5g/kg body weight (higher than normal)',
        'Creatine: 10g/day for 5 days (reload), then 5g/day',
        'Zinc + Vitamin C + D3 if you were sick',
        'Sleep 8-9 hours — non-negotiable during comeback',
        'Gut prep: start probiotics/curd 2 days before returning',
      ],
      warnings: [
        'You WILL get severe DOMS days 2-4. Ice bath or cold shower helps.',
        'Don\'t compare to your pre-break numbers. They\'ll return by week 2.',
        'Stretch 15 min after every session during ramp',
        'If break was due to illness, get clearance if fever was >101°F',
      ],
      motivationalNote: "1-2 weeks off? Muscle memory is your superpower. Studies show previously trained muscles regrow 2-3x FASTER than building new muscle. Your myonuclei are still there. You're not starting over — you're reactivating. 🚀",
    };
  }

  // 15+ days off: full restart protocol
  return {
    daysOff, phase: 'ramp_back', volumeMultiplier: 0.3, intensityMultiplier: 0.5,
    rampDays: 7,
    dailyPlan: [
      { dayNumber: 1, volumePct: 30, intensityPct: 50, focus: 'Bodyweight + machines', notes: 'Push-ups, bodyweight squats, machine rows. Just move. 2 sets of everything.' },
      { dayNumber: 2, volumePct: 35, intensityPct: 55, focus: 'Full body light', notes: 'Introduce free weights. Very light. 12-15 reps everything.' },
      { dayNumber: 3, volumePct: 40, intensityPct: 60, focus: 'Upper compounds', notes: 'Bench, row, OHP. 3 sets. 60% of old max.' },
      { dayNumber: 4, volumePct: 50, intensityPct: 65, focus: 'Lower compounds', notes: 'Squat, deadlift (light), leg press. Focus on depth and form.' },
      { dayNumber: 5, volumePct: 60, intensityPct: 70, focus: 'Push day', notes: 'Normal split starts. Volume still low.' },
      { dayNumber: 6, volumePct: 65, intensityPct: 75, focus: 'Pull day', notes: 'Add isolation work. Can push harder if feeling good.' },
      { dayNumber: 7, volumePct: 75, intensityPct: 80, focus: 'Legs + core', notes: 'By now DOMS should be manageable. Increase intensity.' },
    ],
    nutritionAdjustments: [
      'Eat at SURPLUS (+200-300 kcal) for ramp week — your muscles need fuel to rebuild',
      'Protein: 2.5g/kg minimum',
      'Creatine loading: 20g/day for 5 days, then 5g',
      'Multivitamin + D3 + omega-3 daily',
      'Pre-workout meal mandatory (don\'t train fasted during ramp)',
      'Gut restart: 2 weeks of probiotics, fiber-rich foods, less processed food',
    ],
    warnings: [
      'Treat this like a new program — don\'t rush back to old weights',
      'DOMS will be extreme. Foam roll, stretch, cold showers.',
      'If you\'re deconditioned, consider a heart-rate monitor for cardio safety',
      'Mental game matters: focus on consistency, not intensity',
    ],
    motivationalNote: `${daysOff} days is a setback, not a failure. Every single pro bodybuilder has had long breaks — injuries, life, illness. The difference between them and quitters? They came back. Muscle memory means you'll regain in weeks what took months to build. This IS the comeback story. 🏆`,
  };
}
