package com.threshold.gatekeeper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.service.PermissionHelper
import com.threshold.gatekeeper.service.PermissionStatusSnapshot
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    permissions: PermissionStatusSnapshot,
    onRefresh: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "SETUP · 100% OFFLINE",
            style = MaterialTheme.typography.labelSmall,
            color = SageAccent
        )
        Text(
            text = "Prepare your Gatekeeper",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary
        )
        Text(
            text = "Threshold runs completely on-device with zero internet access. Grant these permissions so tracking and check-ins work reliably.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(6.dp))

        PermissionStepCard(
            title = "1. Usage Access",
            description = "Measures accurate daily screen time for your app limits and shared pools.",
            granted = permissions.usageAccessGranted,
            actionLabel = "Grant Usage Access",
            onAction = { PermissionHelper.openUsageAccessSettings(context) }
        )

        PermissionStepCard(
            title = "2. Accessibility Shield",
            description = "Launches the AI Gatekeeper check-in when a limit is hit and guards Threshold settings.",
            granted = permissions.accessibilityGranted,
            actionLabel = "Enable Accessibility",
            onAction = { PermissionHelper.openAccessibilitySettings(context) }
        )

        PermissionStepCard(
            title = "3. Battery Exemption",
            description = "Prevents Android from putting Threshold's monitoring service to sleep.",
            granted = permissions.batteryExemptGranted,
            actionLabel = "Allow Background Run",
            onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
        )

        PermissionStepCard(
            title = "4. Uninstall Guard (Optional)",
            description = "Activates Device Admin friction so you can't impulsively uninstall Threshold.",
            granted = permissions.deviceAdminGranted,
            actionLabel = "Enable Uninstall Guard",
            onAction = { PermissionHelper.openDeviceAdminActivation(context) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.height(52.dp),
                shape = RoundedCornerShape(26.dp)
            ) {
                Text("Refresh", color = TextPrimary)
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = TextOnLight
                )
            ) {
                Text("Enter Threshold", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, if (granted) SageAccent.copy(alpha = 0.6f) else HairlineBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (granted) SageAccent.copy(alpha = 0.18f) else BrassGold.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (granted) "GRANTED" else "PENDING",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) SageAccent else BrassGold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        if (!granted) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(actionLabel, color = BrassGold)
            }
        }
    }
}
