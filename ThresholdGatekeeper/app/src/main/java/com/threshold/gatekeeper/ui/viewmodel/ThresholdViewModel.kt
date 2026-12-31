package com.threshold.gatekeeper.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.threshold.gatekeeper.ThresholdApp
import com.threshold.gatekeeper.data.db.CheckInLogEntity
import com.threshold.gatekeeper.data.db.DailyUsageSnapshotEntity
import com.threshold.gatekeeper.data.db.FocusSessionEntity
import com.threshold.gatekeeper.data.db.PendingUnlockRequestEntity
import com.threshold.gatekeeper.data.db.ThresholdRuleEntity
import com.threshold.gatekeeper.domain.InstalledAppInfo
import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.RuleUsageStatus
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.domain.UserSettings
import com.threshold.gatekeeper.service.PermissionHelper
import com.threshold.gatekeeper.service.PermissionStatusSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TodaySummaryUi(
    val totalMinutesToday: Int = 0,
    val totalBudgetMinutes: Int = 120,
    val percentConsumed: Int = 0,
    val reflectionQuote: String = "Leave a little room for what matters."
)

class ThresholdViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ThresholdApp
    val repository = app.repository
    val antiBypassManager = app.antiBypassManager
    val gatekeeperEngine = app.gatekeeperEngine

    val settings: StateFlow<UserSettings> = app.preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val rules: StateFlow<List<ThresholdRuleEntity>> = repository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<CheckInLogEntity>> = repository.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSession: StateFlow<FocusSessionEntity?> = repository.activeSessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val openUnlockRequests: StateFlow<List<PendingUnlockRequestEntity>> = repository.openUnlockRequestsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val snapshots: StateFlow<List<DailyUsageSnapshotEntity>> = repository.snapshotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _usageByPackage = MutableStateFlow<Map<String, Int>>(emptyMap())
    val usageByPackage: StateFlow<Map<String, Int>> = _usageByPackage.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionHelper.checkAll(application))
    val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(System.currentTimeMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val ruleStatuses: StateFlow<List<RuleUsageStatus>> = combine(rules, _usageByPackage) { ruleList, usage ->
        ruleList.map { rule ->
            val used = if (rule.isSharedPool) {
                rule.packageNames.sumOf { usage[it] ?: 0 }
            } else {
                usage[rule.packageNames.firstOrNull().orEmpty()] ?: 0
            }
            val reachedApps = if (rule.isSharedPool) {
                if (used >= rule.dailyLimitMinutes) rule.packageNames.size else 0
            } else {
                rule.packageNames.count { (usage[it] ?: 0) >= rule.dailyLimitMinutes }
            }
            RuleUsageStatus(
                ruleId = rule.id,
                title = rule.name,
                packageNames = rule.packageNames,
                isSharedPool = rule.isSharedPool,
                dailyLimitMinutes = rule.dailyLimitMinutes,
                scheduleType = rule.scheduleType,
                usedMinutesToday = used,
                reachedCount = reachedApps,
                totalAppsCount = rule.packageNames.size,
                isLimitReached = used >= rule.dailyLimitMinutes
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySummary: StateFlow<TodaySummaryUi> = combine(rules, _usageByPackage) { ruleList, usage ->
        val totalScreen = usage.filterKeys { it != app.packageName }.values.sum()
        val budget = ruleList.sumOf { it.dailyLimitMinutes }.coerceAtLeast(60)
        val pct = ((totalScreen.toFloat() / budget.toFloat()) * 100f).toInt().coerceAtLeast(0)
        val quotes = listOf(
            "Leave a little room for what matters.",
            "Quiet attention is a deliberate choice.",
            "Notice the impulse before it becomes an hour."
        )
        TodaySummaryUi(
            totalMinutesToday = totalScreen,
            totalBudgetMinutes = budget,
            percentConsumed = pct,
            reflectionQuote = quotes[(totalScreen / 30) % quotes.size]
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TodaySummaryUi())

    init {
        refreshSystemState()
        startClockTicker()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                _nowEpochMs.value = System.currentTimeMillis()
                repository.refreshPendingUnlockStatuses()
                delay(1000L)
            }
        }
    }

    fun refreshSystemState() {
        viewModelScope.launch(Dispatchers.IO) {
            _permissions.value = PermissionHelper.checkAll(app)
            _installedApps.value = app.installedAppsProvider.loadLaunchableApps()
            val usage = app.usageTracker.getTodayUsageMinutesByPackage()
            _usageByPackage.value = usage
            val totalScreen = usage.filterKeys { it != app.packageName }.values.sum()
            val totalBudget = rules.value.sumOf { it.dailyLimitMinutes }
            repository.upsertDailySnapshot(totalScreen, totalBudget)
            repository.pruneExpiredStates()
        }
    }

    fun addRule(name: String, packages: List<String>, minutes: Int, schedule: ScheduleType) {
        viewModelScope.launch {
            repository.addRule(name, packages, minutes, schedule)
            _toastMessage.value = "Threshold saved immediately."
            refreshSystemState()
        }
    }

    fun requestDeleteRule(rule: ThresholdRuleEntity) {
        viewModelScope.launch {
            val req = repository.requestDeleteRule(rule)
            _toastMessage.value = "Cooldown started: ${req.targetLabel}."
        }
    }

    fun requestLimitChange(rule: ThresholdRuleEntity, newMinutes: Int) {
        viewModelScope.launch {
            val req = repository.requestOrApplyLimitChange(rule, newMinutes)
            _toastMessage.value = if (req == null) {
                "Limit tightened immediately to ${newMinutes}m."
            } else {
                "Raising limit requires cooldown (${settings.value.antiBypassCooldownMinutes}m)."
            }
        }
    }

    fun updateGatekeeperName(name: String) {
        viewModelScope.launch { app.preferences.setGatekeeperName(name) }
    }

    fun updatePersonality(personality: Personality) {
        viewModelScope.launch { app.preferences.setPersonality(personality) }
    }

    fun requestStrictnessChange(level: Int) {
        viewModelScope.launch {
            val req = repository.requestStrictnessChange(level)
            _toastMessage.value = if (req == null) {
                "AI strictness raised to $level of 5."
            } else {
                "Lowering strictness queued for cooldown."
            }
        }
    }

    fun updateCustomInstructions(instructions: String) {
        viewModelScope.launch { app.preferences.setCustomInstructions(instructions) }
    }

    fun updateAllowSwearing(allow: Boolean) {
        viewModelScope.launch { app.preferences.setAllowSwearing(allow) }
    }

    fun updateCooldownMinutes(minutes: Int) {
        viewModelScope.launch { app.preferences.setAntiBypassCooldownMinutes(minutes) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { app.preferences.setOnboardingCompleted(true) }
    }

    fun startFocusSession(modeName: String, packages: List<String>, durationMinutes: Int) {
        viewModelScope.launch {
            repository.startFocusSession(modeName, packages, durationMinutes)
        }
    }

    fun togglePauseSession(session: FocusSessionEntity) {
        viewModelScope.launch { repository.togglePauseSession(session) }
    }

    fun requestEndSessionEarly(session: FocusSessionEntity) {
        viewModelScope.launch {
            repository.requestEndSessionEarly(session)
            _toastMessage.value = "Ending early requires anti-bypass cooldown."
        }
    }

    fun confirmUnlock(requestId: Long) {
        viewModelScope.launch {
            val ok = repository.confirmUnlockRequest(requestId)
            _toastMessage.value = if (ok) "Change applied." else "Confirmation window not active."
        }
    }

    fun cancelUnlock(requestId: Long) {
        viewModelScope.launch {
            repository.cancelUnlockRequest(requestId)
            _toastMessage.value = "Unlock request cancelled. Protection kept."
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
