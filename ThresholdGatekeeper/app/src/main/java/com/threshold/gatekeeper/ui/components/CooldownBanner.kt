package com.threshold.gatekeeper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.data.db.PendingUnlockRequestEntity
import com.threshold.gatekeeper.domain.UnlockRequestStatus
import com.threshold.gatekeeper.engine.AntiBypassManager
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.BrassSoftBg
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@Composable
fun PendingUnlocksList(
    requests: List<PendingUnlockRequestEntity>,
    nowEpochMs: Long,
    antiBypassManager: AntiBypassManager,
    onConfirm: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (requests.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ANTI-BYPASS COOLDOWNS",
            style = MaterialTheme.typography.labelSmall,
            color = BrassGold
        )
        requests.forEach { req ->
            val status = antiBypassManager.evaluateStatus(req, nowEpochMs)
            val waitSecs = antiBypassManager.remainingCooldownSeconds(req, nowEpochMs)
            val confirmSecs = antiBypassManager.remainingConfirmationSeconds(req, nowEpochMs)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (status == UnlockRequestStatus.READY_TO_CONFIRM) BrassSoftBg else ElevatedCard)
                    .border(
                        1.dp,
                        if (status == UnlockRequestStatus.READY_TO_CONFIRM) BrassGold else HairlineBorder,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = req.targetLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = when (status) {
                            UnlockRequestStatus.WAITING_COOLDOWN -> formatCountdown(waitSecs)
                            UnlockRequestStatus.READY_TO_CONFIRM -> "READY · ${formatCountdown(confirmSecs)}"
                            else -> "EXPIRED"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (status == UnlockRequestStatus.READY_TO_CONFIRM) SageAccent else BrassGold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (status) {
                        UnlockRequestStatus.WAITING_COOLDOWN ->
                            "Original protection remains active until cooldown reaches 00:00."
                        UnlockRequestStatus.READY_TO_CONFIRM ->
                            "Cooldown complete. Confirm within 5 minutes before this request auto-cancels."
                        else -> "Confirmation window expired."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (status == UnlockRequestStatus.READY_TO_CONFIRM) {
                        Button(
                            onClick = { onConfirm(req.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassGold,
                                contentColor = TextOnLight
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Confirm Change")
                        }
                    }
                    OutlinedButton(
                        onClick = { onCancel(req.id) },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
            }
        }
    }
}

fun formatCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
