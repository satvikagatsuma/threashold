package com.threshold.gatekeeper.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.threshold.gatekeeper.GatekeeperActivity
import com.threshold.gatekeeper.ThresholdApp
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.domain.VerdictType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

class AppMonitorService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastCheckedPackage: String = ""
    private var lastLaunchEpochMs: Long = 0L

    private val ignoredPackages = setOf(
        "com.threshold.gatekeeper",
        "com.android.systemui",
        "com.google.android.inputmethod.latin",
        "com.samsung.android.honeyboard",
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        "com.sec.android.app.launcher"
    )

    private val settingsPackages = setOf(
        "com.android.settings",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in ignoredPackages) return

        val now = System.currentTimeMillis()
        // Throttle repeated checks on the same window
        if (pkg == lastCheckedPackage && now - lastLaunchEpochMs < 1500L) return

        val app = application as? ThresholdApp ?: return

        // 1. Scoped Settings & Uninstall Shield (NEVER blocks unrelated settings)
        if (pkg in settingsPackages) {
            val root = rootInActiveWindow ?: return
            val isTargetingThreshold = isWindowTargetingThresholdBypass(root)
            if (isTargetingThreshold) {
                serviceScope.launch {
                    val settings = app.preferences.getSettingsOnce()
                    if (settings.settingsShieldEnabled) {
                        lastCheckedPackage = pkg
                        lastLaunchEpochMs = System.currentTimeMillis()
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        launchGatekeeperOverlay(
                            targetPackage = pkg,
                            appName = "Threshold Shield",
                            usedMinutes = 0,
                            limitMinutes = 0,
                            isShieldIntercept = true
                        )
                    }
                }
            }
            return
        }

        // 2. Only evaluate app-launch transitions for non-settings packages
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        lastCheckedPackage = pkg

        serviceScope.launch {
            evaluatePackageAccess(app, pkg)
        }
    }

    private suspend fun evaluatePackageAccess(app: ThresholdApp, packageName: String) {
        val now = System.currentTimeMillis()
        val db = app.database

        // A. Active Focus Session check
        val activeSession = db.focusSessionDao().getActiveSessionOnce()
        if (activeSession != null && activeSession.pausedAtEpochMs == null) {
            if (now < activeSession.endsAtEpochMs && packageName in activeSession.blockedPackages) {
                val appLabel = app.installedAppsProvider.getAppLabel(packageName)
                lastLaunchEpochMs = now
                launchGatekeeperOverlay(
                    targetPackage = packageName,
                    appName = appLabel,
                    usedMinutes = 0,
                    limitMinutes = activeSession.durationMinutes,
                    isShieldIntercept = false,
                    isFocusSessionBlock = true
                )
                return
            } else if (now >= activeSession.endsAtEpochMs) {
                db.focusSessionDao().markFinished(activeSession.id, endedEarly = false)
            }
        }

        // B. Active PASS or HOLD state check
        val state = db.enforcementStateDao().getState(packageName)
        if (state != null && now < state.expiresAtEpochMs) {
            if (state.stateType == VerdictType.PASS) {
                // User has an active approved pass — allow access
                return
            }
            if (state.stateType == VerdictType.HOLD) {
                val appLabel = app.installedAppsProvider.getAppLabel(packageName)
                lastLaunchEpochMs = now
                launchGatekeeperOverlay(
                    targetPackage = packageName,
                    appName = appLabel,
                    usedMinutes = app.usageTracker.getUsageMinutesForPackageToday(packageName),
                    limitMinutes = 0,
                    isShieldIntercept = false
                )
                return
            }
        }

        // C. Threshold Rule check
        val rules = db.ruleDao().getActiveRulesOnce()
        val matchingRules = rules.filter { rule ->
            packageName in rule.packageNames && isScheduleActiveToday(rule.scheduleType)
        }
        if (matchingRules.isEmpty()) return

        val usageMap = app.usageTracker.getTodayUsageMinutesByPackage()
        for (rule in matchingRules) {
            val usedMinutes = if (rule.isSharedPool) {
                rule.packageNames.sumOf { usageMap[it] ?: 0 }
            } else {
                usageMap[packageName] ?: 0
            }
            if (usedMinutes >= rule.dailyLimitMinutes) {
                val appLabel = app.installedAppsProvider.getAppLabel(packageName)
                lastLaunchEpochMs = now
                launchGatekeeperOverlay(
                    targetPackage = packageName,
                    appName = appLabel,
                    usedMinutes = usedMinutes,
                    limitMinutes = rule.dailyLimitMinutes,
                    isShieldIntercept = false
                )
                return
            }
        }
    }

    private fun isScheduleActiveToday(scheduleType: ScheduleType): Boolean {
        val day = LocalDate.now().dayOfWeek
        val isWeekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
        return when (scheduleType) {
            ScheduleType.EVERY_DAY -> true
            ScheduleType.WEEKDAYS -> !isWeekend
            ScheduleType.WEEKENDS -> isWeekend
        }
    }

    /**
     * Strictly scoped check: triggers ONLY if BOTH the Threshold app identity
     * AND a bypass action label (Uninstall / Force stop / Accessibility disable)
     * appear simultaneously in the active Settings window.
     */
    private fun isWindowTargetingThresholdBypass(root: AccessibilityNodeInfo): Boolean {
        val collectedText = StringBuilder()
        collectNodeText(root, collectedText, depth = 0)
        val screenText = collectedText.toString().lowercase()

        val mentionsThreshold = screenText.contains("threshold") ||
            screenText.contains("com.threshold.gatekeeper")
        if (!mentionsThreshold) return false

        val bypassKeywords = listOf(
            "uninstall",
            "force stop",
            "deactivate",
            "use threshold gatekeeper shield",
            "disable",
            "remove admin"
        )
        return bypassKeywords.any { screenText.contains(it) }
    }

    private fun collectNodeText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int) {
        if (node == null || depth > 12 || out.length > 4000) return
        node.text?.let { out.append(' ').append(it) }
        node.contentDescription?.let { out.append(' ').append(it) }
        for (i in 0 until node.childCount) {
            collectNodeText(node.getChild(i), out, depth + 1)
        }
    }

    private fun launchGatekeeperOverlay(
        targetPackage: String,
        appName: String,
        usedMinutes: Int,
        limitMinutes: Int,
        isShieldIntercept: Boolean,
        isFocusSessionBlock: Boolean = false
    ) {
        val intent = Intent(this, GatekeeperActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(GatekeeperActivity.EXTRA_PACKAGE_NAME, targetPackage)
            putExtra(GatekeeperActivity.EXTRA_APP_NAME, appName)
            putExtra(GatekeeperActivity.EXTRA_USED_MINUTES, usedMinutes)
            putExtra(GatekeeperActivity.EXTRA_LIMIT_MINUTES, limitMinutes)
            putExtra(GatekeeperActivity.EXTRA_IS_SHIELD_INTERCEPT, isShieldIntercept)
            putExtra(GatekeeperActivity.EXTRA_IS_FOCUS_BLOCK, isFocusSessionBlock)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // Service interrupted by system; state persists in Room
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
