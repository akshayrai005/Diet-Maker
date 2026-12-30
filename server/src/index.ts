import { createApp } from './app';
import { env } from './lib/env';
import { logger } from './lib/logger';
import { prisma } from './lib/prisma';
import { sendScheduledReminders } from './modules/notifications/fcm.service';

const app = createApp();

const server = app.listen(env.PORT, () => {
  logger.info(
    { port: env.PORT, env: env.NODE_ENV, aiProvider: env.AI_PROVIDER },
    'nutriai-api listening',
  );

  // FCM push cron — runs every minute, sends reminders at scheduled times
  if (process.env.FCM_PROJECT_ID) {
    setInterval(() => {
      sendScheduledReminders().catch(e => logger.error(e, 'FCM cron error'));
    }, 60_000);
    logger.info('FCM push cron started (every 60s)');
  }
});

async function shutdown(signal: string): Promise<void> {
  logger.info({ signal }, 'shutting down');
  server.close(async () => {
    await prisma.$disconnect().catch(() => undefined);
    process.exit(0);
  });
  // Force-exit if graceful shutdown stalls.
  setTimeout(() => process.exit(1), 10_000).unref();
}

process.on('SIGTERM', () => void shutdown('SIGTERM'));
process.on('SIGINT', () => void shutdown('SIGINT'));
