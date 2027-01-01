import { Router } from 'express';
import { z } from 'zod';
import { asyncHandler } from '../../lib/asyncHandler';
import { requireAuth, type AuthedRequest } from '../../middleware/auth';
import { HttpError } from '../../middleware/error';
import { logBodyMetric, getBodyMetrics, deleteBodyMetric, addPhoto, listPhotos, deletePhoto, getBodyProjection } from './body.service';

export const bodyRouter = Router();

const cm = z.number().positive().max(400).optional();
const metricSchema = z.object({
  measuredAt: z.union([z.string().datetime(), z.string().date()]).optional(),
  weightKg: z.number().positive().max(500).optional(),
  waistCm: cm,
  hipCm: cm,
  chestCm: cm,
  armCm: cm,
  forearmCm: cm,
  shoulderCm: cm,
  thighCm: cm,
  calfCm: cm,
  neckCm: cm,
  bodyFatPct: z.number().positive().max(70).optional(),
});

/** Log a measurement snapshot; returns the point (with derived body-fat for adults) + waist-hip. */
bodyRouter.post(
  '/body/metrics',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    res.status(201).json(await logBodyMetric(req.user!.id, metricSchema.parse(req.body)));
  }),
);

const rangeSchema = z.object({ range: z.coerce.number().int().min(1).max(3650).optional() });

/** Measurement time-series + per-metric trends/deltas + latest body-fat band + waist-hip. */
bodyRouter.get(
  '/body/metrics',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const { range } = rangeSchema.parse(req.query);
    res.json(await getBodyMetrics(req.user!.id, range ?? 365));
  }),
);

/** Delete a single measurement record (e.g. a test entry). */
bodyRouter.delete(
  '/body/metrics/:id',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    await deleteBodyMetric(req.user!.id, req.params.id!);
    res.status(204).end();
  }),
);

const photoSchema = z.object({ localRef: z.string().min(1).max(300), caption: z.string().max(200).optional() });

/** Register a progress-photo metadata record (the image itself stays on the device). */
bodyRouter.post(
  '/body/photos',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const { localRef, caption } = photoSchema.parse(req.body);
    res.status(201).json({ photo: await addPhoto(req.user!.id, localRef, caption) });
  }),
);

bodyRouter.get(
  '/body/photos',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    res.json({ photos: await listPhotos(req.user!.id) });
  }),
);

/** "Where could my body be in 3/6/12 months?" - trend-based when logged, honest ranged estimate otherwise. */
bodyRouter.get(
  '/body/projection',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    res.json(await getBodyProjection(req.user!.id));
  }),
);

