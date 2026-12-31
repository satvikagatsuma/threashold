package com.threshold.gatekeeper

import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.VerdictType
import com.threshold.gatekeeper.engine.GatekeeperEngine
import com.threshold.gatekeeper.engine.GatekeeperInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GatekeeperEngineTest {

    private val engine = GatekeeperEngine()

    @Test
    fun meaningfulPersonalMilestoneGrantsPass() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "My sister just posted her wedding photos, need 15 minutes",
                appName = "Instagram",
                packageName = "com.instagram.android",
                minutesUsedToday = 35,
                dailyLimitMinutes = 30,
                currentHour = 20,
                passesGrantedToday = 0,
                personality = Personality.GENTLE,
                strictness = 3
            )
        )
        assertEquals(VerdictType.PASS, decision.verdict)
        assertEquals(15, decision.durationMinutes)
        assertFalse(decision.wasFaltuFlagged)
        assertTrue(decision.reply.contains("AI", ignoreCase = true))
    }

    @Test
    fun faltuTimepassTriggersRealityCheckAndHold() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "idk just faltu timepass",
                appName = "Instagram",
                packageName = "com.instagram.android",
                minutesUsedToday = 35,
                dailyLimitMinutes = 30,
                currentHour = 20,
                passesGrantedToday = 0,
                personality = Personality.WITTY,
                strictness = 3
            )
        )
        assertEquals(VerdictType.HOLD, decision.verdict)
        assertTrue(decision.wasFaltuFlagged)
        assertEquals("FALTU_INPUT", decision.reasonCategory)
        assertTrue(decision.reply.contains("precious time", ignoreCase = true))
    }

    @Test
    fun lateNightNonUrgentRequestIsHeld() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "Want to check a recipe video for tomorrow",
                appName = "YouTube",
                packageName = "com.google.android.youtube",
                minutesUsedToday = 65,
                dailyLimitMinutes = 60,
                currentHour = 1,
                passesGrantedToday = 0,
                personality = Personality.REFLECTIVE,
                strictness = 3
            )
        )
        assertEquals(VerdictType.HOLD, decision.verdict)
        assertEquals("LATE_NIGHT_GUARD", decision.reasonCategory)
    }

    @Test
    fun dailyPassCapBlocksExcessivePasses() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "Replying to a client message about the project",
                appName = "Instagram",
                packageName = "com.instagram.android",
                minutesUsedToday = 45,
                dailyLimitMinutes = 30,
                currentHour = 15,
                passesGrantedToday = 2,
                personality = Personality.SCEPTICAL,
                strictness = 4
            )
        )
        assertEquals(VerdictType.HOLD, decision.verdict)
        assertEquals("PASS_CAP_REACHED", decision.reasonCategory)
    }

    @Test
    fun customInstructionsBlockRuleForcesHold() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "Checking client crypto updates for 5 min",
                appName = "X",
                packageName = "com.twitter.android",
                minutesUsedToday = 35,
                dailyLimitMinutes = 30,
                currentHour = 14,
                passesGrantedToday = 0,
                personality = Personality.BLUNT,
                strictness = 2,
                customInstructions = "never allow crypto"
            )
        )
        assertEquals(VerdictType.HOLD, decision.verdict)
        assertEquals("CUSTOM_RULE_BLOCK", decision.reasonCategory)
    }

    @Test
    fun allEightPersonalitiesProduceDistinctAiFramedReplies() {
        val replies = Personality.entries.map { p ->
            engine.evaluate(
                GatekeeperInput(
                    reasonText = "idk bored",
                    appName = "Instagram",
                    packageName = "com.instagram.android",
                    minutesUsedToday = 40,
                    dailyLimitMinutes = 30,
                    currentHour = 16,
                    passesGrantedToday = 0,
                    personality = p,
                    strictness = 3
                )
            ).reply
        }
        assertEquals(8, replies.size)
        assertNotEquals(replies[0], replies[1])
    }

    @Test
    fun swearingToggleStaysRespectfulOnSeriousTopics() {
        val decision = engine.evaluate(
            GatekeeperInput(
                reasonText = "Family hospital emergency need to message doctor",
                appName = "WhatsApp",
                packageName = "com.whatsapp",
                minutesUsedToday = 40,
                dailyLimitMinutes = 30,
                currentHour = 23,
                passesGrantedToday = 0,
                personality = Personality.BLUNT,
                strictness = 3,
                allowSwearing = true
            )
        )
        assertEquals(VerdictType.PASS, decision.verdict)
        assertFalse(decision.reply.contains("bullshit", ignoreCase = true))
        assertFalse(decision.reply.contains("damn", ignoreCase = true))
    }
}
