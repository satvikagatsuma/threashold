package com.threshold.gatekeeper.data.repo

import com.threshold.gatekeeper.data.db.AppEnforcementStateEntity
import com.threshold.gatekeeper.data.db.CheckInLogEntity
import com.threshold.gatekeeper.data.db.DailyUsageSnapshotEntity
import com.threshold.gatekeeper.data.db.FocusSessionEntity
import com.threshold.gatekeeper.data.db.PendingUnlockRequestEntity
import com.threshold.gatekeeper.data.db.ThresholdDatabase
import com.threshold.gatekeeper.data.db.ThresholdRuleEntity
import com.threshold.gatekeeper.data.prefs.UserPreferencesRepository
import com.threshold.gatekeeper.domain.LoosenActionType
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import com.threshold.gatekeeper.domain.VerdictType
import com.threshold.gatekeeper.engine.AntiBypassManager
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ThresholdRepository(
    private val db: ThresholdDatabase,
    private val prefs: UserPreferencesRepository,
    private val antiBypassManager: AntiBypassManager
) {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayKey(): String = LocalDate.now().format(dateFormatter)

    val rulesFlow: Flow<List<ThresholdRuleEntity>> = db.ruleDao().observeActiveRules()
    val logsFlow: Flow<List<CheckInLogEntity>> = db.checkInLogDao().observeAllLogs()
    val activeSessionFlow: Flow<FocusSessionEntity?> = db.focusSessionDao().observeActiveSession()
    val openUnlockRequestsFlow: Flow<List<PendingUnlockRequestEntity>> = db.pendingUnlockDao().observeOpenRequests()
    val snapshotsFlow: Flow<List<DailyUsageSnapshotEntity>> = db.dailySnapshotDao().observeRecentSnapshots(365)

    // Tightening action: executes immediately with zero delay
    suspend fun addRule(
        name: String,
        packageNames: List<String>,
        dailyLimitMinutes: Int,
        scheduleType: ScheduleType
    ): Long {
        val cleanPackages = packageNames.distinct()
        return db.ruleDao().insert(
            ThresholdRuleEntity(
                name = name.trim().ifBlank { "App Limit" },
                packageNames = cleanPackages,
                isSharedPool = cleanPackages.size > 1,
                dailyLimitMinutes = dailyLimitMinutes.coerceIn(5, 720),
                scheduleType = scheduleType
            )
        )
    }

    // Tightening if lowering limit; loosening (cooldown) if raising limit
    suspend fun requestOrApplyLimitChange(
        rule: ThresholdRuleEntity,
        newLimitMinutes: Int
    ): PendingUnlockRequestEntity? {
        val clamped = newLimitMinutes.coerceIn(5, 720)
        return if (antiBypassManager.isLimitChangeTightening(rule.dailyLimitMinutes, clamped)) {
            db.ruleDao().update(rule.copy(dailyLimitMinutes = clamped))
            null
        } else {
            val cooldown = prefs.getSettingsOnce().antiBypassCooldownMinutes
            val req = antiBypassManager.createLoosenRequest(
                actionType = LoosenActionType.INCREASE_LIMIT,
                targetId = rule.id.toString(),
                targetLabel = "Raise '${rule.name}' limit to ${clamped}m",
                payloadJson = clamped.toString(),
                cooldownMinutes = cooldown
            )
            val id = db.pendingUnlockDao().insert(req)
            req.copy(id = id)
        }
    }

    suspend fun requestDeleteRule(rule: ThresholdRuleEntity): PendingUnlockRequestEntity {
        val cooldown = prefs.getSettingsOnce().antiBypassCooldownMinutes
        val req = antiBypassManager.createLoosenRequest(
            actionType = LoosenActionType.DELETE_RULE,
            targetId = rule.id.toString(),
            targetLabel = "Delete '${rule.name}' threshold",
            payloadJson = rule.id.toString(),
            cooldownMinutes = cooldown
        )
        val id = db.pendingUnlockDao().insert(req)
        return req.copy(id = id)
    }

    suspend fun requestStrictnessChange(newLevel: Int): PendingUnlockRequestEntity? {
        val current = prefs.getSettingsOnce().strictness
        val clamped = newLevel.coerceIn(1, 5)
        return if (antiBypassManager.isStrictnessTightening(current, clamped)) {
            prefs.setStrictness(clamped)
            null
        } else {
            val cooldown = prefs.getSettingsOnce().antiBypassCooldownMinutes
            val req = antiBypassManager.createLoosenRequest(
                actionType = LoosenActionType.LOWER_STRICTNESS,
                targetId = "strictness",
                targetLabel = "Lower strictness to $clamped of 5",
                payloadJson = clamped.toString(),
                cooldownMinutes = cooldown
            )
            val id = db.pendingUnlockDao().insert(req)
            req.copy(id = id)
        }
    }

    suspend fun startFocusSession(
        modeName: String,
        blockedPackages: List<String>,
        durationMinutes: Int
    ): Long {
        val now = System.currentTimeMillis()
        val endsAt = now + durationMinutes.coerceIn(5, 480) * 60_000L
        db.focusSessionDao().getActiveSessionOnce()?.let { existing ->
            db.focusSessionDao().markFinished(existing.id, endedEarly = false)
        }
        return db.focusSessionDao().insert(
            FocusSessionEntity(
                modeName = modeName,
                blockedPackages = blockedPackages.distinct(),
                durationMinutes = durationMinutes,
                startedAtEpochMs = now,
                endsAtEpochMs = endsAt,
                isActive = true
            )
        )
    }

    suspend fun togglePauseSession(session: FocusSessionEntity) {
        val now = System.currentTimeMillis()
        if (session.pausedAtEpochMs == null) {
            db.focusSessionDao().update(session.copy(pausedAtEpochMs = now))
        } else {
            val pausedDelta = (now - session.pausedAtEpochMs).coerceAtLeast(0L)
            db.focusSessionDao().update(
                session.copy(
                    pausedAtEpochMs = null,
                    totalPausedMs = session.totalPausedMs + pausedDelta,
                    endsAtEpochMs = session.endsAtEpochMs + pausedDelta
                )
            )
        }
    }

    suspend fun requestEndSessionEarly(session: FocusSessionEntity): PendingUnlockRequestEntity {
        val cooldown = prefs.getSettingsOnce().antiBypassCooldownMinutes
        val req = antiBypassManager.createLoosenRequest(
            actionType = LoosenActionType.END_SESSION_EARLY,
            targetId = session.id.toString(),
            targetLabel = "End '${session.modeName}' session early",
            payloadJson = session.id.toString(),
            cooldownMinutes = cooldown
        )
        val id = db.pendingUnlockDao().insert(req)
        return req.copy(id = id)
    }

    suspend fun confirmUnlockRequest(requestId: Long): Boolean {
        val req = db.pendingUnlockDao().getById(requestId) ?: return false
        val now = System.currentTimeMillis()
        if (!antiBypassManager.canExecute(req, now)) {
            val updated = antiBypassManager.evaluateStatus(req, now)
            if (updated != req.status) {
                db.pendingUnlockDao().updateStatus(req.id, updated)
            }
            return false
        }

        when (req.actionType) {
            LoosenActionType.DELETE_RULE -> {
                req.targetId.toLongOrNull()?.let { db.ruleDao().deleteById(it) }
            }
            LoosenActionType.INCREASE_LIMIT -> {
                val ruleId = req.targetId.toLongOrNull()
                val newLimit = req.payloadJson.toIntOrNull()
                if (ruleId != null && newLimit != null) {
                    db.ruleDao().getById(ruleId)?.let { rule ->
                        db.ruleDao().update(rule.copy(dailyLimitMinutes = newLimit))
                    }
                }
            }
            LoosenActionType.END_SESSION_EARLY -> {
                req.targetId.toLongOrNull()?.let { id ->
                    db.focusSessionDao().markFinished(id, endedEarly = true)
                }
            }
            LoosenActionType.LOWER_STRICTNESS -> {
                req.payloadJson.toIntOrNull()?.let { prefs.setStrictness(it) }
            }
            LoosenActionType.DISABLE_SHIELD -> {
                prefs.setSettingsShieldEnabled(false)
            }
            else -> Unit
        }
        db.pendingUnlockDao().updateStatus(req.id, UnlockRequestStatus.EXECUTED)
        return true
    }

    suspend fun cancelUnlockRequest(requestId: Long) {
        db.pendingUnlockDao().updateStatus(requestId, UnlockRequestStatus.CANCELLED)
    }

    suspend fun refreshPendingUnlockStatuses() {
        val now = System.currentTimeMillis()
        val open = db.pendingUnlockDao().getOpenRequestsOnce()
        for (req in open) {
            val next = antiBypassManager.evaluateStatus(req, now)
            if (next != req.status) {
                db.pendingUnlockDao().updateStatus(req.id, next)
            }
        }
    }

    suspend fun recordCheckIn(
        log: CheckInLogEntity,
        expiresAtEpochMs: Long
    ) {
        db.checkInLogDao().insert(log)
        db.enforcementStateDao().upsert(
            AppEnforcementStateEntity(
                packageName = log.packageName,
                stateType = log.verdict,
                expiresAtEpochMs = expiresAtEpochMs,
                reasonSummary = log.userReason.take(120),
                updatedAtEpochMs = log.timestampEpochMs
            )
        )
    }

    suspend fun upsertDailySnapshot(
        totalScreenMinutes: Int,
        thresholdBudgetMinutes: Int
    ) {
        val key = todayKey()
        val todayLogs = db.checkInLogDao().getLogsForDate(key)
        val passes = todayLogs.count { it.verdict == VerdictType.PASS }
        val holds = todayLogs.count { it.verdict == VerdictType.HOLD }
        db.dailySnapshotDao().upsert(
            DailyUsageSnapshotEntity(
                dateKey = key,
                totalScreenMinutes = totalScreenMinutes,
                thresholdBudgetMinutes = thresholdBudgetMinutes.coerceAtLeast(1),
                checkInsCount = todayLogs.size,
                passesCount = passes,
                holdsCount = holds,
                metGoal = thresholdBudgetMinutes == 0 || totalScreenMinutes <= thresholdBudgetMinutes
            )
        )
    }

    suspend fun pruneExpiredStates() {
        val now = System.currentTimeMillis()
        db.enforcementStateDao().pruneExpired(now)
        val activeSession = db.focusSessionDao().getActiveSessionOnce()
        if (activeSession != null && activeSession.pausedAtEpochMs == null && now >= activeSession.endsAtEpochMs) {
            db.focusSessionDao().markFinished(activeSession.id, endedEarly = false)
        }
        refreshPendingUnlockStatuses()
    }
}
