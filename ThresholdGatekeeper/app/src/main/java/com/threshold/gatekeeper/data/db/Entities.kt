package com.threshold.gatekeeper.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.threshold.gatekeeper.domain.LoosenActionType
import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import com.threshold.gatekeeper.domain.VerdictType

@Entity(tableName = "threshold_rules")
data class ThresholdRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val packageNames: List<String>,
    val isSharedPool: Boolean,
    val dailyLimitMinutes: Int,
    val scheduleType: ScheduleType = ScheduleType.EVERY_DAY,
    val isEnabled: Boolean = true,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "check_in_logs")
data class CheckInLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val userReason: String,
    val verdict: VerdictType,
    val grantedMinutes: Int,
    val gatekeeperReply: String,
    val personalityUsed: Personality,
    val strictnessUsed: Int,
    val wasFaltuFlagged: Boolean,
    val timestampEpochMs: Long,
    val dateKey: String
)

@Entity(tableName = "active_passes_holds")
data class AppEnforcementStateEntity(
    @PrimaryKey val packageName: String,
    val stateType: VerdictType,
    val expiresAtEpochMs: Long,
    val reasonSummary: String,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeName: String,
    val blockedPackages: List<String>,
    val durationMinutes: Int,
    val startedAtEpochMs: Long,
    val endsAtEpochMs: Long,
    val pausedAtEpochMs: Long? = null,
    val totalPausedMs: Long = 0L,
    val isActive: Boolean = true,
    val endedEarly: Boolean = false
)

@Entity(tableName = "pending_unlock_requests")
data class PendingUnlockRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val actionType: LoosenActionType,
    val targetId: String,
    val targetLabel: String,
    val payloadJson: String,
    val createdAtEpochMs: Long,
    val unlocksAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val status: UnlockRequestStatus = UnlockRequestStatus.WAITING_COOLDOWN
)

@Entity(tableName = "daily_usage_snapshots")
data class DailyUsageSnapshotEntity(
    @PrimaryKey val dateKey: String,
    val totalScreenMinutes: Int,
    val thresholdBudgetMinutes: Int,
    val checkInsCount: Int,
    val passesCount: Int,
    val holdsCount: Int,
    val metGoal: Boolean
)
