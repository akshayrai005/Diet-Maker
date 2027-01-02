/**
 * FCM Push Notification Service
 *
 * Uses Firebase Admin SDK to send push notifications to Android devices.
 * Sends via FCM HTTP v1 API with OAuth2 service account credentials.
 * Env vars: FCM_PROJECT_ID, FCM_CLIENT_EMAIL, FCM_PRIVATE_KEY
 */

import { prisma } from '../../lib/prisma';
import { logger } from '../../lib/logger';

interface FcmMessage {
  title: string;
  body: string;
  data?: Record<string, string>;
}

// Google OAuth2 token cache
let cachedToken: { token: string; expiresAt: number } | null = null;

async function getAccessToken(): Promise<string> {
  if (cachedToken && cachedToken.expiresAt > Date.now() + 60_000) {
    return cachedToken.token;
  }

  const clientEmail = process.env.FCM_CLIENT_EMAIL;
  const privateKey = process.env.FCM_PRIVATE_KEY?.replace(/\\n/g, '\n');
  if (!clientEmail || !privateKey) throw new Error('FCM credentials not configured');

  // Build JWT for Google OAuth2
  const crypto = await import('crypto');
  const now = Math.floor(Date.now() / 1000);
  const header = Buffer.from(JSON.stringify({ alg: 'RS256', typ: 'JWT' })).toString('base64url');
  const payload = Buffer.from(JSON.stringify({
    iss: clientEmail,
    scope: 'https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600,
  })).toString('base64url');

  const sign = crypto.createSign('RSA-SHA256');
  sign.update(`${header}.${payload}`);
  const signature = sign.sign(privateKey, 'base64url');
  const jwt = `${header}.${payload}.${signature}`;

  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`,
  });

  if (!res.ok) throw new Error(`OAuth2 token exchange failed: ${res.status}`);
  const data = await res.json() as { access_token: string; expires_in: number };
  cachedToken = { token: data.access_token, expiresAt: Date.now() + data.expires_in * 1000 };
  return data.access_token;
}

export async function sendPushNotification(userId: string, message: FcmMessage): Promise<boolean> {
  const projectId = process.env.FCM_PROJECT_ID;
  if (!projectId) { logger.warn('FCM_PROJECT_ID not set, skipping push'); return false; }

  const tokens = await prisma.fcmToken.findMany({ where: { userId } });
  if (!tokens.length) return false;

  let accessToken: string;
  try {
    accessToken = await getAccessToken();
  } catch (e) {
    logger.error(e, 'Failed to get FCM access token');
    return false;
  }

  let sent = false;
  for (const { token } of tokens) {
    try {
      const res = await fetch(
        `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
        {
          method: 'POST',
          headers: {
            Authorization: `Bearer ${accessToken}`,
            'Content-Type': 'application/json',
          },
          body: JSON.stringify({
            message: {
              token,
              notification: { title: message.title, body: message.body },
              data: message.data ?? {},
              android: {
                priority: 'high',
                notification: {
                  channel_id: 'kaizen_coach',
                  sound: 'default',
                  default_vibrate_timings: true,
                },
              },
            },
          }),
        },
      );

      if (res.ok) {
        sent = true;
      } else {
        const err = await res.json() as { error?: { code?: number; message?: string } };
        if (err?.error?.code === 404 || err?.error?.message?.includes('not found')) {
          await prisma.fcmToken.delete({ where: { id: tokens.find((t: any) => t.token === token)!.id } });
          logger.info(`Removed stale FCM token for user ${userId}`);
        } else {
          logger.warn({ err, userId }, 'FCM send failed');
        }
      }
    } catch (e) {
      logger.error(e, 'FCM send error');
    }
  }

  return sent;
}

export async function sendPushToAll(message: FcmMessage): Promise<number> {
  const users = await prisma.fcmToken.findMany({ select: { userId: true }, distinct: ['userId'] });
  let count = 0;
  for (const { userId } of users) {
    if (await sendPushNotification(userId, message)) count++;
  }
  return count;
}

