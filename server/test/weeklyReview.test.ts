import { describe, it, expect } from 'vitest';
import { generateWeeklyReview } from '../src/modules/coach/weeklyReview';

describe('weekly review', () => {
  const target = { calories: 2200, proteinG: 140, workouts: 5, waterMl: 3000, sleepHours: 7 };

  it('perfect week → A grade', () => {
    const days = Array.from({ length: 7 }, () => ({
      calories: 2200, proteinG: 140, workedOut: true, waterMl: 3000, sleepHours: 7.5,
    }));
    const review = generateWeeklyReview(days, target);
    expect(review.overallScore).toBeGreaterThanOrEqual(85);
    expect(['A+', 'A']).toContain(review.grade);
  });

  it('zero effort week → F grade', () => {
    const days = Array.from({ length: 7 }, () => ({
      calories: 0, proteinG: 0, workedOut: false, waterMl: 0, sleepHours: 4,
    }));
    const review = generateWeeklyReview(days, target);
    expect(review.overallScore).toBeLessThanOrEqual(30);
    expect(['D', 'F']).toContain(review.grade);
  });

  it('always returns highlights and warnings', () => {
    const days = Array.from({ length: 7 }, () => ({
      calories: 1800, proteinG: 100, workedOut: true, waterMl: 2000, sleepHours: 6,
    }));
    const review = generateWeeklyReview(days, target);
    expect(Array.isArray(review.highlights)).toBe(true);
    expect(Array.isArray(review.warnings)).toBe(true);
  });

  it('returns next week adjustments', () => {
    const days = Array.from({ length: 7 }, () => ({
      calories: 2200, proteinG: 140, workedOut: true, waterMl: 3000, sleepHours: 7,
    }));
    const review = generateWeeklyReview(days, target);
    expect(review.nextWeek).toBeDefined();
  });
});
