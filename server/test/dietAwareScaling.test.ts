import { describe, it, expect } from 'vitest';

function scaleFactor(avgCalories: number, tdee: number, proteinRatio: number): { volumeScale: number; intensityScale: number; note: string } {
  const calRatio = avgCalories / tdee;
  if (calRatio < 0.7) return { volumeScale: 0.65, intensityScale: 0.8, note: 'Severe deficit — reduce volume significantly' };
  if (calRatio < 0.85) return { volumeScale: 0.8, intensityScale: 0.9, note: 'Moderate deficit — slight volume reduction' };
  if (calRatio >= 1.1) return { volumeScale: 1.15, intensityScale: 1.0, note: 'Surplus — push volume up' };
  if (proteinRatio < 0.8) return { volumeScale: 0.9, intensityScale: 0.95, note: 'Low protein — recovery compromised' };
  return { volumeScale: 1.0, intensityScale: 1.0, note: 'On track' };
}

describe('dietAwareScaling', () => {
  it('severe deficit reduces volume to 65%', () => {
    const r = scaleFactor(1200, 2200, 1.0);
    expect(r.volumeScale).toBe(0.65);
    expect(r.note).toContain('Severe');
  });

  it('moderate deficit reduces volume to 80%', () => {
    const r = scaleFactor(1700, 2200, 1.0);
    expect(r.volumeScale).toBe(0.8);
  });

  it('surplus increases volume to 115%', () => {
    const r = scaleFactor(2500, 2200, 1.0);
    expect(r.volumeScale).toBe(1.15);
  });

  it('low protein reduces even at maintenance', () => {
    const r = scaleFactor(2200, 2200, 0.6);
    expect(r.volumeScale).toBe(0.9);
    expect(r.note).toContain('protein');
  });

  it('on track returns 1.0 scale', () => {
    const r = scaleFactor(2200, 2200, 1.2);
    expect(r.volumeScale).toBe(1.0);
  });
});
