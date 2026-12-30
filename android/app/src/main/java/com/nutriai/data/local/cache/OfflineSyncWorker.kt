package com.nutriai.data.local.cache

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nutriai.data.AppRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Drains the offline sync queue when connectivity returns.
 * Enqueued by WorkManager with network constraint.
 */
@HiltWorker
class OfflineSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: AppRepository,
    private val cacheDao: CacheDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        cacheDao.purgeFailed()
        val pending = cacheDao.pendingSync()
        if (pending.isEmpty()) return Result.success()

        var allOk = true
        for (entry in pending) {
            try {
                val success = repository.replayOfflineAction(entry.action, entry.endpoint, entry.payload)
                if (success) {
                    cacheDao.dequeue(entry.id)
                } else {
                    cacheDao.incrementRetry(entry.id)
                    allOk = false
                }
            } catch (_: Exception) {
                cacheDao.incrementRetry(entry.id)
                allOk = false
            }
        }

        return if (allOk) Result.success() else Result.retry()
    }
}
