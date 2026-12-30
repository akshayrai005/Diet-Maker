import { Router, Response } from 'express';
import { prisma } from '../../lib/prisma';
import { requireAuth, type AuthedRequest } from '../../middleware/auth';
import { asyncHandler } from '../../lib/asyncHandler';
import { sendPushNotification } from './fcm.service';

export const fcmRouter = Router();

// Register or refresh FCM token
fcmRouter.post(
  '/fcm/register',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res: Response) => {
    const { token } = req.body;
    if (!token || typeof token !== 'string') {
      res.status(400).json({ error: 'token required' });
      return;
    }

    const userId = req.user!.id;

    // Upsert — same token for same user = update timestamp; same token different user = reassign
    const existing = await prisma.fcmToken.findFirst({ where: { token } });
    if (existing) {
      await prisma.fcmToken.update({
        where: { id: existing.id },
        data: { userId, updatedAt: new Date() },
      });
    } else {
      await prisma.fcmToken.create({
        data: { userId, token },
      });
    }

    res.json({ ok: true });
  }),
);

// Unregister FCM token (logout)
fcmRouter.delete(
  '/fcm/unregister',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res: Response) => {
    const { token } = req.body;
    if (!token) { res.json({ ok: true }); return; }
    await prisma.fcmToken.deleteMany({ where: { token, userId: req.user!.id } });
    res.json({ ok: true });
  }),
);

// Send test push (dev only)
fcmRouter.post(
  '/fcm/test',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res: Response) => {
    const sent = await sendPushNotification(req.user!.id, {
      title: '🔔 Test Notification',
      body: 'FCM is working! You will get meal, water, and workout reminders.',
      data: { screen: 'home' },
    });
    res.json({ sent });
  }),
);
