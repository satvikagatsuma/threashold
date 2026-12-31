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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.domain.ChatMessageUi
import com.threshold.gatekeeper.domain.VerdictCardUi
import com.threshold.gatekeeper.domain.VerdictType
import com.threshold.gatekeeper.ui.components.formatCountdown
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.ElevatedCardHighlight
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@Composable
fun GatekeeperCheckInScreen(
    gatekeeperName: String,
    appName: String,
    thresholdReachedTimeLabel: String,
    messages: List<ChatMessageUi>,
    nowEpochMs: Long,
    onSendMessage: (String) -> Unit,
    onOpenApp: () -> Unit,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header: circular back button + centered AI pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, CircleShape)
                    .clickable(onClick = onExitToHome),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Exit to Home",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gatekeeperName,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(SageAccent.copy(alpha = 0.2f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = SageAccent
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Check In · $appName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Divider timestamp
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Threshold reached · $thresholdReachedTimeLabel",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Chat thread
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isFromUser) Alignment.End else Alignment.Start
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = if (msg.isFromUser) 20.dp else 6.dp,
                                    bottomEnd = if (msg.isFromUser) 6.dp else 20.dp
                                )
                            )
                            .background(if (msg.isFromUser) SageAccent else ElevatedCard)
                            .border(
                                1.dp,
                                if (msg.isFromUser) SageAccent else HairlineBorder,
                                RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 20.dp,
                                    bottomStart = if (msg.isFromUser) 20.dp else 6.dp,
                                    bottomEnd = if (msg.isFromUser) 6.dp else 20.dp
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (msg.isFromUser) TextOnLight else TextPrimary
                        )
                    }

                    msg.verdictCard?.let { card ->
                        Spacer(modifier = Modifier.height(10.dp))
                        EmbeddedVerdictCard(
                            card = card,
                            nowEpochMs = nowEpochMs,
                            onOpenApp = onOpenApp,
                            onDismissToHome = onExitToHome
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Persistent bottom composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Reply to $gatekeeperName...", color = TextSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(26.dp),
                singleLine = false,
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ElevatedCard,
                    unfocusedContainerColor = ElevatedCard,
                    focusedBorderColor = SageAccent,
                    unfocusedBorderColor = HairlineBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (draft.isNotBlank()) SageAccent else ElevatedCardHighlight)
                    .clickable(enabled = draft.isNotBlank()) {
                        val toSend = draft.trim()
                        draft = ""
                        onSendMessage(toSend)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Send",
                    tint = if (draft.isNotBlank()) TextOnLight else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun EmbeddedVerdictCard(
    card: VerdictCardUi,
    nowEpochMs: Long,
    onOpenApp: () -> Unit,
    onDismissToHome: () -> Unit
) {
    val isPass = card.verdict == VerdictType.PASS
    val remainingSecs = ((card.expiresAtEpochMs - nowEpochMs) / 1000L).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ElevatedCard)
            .border(
                1.dp,
                if (isPass) SageAccent.copy(alpha = 0.65f) else BrassGold.copy(alpha = 0.7f),
                RoundedCornerShape(22.dp)
            )
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPass) "PASS" else "HOLD",
                style = MaterialTheme.typography.labelSmall,
                color = if (isPass) SageAccent else BrassGold
            )
            Text(
                text = if (isPass) "Ends ${card.endsAtLabel}" else "Cooldown ${formatCountdown(remainingSecs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isPass) "${card.minutes} minutes of ${card.appName}" else "${card.appName} stays closed",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (isPass) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenApp,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(23.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimary,
                        contentColor = TextOnLight
                    )
                ) {
                    Text("Open ${card.appName}", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onDismissToHome,
                    modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(23.dp)
                ) {
                    Text("Not now", color = TextSecondary)
                }
            }
        } else {
            Button(
                onClick = onDismissToHome,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(23.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimary,
                    contentColor = TextOnLight
                )
            ) {
                Text("Okay")
            }
        }
    }
}
