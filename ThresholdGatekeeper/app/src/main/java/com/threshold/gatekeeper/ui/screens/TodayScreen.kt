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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.data.db.PendingUnlockRequestEntity
import com.threshold.gatekeeper.engine.AntiBypassManager
import com.threshold.gatekeeper.ui.components.PendingUnlocksList
import com.threshold.gatekeeper.ui.components.SplitCircleEmblem
import com.threshold.gatekeeper.ui.components.formatDurationLabel
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.SageSoftBg
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary
import com.threshold.gatekeeper.ui.viewmodel.TodaySummaryUi
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(
    summary: TodaySummaryUi,
    openUnlockRequests: List<PendingUnlockRequestEntity>,
    nowEpochMs: Long,
    antiBypassManager: AntiBypassManager,
    onOpenPermissions: () -> Unit,
    onConfirmUnlock: (Long) -> Unit,
    onCancelUnlock: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val formattedDate = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US))
    }
    val progressFraction = (summary.totalMinutesToday.toFloat() / summary.totalBudgetMinutes.coerceAtLeast(1).toFloat())

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 12.dp, bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ElevatedCard)
                    .border(1.dp, HairlineBorder, CircleShape)
                    .clickable(onClick = onOpenPermissions),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = "Permissions and setup",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = formattedDate,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (openUnlockRequests.isNotEmpty()) BrassGold.copy(alpha = 0.16f) else ElevatedCard)
                    .border(
                        1.dp,
                        if (openUnlockRequests.isNotEmpty()) BrassGold else HairlineBorder,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.HourglassTop,
                    contentDescription = "Pending cooldowns",
                    tint = if (openUnlockRequests.isNotEmpty()) BrassGold else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        // Centerpiece split-circle progress emblem
        SplitCircleEmblem(
            progressFraction = progressFraction,
            size = 164.dp
        )

        Spacer(modifier = Modifier.height(34.dp))

        Text(
            text = "TOTAL",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = formatDurationLabel(summary.totalMinutesToday),
            style = MaterialTheme.typography.displayLarge,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${summary.percentConsumed}% of daily thresholds",
            style = MaterialTheme.typography.bodyLarge,
            color = if (summary.percentConsumed >= 100) BrassGold else SageAccent
        )

        Spacer(modifier = Modifier.height(38.dp))

        // Editorial Reflection Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SageSoftBg)
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "DAILY NOTE",
                style = MaterialTheme.typography.labelSmall,
                color = SageAccent
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = summary.reflectionQuote,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }

        if (openUnlockRequests.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            PendingUnlocksList(
                requests = openUnlockRequests,
                nowEpochMs = nowEpochMs,
                antiBypassManager = antiBypassManager,
                onConfirm = onConfirmUnlock,
                onCancel = onCancelUnlock
            )
        }
    }
}
