package com.nutriai.data.local.cache

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [CacheEntry::class, SyncQueueEntry::class],
    version = 2,
    exportSchema = false,
    autoMigrations = [],
)
abstract class NutriDatabase : RoomDatabase() {
    abstract fun cacheDao(): CacheDao
}
