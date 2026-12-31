package com.threshold.gatekeeper.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.threshold.gatekeeper.data.db.FocusSessionEntity
import com.threshold.gatekeeper.data.db.ThresholdRuleEntity
import com.threshold.gatekeeper.ui.components.AppIconCluster
import com.threshold.gatekeeper.ui.components.formatCountdown
import com.threshold.gatekeeper.ui.theme.SessionDuneBack
import com.threshold.gatekeeper.ui.theme.SessionDuneBottom
import com.threshold.gatekeeper.ui.theme.SessionDuneFront
import com.threshold.gatekeeper.ui.theme.SessionMistMid
import com.threshold.gatekeeper.ui.theme.SessionSkyTop
import com.threshold.gatekeeper.ui.theme.SessionSunGlow
import com.threshold.gatekeeper.ui.theme.TextOnLight
import com.threshold.gatekeeper.ui.theme.TextOnLightMuted
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SessionScreen(
    activeSession: FocusSessionEntity?,
    rules: List<ThresholdRuleEntity>,
    nowEpochMs: Long,
    onStartSession: (modeName: String, packages: List<String>, durationMinutes: Int) -> Unit,
    onTogglePause: (FocusSessionEntity) -> Unit,
    onRequestEndEarly: (FocusSessionEntity) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDuration by remember { mutableIntStateOf(45) }
    var selectedMode by remember { mutableStateOf("Regular") }
    var showConfig by remember { mutableStateOf(activeSession == null) }

    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(ZoneId.systemDefault())
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Atmospheric sky/dune/sun Canvas backdrop
        AtmosphericDuneBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Session",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextOnLight
                    )
                    val subtitle = if (activeSession != null) {
                        "${activeSession.modeName} · ${activeSession.durationMinutes}m"
                    } else {
                        "$selectedMode · ${selectedDuration}m"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextOnLightMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f))
                            .clickable { showConfig = !showConfig },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Session settings",
                            tint = TextOnLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.42f))
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close session view",
                            tint = TextOnLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (activeSession != null && !showConfig) {
                val effectiveNow = activeSession.pausedAtEpochMs ?: nowEpochMs
                val remainingMs = (activeSession.endsAtEpochMs - effectiveNow).coerceAtLeast(0L)
                val totalMs = (activeSession.durationMinutes * 60_000L).coerceAtLeast(1L)
                val progress = (1f - remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                val endsLabel = timeFormatter.format(Instant.ofEpochMilli(activeSession.endsAtEpochMs))

                Text(
                    text = formatCountdown(remainingMs / 1000L),
                    style = MaterialTheme.typography.displayLarge,
                    color = TextOnLight
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (activeSession.pausedAtEpochMs != null) {
                        "paused · tap play to resume"
                    } else {
                        "left · ends $endsLabel"
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextOnLightMuted
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Ultra-thin progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(TextOnLight.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(3.dp)
                            .background(TextOnLight.copy(alpha = 0.72f))
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Floating app-icon cluster pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White.copy(alpha = 0.50f))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIconCluster(
                        packageNames = activeSession.blockedPackages,
                        maxVisible = 3,
                        iconSize = 24.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${activeSession.blockedPackages.size} apps selected",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextOnLight
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom controls: circular pause + wide End early pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.58f))
                            .clickable { onTogglePause(activeSession) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activeSession.pausedAtEpochMs != null) {
                                Icons.Outlined.PlayArrow
                            } else {
                                Icons.Outlined.Pause
                            },
                            contentDescription = "Pause or resume",
                            tint = TextOnLight
                        )
                    }

                    Button(
                        onClick = { onRequestEndEarly(activeSession) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextOnLight.copy(alpha = 0.88f),
                            contentColor = Color.White
                        )
                    ) {
                        Text("End early", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                // Quick-start Session Configurator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(Color.White.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(26.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Begin a calm block",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextOnLight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "All apps in your Threshold rules will stay quiet until the timer completes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextOnLightMuted
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Regular", "Deep Focus", "Wind Down").forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = selectedDuration == mins,
                                onClick = { selectedDuration = mins },
                                label = { Text("${mins}m") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val guardedPackages = rules.flatMap { it.packageNames }.distinct()
                    Button(
                        onClick = {
                            onStartSession(selectedMode, guardedPackages, selectedDuration)
                            showConfig = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(27.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TextOnLight,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Start ${selectedDuration}m session (${guardedPackages.size} apps)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AtmosphericDuneBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(SessionSkyTop, SessionMistMid, SessionDuneBottom)
            )
        )

        // Soft glowing sun orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    SessionSunGlow.copy(alpha = 0.85f),
                    SessionSunGlow.copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = Offset(w * 0.72f, h * 0.24f),
                radius = w * 0.36f
            ),
            radius = w * 0.36f,
            center = Offset(w * 0.72f, h * 0.24f)
        )

        // Distant layered dune
        val backDune = Path().apply {
            moveTo(0f, h * 0.74f)
            cubicTo(w * 0.28f, h * 0.66f, w * 0.62f, h * 0.80f, w, h * 0.70f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backDune, color = SessionDuneBack.copy(alpha = 0.65f))

        // Foreground dune
        val frontDune = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.35f, h * 0.77f, w * 0.70f, h * 0.89f, w, h * 0.81f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontDune, color = SessionDuneFront.copy(alpha = 0.55f))
    }
}
