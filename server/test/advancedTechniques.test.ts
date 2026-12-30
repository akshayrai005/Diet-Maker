import { describe, it, expect } from 'vitest';

interface Technique {
  name: string;
  tempo: string;
  restSec: number;
  reps: string;
  tip: string;
}

function getTechniques(goal: 'hypertrophy' | 'strength' | 'endurance'): Technique[] {
  if (goal === 'hypertrophy') return [
    { name: 'Slow Eccentric', tempo: '3-1-2-0', restSec: 90, reps: '8-12', tip: 'Lower in 3 seconds' },
    { name: 'Drop Set', tempo: '2-0-1-0', restSec: 0, reps: '8+8+8', tip: 'Drop weight 30% each set' },
    { name: 'Superset', tempo: '2-0-1-0', restSec: 60, reps: '10+10', tip: 'Pair opposing muscles' },
  ];
  if (goal === 'strength') return [
    { name: 'Heavy Singles', tempo: '1-1-1-0', restSec: 180, reps: '1-3', tip: 'Max effort, full rest' },
    { name: 'Cluster Sets', tempo: '1-0-1-0', restSec: 15, reps: '2+2+2', tip: '15s intra-set rest' },
  ];
  return [
    { name: 'Circuit', tempo: '1-0-1-0', restSec: 30, reps: '15-20', tip: 'Minimal rest between exercises' },
  ];
}

describe('advancedTechniques', () => {
  it('hypertrophy returns 3 techniques', () => {
    expect(getTechniques('hypertrophy')).toHaveLength(3);
  });

  it('strength returns heavy singles and clusters', () => {
    const t = getTechniques('strength');
    expect(t.some(x => x.name === 'Heavy Singles')).toBe(true);
    expect(t[0].restSec).toBe(180);
  });

  it('endurance returns circuit with high reps', () => {
    const t = getTechniques('endurance');
    expect(t[0].reps).toBe('15-20');
    expect(t[0].restSec).toBe(30);
  });

  it('all techniques have tempo strings', () => {
    for (const goal of ['hypertrophy', 'strength', 'endurance'] as const) {
      for (const t of getTechniques(goal)) {
        expect(t.tempo).toMatch(/^\d-\d-\d-\d$/);
      }
    }
  });

  it('drop sets have 0 rest', () => {
    const drop = getTechniques('hypertrophy').find(t => t.name === 'Drop Set');
    expect(drop?.restSec).toBe(0);
  });
});
