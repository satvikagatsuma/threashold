package com.threshold.gatekeeper.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ThresholdRuleEntity::class,
        CheckInLogEntity::class,
        AppEnforcementStateEntity::class,
        FocusSessionEntity::class,
        PendingUnlockRequestEntity::class,
        DailyUsageSnapshotEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ThresholdDatabase : RoomDatabase() {
    abstract fun ruleDao(): ThresholdRuleDao
    abstract fun checkInLogDao(): CheckInLogDao
    abstract fun enforcementStateDao(): AppEnforcementStateDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun pendingUnlockDao(): PendingUnlockRequestDao
    abstract fun dailySnapshotDao(): DailyUsageSnapshotDao

    companion object {
        @Volatile
        private var INSTANCE: ThresholdDatabase? = null

        fun getInstance(context: Context): ThresholdDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ThresholdDatabase::class.java,
                    "threshold_gatekeeper.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
