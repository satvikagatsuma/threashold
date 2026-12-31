package com.threshold.gatekeeper.domain

enum class ScheduleType(val displayLabel: String) {
    EVERY_DAY("Every day"),
    WEEKDAYS("Weekdays"),
    WEEKENDS("Weekends")
}

enum class VerdictType {
    PASS,
    HOLD
}

enum class Personality(val displayName: String, val tagline: String) {
    GENTLE("Gentle", "Calm, measured AI guidance"),
    BLUNT("Blunt", "Direct, no-excuses AI audit"),
    PLAYFUL("Playful", "Light, mischievous AI nudge"),
    WITTY("Witty", "Dry, razor-sharp AI observation"),
    ENCOURAGING("Encouraging", "Supportive, momentum-focused AI"),
    REFLECTIVE("Reflective", "Mindful, mirror-like AI inquiry"),
    SCEPTICAL("Sceptical", "Doubtful, evidence-seeking AI"),
    CONCISE("Concise", "Minimal, crisp AI telemetry")
}

enum class LoosenActionType(val label: String) {
    INCREASE_LIMIT("Increase daily limit"),
    DELETE_RULE("Delete threshold rule"),
    REMOVE_APP_FROM_POOL("Remove app from pool"),
    END_SESSION_EARLY("End focus session early"),
    LOWER_STRICTNESS("Lower AI strictness"),
    PAUSE_ENFORCEMENT("Pause enforcement"),
    DISABLE_SHIELD("Disable settings shield"),
    RESET_USAGE("Reset daily usage")
}

enum class UnlockRequestStatus {
    WAITING_COOLDOWN,
    READY_TO_CONFIRM,
    EXECUTED,
    CANCELLED,
    EXPIRED
}

enum class InsightsRange(val label: String, val days: Int) {
    WEEK("Week", 7),
    MONTH("Month", 30),
    YEAR("Year", 365)
}

data class UserSettings(
    val gatekeeperName: String = "May",
    val personality: Personality = Personality.REFLECTIVE,
    val strictness: Int = 3,
    val customInstructions: String = "",
    val allowSwearing: Boolean = false,
    val antiBypassCooldownMinutes: Int = 15,
    val settingsShieldEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class RuleUsageStatus(
    val ruleId: Long,
    val title: String,
    val packageNames: List<String>,
    val isSharedPool: Boolean,
    val dailyLimitMinutes: Int,
    val scheduleType: ScheduleType,
    val usedMinutesToday: Int,
    val reachedCount: Int,
    val totalAppsCount: Int,
    val isLimitReached: Boolean
)

data class ChatMessageUi(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val verdictCard: VerdictCardUi? = null
)

data class VerdictCardUi(
    val verdict: VerdictType,
    val appName: String,
    val packageName: String,
    val minutes: Int,
    val endsAtLabel: String,
    val expiresAtEpochMs: Long,
    val wasFaltu: Boolean
)
