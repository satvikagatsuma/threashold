package com.threshold.gatekeeper.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.ui.theme.BrassGold
import com.threshold.gatekeeper.ui.theme.HairlineBorder
import com.threshold.gatekeeper.ui.theme.ObsidianCanvas
import com.threshold.gatekeeper.ui.theme.SageAccent

/**
 * Custom Canvas split-circle sage/gold emblem representing daily threshold consumption.
 */
@Composable
fun SplitCircleEmblem(
    progressFraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val clamped = progressFraction.coerceIn(0f, 1.25f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "thresholdProgress"
    )

    Canvas(modifier = modifier.size(size)) {
        val diameter = this.size.minDimension
        val strokeWidth = diameter * 0.035f
        val inset = strokeWidth * 2.2f
        val arcSize = Size(diameter - inset * 2, diameter - inset * 2)
        val topLeft = Offset(inset, inset)

        // Outer hairline ring
        drawArc(
            color = HairlineBorder,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        // Inner split-circle body: left semicircle sage, right semicircle subtle dark/gold
        val innerInset = inset + strokeWidth * 2.6f
        val innerSize = Size(diameter - innerInset * 2, diameter - innerInset * 2)
        val innerTopLeft = Offset(innerInset, innerInset)

        // Left half: Sage mind/calm hemisphere
        drawArc(
            color = SageAccent.copy(alpha = 0.90f),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = innerTopLeft,
            size = innerSize
        )

        // Right half: Subtle charcoal with proportional gold fill from bottom-up
        drawArc(
            color = Color(0xFF20241D),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = innerTopLeft,
            size = innerSize
        )

        val consumptionSweep = (animatedProgress.coerceAtMost(1f) * 180f)
        drawArc(
            color = if (animatedProgress >= 0.95f) BrassGold else BrassGold.copy(alpha = 0.78f),
            startAngle = 90f - consumptionSweep,
            sweepAngle = consumptionSweep,
            useCenter = true,
            topLeft = innerTopLeft,
            size = innerSize
        )

        // Crisp vertical meridian divider
        drawLine(
            color = ObsidianCanvas,
            start = Offset(diameter / 2f, innerTopLeft.y - 2f),
            end = Offset(diameter / 2f, innerTopLeft.y + innerSize.height + 2f),
            strokeWidth = strokeWidth * 1.15f
        )

        // Active outer progress sweep arc
        val ringColor = if (animatedProgress >= 1f) BrassGold else SageAccent
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = (animatedProgress.coerceAtMost(1f) * 360f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth * 1.35f, cap = StrokeCap.Round)
        )
    }
}
