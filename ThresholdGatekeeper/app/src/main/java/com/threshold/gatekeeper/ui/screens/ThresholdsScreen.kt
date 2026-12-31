package com.threshold.gatekeeper.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.data.db.ThresholdRuleEntity
import com.threshold.gatekeeper.domain.InstalledAppInfo
import com.threshold.gatekeeper.domain.RuleUsageStatus
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.ui.components.AppIconCluster
import com.threshold.gatekeeper.ui.components.AppPickerModalSheet
import com.threshold.gatekeeper.ui.components.formatDurationLabel
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@Composable
fun ThresholdsScreen(
    rules: List<ThresholdRuleEntity>,
    ruleStatuses: List<RuleUsageStatus>,
    installedApps: List<InstalledAppInfo>,
    onAddRule: (name: String, packages: List<String>, minutes: Int, schedule: ScheduleType) -> Unit,
    onRequestLimitChange: (ThresholdRuleEntity, Int) -> Unit,
    onRequestDeleteRule: (ThresholdRuleEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<ThresholdRuleEntity?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Header Row: Serif title + circular brass-gold + FAB
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Thresholds",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BrassGold)
                    .clickable { showPicker = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New threshold",
                    tint = TextOnLight,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LIMITS",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = "${ruleStatuses.size} active",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ruleStatuses.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(ElevatedCard)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                            .padding(22.dp)
                    ) {
                        Text(
                            text = "No limits configured yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add a single-app limit or shared app pool. When you reach a threshold, your offline AI Gatekeeper will check in before opening the app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(ruleStatuses, key = { it.ruleId }) { status ->
                val backingRule = rules.firstOrNull { it.id == status.ruleId }
                ThresholdRuleCard(
                    status = status,
                    onClick = { if (backingRule != null) editingRule = backingRule }
                )
            }

            // Inline "+ New limit" row at the bottom of the card list
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ElevatedCard.copy(alpha = 0.65f))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                        .clickable { showPicker = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "New limit",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrassGold
                    )
                }
                Spacer(modifier = Modifier.height(120.dp))
            }
        }
    }

    if (showPicker) {
        AppPickerModalSheet(
            installedApps = installedApps,
            onDismiss = { showPicker = false },
            onCreateRule = { name, pkgs, minutes, schedule ->
                onAddRule(name, pkgs, minutes, schedule)
                showPicker = false
            }
        )
    }

    editingRule?.let { rule ->
        AlertDialog(
            onDismissRequest = { editingRule = null },
            containerColor = ElevatedCard,
            title = {
                Text(rule.name, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Current budget: ${formatDurationLabel(rule.dailyLimitMinutes)} · ${rule.scheduleType.displayLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "Tightening takes effect immediately. Raising a budget or deleting a threshold starts your anti-bypass cooldown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onRequestLimitChange(rule, (rule.dailyLimitMinutes - 10).coerceAtLeast(5))
                                editingRule = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SageAccent,
                                contentColor = TextOnLight
                            )
                        ) {
                            Text("-10m (Now)")
                        }
                        OutlinedButton(
                            onClick = {
                                onRequestLimitChange(rule, rule.dailyLimitMinutes + 15)
                                editingRule = null
                            }
                        ) {
                            Text("+15m (Cooldown)", color = BrassGold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRequestDeleteRule(rule)
                        editingRule = null
                    }
                ) {
                    Text("Delete (Cooldown)", color = BrassGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRule = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ThresholdRuleCard(
    status: RuleUsageStatus,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedCard)
            .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            val modeLabel = if (status.isSharedPool) "shared" else "per app"
            Text(
                text = "$modeLabel · ${status.scheduleType.displayLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            AppIconCluster(packageNames = status.packageNames, maxVisible = 3)
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = formatDurationLabel(status.dailyLimitMinutes),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            val statusText = when {
                status.isLimitReached && status.totalAppsCount > 1 ->
                    "${status.reachedCount} of ${status.totalAppsCount} reached"
                status.isLimitReached -> "Limit reached"
                else -> "${formatDurationLabel(status.usedMinutesToday)} used"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = if (status.isLimitReached) BrassGold else SageAccent
            )
        }
    }
}
