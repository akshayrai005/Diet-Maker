package com.nutriai.data.local.cache

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A single cached JSON blob keyed by name (e.g. "dashboard", "plan"). */
@Entity(tableName = "cache")
data class CacheEntry(
    @PrimaryKey val key: String,
    val json: String,
    val updatedAt: Long,
)

/**
 * Offline sync queue — stores actions (food log, exercise log, water log, etc.)
 * performed offline. WorkManager syncs them when connectivity returns.
 */
@Entity(tableName = "sync_queue")
data class SyncQueueEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val endpoint: String,
    val payload: String,
    val createdAt: Long = System.currentTimeMillis(),
    val retries: Int = 0,
)
