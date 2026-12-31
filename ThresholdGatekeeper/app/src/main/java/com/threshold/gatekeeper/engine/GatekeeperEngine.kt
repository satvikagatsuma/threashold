package com.threshold.gatekeeper.engine

import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.VerdictType
import java.util.Locale
import kotlin.math.abs

data class GatekeeperInput(
    val reasonText: String,
    val appName: String,
    val packageName: String,
    val minutesUsedToday: Int,
    val dailyLimitMinutes: Int,
    val currentHour: Int,
    val passesGrantedToday: Int,
    val personality: Personality,
    val strictness: Int,
    val customInstructions: String = "",
    val allowSwearing: Boolean = false,
    val gatekeeperName: String = "May",
    val previousReasonsToday: List<String> = emptyList(),
    val nowEpochMs: Long = System.currentTimeMillis()
)

data class GatekeeperDecision(
    val verdict: VerdictType,
    val durationMinutes: Int,
    val reply: String,
    val wasFaltuFlagged: Boolean,
    val score: Int,
    val expiresAtEpochMs: Long,
    val reasonCategory: String
)

/**
 * Deterministic, 100% offline, zero-API-key AI Gatekeeper engine.
 * Preserves an unmistakable AI-observer voice across all 8 personalities while
 * catching faltu / low-effort / time-wasting check-ins and enforcing strictness.
 */
class GatekeeperEngine {

    private var rotationCursor = 0

    private val durationRegex = Regex(
        "\\b(\\d{1,2})\\s*(?:m|min|mins|minute|minutes)\\b",
        RegexOption.IGNORE_CASE
    )

    private val singleWordFaltu = setOf(
        "ok", "okay", "k", "kk", "pls", "plz", "please", "yes", "ya", "yep",
        "hi", "hey", "yo", "bro", "bruh", "hmm", "hm", "idk", "dunno", "lol",
        "lmao", "lmfao", "rofl", "nothing", "nothin", "bored", "boredom",
        "scroll", "scrolling", "timepass", "faltu", "bakwas", "reels", "shorts",
        "memes", "meme", "just", "open", "unlock", "whatever", "chill", "vibe",
        "vibes", "random", "stuff", "things", "idkman", "pass", "now", "test",
        "asdf", "qwerty", "aaa", "zzz", "nah", "nope", "meh", "uff", "ugh"
    )

    private val faltuPhrases = listOf(
        "just scrolling", "just scroll", "killing time", "kill time", "passing time",
        "pass time", "nothing much", "just bored", "watch reels", "watching reels",
        "watch shorts", "check memes", "faltu timepass", "just timepass",
        "just checking", "no reason", "mindless scroll", "doom scroll", "doomscroll",
        "waste time", "wasting time", "idk just", "feel like it", "just wanna",
        "want to scroll", "nothing really", "just looking", "for fun", "bored af",
        "just opening", "open it", "let me in", "give me pass", "give pass"
    )

    private val meaningfulKeywords = mapOf(
        "wedding" to 38, "funeral" to 45, "hospital" to 50, "emergency" to 55,
        "urgent" to 40, "doctor" to 42, "medicine" to 38, "family" to 32,
        "sister" to 30, "brother" to 30, "mom" to 32, "mother" to 32,
        "dad" to 32, "father" to 32, "wife" to 30, "husband" to 30,
        "partner" to 28, "milestone" to 34, "graduation" to 34, "birthday" to 26,
        "bank" to 38, "otp" to 42, "verification" to 38, "2fa" to 42,
        "invoice" to 34, "payment" to 32, "bill" to 30, "work" to 28,
        "client" to 34, "boss" to 34, "manager" to 30, "meeting" to 34,
        "deadline" to 38, "project" to 28, "deliverable" to 32, "interview" to 38,
        "delivery" to 30, "order" to 24, "package" to 24, "ticket" to 32,
        "boarding" to 40, "flight" to 38, "train" to 34, "cab" to 32,
        "uber" to 30, "address" to 30, "directions" to 32, "location" to 28,
        "reply" to 24, "message" to 22, "dm" to 18, "respond" to 24,
        "study" to 26, "research" to 26, "assignment" to 30, "exam" to 34,
        "recipe" to 22, "tutorial" to 20, "photos" to 18, "upload" to 22,
        "post" to 16, "schedule" to 26, "appointment" to 34, "confirm" to 24,
        "call" to 30, "email" to 26
    )

