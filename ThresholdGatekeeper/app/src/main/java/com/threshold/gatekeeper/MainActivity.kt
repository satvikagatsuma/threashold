package com.threshold.gatekeeper

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.threshold.gatekeeper.ui.components.FloatingNavigationDock
import com.threshold.gatekeeper.ui.navigation.ThresholdTab
import com.threshold.gatekeeper.ui.screens.GatekeeperScreen
import com.threshold.gatekeeper.ui.screens.InsightsScreen
import com.threshold.gatekeeper.ui.screens.OnboardingScreen
import com.threshold.gatekeeper.ui.screens.SessionScreen
import com.threshold.gatekeeper.ui.screens.ThresholdsScreen
import com.threshold.gatekeeper.ui.screens.TodayScreen
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.ThresholdTheme
import com.threshold.gatekeeper.ui.viewmodel.ThresholdViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThresholdTheme {
                ThresholdRootApp(
                    onLaunchTestCheckIn = {
                        val intent = Intent(this, GatekeeperActivity::class.java).apply {
                            putExtra(GatekeeperActivity.EXTRA_PACKAGE_NAME, "com.instagram.android")
                            putExtra(GatekeeperActivity.EXTRA_APP_NAME, "Instagram")
                            putExtra(GatekeeperActivity.EXTRA_USED_MINUTES, 35)
                            putExtra(GatekeeperActivity.EXTRA_LIMIT_MINUTES, 30)
                            putExtra(GatekeeperActivity.EXTRA_IS_PREVIEW, true)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }
}

@Composable
private fun ThresholdRootApp(
    onLaunchTestCheckIn: () -> Unit,
    vm: ThresholdViewModel = viewModel()
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val rules by vm.rules.collectAsStateWithLifecycle()
    val ruleStatuses by vm.ruleStatuses.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val snapshots by vm.snapshots.collectAsStateWithLifecycle()
    val activeSession by vm.activeSession.collectAsStateWithLifecycle()
    val openUnlockRequests by vm.openUnlockRequests.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val todaySummary by vm.todaySummary.collectAsStateWithLifecycle()
    val nowEpochMs by vm.nowEpochMs.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(ThresholdTab.TODAY) }
    var showSessionOverlay by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    if (!settings.onboardingCompleted || showOnboarding) {
        OnboardingScreen(
            permissions = permissions,
            onRefresh = { vm.refreshSystemState() },
            onContinue = {
                vm.completeOnboarding()
                showOnboarding = false
            }
        )
        return
    }

    if (showSessionOverlay) {
        SessionScreen(
            activeSession = activeSession,
            rules = rules,
            nowEpochMs = nowEpochMs,
            onStartSession = { mode, pkgs, mins -> vm.startFocusSession(mode, pkgs, mins) },
            onTogglePause = { vm.togglePauseSession(it) },
            onRequestEndEarly = {
                vm.requestEndSessionEarly(it)
                showSessionOverlay = false
            },
            onClose = { showSessionOverlay = false }
        )
        return
    }

    Scaffold(
        containerColor = ObsidianCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding() * 0f)
        ) {
            when (currentTab) {
                ThresholdTab.TODAY -> TodayScreen(
                    summary = todaySummary,
                    openUnlockRequests = openUnlockRequests,
                    nowEpochMs = nowEpochMs,
                    antiBypassManager = vm.antiBypassManager,
                    onOpenPermissions = {
                        vm.refreshSystemState()
                        showOnboarding = true
                    },
                    onConfirmUnlock = { vm.confirmUnlock(it) },
                    onCancelUnlock = { vm.cancelUnlock(it) }
                )
                ThresholdTab.THRESHOLDS -> ThresholdsScreen(
                    rules = rules,
                    ruleStatuses = ruleStatuses,
                    installedApps = installedApps,
                    onAddRule = { name, pkgs, mins, sched -> vm.addRule(name, pkgs, mins, sched) },
                    onRequestLimitChange = { rule, newMin -> vm.requestLimitChange(rule, newMin) },
                    onRequestDeleteRule = { vm.requestDeleteRule(it) }
                )
                ThresholdTab.INSIGHTS -> InsightsScreen(
                    snapshots = snapshots,
                    logs = logs
                )
                ThresholdTab.GATEKEEPER -> GatekeeperScreen(
                    settings = settings,
                    onRename = { vm.updateGatekeeperName(it) },
                    onSelectPersonality = { vm.updatePersonality(it) },
                    onSelectStrictness = { vm.requestStrictnessChange(it) },
                    onSaveCustomInstructions = { vm.updateCustomInstructions(it) },
                    onToggleSwearing = { vm.updateAllowSwearing(it) },
                    onSelectCooldownMinutes = { vm.updateCooldownMinutes(it) },
                    onOpenTestChat = onLaunchTestCheckIn
                )
            }

            FloatingNavigationDock(
                currentTab = currentTab,
                hasActiveSession = activeSession != null,
                onSelectTab = { currentTab = it },
                onOpenSession = { showSessionOverlay = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
