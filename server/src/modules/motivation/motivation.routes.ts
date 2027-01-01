import { Router } from 'express';
import { prisma } from '../../lib/prisma';
import { asyncHandler } from '../../lib/asyncHandler';
import { requireAuth, type AuthedRequest } from '../../middleware/auth';
import { taskForDay } from '../growth/growth.routes';
import { aiMessageFor, goalLines } from './aiMessage';
import { GITA_CREDIT, verseForDay } from './gita';

export const motivationRouter = Router();

/** Day number in India time, so "today" changes at midnight IST (same as the other growth routes). */
const IST_MS = 5.5 * 3600_000;
const epochDayIst = (ms = Date.now()) => Math.floor((ms + IST_MS) / 86_400_000);

export type Situation = 'fresh' | 'rolling' | 'steady' | 'slip' | 'back';

interface Ctx { name: string; workouts: number; gap: number }

const days = (n: number) => `${n} ${n === 1 ? 'day' : 'days'}`;

/**
 * Words of a friend, not a coach. Plain, warm, a little firm, never shaming. Several per situation so the same
 * line does not come back the next day; the day number picks one. Every number comes from the user's real logs.
 */
const LINES: Record<Situation, { title: (c: Ctx) => string; body: ((c: Ctx) => string)[] }> = {
  fresh: {
    title: (c) => `Let's start, ${c.name}`,
    body: [
      () => 'Nothing logged yet, and that is a fine place to be. The first session does not have to be good, it only has to happen. Warm up, do the first exercise, log it.',
      () => 'Every body you admire started with a day like today. Pick the time for your first session right now, and you have already done the hardest part.',
      () => 'You do not need motivation today, you need a small start. Ten minutes counts. Put your shoes on before you decide anything else.',
      () => 'One honest session today, one honest meal logged tonight. That is the whole plan for day one.',
    ],
  },
  rolling: {
    title: (c) => `You are on a roll, ${c.name}`,
    body: [
      (c) => `${days(c.workouts)} trained in the last 7. That is not luck, that is a decision you keep making. Keep the boring parts boring: the session, the protein, the sleep.`,
      (c) => `${days(c.workouts)} this week. The body changes in the weeks nobody claps for. Stay quiet, stay consistent, and let the mirror talk first.`,
      (c) => `${c.workouts} of the last 7 days you showed up. The next goal is not more, it is the same, on the days you do not feel like it.`,
      (c) => `Strong week, ${c.name}: ${days(c.workouts)} done. People at work cannot see it yet, but you can feel it. Protect it tonight: water, food logged, in bed on time.`,
      (c) => `${days(c.workouts)} in. Tomorrow will try to feel hard. You already know what to do, so do it without arguing with yourself.`,
    ],
  },
  steady: {
    title: (c) => `Keep going, ${c.name}`,
    body: [
      (c) => `${days(c.workouts)} trained in the last 7. One more session, done properly, beats three rushed ones. Decide the time now and it is already half done.`,
      (c) => `You are building something, ${c.name}: ${days(c.workouts)} this week. Do not look for a big result today, look for one more clean rep than last time.`,
      (c) => `${c.workouts} so far this week. The weeks you stay steady are the weeks that add up to a year. Today is one of them.`,
      () => 'Not every day feels strong, and that is normal. You are not training for today, you are training for the person you will be in twelve months.',
      () => 'Hard at work, tired at night, still training. Most people cannot do that. Do the session, then rest without guilt.',
    ],
  },
  slip: {
    title: (c) => `A small restart, ${c.name}`,
    body: [
      (c) => `${days(c.gap)} since your last session. That is not failure, it is a gap, and one workout closes it. Warm-up and the first exercise only. If you still want to stop after that, you may.`,
      (c) => `It has been ${days(c.gap)}. Life got in the way, it happens. Today is the easiest day to restart: do the short version and count it.`,
      (c) => `${days(c.gap)} off. No drama. The only question is the next session, so decide when it is and tell yourself once: at that time, I go.`,
      (c) => `You missed ${c.gap === 2 ? 'a couple of days' : days(c.gap)}, ${c.name}. The streak is not what matters, coming back is. Come back today, even for twenty minutes.`,
    ],
  },
  back: {
    title: () => 'I am still here',
    body: [
      (c) => `${days(c.gap)} away. No speech and no guilt. One task: put your shoes on and do ten minutes. Starting again is a skill, and you have done it before.`,
      (c) => `${c.name}, it has been ${days(c.gap)}. Whatever happened, it does not change who you are trying to become. Do the smallest version today and let that be enough.`,
      (c) => `${days(c.gap)} is a long gap, and it is still only one workout away from being over. Warm-up, two exercises, done. Tomorrow you build on it.`,
      (c) => `You know how this goes: the first session back is the hardest one, and after it, it gets lighter. Do it for the version of you who is glad you did.`,
    ],
  },
};