    private val distractionKeywords = mapOf(
        "scroll" to -35, "scrolling" to -35, "feed" to -28, "explore" to -26,
        "fyp" to -32, "reels" to -36, "shorts" to -36, "memes" to -30,
        "bored" to -34, "procrastinate" to -36, "procrastinating" to -36,
        "distract" to -32, "timepass" to -40, "faltu" to -45, "bakwas" to -45,
        "binge" to -34, "gossip" to -26, "drama" to -26, "stalk" to -34,
        "habit" to -28, "autopilot" to -32, "mindless" to -36, "refresh" to -24,
        "lurk" to -28, "random" to -24
    )

    private val sensitiveSeriousTopics = listOf(
        "funeral", "hospital", "emergency", "doctor", "sick", "accident",
        "grief", "death", "crisis", "anxiety", "therapy", "wedding", "family"
    )

    fun evaluate(input: GatekeeperInput): GatekeeperDecision {
        val strictness = input.strictness.coerceIn(1, 5)
        val cleaned = input.reasonText.trim()
        val lower = cleaned.lowercase(Locale.US)
        val tokens = lower.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }

        val requestedMinutes = parseRequestedMinutes(lower)
        val maxPassMinutes = maxPassForStrictness(strictness)
        val holdMinutes = holdMinutesForStrictness(strictness)

        val isSerious = sensitiveSeriousTopics.any { lower.contains(it) }
        val allowSpicy = input.allowSwearing && !isSerious

        // 1. Faltu / Low-effort / Repeated-weak-excuse detection
        val isRepeatedWeak = input.previousReasonsToday.any { prev ->
            prev.trim().equals(cleaned, ignoreCase = true) && tokens.size <= 4
        }
        if (isFaltuInput(cleaned, lower, tokens) || isRepeatedWeak) {
            val reply = selectTemplate(
                bank = faltuReplies(input.personality, input.appName, holdMinutes, allowSpicy, isRepeatedWeak),
                seed = stableSeed(input, "FALTU")
            )
            return GatekeeperDecision(
                verdict = VerdictType.HOLD,
                durationMinutes = holdMinutes,
                reply = reply,
                wasFaltuFlagged = true,
                score = -50,
                expiresAtEpochMs = input.nowEpochMs + holdMinutes * 60_000L,
                reasonCategory = "FALTU_INPUT"
            )
        }

        // 2. Score intent
        var score = 0
        var hasUrgentOrMeaningful = false
        for (token in tokens) {
            meaningfulKeywords[token]?.let { pts ->
                score += pts
                if (pts >= 28) hasUrgentOrMeaningful = true
            }
            distractionKeywords[token]?.let { pts ->
                score += pts
            }
        }

        // Specificity bonus: clear multi-word context with concrete intent
        if (tokens.size >= 5 && score > 0) {
            score += 10
        } else if (tokens.size <= 2 && score < 30) {
            score -= 12
        }

        // 3. Apply custom instructions (keyword boosts, bans, tone overrides)
        val customAdjustment = evaluateCustomInstructions(lower, input.customInstructions)
        score += customAdjustment.scoreDelta
        if (customAdjustment.forceHold) {
            val reply = selectTemplate(
                bank = standardHoldReplies(input.personality, input.appName, holdMinutes, allowSpicy, customAdjustment.note),
                seed = stableSeed(input, "CUSTOM_HOLD")
            )
            return GatekeeperDecision(
                verdict = VerdictType.HOLD,
                durationMinutes = holdMinutes,
                reply = reply,
                wasFaltuFlagged = false,
                score = score - 40,
                expiresAtEpochMs = input.nowEpochMs + holdMinutes * 60_000L,
                reasonCategory = "CUSTOM_RULE_BLOCK"
            )
        }

