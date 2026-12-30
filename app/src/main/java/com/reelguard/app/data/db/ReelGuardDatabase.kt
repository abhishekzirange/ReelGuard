package com.reelguard.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        AppUsageEntity::class,
        ShortVideoSessionEntity::class,
        LimitRuleEntity::class,
        RestrictionEventEntity::class,
        DailySnapshotEntity::class,
        MonitoredAppEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ReelGuardDatabase : RoomDatabase() {
    abstract fun dao(): ReelGuardDao

    companion object {
        @Volatile
        private var instance: ReelGuardDatabase? = null

        fun getInstance(context: Context): ReelGuardDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ReelGuardDatabase::class.java,
                    "reelguard_local.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
        }
    }
}
