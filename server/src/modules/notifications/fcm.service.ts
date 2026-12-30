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

export async function sendScheduledReminders(): Promise<void> {
  const now = new Date();
  const hour = now.getHours();
  const minute = now.getMinutes();

  const slots = [
    { h: 6, m: 30, title: '☀️ Good Morning!', body: 'Time for warm water + soaked almonds. Start your day right!' },
    { h: 8, m: 0, title: '🍳 Breakfast Time', body: '' },
    { h: 10, m: 30, title: '🥜 Mid-Morning Snack', body: '' },
    { h: 12, m: 30, title: '🍽️ Lunch Time', body: '' },
    { h: 15, m: 0, title: '💧 Hydration Check', body: 'Have you had enough water today? Aim for 3-4L.' },
    { h: 16, m: 30, title: '🫘 Evening Snack', body: '' },
    { h: 17, m: 30, title: '🏋️ Workout Reminder', body: '' },
    { h: 19, m: 30, title: '🌙 Dinner Time', body: '' },
    { h: 21, m: 30, title: '😴 Bedtime Routine', body: 'Haldi milk + isabgol. Put phone away in 30 min!' },
  ];

  const matchingSlot = slots.find(s => s.h === hour && Math.abs(s.m - minute) <= 2);
  if (!matchingSlot) return;

  const usersWithTokens = await prisma.fcmToken.findMany({
    select: { userId: true },
    distinct: ['userId'],
  });

  for (const { userId } of usersWithTokens) {
    let body = matchingSlot.body;

    // Personalize from user's actual plan if body is empty
    if (!body) {
      try {
        const user = await prisma.user.findUnique({ where: { id: userId }, select: { firstName: true } });
        const name = user?.firstName ?? 'there';
        const slotName = matchingSlot.title.replace(/^[^\s]+ /, '');
        body = `Hey ${name}! Time for your ${slotName.toLowerCase()}. Check your plan for today's meal.`;
      } catch {
        body = 'Time to eat! Check your daily plan.';
      }
    }

    await sendPushNotification(userId, { title: matchingSlot.title, body, data: { screen: 'dayplan' } });
  }

  logger.info(`Sent ${matchingSlot.title} push to ${usersWithTokens.length} users`);
}
