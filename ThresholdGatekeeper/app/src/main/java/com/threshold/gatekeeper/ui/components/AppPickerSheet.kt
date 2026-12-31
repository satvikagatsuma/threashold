package com.threshold.gatekeeper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.domain.InstalledAppInfo
import com.threshold.gatekeeper.domain.ScheduleType
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.ElevatedCardHighlight
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppPickerModalSheet(
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onCreateRule: (name: String, packages: List<String>, minutes: Int, schedule: ScheduleType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var ruleTitle by remember { mutableStateOf("") }
    val selectedPackages = remember { mutableStateListOf<String>() }
    var schedule by remember { mutableStateOf(ScheduleType.EVERY_DAY) }
    var durationSlider by remember { mutableFloatStateOf(30f) }

    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedCard,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "New threshold",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Select one app for a single limit, or multiple apps for a shared pool.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Duration selector
            val minutes = (durationSlider / 5f).roundToInt() * 5
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAILY BUDGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = formatDurationLabel(minutes),
                    style = MaterialTheme.typography.titleLarge,
                    color = BrassGold
                )
            }
            Slider(
                value = durationSlider,
                onValueChange = { durationSlider = it },
                valueRange = 5f..180f,
                colors = SliderDefaults.colors(
                    thumbColor = BrassGold,
                    activeTrackColor = BrassGold,
                    inactiveTrackColor = HairlineBorder
                )
            )

            // Schedule chips
            Text(
                text = "SCHEDULE",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ScheduleType.entries.forEach { option ->
                    FilterChip(
                        selected = schedule == option,
                        onClick = { schedule = option },
                        label = { Text(option.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SageAccent.copy(alpha = 0.22f),
                            selectedLabelColor = SageAccent,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            if (selectedPackages.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = ruleTitle,
                    onValueChange = { ruleTitle = it },
                    label = { Text("Shared pool name (e.g. Social Media)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SageAccent,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search installed apps...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SageAccent,
                    unfocusedBorderColor = HairlineBorder,
                    focusedContainerColor = ObsidianCanvas,
                    unfocusedContainerColor = ObsidianCanvas,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (checked) ElevatedCardHighlight else ObsidianCanvas)
                            .border(
                                1.dp,
                                if (checked) SageAccent.copy(alpha = 0.6f) else HairlineBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                if (checked) selectedPackages.remove(app.packageName)
                                else selectedPackages.add(app.packageName)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconBadge(packageName = app.packageName, size = 32.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                if (checked) selectedPackages.remove(app.packageName)
                                else selectedPackages.add(app.packageName)
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = SageAccent,
                                checkmarkColor = TextOnLight
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    val chosen = selectedPackages.toList()
                    if (chosen.isNotEmpty()) {
                        val finalName = when {
                            ruleTitle.isNotBlank() -> ruleTitle.trim()
                            chosen.size == 1 -> installedApps.firstOrNull { it.packageName == chosen.first() }?.appName ?: "App Limit"
                            else -> "Shared Pool (${chosen.size})"
                        }
                        onCreateRule(finalName, chosen, minutes.coerceAtLeast(5), schedule)
                    }
                },
                enabled = selectedPackages.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrassGold,
                    contentColor = TextOnLight
                )
            ) {
                Text(
                    text = if (selectedPackages.size > 1) {
                        "Create shared limit (${selectedPackages.size} apps)"
                    } else {
                        "Save threshold"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

fun formatDurationLabel(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
