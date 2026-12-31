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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.threshold.gatekeeper.domain.Personality
import com.threshold.gatekeeper.domain.UserSettings
import com.threshold.gatekeeper.engine.AntiBypassManager
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.ElevatedCardHighlight
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatekeeperScreen(
    settings: UserSettings,
    onRename: (String) -> Unit,
    onSelectPersonality: (Personality) -> Unit,
    onSelectStrictness: (Int) -> Unit,
    onSaveCustomInstructions: (String) -> Unit,
    onToggleSwearing: (Boolean) -> Unit,
    onSelectCooldownMinutes: (Int) -> Unit,
    onOpenTestChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showInstructionsSheet by remember { mutableStateOf(false) }

    val strictnessLabels = listOf("Lenient", "Gentle", "Balanced", "Strict", "Firm")
    val strictnessLabel = strictnessLabels[(settings.strictness - 1).coerceIn(0, 4)]

    Box(modifier = modifier.fillMaxSize().background(ObsidianCanvas)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 180.dp)
        ) {
            Text(
                text = "Gatekeeper",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Persona Header Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SageAccent.copy(alpha = 0.16f))
                        .border(1.dp, SageAccent.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "AI Gatekeeper",
                        tint = SageAccent
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YOUR AI GATEKEEPER · OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageAccent
                    )
                    Text(
                        text = settings.gatekeeperName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                TextButton(onClick = { showRenameDialog = true }) {
                    Text("Rename", color = BrassGold)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Personality 4x2 Selector Grid
            Text(
                text = "PERSONALITY",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            val rows = Personality.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val active = item == settings.personality
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (active) ElevatedCardHighlight else ElevatedCard)
                                    .border(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) SageAccent else HairlineBorder,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { onSelectPersonality(item) }
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = item.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (active) "Primary" else item.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) SageAccent else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Strictness 5-segment stepped bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STRICTNESS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = "${settings.strictness} of 5 · $strictnessLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = SageAccent
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (1..5).forEach { level ->
                    val filled = level <= settings.strictness
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (filled) SageAccent else ElevatedCard)
                            .border(1.dp, if (filled) SageAccent else HairlineBorder, RoundedCornerShape(12.dp))
                            .clickable { onSelectStrictness(level) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = level.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (filled) TextOnLight else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Custom instructions row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .clickable { showInstructionsSheet = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom instructions",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = settings.customInstructions.ifBlank {
                            "Add keyword rules (e.g. 'allow client', 'never allow reels')"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Allow occasional swearing toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Allow occasional swearing",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Adds sharper blunt pushback on faltu excuses. Serious conversations always stay respectful.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.allowSwearing,
                    onCheckedChange = onToggleSwearing,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TextOnLight,
                        checkedTrackColor = SageAccent
                    )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Anti-Bypass Cooldown preset selector
            Text(
                text = "ANTI-BYPASS COOLDOWN",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AntiBypassManager.COOLDOWN_PRESETS_MINUTES.forEach { mins ->
                    val label = when (mins) {
                        60 -> "1h"
                        1440 -> "24h"
                        else -> "${mins}m"
                    }
                    FilterChip(
                        selected = settings.antiBypassCooldownMinutes == mins,
                        onClick = { onSelectCooldownMinutes(mins) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Floating "Chat now" pill above the bottom dock
        Button(
            onClick = onOpenTestChat,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp)
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TextPrimary,
                contentColor = TextOnLight
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Chat now", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showRenameDialog) {
        var draft by remember { mutableStateOf(settings.gatekeeperName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Rename AI Gatekeeper", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(draft)
                        showRenameDialog = false
                    }
                ) { Text("Save", color = SageAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showInstructionsSheet) {
        var draft by remember { mutableStateOf(settings.customInstructions) }
        ModalBottomSheet(
            onDismissRequest = { showInstructionsSheet = false },
            containerColor = ElevatedCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Custom AI instructions",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Use phrases like 'allow client', 'never allow reels', or 'extra strict' to tune the offline rule engine.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onSaveCustomInstructions(draft)
                        showInstructionsSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SageAccent,
                        contentColor = TextOnLight
                    )
                ) {
                    Text("Save instructions")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