// meal: true = the phone already schedules this reminder from your plan (ReminderCatalog), so the server
// skips it unless SERVER_MEAL_PUSH=1 - otherwise you would get two per meal.
export const REMINDER_SLOTS: { h: number; m: number; title: string; body: string; meal?: boolean }[] = [
  { h: 6, m: 30, title: '☀️ Good Morning!', body: 'Time for warm water + soaked almonds. Start your day right!', meal: true },
  { h: 8, m: 0, title: '🍳 Breakfast Time', body: '', meal: true },
  { h: 10, m: 30, title: '🥜 Mid-Morning Snack', body: '', meal: true },
  { h: 12, m: 30, title: '🍽️ Lunch Time', body: '', meal: true },
  { h: 15, m: 0, title: '💧 Hydration Check', body: 'Have you had enough water today? Aim for 3-4L.' },
  { h: 16, m: 30, title: '🫘 Evening Snack', body: '', meal: true },
  { h: 17, m: 30, title: '🏋️ Workout Reminder', body: '' },
  { h: 19, m: 30, title: '🌙 Dinner Time', body: '', meal: true },
  { h: 21, m: 30, title: '😴 Bedtime Routine', body: 'Haldi milk + isabgol. Put phone away in 30 min!', meal: true },
];

/** Wall-clock hour/minute and calendar day of an instant in an IANA timezone (falls back to IST). */
export function localClock(nowMs: number, tz: string): { hour: number; minute: number; dayKey: string } {
  const fmt = (zone: string) =>
    new Intl.DateTimeFormat('en-CA', {
      timeZone: zone, hourCycle: 'h23', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit',
    }).formatToParts(new Date(nowMs));
  let parts;
  try { parts = fmt(tz); } catch { parts = fmt('Asia/Kolkata'); }
  const get = (t: string) => parts.find((x) => x.type === t)!.value;
  return { hour: Number(get('hour')), minute: Number(get('minute')), dayKey: `${get('year')}-${get('month')}-${get('day')}` };
}

/**
 * The slot that is due right now: the tick at or just after its time (0-2 min late, in case a cron tick
 * is delayed). Never early, so nothing fires before the time you set. Returns -1 if none.
 */
export function dueSlotIndex(hour: number, minute: number): number {
  const now = hour * 60 + minute;
  return REMINDER_SLOTS.findIndex((s) => {
    const late = now - (s.h * 60 + s.m);
    return late >= 0 && late <= 2;
  });
}

// "user:day:slot" keys already sent, so the 60-second cron can't send the same reminder again.
const sentToday = new Set<string>();

export async function sendScheduledReminders(nowMs: number = Date.now()): Promise<void> {
  const tokenUsers = await prisma.fcmToken.findMany({ select: { userId: true }, distinct: ['userId'] });
  if (tokenUsers.length === 0) return;
  const users = await prisma.user.findMany({
    where: { id: { in: tokenUsers.map((t: { userId: string }) => t.userId) } },
    select: { id: true, firstName: true, timezone: true },
  });

  for (const u of users) {
    const { hour, minute, dayKey } = localClock(nowMs, u.timezone);
    const idx = dueSlotIndex(hour, minute);
    if (idx < 0) continue;

    const slot = REMINDER_SLOTS[idx];
    if (!slot) continue;
    if (slot.meal && process.env.SERVER_MEAL_PUSH !== '1') continue;

    const key = `${u.id}:${dayKey}:${idx}`;
    if (sentToday.has(key)) continue;
    sentToday.add(key);
    for (const k of sentToday) if (!k.includes(`:${dayKey}:`)) sentToday.delete(k);

    const slotName = slot.title.replace(/^[^\s]+ /, '');
    const body = slot.body || `Hey ${u.firstName ?? 'there'}! Time for your ${slotName.toLowerCase()}. Check your plan for today's meal.`;
    await sendPushNotification(u.id, { title: slot.title, body, data: { screen: 'dayplan' } });
    logger.info(`Sent ${slot.title} push to user ${u.id}`);
  }
}
