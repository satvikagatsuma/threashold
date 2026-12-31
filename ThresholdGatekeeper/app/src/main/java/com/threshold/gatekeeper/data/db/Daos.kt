package com.threshold.gatekeeper.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ThresholdRuleDao {
    @Query("SELECT * FROM threshold_rules WHERE isEnabled = 1 ORDER BY createdAtEpochMs ASC")
    fun observeActiveRules(): Flow<List<ThresholdRuleEntity>>

    @Query("SELECT * FROM threshold_rules WHERE isEnabled = 1")
    suspend fun getActiveRulesOnce(): List<ThresholdRuleEntity>

    @Query("SELECT * FROM threshold_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ThresholdRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ThresholdRuleEntity): Long

    @Update
    suspend fun update(rule: ThresholdRuleEntity)

    @Delete
    suspend fun delete(rule: ThresholdRuleEntity)

    @Query("DELETE FROM threshold_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CheckInLogDao {
    @Query("SELECT * FROM check_in_logs ORDER BY timestampEpochMs DESC")
    fun observeAllLogs(): Flow<List<CheckInLogEntity>>

    @Query("SELECT * FROM check_in_logs WHERE dateKey = :dateKey ORDER BY timestampEpochMs DESC")
    suspend fun getLogsForDate(dateKey: String): List<CheckInLogEntity>

    @Query("SELECT COUNT(*) FROM check_in_logs WHERE dateKey = :dateKey AND verdict = 'PASS'")
    suspend fun countPassesForDate(dateKey: String): Int

    @Query("SELECT userReason FROM check_in_logs WHERE dateKey = :dateKey ORDER BY timestampEpochMs DESC LIMIT 10")
    suspend fun getRecentReasonsForDate(dateKey: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: CheckInLogEntity): Long
}

@Dao
interface AppEnforcementStateDao {
    @Query("SELECT * FROM active_passes_holds WHERE packageName = :packageName LIMIT 1")
    suspend fun getState(packageName: String): AppEnforcementStateEntity?

    @Query("SELECT * FROM active_passes_holds")
    fun observeAllStates(): Flow<List<AppEnforcementStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: AppEnforcementStateEntity)

    @Query("DELETE FROM active_passes_holds WHERE expiresAtEpochMs < :nowEpochMs")
    suspend fun pruneExpired(nowEpochMs: Long)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 ORDER BY startedAtEpochMs DESC LIMIT 1")
    fun observeActiveSession(): Flow<FocusSessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE isActive = 1 ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun getActiveSessionOnce(): FocusSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("UPDATE focus_sessions SET isActive = 0, endedEarly = :endedEarly WHERE id = :id")
    suspend fun markFinished(id: Long, endedEarly: Boolean)
}

@Dao
interface PendingUnlockRequestDao {
    @Query("SELECT * FROM pending_unlock_requests WHERE status IN ('WAITING_COOLDOWN', 'READY_TO_CONFIRM') ORDER BY createdAtEpochMs DESC")
    fun observeOpenRequests(): Flow<List<PendingUnlockRequestEntity>>

    @Query("SELECT * FROM pending_unlock_requests WHERE status IN ('WAITING_COOLDOWN', 'READY_TO_CONFIRM')")
    suspend fun getOpenRequestsOnce(): List<PendingUnlockRequestEntity>

    @Query("SELECT * FROM pending_unlock_requests WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PendingUnlockRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(request: PendingUnlockRequestEntity): Long

    @Query("UPDATE pending_unlock_requests SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: UnlockRequestStatus)
}

@Dao
interface DailyUsageSnapshotDao {
    @Query("SELECT * FROM daily_usage_snapshots ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentSnapshots(limit: Int): Flow<List<DailyUsageSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: DailyUsageSnapshotEntity)
}
