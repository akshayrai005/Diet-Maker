import { aiText } from '../../ai/text';
import { decryptJson } from '../../lib/crypto';
import { prisma } from '../../lib/prisma';
import type { SensitiveData } from '../profile/profile.schemas';

/** What the AI is told about the user. Everything here is a real value from their own data. */
export interface MessageFacts {
  name: string;
  workoutDays7: number;
  foodDays7: number;
  daysSinceWorkout: number | null;
  goals: string[];
  taskTitle: string;
  verseNote: string | null;
}

type Loose = Partial<Record<string, number>>;

/** Goal and progress lines such as "waist: started at 93 cm, now 91 cm, goal 76 cm". Only written when the numbers exist. */
export async function goalLines(userId: string): Promise<string[]> {
  const out: string[] = [];
  try {
    const [profile, latestRow] = await Promise.all([
      prisma.profile.findUnique({ where: { userId } }),
      prisma.bodyMetric.findFirst({ where: { userId }, orderBy: { measuredAt: 'desc' } }),
    ]);
    if (!profile) return out;
    out.push(`main goal: ${profile.goal === 'lose' ? 'lose fat' : profile.goal === 'gain' ? 'gain muscle and weight' : 'stay at the current weight'}`);
    if (!profile.sensitiveEnc) return out;
    const s = decryptJson<SensitiveData & Loose>(profile.sensitiveEnc) as unknown as Loose & { currentWeightKg?: number };
    let m: Loose = {};
    try { if (latestRow) m = decryptJson<Loose>(latestRow.measurementsEnc); } catch { /* keep the profile values */ }

    const line = (label: string, unit: string, start?: number, now?: number, goal?: number) => {
      if (goal == null) return;
      const nowV = now ?? start;
      if (nowV == null) return;
      const bits = [start != null && start !== nowV ? `started at ${start} ${unit}` : null, `now ${nowV} ${unit}`, `goal ${goal} ${unit}`].filter(Boolean);
      out.push(`${label}: ${bits.join(', ')}`);
    };
    line('weight', 'kg', s.currentWeightKg, m.weightKg, s.targetWeightKg);
    line('waist', 'cm', s.waistCm, m.waistCm, s.targetWaistCm);
    line('chest', 'cm', s.chestCm, m.chestCm, s.targetChestCm);
    line('arm', 'cm', s.armCm, m.armCm, s.targetArmCm);
    if (s.targetBodyFatPct != null) out.push(`body fat goal: ${s.targetBodyFatPct} percent`);
    if (s.targetTimeframeWeeks != null) out.push(`time frame: ${s.targetTimeframeWeeks} weeks`);
  } catch {
    /* facts are optional; the message still works without them */
  }
  return out;
}

const ANGLES = [
  'showing up on the days you do not feel like it',
  'patience: the body changes slowly, then suddenly',
  'small steps that nobody else sees',
  'speaking up with calm confidence at work',
  'being firm with yourself and kind to yourself',
  'becoming the kind of person who keeps promises to himself',
  'rest and food are part of training, not a break from it',
];

export const SYSTEM = [
  "You are the user's close friend and quiet mentor inside a fitness and self-growth app. Write today's short message to them.",
  'Rules:',
  '- Three or four sentences, under seventy words. Plain, simple English that an Indian office worker reads easily. No idioms.',
  '- Warm, direct and a little firm, like a friend who believes in them. Never shame or guilt them. Never lecture.',
  '- Use their first name once at most.',
  '- Use ONLY the facts you are given. Do not invent any number, date, event, person or claim.',
  '- Write every number that is not in the facts as a word (for example "ten minutes"). Digits are allowed only for numbers that appear in the facts.',
  '- Mention at most two facts, woven in naturally. If the facts show no progress yet, say so honestly and make the next step tiny.',
  '- End with one concrete thing to do today.',
  '- Do not mention any task, exercise routine, verse or book. Talk only about the person, their goal and today\'s one action.',
  '- The one action must be small and plain, such as a ten minute walk, logging dinner, or one calm sentence said at work.',
  '- No emojis, lists, headings, quotation marks or medical advice. Never say you are an AI or mention the app.',
  '- Do not start with "Hey", "Hi" or "Good morning".',
].join('\n');

export function buildUserPrompt(f: MessageFacts, day: number): string {
  const lines = [
    `first name: ${f.name}`,
    `workout days in the last 7 days: ${f.workoutDays7}`,
    `days since the last logged workout: ${f.daysSinceWorkout ?? 'none logged yet'}`,
    `food logged on ${f.foodDays7} of the last 7 days`,
    ...f.goals,
    `angle for today's message: ${ANGLES[day % ANGLES.length]}`,
  ].filter(Boolean);
  return `Facts:\n${lines.map((l) => `- ${l}`).join('\n')}\n\nWrite today's message.`;
}

/** Numbers as they appear in a text, e.g. "93", "7.5". */
const numbersIn = (t: string): string[] => t.match(/\d+(?:\.\d+)?/g) ?? [];

/**
 * Accepts the AI's text only when it is safe to show: a sensible length, no emoji or markdown, no talk of being an AI,
 * and no number that is not in the facts. Returns the cleaned text, or null to make the caller use its own lines.
 */
export function cleanMessage(raw: string | null, factsText: string): string | null {
  if (!raw) return null;
  let t = raw
    .replace(/[\u{1F000}-\u{1FFFF}\u{2600}-\u{27BF}\u{FE0F}]/gu, '')
    .replace(/[*_#`>]/g, '')
    .replace(/\s*\n+\s*/g, ' ')
    .replace(/\s{2,}/g, ' ')
    .trim();
  t = t.replace(/^["“'‘]+|["”'’]+$/g, '').trim();
  if (t.length < 80 || t.length > 430) return null;
  if ((t.match(/[.!?](\s|$)/g) ?? []).length > 4) return null;
  if (/\b(as an ai|language model|i am an ai|i'm an ai|chatbot)\b/i.test(t)) return null;
  // The message must talk about the person and one small action, not about app content it may misread.
  if (/\b(tasks?|verses?|gita|chapters?|decision makers?|routines?|app)\b/i.test(t)) return null;
  const allowed = new Set(numbersIn(factsText));
  if (numbersIn(t).some((n) => !allowed.has(n))) return null;
  return t;
}

const key = (userId: string, day: number) => `motivation2:${userId}:${day}`;

/** Today's AI message for this user, from the cache when there is one. Null means "use the fixed lines". */
export async function aiMessageFor(userId: string, day: number, facts: MessageFacts): Promise<string | null> {
  const k = key(userId, day);
  const hit = await prisma.appMeta.findUnique({ where: { key: k } }).catch(() => null);
  if (hit?.value) return hit.value;

  const user = buildUserPrompt(facts, day);
  const text = cleanMessage(await aiText(SYSTEM, user), user);
  if (!text) return null;

  await prisma.appMeta.upsert({ where: { key: k }, create: { key: k, value: text }, update: { value: text } }).catch(() => undefined);
  await prisma.appMeta.deleteMany({ where: { OR: [{ key: { startsWith: `motivation2:${userId}:`, not: k } }, { key: { startsWith: `motivation:${userId}:` } }] } }).catch(() => undefined);
  return text;
}
