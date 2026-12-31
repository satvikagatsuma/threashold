package com.threshold.gatekeeper

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.threshold.gatekeeper.data.db.CheckInLogEntity
import com.threshold.gatekeeper.domain.ChatMessageUi
import com.threshold.gatekeeper.domain.UserSettings
import com.threshold.gatekeeper.domain.VerdictCardUi
import com.threshold.gatekeeper.engine.GatekeeperInput
import com.threshold.gatekeeper.ui.screens.GatekeeperCheckInScreen
import com.threshold.gatekeeper.ui.theme.ThresholdTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class GatekeeperActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_USED_MINUTES = "extra_used_minutes"
        const val EXTRA_LIMIT_MINUTES = "extra_limit_minutes"
        const val EXTRA_IS_SHIELD_INTERCEPT = "extra_is_shield_intercept"
        const val EXTRA_IS_FOCUS_BLOCK = "extra_is_focus_block"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as ThresholdApp
        val targetPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "App"
        val usedMinutes = intent.getIntExtra(EXTRA_USED_MINUTES, 30)
        val limitMinutes = intent.getIntExtra(EXTRA_LIMIT_MINUTES, 30)
        val isShield = intent.getBooleanExtra(EXTRA_IS_SHIELD_INTERCEPT, false)
        val isFocusBlock = intent.getBooleanExtra(EXTRA_IS_FOCUS_BLOCK, false)
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)

        val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
            .withZone(ZoneId.systemDefault())
        val reachedTimeLabel = timeFormatter.format(Instant.now())

        setContent {
            ThresholdTheme {
                val scope = rememberCoroutineScope()
                var settings by remember { mutableStateOf(UserSettings()) }
                var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                val messages = remember { mutableStateListOf<ChatMessageUi>() }

                LaunchedEffect(Unit) {
                    settings = app.preferences.getSettingsOnce()
                    val openingPrompt = when {
                        isShield -> "AI Shield Alert: You navigated toward Threshold's uninstall or accessibility controls. Use an in-app Anti-Bypass cooldown if you truly intend to loosen protection."
                        isFocusBlock -> "AI Session Guard: $appName is paused during your active Focus Session. Why do you need to break focus right now?"
                        else -> "AI Check-In (${settings.personality.displayName} · ${settings.strictness}/5): You've reached your ${limitMinutes}m threshold on $appName (${usedMinutes}m today). What specifically do you need to open it for?"
                    }
                    messages.add(
                        ChatMessageUi(
                            id = UUID.randomUUID().toString(),
                            isFromUser = false,
                            text = openingPrompt,
                            timestampLabel = reachedTimeLabel
                        )
                    )
                }

                LaunchedEffect(Unit) {
                    while (isActive) {
                        nowEpochMs = System.currentTimeMillis()
                        delay(1000L)
                    }
                }

                GatekeeperCheckInScreen(
                    gatekeeperName = settings.gatekeeperName,
                    appName = appName,
                    thresholdReachedTimeLabel = reachedTimeLabel,
                    messages = messages,
                    nowEpochMs = nowEpochMs,
                    onSendMessage = { userText ->
                        val now = System.currentTimeMillis()
                        messages.add(
                            ChatMessageUi(
                                id = UUID.randomUUID().toString(),
                                isFromUser = true,
                                text = userText,
                                timestampLabel = timeFormatter.format(Instant.ofEpochMilli(now))
                            )
                        )

                        scope.launch {
                            val todayKey = app.repository.todayKey()
                            val passesToday = app.database.checkInLogDao().countPassesForDate(todayKey)
                            val recentReasons = app.database.checkInLogDao().getRecentReasonsForDate(todayKey)

                            val decision = app.gatekeeperEngine.evaluate(
                                GatekeeperInput(
                                    reasonText = userText,
                                    appName = appName,
                                    packageName = targetPackage,
                                    minutesUsedToday = usedMinutes,
                                    dailyLimitMinutes = limitMinutes,
                                    currentHour = LocalTime.now().hour,
                                    passesGrantedToday = passesToday,
                                    personality = settings.personality,
                                    strictness = settings.strictness,
                                    customInstructions = settings.customInstructions,
                                    allowSwearing = settings.allowSwearing,
                                    gatekeeperName = settings.gatekeeperName,
                                    previousReasonsToday = recentReasons,
                                    nowEpochMs = now
                                )
                            )

                            if (!isPreview && !isShield && targetPackage.isNotBlank()) {
                                app.repository.recordCheckIn(
                                    log = CheckInLogEntity(
                                        packageName = targetPackage,
                                        appName = appName,
                                        userReason = userText,
                                        verdict = decision.verdict,
                                        grantedMinutes = decision.durationMinutes,
                                        gatekeeperReply = decision.reply,
                                        personalityUsed = settings.personality,
                                        strictnessUsed = settings.strictness,
                                        wasFaltuFlagged = decision.wasFaltuFlagged,
                                        timestampEpochMs = now,
                                        dateKey = todayKey
                                    ),
                                    expiresAtEpochMs = decision.expiresAtEpochMs
                                )
                            }

                            val endsLabel = timeFormatter.format(Instant.ofEpochMilli(decision.expiresAtEpochMs))
                            messages.add(
                                ChatMessageUi(
                                    id = UUID.randomUUID().toString(),
                                    isFromUser = false,
                                    text = decision.reply,
                                    timestampLabel = timeFormatter.format(Instant.ofEpochMilli(now)),
                                    verdictCard = VerdictCardUi(
                                        verdict = decision.verdict,
                                        appName = appName,
                                        packageName = targetPackage,
                                        minutes = decision.durationMinutes,
                                        endsAtLabel = endsLabel,
                                        expiresAtEpochMs = decision.expiresAtEpochMs,
                                        wasFaltu = decision.wasFaltuFlagged
                                    )
                                )
                            )
                        }
                    },
                    onOpenApp = {
                        if (!isPreview && targetPackage.isNotBlank()) {
                            val launch = packageManager.getLaunchIntentForPackage(targetPackage)
                            if (launch != null) {
                                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                startActivity(launch)
                            }
                        }
                        finish()
                    },
                    onExitToHome = {
                        if (!isPreview) {
                            val home = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(home)
                        }
                        finish()
                    }
                )
            }
        }
    }
}