function pickSituation(workouts: number, gap: number | null): Situation {
  if (gap === null) return 'fresh';
  if (workouts >= 4) return 'rolling';
  if (gap >= 4) return 'back';
  if (gap >= 2) return 'slip';
  return 'steady';
}

/** A second line about food logging, only when the numbers say something. */
function foodNudge(foodDays: number): string | null {
  if (foodDays >= 6) return `Food logged ${foodDays} of the last 7 days. That habit is behind the results.`;
  if (foodDays === 0) return 'No food logged in the last 7 days. Tonight, log dinner. It takes a minute.';
  if (foodDays <= 3) return `Only ${foodDays} of the last 7 days have food logged. Tonight, log dinner. It takes a minute.`;
  return null;
}

motivationRouter.get('/growth/motivation', requireAuth, asyncHandler(async (req: AuthedRequest, res) => {
  const day = epochDayIst();
  const userId = req.user!.id;
  const since = new Date(Date.now() - 9 * 86_400_000);

  const [user, exercise, food, lastExercise] = await Promise.all([
    prisma.user.findUnique({ where: { id: userId }, select: { firstName: true } }),
    prisma.exerciseLog.findMany({ where: { userId, performedAt: { gte: since } }, select: { performedAt: true } }),
    prisma.foodLog.findMany({ where: { userId, loggedAt: { gte: since } }, select: { loggedAt: true } }),
    prisma.exerciseLog.findFirst({ where: { userId }, orderBy: { performedAt: 'desc' }, select: { performedAt: true } }),
  ]);

  const inWeek = (d: number) => d <= day && d > day - 7;
  const distinctDays = (dates: Date[]) => new Set(dates.map((d) => epochDayIst(d.getTime())).filter(inWeek)).size;
  const workouts = distinctDays(exercise.map((e) => e.performedAt));
  const foodDays = distinctDays(food.map((f) => f.loggedAt));
  const gap = lastExercise ? Math.max(0, day - epochDayIst(lastExercise.performedAt.getTime())) : null;

  const situation = pickSituation(workouts, gap);
  const name = user?.firstName?.trim() || 'friend';
  const ctx: Ctx = { name, workouts, gap: gap ?? 0 };
  const set = LINES[situation];
  const body = set.body[day % set.body.length]!;

  const [found, goals] = await Promise.all([verseForDay(day), goalLines(userId)]);
  // A fresh message written each day from the user's real data. If the AI is off, slow or says something unsafe,
  // the fixed lines above are used instead.
  const ai = await aiMessageFor(userId, day, {
    name, workoutDays7: workouts, foodDays7: foodDays, daysSinceWorkout: gap, goals,
    taskTitle: taskForDay(day).t.title,
    verseNote: found?.verse.summary ?? null,
  });
  res.json({
    day,
    name,
    situation,
    title: set.title(ctx),
    message: ai ?? body(ctx),
    source: ai ? 'ai' : 'fixed',
    nudge: foodNudge(foodDays),
    stats: { workoutDays7: workouts, foodDays7: foodDays, daysSinceWorkout: gap },
    verse: found
      ? {
          chapter: found.verse.chapter,
          verse: found.verse.verse,
          speaker: found.verse.speaker,
          sanskrit: found.verse.sanskrit,
          meaning: found.verse.meaning,
          translation: found.verse.translation,
          summary: found.verse.summary,
          url: found.verse.url,
          number: found.index + 1,
          total: found.total,
        }
      : null,
    credit: GITA_CREDIT,
  });
}));
