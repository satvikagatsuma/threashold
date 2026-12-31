package com.threshold.gatekeeper

import com.threshold.gatekeeper.domain.LoosenActionType
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import com.threshold.gatekeeper.engine.AntiBypassManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiBypassManagerTest {

    @Test
    fun tighteningActionsAreImmediateAndLooseningRequiresCooldown() {
        val manager = AntiBypassManager { 1_000_000L }
        assertTrue(manager.isLimitChangeTightening(currentLimitMinutes = 60, newLimitMinutes = 30))
        assertFalse(manager.isLimitChangeTightening(currentLimitMinutes = 30, newLimitMinutes = 60))
        assertTrue(manager.isStrictnessTightening(currentStrictness = 3, newStrictness = 4))
        assertFalse(manager.isStrictnessTightening(currentStrictness = 3, newStrictness = 2))
    }

    @Test
    fun cooldownTransitionsToReadyAndAutoExpiresAfterFiveMinutes() {
        val baseTime = 1_000_000L
        val manager = AntiBypassManager { baseTime }
        val req = manager.createLoosenRequest(
            actionType = LoosenActionType.DELETE_RULE,
            targetId = "1",
            targetLabel = "Delete Instagram limit",
            payloadJson = "1",
            cooldownMinutes = 15
        )

        // During 15-minute cooldown
        assertEquals(UnlockRequestStatus.WAITING_COOLDOWN, manager.evaluateStatus(req, baseTime + 5 * 60_000L))
        assertFalse(manager.canExecute(req, baseTime + 14 * 60_000L))

        // Inside 5-minute confirmation window (15m .. 20m)
        val readyTime = baseTime + 16 * 60_000L
        assertEquals(UnlockRequestStatus.READY_TO_CONFIRM, manager.evaluateStatus(req, readyTime))
        assertTrue(manager.canExecute(req, readyTime))

        // After 5-minute confirmation window expires (> 20m)
        val expiredTime = baseTime + 21 * 60_000L
        assertEquals(UnlockRequestStatus.EXPIRED, manager.evaluateStatus(req, expiredTime))
        assertFalse(manager.canExecute(req, expiredTime))
    }
}
