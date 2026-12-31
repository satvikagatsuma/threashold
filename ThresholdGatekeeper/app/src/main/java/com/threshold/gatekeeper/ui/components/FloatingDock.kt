package com.threshold.gatekeeper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.threshold.gatekeeper.ui.navigation.ThresholdTab
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.ElevatedCard
import com.threshold.gatekeeper.ui.theme.ElevatedCardHighlight
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.SageAccent
import com.threshold.gatekeeper.ui.theme.TextPrimary
import com.threshold.gatekeeper.ui.theme.TextSecondary

@Composable
fun FloatingNavigationDock(
    currentTab: ThresholdTab,
    hasActiveSession: Boolean,
    onSelectTab: (ThresholdTab) -> Unit,
    onOpenSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Translucent dark 4-tab pill
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(32.dp))
                .background(ElevatedCard.copy(alpha = 0.94f))
                .border(1.dp, HairlineBorder, RoundedCornerShape(32.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockTabItem(
                label = "Today",
                icon = Icons.Outlined.WbTwilight,
                selected = currentTab == ThresholdTab.TODAY,
                onClick = { onSelectTab(ThresholdTab.TODAY) },
                modifier = Modifier.weight(1f)
            )
            DockTabItem(
                label = "Thresholds",
                icon = Icons.Outlined.HourglassTop,
                selected = currentTab == ThresholdTab.THRESHOLDS,
                onClick = { onSelectTab(ThresholdTab.THRESHOLDS) },
                modifier = Modifier.weight(1f)
            )
            DockTabItem(
                label = "Insights",
                icon = Icons.Outlined.BarChart,
                selected = currentTab == ThresholdTab.INSIGHTS,
                onClick = { onSelectTab(ThresholdTab.INSIGHTS) },
                modifier = Modifier.weight(1f)
            )
            DockTabItem(
                label = "Gatekeeper",
                icon = Icons.Outlined.AutoAwesome,
                selected = currentTab == ThresholdTab.GATEKEEPER,
                onClick = { onSelectTab(ThresholdTab.GATEKEEPER) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Detached circular Session quick-launch button
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (hasActiveSession) SageAccent.copy(alpha = 0.22f)
                    else ElevatedCard.copy(alpha = 0.95f)
                )
                .border(
                    width = 1.dp,
                    color = if (hasActiveSession) SageAccent else HairlineBorder,
                    shape = CircleShape
                )
                .clickable(onClick = onOpenSession),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Timer,
                contentDescription = "Focus Session",
                tint = if (hasActiveSession) SageAccent else BrassGold,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(if (selected) ElevatedCardHighlight else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) SageAccent else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                letterSpacing = 0.2.sp
            ),
            color = if (selected) TextPrimary else TextSecondary,
            maxLines = 1
        )
    }
}
