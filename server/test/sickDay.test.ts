import { describe, it, expect } from 'vitest';
import { generateSickDayPlan } from '../src/modules/coach/sickDayMode';

describe('sick day mode', () => {
  it('fever → zero exercise', () => {
    const plan = generateSickDayPlan('fever');
    expect(plan.canTrain).toBe(false);
    expect(plan.volumePercent).toBe(0);
  });

  it('cold/runny nose → light training OK', () => {
    const plan = generateSickDayPlan('cold');
    expect(plan.canTrain).toBe(true);
    expect(plan.volumePercent).toBeGreaterThan(0);
    expect(plan.volumePercent).toBeLessThanOrEqual(50);
  });

  it('cough/body ache → rest recommended', () => {
    const plan = generateSickDayPlan('cough');
    expect(plan.canTrain).toBe(false);
  });

  it('always includes recovery meals', () => {
    const plan = generateSickDayPlan('cold');
    expect(plan.meals.length).toBeGreaterThan(0);
  });

  it('always includes supplements', () => {
    const plan = generateSickDayPlan('fever');
    expect(plan.supplements.length).toBeGreaterThan(0);
  });
});