/** Full transformation timeline with all body metrics projected from current → target. */
bodyRouter.get(
  '/body/transformation',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    const { prisma } = await import('../../lib/prisma');
    const { decryptJson } = await import('../../lib/crypto');
    const { computeAndSaveForUser } = await import('../nutrition/calc.service');
    const profile = await prisma.profile.findUnique({ where: { userId: req.user!.id } });
    if (!profile?.sensitiveEnc) throw new HttpError(400, 'Complete your profile first');
    const s = decryptJson<any>(profile.sensitiveEnc);
    const calc = await computeAndSaveForUser(req.user!.id);
    const user = await prisma.user.findUnique({ where: { id: req.user!.id }, select: { firstName: true } });

    const current = {
      weightKg: s.currentWeightKg ?? 76,
      bodyFatPct: calc.bodyFatEstimate ?? 20,
      waistCm: s.waistCm ?? 90,
      chestCm: s.chestCm ?? 94,
      armCm: s.armCm ?? 29,
      forearmCm: s.forearmCm ?? 19,
      shoulderCm: (s.shoulderCm ?? Math.round((s.chestCm ?? 94) * 1.18)),
      thighCm: s.thighCm ?? 54,
      neckCm: s.neckCm ?? 35,
    };
    const target = {
      weightKg: s.targetWeightKg ?? 70,
      bodyFatPct: s.targetBodyFatPct ?? 12,
      waistCm: s.targetWaistCm ?? 76,
      chestCm: s.targetChestCm ?? 112,
      armCm: s.targetArmCm ?? 38,
      // A forearm realistically gains ~6 cm in a year; the saved goal (28) is capped to that.
      forearmCm: Math.min(s.targetForearmCm ?? 28, current.forearmCm + 6),
      shoulderCm: Math.round((s.targetChestCm ?? 112) * 1.2),
      thighCm: s.targetThighCm ?? 54,
      neckCm: current.neckCm + 2,
    };

    const timeframeWeeks = s.targetTimeframeWeeks ?? 52;
    // After the cut you add lean muscle: the 12-month weight ends above the cut weight, not below it.
    const LEAN_GAIN_KG = 4;
    const milestones = [
      { label: 'Now', weeks: 0 },
      { label: '1 Month', weeks: 4 },
      { label: '3 Months', weeks: 13 },
      { label: '6 Months', weeks: 26 },
      { label: '9 Months', weeks: 39 },
      { label: '12 Months', weeks: 52 },
    ];

    // Phase logic: cut first (months 1-4), then lean bulk (5-8), then refine (9-12)
    const cutEndWeek = Math.min(timeframeWeeks, 17);
    const bulkEndWeek = Math.min(52, cutEndWeek + 17);

    function lerp(from: number, to: number, t: number) { return Math.round((from + (to - from) * t) * 10) / 10; }

    const timeline = milestones.map(m => {
      const w = m.weeks;
      let t: number;
      if (w <= cutEndWeek) {
        // Cut phase: fat drops fast, muscle measurements hold or slightly grow
        t = w / 52;
        const fatT = Math.min(1, w / cutEndWeek);
        return {
          ...m,
          weightKg: lerp(current.weightKg, target.weightKg, fatT),
          bodyFatPct: lerp(current.bodyFatPct, target.bodyFatPct * 1.3, fatT),
          waistCm: lerp(current.waistCm, target.waistCm + 4, fatT),
          chestCm: lerp(current.chestCm, current.chestCm + 6, fatT * 0.4),
          armCm: lerp(current.armCm, current.armCm + 3, fatT * 0.4),
          forearmCm: lerp(current.forearmCm, current.forearmCm + 2, fatT * 0.3),
          shoulderCm: lerp(current.shoulderCm, current.shoulderCm + 6, fatT * 0.4),
          thighCm: lerp(current.thighCm, current.thighCm - 2, fatT),
          phase: 'Cut — burn fat, reveal muscle',
        };
      } else if (w <= bulkEndWeek) {
        // Lean bulk: muscle grows, fat stays low
        const bulkT = (w - cutEndWeek) / (bulkEndWeek - cutEndWeek);
        return {
          ...m,
          weightKg: lerp(target.weightKg, target.weightKg + 3, bulkT),
          bodyFatPct: lerp(target.bodyFatPct * 1.3, target.bodyFatPct + 1, bulkT),
          waistCm: lerp(target.waistCm + 4, target.waistCm + 2, bulkT),
          chestCm: lerp(current.chestCm + 6, target.chestCm - 2, bulkT),
          armCm: lerp(current.armCm + 3, target.armCm - 1, bulkT),
          forearmCm: lerp(current.forearmCm + 2, target.forearmCm - 1, bulkT),
          shoulderCm: lerp(current.shoulderCm + 6, target.shoulderCm - 4, bulkT),
          thighCm: lerp(current.thighCm - 2, target.thighCm, bulkT),
          phase: 'Lean Bulk — build muscle',
        };
      } else {
        // Refinement: fine-tune
        const refT = Math.min(1, (w - bulkEndWeek) / (52 - bulkEndWeek));
        return {
          ...m,
          weightKg: lerp(target.weightKg + 3, target.weightKg + LEAN_GAIN_KG, refT),
          bodyFatPct: lerp(target.bodyFatPct + 1, target.bodyFatPct, refT),
          waistCm: lerp(target.waistCm + 2, target.waistCm, refT),
          chestCm: lerp(target.chestCm - 2, target.chestCm, refT),
          armCm: lerp(target.armCm - 1, target.armCm, refT),
          forearmCm: lerp(target.forearmCm - 1, target.forearmCm, refT),
          shoulderCm: lerp(target.shoulderCm - 4, target.shoulderCm, refT),
          thighCm: target.thighCm,
          phase: 'Refinement — sculpt details',
        };
      }
    });

    const shoulderLabel = (w: number) =>
      w <= 4 ? 'Narrow' : w <= 13 ? 'Getting wider' : w <= 26 ? 'V-taper visible' : w <= 39 ? 'Strong V-taper' : 'Broad V-shape';
    const absLabel = (bf: number) =>
      bf >= 18.5 ? 'Hidden under fat' : bf >= 15.5 ? 'Faint upper abs' : bf >= 12.6 ? '4-pack visible' : 'Full 6-pack';
    const timelineOut = timeline.map((m) => {
      const { shoulderCm: _sh, ...rest } = m as typeof m & { shoulderCm?: number };
      return { ...rest, shoulders: shoulderLabel(m.weeks), abs: absLabel(m.bodyFatPct) };
    });

    // What people will notice
    const reactions = [
      { month: 1, text: '"Are you losing weight?"' },
      { month: 3, text: '"You look different — are you working out?"' },
      { month: 6, text: '"Bro, you\'ve transformed"' },
      { month: 9, text: '"What\'s your routine?"' },
      { month: 12, text: '"You look like you\'ve been training for years"' },
    ];

    // Actual logged progress (compare with projection)
    const logged = await prisma.bodyMetric.findMany({
      where: { userId: req.user!.id },
      orderBy: { measuredAt: 'asc' },
      take: 50,
    });
    const loggedData = logged.map(row => {
      try {
        const m = decryptJson<any>(row.measurementsEnc);
        return { date: row.measuredAt.toISOString().slice(0, 10), ...m };
      } catch { return { date: row.measuredAt.toISOString().slice(0, 10) }; }
    });

    res.json({
      firstName: user?.firstName ?? 'Champ',
      current: (({ shoulderCm: _c, ...r }) => r)(current),
      // weightKg = where you end after 12 months (lean); cutWeightKg = your saved goal weight at the end of the cut.
      target: (({ shoulderCm: _t, neckCm: _n, ...r }) => ({ ...r, weightKg: target.weightKg + LEAN_GAIN_KG, cutWeightKg: target.weightKg }))(target),
      timeline: timelineOut,
      reactions,
      loggedProgress: loggedData,
      phases: [
        { name: 'Cut', weeks: `1-${Math.round(cutEndWeek / 4.345)} months`, goal: 'Burn fat, reveal muscle underneath' },
        { name: 'Lean Bulk', weeks: `${Math.round(cutEndWeek / 4.345) + 1}-${Math.round(bulkEndWeek / 4.345)} months`, goal: 'Build size — shoulders, chest, arms, back' },
        { name: 'Refinement', weeks: `${Math.round(bulkEndWeek / 4.345) + 1}-12 months`, goal: 'Sculpt definition, abs, V-taper' },
      ],
      disclaimer: 'Projections assume consistent training (5-6 days/week), hitting daily protein target, and 7-8h sleep. Actual results vary based on adherence, genetics, and recovery.',
    });
  }),
);

bodyRouter.delete(
  '/body/photos/:id',
  requireAuth,
  asyncHandler(async (req: AuthedRequest, res) => {
    await deletePhoto(req.user!.id, req.params.id!);
    res.status(204).end();
  }),
);
