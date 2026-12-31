package com.threshold.gatekeeper.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.data.db.CheckInLogEntity
import com.threshold.gatekeeper.data.db.DailyUsageSnapshotEntity
import com.threshold.gatekeeper.domain.InsightsRange
import com.threshold.gatekeeper.domain.VerdictType
import com.threshold.gatekeeper.ui.components.formatDurationLabel
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.ElevatedCardHighlight
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.SageSoftBg
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private data class DayBarEntry(
    val label: String,
    val dateKey: String,
    val minutes: Int,
    val metGoal: Boolean
)

@Composable
fun InsightsScreen(
    snapshots: List<DailyUsageSnapshotEntity>,
    logs: List<CheckInLogEntity>,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(InsightsRange.WEEK) }
    var selectedBarIndex by remember { mutableIntStateOf(6) }

    val snapshotByDate = remember(snapshots) { snapshots.associateBy { it.dateKey } }
    val today = remember { LocalDate.now() }

    val barEntries = remember(selectedRange, snapshotByDate) {
        val count = when (selectedRange) {
            InsightsRange.WEEK -> 7
            InsightsRange.MONTH -> 14
            InsightsRange.YEAR -> 12
        }
        (count - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val key = date.toString()
            val snap = snapshotByDate[key]
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(2)
            DayBarEntry(
                label = label,
                dateKey = key,
                minutes = snap?.totalScreenMinutes ?: 0,
                metGoal = snap?.metGoal ?: true
            )
        }
    }

    val safeIndex = selectedBarIndex.coerceIn(0, (barEntries.size - 1).coerceAtLeast(0))
    val totalMinutes = barEntries.sumOf { it.minutes }
    val totalCheckIns = logs.size
    val totalPasses = logs.count { it.verdict == VerdictType.PASS }
    val totalHolds = logs.count { it.verdict == VerdictType.HOLD }
    val streakDays = remember(snapshots) {
        var streak = 0
        for (i in 0 until 30) {
            val snap = snapshotByDate[today.minusDays(i.toLong()).toString()]
            if (snap == null || snap.metGoal) streak++ else break
        }
        streak.coerceAtLeast(1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 120.dp)
    ) {
        Text(
            text = "Insights",
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Week / Month / Year segmented toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ElevatedCard)
                .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            InsightsRange.entries.forEach { range ->
                val active = range == selectedRange
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) ElevatedCardHighlight else Color.Transparent)
                        .clickable {
                            selectedRange = range
                            selectedBarIndex = 0
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = range.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) TextPrimary else TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Large serif total + comparison subtitle
        Text(
            text = formatDurationLabel(totalMinutes),
            style = MaterialTheme.typography.displayMedium,
            color = TextPrimary
        )
        Text(
            text = "Tracked across ${selectedRange.label.lowercase()} · ${totalHolds} mindful holds",
            style = MaterialTheme.typography.bodyMedium,
            color = SageAccent
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Interactive daily bar chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ElevatedCard)
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            val selectedDay = barEntries.getOrNull(safeIndex)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedDay?.dateKey ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = formatDurationLabel(selectedDay?.minutes ?: 0),
                    style = MaterialTheme.typography.labelLarge,
                    color = BrassGold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val maxVal = (barEntries.maxOfOrNull { it.minutes } ?: 60).coerceAtLeast(30)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .pointerInput(barEntries) {
                        detectTapGestures { offset ->
                            val count = barEntries.size.coerceAtLeast(1)
                            val slotWidth = size.width / count.toFloat()
                            val tapped = (offset.x / slotWidth).toInt().coerceIn(0, count - 1)
                            selectedBarIndex = tapped
                        }
                    }
            ) {
                val count = barEntries.size.coerceAtLeast(1)
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceAtMost(28.dp.toPx())

                barEntries.forEachIndexed { idx, entry ->
                    val ratio = (entry.minutes.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                    val barHeight = size.height * ratio
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val y = size.height - barHeight
                    val color = when {
                        idx == safeIndex -> BrassGold
                        entry.metGoal -> SageAccent.copy(alpha = 0.75f)
                        else -> BrassGold.copy(alpha = 0.45f)
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                barEntries.forEachIndexed { idx, entry ->
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (idx == safeIndex) TextPrimary else TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3-column summary strip: Check Ins, Passes, Holds
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile("CHECK INS", totalCheckIns.toString(), TextPrimary, Modifier.weight(1f))
            MetricTile("PASSES", totalPasses.toString(), SageAccent, Modifier.weight(1f))
            MetricTile("HOLDS", totalHolds.toString(), BrassGold, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Streak card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SageSoftBg)
                .border(1.dp, HairlineBorder, RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            Text(
                text = "CONSISTENCY",
                style = MaterialTheme.typography.labelSmall,
                color = SageAccent
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$streakDays-day streak",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Steady daily check-ins build deliberate phone habits without harsh lockouts.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                barEntries.takeLast(7).forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (day.metGoal) SageAccent else HairlineBorder)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = day.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ElevatedCard)
            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
    }
}
