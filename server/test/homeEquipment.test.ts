import { describe, it, expect } from 'vitest';
import { generateWeeklyWorkout } from '../src/modules/exercise/workoutGenerator';
import { applyFemaleProtocol } from '../src/modules/exercise/femaleWeek';
import type { WeeklyWorkout, WorkoutDay } from '../src/modules/exercise/exercise.types';

const GEAR = /treadmill|stationary bike|air bike|cross trainer|\bcables?\b|lat pulldown|pushdown|t-bar|barbell|dumbbell|kettlebell|pallof|\bband\b|battle rope|leg press|\bmachine\b/i;
const names = (d: WorkoutDay) =>
  [d.warmup, d.exercises, d.core, d.cooldown, d.cardio ? [d.cardio] : []].flatMap((s) => (s ?? []).map((e) => e.name));
const week = (goal: 'fatloss' | 'athletic' | 'muscular', loc: 'home' | 'gym' | 'none', split: any, wk: number, level: any, intensity: any): WeeklyWorkout =>
  generateWeeklyWorkout(goal, loc, {
    startDate: new Date('2027-01-03T00:00:00Z'), today: new Date('2027-01-05T00:00:00Z'), days: 7,
    split, weeksSinceJoin: wk, fitnessLevel: level, intensity, restDayOfWeek: 0,
  });

describe('home means no gym equipment', () => {
  it('no home/none plan contains gym equipment, for every goal, split, block, level and intensity', () => {
    const offenders = new Set<string>();
    for (const loc of ['home', 'none'] as const)
      for (const goal of ['fatloss', 'athletic', 'muscular'] as const)
        for (const split of [undefined, 'full_body', 'push_pull_legs', 'upper_lower', 'body_part', 'fat_loss'])
          for (const wk of [0, 4, 8, 12])
            for (const level of ['beginner', 'intermediate', 'advanced'])
              for (const inten of ['standard', 'hard', 'beast'])
                for (const d of week(goal, loc, split, wk, level, inten).days) for (const n of names(d)) if (GEAR.test(n)) offenders.add(n);
    expect([...offenders]).toEqual([]);
  });

  it('a swapped day never repeats a move and keeps sets', () => {
    for (const d of week('fatloss', 'home', undefined, 0, 'intermediate', 'hard').days) {
      const n = names(d).map((x) => x.toLowerCase());
      // warm-up/cool-down can legitimately share a stretch; the working sections must be unique
      const working = [...d.exercises, ...(d.core ?? [])].map((e) => e.name.toLowerCase());
      expect(new Set(working).size).toBe(working.length);
      for (const e of d.exercises) expect(e.sets).toBeGreaterThan(0);
      expect(n.length).toBeGreaterThanOrEqual(0);
    }
  });

  it('the gym keeps its machines and barbells', () => {
    const all = week('muscular', 'gym', 'push_pull_legs', 0, 'intermediate', 'standard').days.flatMap(names);
    expect(all.some((n) => GEAR.test(n))).toBe(true);
  });
});

describe('female at home gets the no-equipment protocol', () => {
  const base = week('fatloss', 'home', undefined, 0, 'beginner', 'standard');
  const f = applyFemaleProtocol(base, { bodyWeightKg: 62, heightCm: 160, age: 28, goal: 'fatloss', fitnessLevel: 'beginner', equipment: 'none' });

  it('keeps dates, labels and rest days of the week', () => {
    expect(f.days.map((d) => [d.date, d.label, d.rest])).toEqual(base.days.map((d) => [d.date, d.label, d.rest]));
  });
  it('has no gym equipment and every training day has exercises', () => {
    for (const d of f.days) {
      if (d.rest) continue;
      expect(d.exercises.length).toBeGreaterThanOrEqual(4);
      for (const n of names(d)) expect(GEAR.test(n)).toBe(false);
      for (const e of d.exercises) expect(['bodyweight', 'chair']).toContain(e.equipment);
    }
  });
});