        // 4. Late-night penalty (23:00 - 05:00)
        val isLateNight = input.currentHour >= 23 || input.currentHour < 5
        if (isLateNight) {
            score -= 35
        }

        // 5. Pass-fatigue & overage penalties
        val passPenalty = input.passesGrantedToday * 18
        score -= passPenalty

        val overageMinutes = (input.minutesUsedToday - input.dailyLimitMinutes).coerceAtLeast(0)
        if (overageMinutes >= 20) {
            score -= 14
        }

        val dailyPassCap = when (strictness) {
            1 -> 6
            2 -> 4
            3 -> 3
            4 -> 2
            else -> 1
        }
        val exceededPassCap = input.passesGrantedToday >= dailyPassCap && !lower.contains("emergency")

        val requiredThreshold = when (strictness) {
            1 -> -5
            2 -> 10
            3 -> 22
            4 -> 36
            else -> 50
        }

        val approved = score >= requiredThreshold && !exceededPassCap && !(isLateNight && strictness >= 3 && !hasUrgentOrMeaningful)

        return if (approved) {
            val granted = (requestedMinutes ?: defaultPassForStrictness(strictness))
                .coerceIn(1, maxPassMinutes)
            val reply = selectTemplate(
                bank = passReplies(input.personality, input.appName, granted, customAdjustment.note),
                seed = stableSeed(input, "PASS")
            )
            GatekeeperDecision(
                verdict = VerdictType.PASS,
                durationMinutes = granted,
                reply = reply,
                wasFaltuFlagged = false,
                score = score,
                expiresAtEpochMs = input.nowEpochMs + granted * 60_000L,
                reasonCategory = "APPROVED_INTENT"
            )
        } else if (isLateNight) {
            val reply = selectTemplate(
                bank = lateNightHoldReplies(input.personality, input.appName, holdMinutes, allowSpicy),
                seed = stableSeed(input, "NIGHT")
            )
            GatekeeperDecision(
                verdict = VerdictType.HOLD,
                durationMinutes = holdMinutes,
                reply = reply,
                wasFaltuFlagged = false,
                score = score,
                expiresAtEpochMs = input.nowEpochMs + holdMinutes * 60_000L,
                reasonCategory = "LATE_NIGHT_GUARD"
            )
        } else {
            val extraNote = when {
                exceededPassCap -> "Daily pass cap (${dailyPassCap}) already reached."
                customAdjustment.note.isNotBlank() -> customAdjustment.note
                else -> ""
            }
            val reply = selectTemplate(
                bank = standardHoldReplies(input.personality, input.appName, holdMinutes, allowSpicy, extraNote),
                seed = stableSeed(input, "HOLD")
            )
            GatekeeperDecision(
                verdict = VerdictType.HOLD,
                durationMinutes = holdMinutes,
                reply = reply,
                wasFaltuFlagged = false,
                score = score,
                expiresAtEpochMs = input.nowEpochMs + holdMinutes * 60_000L,
                reasonCategory = if (exceededPassCap) "PASS_CAP_REACHED" else "INSUFFICIENT_INTENT"
            )
        }
    }

    private fun parseRequestedMinutes(lower: String): Int? {
        if (lower.contains("half an hour") || lower.contains("half hour")) return 30
        val match = durationRegex.find(lower) ?: return null
        return match.groupValues.getOrNull(1)?.toIntOrNull()
    }

    private fun isFaltuInput(cleaned: String, lower: String, tokens: List<String>): Boolean {
        if (cleaned.length < 3 || tokens.isEmpty()) return true
        if (tokens.size == 1 && tokens.first() in singleWordFaltu) return true
        if (tokens.all { it in singleWordFaltu }) return true
        if (faltuPhrases.any { lower.contains(it) }) return true

        // Detect keyboard mash / repeated character spam (e.g., "aaaaaa", "asdfghjkl")
        if (Regex("(.)\\1{3,}").containsMatchIn(lower)) return true
        val mashPatterns = listOf("asdf", "qwer", "zxcv", "hjkl", "uiop", "jkl;")
        if (mashPatterns.any { lower.contains(it) }) return true

        // Long single token without vowels is almost certainly gibberish
        if (tokens.size == 1 && tokens.first().length >= 5) {
            val vowels = tokens.first().count { it in "aeiouy" }
            if (vowels == 0) return true
        }
        return false
    }

    private data class CustomRuleResult(
        val scoreDelta: Int = 0,
        val forceHold: Boolean = false,
        val note: String = ""
    )

    private fun evaluateCustomInstructions(lowerReason: String, instructions: String): CustomRuleResult {
        val trimmed = instructions.trim().lowercase(Locale.US)
        if (trimmed.isBlank()) return CustomRuleResult()

        var delta = 0
        var forceHold = false
        var note = ""

        // Parse "never allow X" / "block X" / "no X"
        val blockRegex = Regex("(?:never allow|always block|block|no)\\s+([a-z0-9]{3,20})")
        for (match in blockRegex.findAll(trimmed)) {
            val word = match.groupValues[1]
            if (lowerReason.contains(word)) {
                forceHold = true
                note = "Your custom AI directive blocks '$word'."
            }
        }

        // Parse "allow X" / "prioritize X" / "permit X"
        val allowRegex = Regex("(?:always allow|allow|prioritize|permit)\\s+([a-z0-9]{3,20})")
        for (match in allowRegex.findAll(trimmed)) {
            val word = match.groupValues[1]
            if (lowerReason.contains(word)) {
                delta += 28
                note = "Matches your custom AI rule for '$word'."
            }
        }

        if (trimmed.contains("extra strict") || trimmed.contains("no mercy") || trimmed.contains("be ruthless")) {
            delta -= 15
        }
        if (trimmed.contains("be softer") || trimmed.contains("lenient")) {
            delta += 10
        }

        return CustomRuleResult(scoreDelta = delta, forceHold = forceHold, note = note)
    }

    private fun maxPassForStrictness(strictness: Int): Int = when (strictness) {
        1 -> 25
        2 -> 20
        3 -> 15
        4 -> 10
        else -> 5
    }

    private fun defaultPassForStrictness(strictness: Int): Int = when (strictness) {
        1 -> 15
        2 -> 12
        3 -> 10
        4 -> 7
        else -> 5
    }

    private fun holdMinutesForStrictness(strictness: Int): Int = when (strictness) {
        1 -> 5
        2 -> 10
        3 -> 15
        4 -> 20
        else -> 30
    }

    private fun stableSeed(input: GatekeeperInput, tag: String): Int {
        rotationCursor = (rotationCursor + 1) % 10_000
        return abs(
            (input.reasonText.hashCode() * 31 +
                input.appName.hashCode() * 17 +
                tag.hashCode() +
                rotationCursor)
        )
    }

    private fun selectTemplate(bank: List<String>, seed: Int): String {
        if (bank.isEmpty()) return "AI gatekeeper logged this check-in. Holding access."
        return bank[seed % bank.size]
    }

    private fun faltuReplies(
        personality: Personality,
        app: String,
        holdMin: Int,
        spicy: Boolean,
        repeated: Boolean
    ): List<String> {
        val repeatPrefix = if (repeated) "Repeated low-effort prompt logged. " else ""
        return when (personality) {
            Personality.GENTLE -> listOf(
                "${repeatPrefix}Is this really what you're doing with your precious time? My AI check shows an aimless impulse, so $app stays resting for ${holdMin}m.",
                "${repeatPrefix}My telemetry reads pure drift here—not a real need. Take a quiet breath; $app stays closed for $holdMin minutes.",
                "${repeatPrefix}As your AI gatekeeper, I can tell when you're reaching out of habit. Let's protect this window—${holdMin}m hold on $app."
            )
            Personality.BLUNT -> buildList {
                add("${repeatPrefix}Is this really what you're doing with your precious time? I'm an AI, not a wastebin—$app stays on hold for ${holdMin}m.")
                add("${repeatPrefix}Zero real intent detected in your input. I'm locking $app for $holdMin minutes. Go do something that actually counts.")
                if (spicy) {
                    add("${repeatPrefix}Is this really what you're doing with your precious time? Cut the bullshit excuse—$app is staying closed for ${holdMin}m.")
                }
            }
            Personality.PLAYFUL -> listOf(
                "${repeatPrefix}Is this really what you're doing with your precious time? Nice try, human—my AI radar caught that faltu excuse in 0.2ms. $app is grounded for ${holdMin}m.",
                "${repeatPrefix}Beep boop—low-effort timepass detected! I'm an AI built to guard your focus, not fund endless scrolling. $app stays tucked away for ${holdMin}m."
            )
            Personality.WITTY -> buildList {
                add("${repeatPrefix}Is this really what you're doing with your precious time? I'm an AI, not a wastebin—$app stays on hold for ${holdMin}m.")
                add("${repeatPrefix}My neural heuristics rate that excuse 0 out of 10 for urgency. $app remains sealed for $holdMin minutes while you reclaim your afternoon.")
                if (spicy) {
                    add("${repeatPrefix}Is this really what you're doing with your precious time? That's a damn weak pitch to an AI gatekeeper—$app stays closed for ${holdMin}m.")
                }
            }
            Personality.ENCOURAGING -> listOf(
                "${repeatPrefix}Is this really what you're doing with your precious time? You set up an AI guard because your focus matters—let's keep your streak alive with a ${holdMin}m hold on $app.",
                "${repeatPrefix}My check-in log shows autopilot, not purpose. You've got better things waiting—I'll hold $app closed for ${holdMin}m so you stay in control."
            )
            Personality.REFLECTIVE -> listOf(
                "${repeatPrefix}Is this really what you're doing with your precious time? Pause and look at the prompt you just typed. As your AI mirror, I'm holding $app for $holdMin minutes.",
                "${repeatPrefix}My attention audit flags empty filler. Notice the urge without obeying it—$app stays closed for ${holdMin}m."
            )
            Personality.SCEPTICAL -> listOf(
                "${repeatPrefix}Is this really what you're doing with your precious time? That input contains zero verifiable purpose. AI verdict: $app stays locked for ${holdMin}m.",
                "${repeatPrefix}Unconvincing. My offline audit classifies that as pure timepass, not a real task. Holding $app for $holdMin minutes."
            )
            Personality.CONCISE -> listOf(
                "${repeatPrefix}AI audit: faltu input. Is this really what you're doing with your precious time? Hold ${holdMin}m.",
                "${repeatPrefix}AI verdict: low-effort timepass rejected. $app locked for ${holdMin}m."
            )
        }
    }

    private fun passReplies(
        personality: Personality,
        app: String,
        passMin: Int,
        customNote: String
    ): List<String> {
        val suffix = if (customNote.isNotBlank()) " $customNote" else ""
        return when (personality) {
            Personality.GENTLE -> listOf(
                "AI log confirms a real purpose. Take $passMin minutes in $app, then close it gently.$suffix",
                "Intent verified by my offline check. I've opened a calm ${passMin}-minute window for $app.$suffix"
            )
            Personality.BLUNT -> listOf(
                "AI check passed. You have $passMin minutes in $app—get in, do it, get out.$suffix",
                "Valid reason logged. $passMin minutes granted on $app. Don't drift into the feed.$suffix"
            )
            Personality.PLAYFUL -> listOf(
                "Okay, human—my AI circuits approve this mission. $passMin minutes on the clock for $app!$suffix",
                "Green light from your offline AI guard. Enjoy your $passMin minutes in $app, and dodge the algorithm.$suffix"
            )
            Personality.WITTY -> listOf(
                "A surprisingly coherent reason. My AI ledger grants $passMin minutes of $app—spend them wisely.$suffix",
                "Verified intent detected; rare and admirable. Unlocking $app for $passMin minutes.$suffix"
            )
            Personality.ENCOURAGING -> listOf(
                "Clear, intentional check-in logged. Take $passMin minutes in $app—you're staying mindful.$suffix",
                "AI check approves. Handle this in $passMin minutes and step right back into your day.$suffix"
            )
            Personality.REFLECTIVE -> listOf(
                "Your intention reads clearly in my AI log. Opening $app for $passMin minutes—notice when the task ends.$suffix",
                "Purpose verified. Here are $passMin deliberate minutes in $app before the gate closes again.$suffix"
            )
            Personality.SCEPTICAL -> listOf(
                "AI audit reluctantly verifies sufficient cause. $passMin minutes in $app—timer is running.$suffix",
                "Acceptable evidence logged. Granting a bounded ${passMin}-minute pass for $app.$suffix"
            )
            Personality.CONCISE -> listOf(
                "AI check: PASS. $passMin min granted for $app.$suffix",
                "Intent verified. $app unlocked for ${passMin}m.$suffix"
            )
        }
    }

    private fun lateNightHoldReplies(
        personality: Personality,
        app: String,
        holdMin: Int,
        spicy: Boolean
    ): List<String> = when (personality) {
        Personality.GENTLE -> listOf(
            "My system clock shows late-night hours. Rest matters more than $app right now—holding for ${holdMin}m.",
            "AI night-guard is active. Let this wait until morning; $app stays closed for $holdMin minutes."
        )
        Personality.BLUNT -> buildList {
            add("System clock says it's late. Unless it's an actual emergency, $app stays closed for ${holdMin}m. Go to sleep.")
            if (spicy) add("It's late as hell and my AI clock doesn't negotiate with midnight scrolling. $app is locked for ${holdMin}m.")
        }
        Personality.PLAYFUL -> listOf(
            "My AI clock says it's way past midnight-scroll o'clock. $app is tucked into bed for ${holdMin}m."
        )
        Personality.WITTY -> listOf(
            "Nothing good happens in $app after 11 PM—my offline AI telemetry is 100% certain. Holding for ${holdMin}m."
        )
        Personality.ENCOURAGING -> listOf(
            "Protecting your sleep is a win. As your AI guard, I'm keeping $app closed for ${holdMin}m tonight."
        )
        Personality.REFLECTIVE -> listOf(
            "Late-hour check-in logged. Ask whether $app is genuinely needed before morning—holding for ${holdMin}m."
        )
        Personality.SCEPTICAL -> listOf(
            "Late-night request lacks emergency proof. AI night policy enforces a ${holdMin}m hold on $app."
        )
        Personality.CONCISE -> listOf(
            "AI night-guard active. Non-urgent request denied. $app on hold ${holdMin}m."
        )
    }

    private fun standardHoldReplies(
        personality: Personality,
        app: String,
        holdMin: Int,
        spicy: Boolean,
        extraNote: String
    ): List<String> {
        val noteSuffix = if (extraNote.isNotBlank()) " $extraNote" else ""
        return when (personality) {
            Personality.GENTLE -> listOf(
                "My AI check doesn't see an urgent need right now. Let's keep $app closed for $holdMin minutes.$noteSuffix",
                "You've already met your threshold for $app. Holding access for ${holdMin}m to protect your quiet time.$noteSuffix"
            )
            Personality.BLUNT -> buildList {
                add("AI audit denied. That reason isn't strong enough to break your $app limit. Hold: ${holdMin}m.$noteSuffix")
                if (spicy) add("Nope—my AI filter isn't buying that weak excuse. $app stays damn well closed for ${holdMin}m.$noteSuffix")
            }
            Personality.PLAYFUL -> listOf(
                "My AI gatekeeper says not today! Your threshold is doing its job—$app stays in timeout for ${holdMin}m.$noteSuffix"
            )
            Personality.WITTY -> listOf(
                "Interesting argument, insufficient evidence. My AI ledger keeps $app closed for $holdMin minutes.$noteSuffix"
            )
            Personality.ENCOURAGING -> listOf(
                "Holding the line is how habits change. I'm keeping $app paused for ${holdMin}m so your future self wins.$noteSuffix"
            )
            Personality.REFLECTIVE -> listOf(
                "Your threshold was set in a clearer moment. My AI log holds $app for ${holdMin}m so you can honor it.$noteSuffix"
            )
            Personality.SCEPTICAL -> listOf(
                "Insufficient justification under current strictness. AI enforcement holds $app for $holdMin minutes.$noteSuffix"
            )
            Personality.CONCISE -> listOf(
                "AI audit: HOLD ${holdMin}m. $app remains closed.$noteSuffix"
            )
        }
    }
}
