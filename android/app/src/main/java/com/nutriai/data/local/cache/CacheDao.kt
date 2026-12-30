package com.nutriai.data.local.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CacheDao {
    @Query("SELECT * FROM cache WHERE `key` = :key")
    suspend fun get(key: String): CacheEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: CacheEntry)

    @Query("DELETE FROM cache WHERE `key` = :key")
    suspend fun delete(key: String)

    @Query("DELETE FROM cache WHERE updatedAt < :before")
    suspend fun evictOlderThan(before: Long)

    // Sync queue
    @Insert
    suspend fun enqueue(entry: SyncQueueEntry)

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC LIMIT 50")
    suspend fun pendingSync(): List<SyncQueueEntry>

    @Query("DELETE FROM sync_queue WHERE id = :id")
    suspend fun dequeue(id: Long)

    @Query("UPDATE sync_queue SET retries = retries + 1 WHERE id = :id")
    suspend fun incrementRetry(id: Long)

    @Query("DELETE FROM sync_queue WHERE retries > 5")
    suspend fun purgeFailed()

    @Query("SELECT COUNT(*) FROM sync_queue")
    suspend fun pendingSyncCount(): Int
}
