import { describe, it, expect } from 'vitest';
import { generateComebackPlan } from '../src/modules/coach/comebackProtocol';

describe('comeback protocol', () => {
  it('2 days off → gentle 2-day ramp', () => {
    const plan = generateComebackPlan(2, 'intermediate');
    expect(plan.rampDays).toBe(2);
    expect(plan.startVolumePercent).toBeGreaterThanOrEqual(60);
    expect(plan.startVolumePercent).toBeLessThanOrEqual(80);
  });

  it('7 days off → longer ramp with lower starting volume', () => {
    const plan = generateComebackPlan(7, 'intermediate');
    expect(plan.rampDays).toBeGreaterThanOrEqual(5);
    expect(plan.startVolumePercent).toBeLessThanOrEqual(60);
  });

  it('30 days off → extended ramp', () => {
    const plan = generateComebackPlan(30, 'beginner');
    expect(plan.rampDays).toBeGreaterThanOrEqual(7);
    expect(plan.startVolumePercent).toBeLessThanOrEqual(50);
  });

  it('0 days off → no ramp needed', () => {
    const plan = generateComebackPlan(0, 'advanced');
    expect(plan.rampDays).toBeLessThanOrEqual(1);
    expect(plan.startVolumePercent).toBeGreaterThanOrEqual(90);
  });
});
