import express, { type Express, type Request, type Response } from 'express';
import cors from 'cors';
import helmet from 'helmet';
import { randomUUID } from 'node:crypto';
import { corsOrigins } from './lib/env';
import { errorHandler, notFound } from './middleware/error';
import { createRateLimit, createDistributedRateLimit } from './middleware/rateLimit';
import { healthRouter, API_VERSION } from './modules/health/health.routes';
import { authRouter } from './modules/auth/auth.routes';
import { profileRouter } from './modules/profile/profile.routes';
import { planRouter } from './modules/food/plan.routes';
import { loggingRouter } from './modules/logging/logging.routes';
import { chatRouter } from './modules/chat/chat.routes';
import { reportsRouter } from './modules/reports/reports.routes';
import { accountRouter } from './modules/account/account.routes';
import { familyRouter } from './modules/family/family.routes';
import { exerciseRouter } from './modules/exercise/exercise.routes';
import { guidanceRouter } from './modules/guidance/guidance.routes';
import { cycleRouter } from './modules/cycle/cycle.routes';
import { wellnessRouter } from './modules/wellness/wellness.routes';
import { visionRouter } from './modules/vision/vision.routes';
import { recipeRouter } from './modules/recipe/recipe.routes';
import { userRecipeRouter } from './modules/recipe/userRecipe.routes';
import { savedFoodRouter } from './modules/food/savedFood.routes';
import { riskRouter } from './modules/risk/risk.routes';
import { ratingRouter } from './modules/rating/rating.routes';
import { coachRouter } from './modules/coach/coach.routes';
import { disciplineRouter } from './modules/discipline/discipline.routes';
import { remindersRouter } from './modules/reminders/reminders.routes';
import { vitalsRouter } from './modules/vitals/vitals.routes';
import { medicationsRouter } from './modules/medications/medications.routes';
import { safetyRouter } from './modules/safety/safety.routes';
import { bodyRouter } from './modules/body/body.routes';
import { fcmRouter } from './modules/notifications/fcm.routes';
import { socialRouter } from './modules/social/social.routes';
import { growthRouter } from './modules/growth/growth.routes';
import { audiobookRouter } from './modules/audiobook/audiobook.routes';
import { motivationRouter } from './modules/motivation/motivation.routes';

/**
 * Builds the Express app. Kept free of `listen()` so tests can import it directly
 * (supertest) without binding a port.
 */
export function createApp(): Express {
  const app = express();

  // Behind Render's proxy - trust it so req.ip is the real client for rate limiting.
  app.set('trust proxy', 1);
  app.disable('x-powered-by');
  app.use(helmet());
  app.use(cors({ origin: corsOrigins, credentials: true }));

  // Correlation id on every request/response.
  app.use((req: Request, res: Response, next) => {
    const id = req.header('x-request-id') || randomUUID();
    res.setHeader('x-request-id', id);
    next();
  });

  // 6mb accommodates base64 photo uploads (body/meal vision); downscaled on-device.
  app.use(express.json({ limit: '6mb' }));
  app.use(express.urlencoded({ extended: true }));

  // Liveness/readiness at the root (Render + pingers hit /health) - not rate limited.
  app.use('/', healthRouter);

  // Global + stricter auth rate limits.
  // Global limit is Redis-backed when REDIS_URL is set (shared across instances), else in-memory.
  const globalLimit = createDistributedRateLimit({ windowMs: 15 * 60_000, max: 600 });
  const authLimit = createRateLimit({ windowMs: 15 * 60_000, max: 30, keyPrefix: 'auth:' });
  // AI + report endpoints are far more expensive → throttled separately and much more strictly.
  const aiLimit = createDistributedRateLimit({ windowMs: 15 * 60_000, max: 40, keyPrefix: 'ai:' });

  const api = express.Router();
  api.use(globalLimit);
  // Apply the STRICTER AI limit ONLY to the expensive AI/report paths. (Mounting it via
  // `api.use('/', aiLimit, router)` previously applied it to EVERY request - a `/` mount path runs
  // for all routes - which throttled the whole API to 40/15min and 429'd normal usage.)
  api.use(['/chat', '/report', '/coach', '/recipe', '/body/assess-photo', '/foods/photo'], aiLimit);
  api.get('/', (_req: Request, res: Response) => {
    res.json({ name: 'nutriai-api', version: API_VERSION });
  });
  api.use('/auth', authLimit, authRouter);
  api.use('/', profileRouter);
  api.use('/', planRouter);
  api.use('/', loggingRouter);
  api.use('/', chatRouter);
  api.use('/', reportsRouter);
  api.use('/', accountRouter);
  api.use('/', familyRouter);
  api.use('/', exerciseRouter);
  api.use('/', guidanceRouter);
  api.use('/', cycleRouter);
  api.use('/', wellnessRouter);
  api.use('/', visionRouter);
  api.use('/', recipeRouter);
  api.use('/', userRecipeRouter);
  api.use('/', savedFoodRouter);
  api.use('/', riskRouter);
  api.use('/', ratingRouter);
  api.use('/', coachRouter);
  api.use('/', disciplineRouter);
  api.use('/', remindersRouter);
  api.use('/', vitalsRouter);
  api.use('/', medicationsRouter);
  api.use('/', safetyRouter);
  api.use('/', bodyRouter);
  api.use('/', fcmRouter);
  api.use('/', socialRouter);
  api.use('/', growthRouter);
  api.use('/', audiobookRouter);
  api.use('/', motivationRouter);
  app.use('/api/v1', api);

  app.use(notFound);
  app.use(errorHandler);

  return app;
}
