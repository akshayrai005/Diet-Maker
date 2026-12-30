import { Router } from 'express';
import { prisma } from '../../lib/prisma';
import { requireAuth, type AuthedRequest } from '../../middleware/auth';
import { asyncHandler } from '../../lib/asyncHandler';

export const socialRouter = Router();
socialRouter.use(requireAuth as any);

// ---- Friends ----

// Search users by email or name
socialRouter.get('/social/search', async (req, res) => {
  try {
    const q = (req.query.q as string || '').trim();
    if (q.length < 3) return res.json({ users: [] });
    const userId = (req as any).user.id;
    const users = await prisma.user.findMany({
      where: {
        AND: [
          { id: { not: userId } },
          { OR: [
            { email: { contains: q, mode: 'insensitive' } },
            { firstName: { contains: q, mode: 'insensitive' } },
            { lastName: { contains: q, mode: 'insensitive' } },
          ]},
        ],
      },
      select: { id: true, firstName: true, lastName: true },
      take: 20,
    });
    res.json({ users });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// Send friend request
socialRouter.post('/social/friend-request', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const { receiverId } = req.body;
    if (!receiverId || receiverId === userId) return res.status(400).json({ error: 'Invalid' });
    const existing = await prisma.friendship.findFirst({
      where: { OR: [
        { senderId: userId, receiverId },
        { senderId: receiverId, receiverId: userId },
      ]},
    });
    if (existing) return res.json({ friendship: existing });
    const f = await prisma.friendship.create({ data: { senderId: userId, receiverId } });
    res.json({ friendship: f });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// Accept/reject friend request
socialRouter.put('/social/friend-request/:id', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const { status } = req.body; // accepted | blocked
    const f = await prisma.friendship.update({
      where: { id: req.params.id, receiverId: userId },
      data: { status },
    });
    res.json({ friendship: f });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// My friends list
socialRouter.get('/social/friends', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const friendships = await prisma.friendship.findMany({
      where: {
        OR: [{ senderId: userId }, { receiverId: userId }],
        status: 'accepted',
      },
      include: {
        sender: { select: { id: true, firstName: true, lastName: true } },
        receiver: { select: { id: true, firstName: true, lastName: true } },
      },
    });
    const friends = friendships.map(f => f.senderId === userId ? f.receiver : f.sender);
    res.json({ friends });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// Pending requests
socialRouter.get('/social/requests', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const requests = await prisma.friendship.findMany({
      where: { receiverId: userId, status: 'pending' },
      include: { sender: { select: { id: true, firstName: true, lastName: true } } },
    });
    res.json({ requests });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// Remove friend
socialRouter.delete('/social/friend/:id', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    await prisma.friendship.deleteMany({
      where: {
        OR: [
          { senderId: userId, receiverId: req.params.id },
          { senderId: req.params.id, receiverId: userId },
        ],
      },
    });
    res.json({ ok: true });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// ---- Challenges ----

// Create challenge
socialRouter.post('/social/challenge', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const { title, description, type, targetValue, unit, durationDays, inviteIds } = req.body;
    const start = new Date();
    const end = new Date(start.getTime() + (durationDays || 7) * 86400000);
    const challenge = await prisma.challenge.create({
      data: {
        title, description, type, targetValue, unit, startDate: start, endDate: end, createdBy: userId,
        participants: {
          create: [
            { userId },
            ...(inviteIds || []).map((id: string) => ({ userId: id })),
          ],
        },
      },
      include: { participants: { include: { user: { select: { id: true, firstName: true, lastName: true } } } } },
    });
    res.json({ challenge });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// My challenges (active)
socialRouter.get('/social/challenges', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const challenges = await prisma.challenge.findMany({
      where: {
        participants: { some: { userId } },
        endDate: { gte: new Date() },
      },
      include: {
        participants: {
          include: { user: { select: { id: true, firstName: true, lastName: true } } },
          orderBy: { currentValue: 'desc' },
        },
      },
      orderBy: { endDate: 'asc' },
    });
    res.json({ challenges });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// Update my progress in a challenge
socialRouter.put('/social/challenge/:id/progress', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const { value } = req.body;
    const p = await prisma.challengeParticipant.update({
      where: { challengeId_userId: { challengeId: req.params.id, userId } },
      data: { currentValue: value },
    });
    // Recalc ranks
    const all = await prisma.challengeParticipant.findMany({
      where: { challengeId: req.params.id },
      orderBy: { currentValue: 'desc' },
    });
    for (let i = 0; i < all.length; i++) {
      await prisma.challengeParticipant.update({
        where: { id: all[i]!.id },
        data: { rank: i + 1 },
      });
    }
    res.json({ participant: p });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// ---- Leaderboard ----

// Weekly leaderboard among friends (based on discipline score, workouts, protein)
socialRouter.get('/social/leaderboard', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    // Get friend IDs
    const friendships = await prisma.friendship.findMany({
      where: { OR: [{ senderId: userId }, { receiverId: userId }], status: 'accepted' },
    });
    const friendIds = friendships.map(f => f.senderId === userId ? f.receiverId : f.senderId);
    const allIds = [userId, ...friendIds];

    const weekAgo = new Date(Date.now() - 7 * 86400000);

    // Gather stats for each user
    const board = await Promise.all(allIds.map(async (uid) => {
      const user = await prisma.user.findUnique({ where: { id: uid }, select: { firstName: true, lastName: true } });
      const workouts = await prisma.exerciseLog.count({ where: { userId: uid, createdAt: { gte: weekAgo } } });
      const foodLogs = await prisma.foodLog.findMany({ where: { userId: uid, createdAt: { gte: weekAgo } } });
      const totalProtein = foodLogs.reduce((sum, l) => sum + (l.proteinG || 0), 0);
      const waterLogs = await prisma.waterLog.findMany({ where: { userId: uid, loggedAt: { gte: weekAgo } } });
      const totalWater = waterLogs.reduce((sum: number, l: any) => sum + (l.amountMl ?? 0), 0);
      const score = workouts * 10 + Math.round(totalProtein / 10) + Math.round(totalWater / 500);
      return {
        userId: uid,
        name: `${user?.firstName || ''} ${user?.lastName || ''}`.trim(),
        isMe: uid === userId,
        workouts,
        proteinG: Math.round(totalProtein),
        waterMl: totalWater,
        score,
      };
    }));

    board.sort((a, b) => b.score - a.score);
    board.forEach((entry, i) => { (entry as any).rank = i + 1; });

    res.json({ leaderboard: board });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});

// ---- Partner Workout ----

// Get a partner workout — synced exercises for two people
socialRouter.get('/social/partner-workout/:partnerId', async (req, res) => {
  try {
    const userId = (req as any).user.id;
    const partnerId = req.params.partnerId;

    // Build a partner workout — alternating sets, spotter cues
    const exercises = [
      {
        name: 'Bench Press (Partner Spot)',
        sets: 4, reps: '8-10', rest: '90s',
        notes: 'Partner spots on last 2 reps. Switch every set.',
        personA: 'Lifter', personB: 'Spotter',
      },
      {
        name: 'Band-Resisted Push-ups',
        sets: 3, reps: '12-15', rest: '60s',
        notes: 'Partner holds resistance band across your back.',
        personA: 'Pushups', personB: 'Band holder',
      },
      {
        name: 'Plank Hold Challenge',
        sets: 3, reps: 'max hold', rest: '60s',
        notes: 'Both plank simultaneously. Loser does 10 burpees.',
        personA: 'Plank', personB: 'Plank',
      },
      {
        name: 'Medicine Ball Sit-up Toss',
        sets: 3, reps: '20 tosses', rest: '45s',
        notes: 'Sit facing each other. Toss on the way up.',
        personA: 'Toss', personB: 'Catch & sit-up',
      },
      {
        name: 'Squat Hold + High-Five',
        sets: 3, reps: '30 seconds', rest: '60s',
        notes: 'Wall sit facing each other, alternating high-fives.',
        personA: 'Wall sit', personB: 'Wall sit',
      },
      {
        name: 'Resistance Band Rows (Face-to-Face)',
        sets: 3, reps: '15', rest: '60s',
        notes: 'Both hold ends of same band, row alternately.',
        personA: 'Row', personB: 'Anchor & row',
      },
    ];

    res.json({ workout: { exercises, duration: '45 min', level: 'intermediate' } });
  } catch (e: any) { res.status(500).json({ error: e.message }); }
});
