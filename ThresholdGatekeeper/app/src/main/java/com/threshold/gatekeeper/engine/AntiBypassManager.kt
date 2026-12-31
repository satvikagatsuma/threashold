package com.threshold.gatekeeper.engine

import com.threshold.gatekeeper.data.db.PendingUnlockRequestEntity
import com.threshold.gatekeeper.domain.LoosenActionType
import com.threshold.gatekeeper.domain.UnlockRequestStatus

class AntiBypassManager(
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val CONFIRMATION_WINDOW_MS = 5 * 60_000L // 5-minute confirmation window
        val COOLDOWN_PRESETS_MINUTES = listOf(5, 15, 60, 1440)
    }

    /** Tightening executes immediately: lowering a daily time budget. */
    fun isLimitChangeTightening(currentLimitMinutes: Int, newLimitMinutes: Int): Boolean =
        newLimitMinutes <= currentLimitMinutes

    /** Tightening executes immediately: raising AI strictness. */
    fun isStrictnessTightening(currentStrictness: Int, newStrictness: Int): Boolean =
        newStrictness >= currentStrictness

    fun createLoosenRequest(
        actionType: LoosenActionType,
        targetId: String,
        targetLabel: String,
        payloadJson: String,
        cooldownMinutes: Int
    ): PendingUnlockRequestEntity {
        val now = nowProvider()
        val safeCooldownMin = cooldownMinutes.coerceIn(1, 1440)
        val unlocksAt = now + safeCooldownMin * 60_000L
        val expiresAt = unlocksAt + CONFIRMATION_WINDOW_MS
        return PendingUnlockRequestEntity(
            actionType = actionType,
            targetId = targetId,
            targetLabel = targetLabel,
            payloadJson = payloadJson,
            createdAtEpochMs = now,
            unlocksAtEpochMs = unlocksAt,
            expiresAtEpochMs = expiresAt,
            status = UnlockRequestStatus.WAITING_COOLDOWN
        )
    }

    fun evaluateStatus(
        request: PendingUnlockRequestEntity,
        nowEpochMs: Long = nowProvider()
    ): UnlockRequestStatus {
        if (request.status == UnlockRequestStatus.EXECUTED ||
            request.status == UnlockRequestStatus.CANCELLED ||
            request.status == UnlockRequestStatus.EXPIRED
        ) {
            return request.status
        }
        return when {
            nowEpochMs < request.unlocksAtEpochMs -> UnlockRequestStatus.WAITING_COOLDOWN
            nowEpochMs <= request.expiresAtEpochMs -> UnlockRequestStatus.READY_TO_CONFIRM
            else -> UnlockRequestStatus.EXPIRED
        }
    }

    fun canExecute(
        request: PendingUnlockRequestEntity,
        nowEpochMs: Long = nowProvider()
    ): Boolean = evaluateStatus(request, nowEpochMs) == UnlockRequestStatus.READY_TO_CONFIRM

    fun remainingCooldownSeconds(
        request: PendingUnlockRequestEntity,
        nowEpochMs: Long = nowProvider()
    ): Long = ((request.unlocksAtEpochMs - nowEpochMs) / 1000L).coerceAtLeast(0L)

    fun remainingConfirmationSeconds(
        request: PendingUnlockRequestEntity,
        nowEpochMs: Long = nowProvider()
    ): Long = ((request.expiresAtEpochMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
}
