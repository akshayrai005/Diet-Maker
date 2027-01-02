import { describe, it, expect } from 'vitest';
import { localClock, dueSlotIndex, REMINDER_SLOTS } from '../src/modules/notifications/fcm.service';

const utc = (h: number, m: number) => Date.UTC(2027, 0, 1, h, m);

describe('reminder timing', () => {
  it('reads the wall clock in the user timezone (IST = UTC+5:30), not the server clock', () => {
    // 14:00 UTC is 19:30 IST - dinner time for the user.
    const c = localClock(utc(14, 0), 'Asia/Kolkata');
    expect([c.hour, c.minute, c.dayKey]).toEqual([19, 30, '2027-01-01']);
    expect(REMINDER_SLOTS[dueSlotIndex(c.hour, c.minute)].title).toContain('Dinner');
  });

  it('does not fire at 19:30 UTC (which is 01:00 IST) - the bug in the screenshots', () => {
    const c = localClock(utc(19, 30), 'Asia/Kolkata');
    expect([c.hour, c.minute]).toEqual([1, 0]);
    expect(dueSlotIndex(c.hour, c.minute)).toBe(-1);
  });

  it('is never early and allows at most 2 minutes late', () => {
    const dinner = REMINDER_SLOTS.findIndex((s) => s.title.includes('Dinner'));
    expect(dueSlotIndex(19, 29)).toBe(-1);
    expect(dueSlotIndex(19, 30)).toBe(dinner);
    expect(dueSlotIndex(19, 32)).toBe(dinner);
    expect(dueSlotIndex(19, 33)).toBe(-1);
  });

  it('falls back to IST for a bad timezone name', () => {
    const c = localClock(utc(14, 0), 'Not/AZone');
    expect([c.hour, c.minute]).toEqual([19, 30]);
  });
});

describe('meal reminders are left to the phone', () => {
  it('flags every meal slot and leaves hydration + workout on the server', () => {
    const meal = REMINDER_SLOTS.filter((s) => s.meal).map((s) => s.title);
    expect(meal.length).toBe(7);
    expect(REMINDER_SLOTS.filter((s) => !s.meal).map((s) => s.title.replace(/^\S+ /, ''))).toEqual(['Hydration Check', 'Workout Reminder']);
  });
});
