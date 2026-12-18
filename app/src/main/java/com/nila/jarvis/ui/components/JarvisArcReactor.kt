package com.nila.jarvis.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nila.jarvis.core.model.AssistantPhase
import com.nila.jarvis.ui.theme.NilaColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisArcReactor(
    phase: AssistantPhase,
    rmsDb: Float,
    onCoreTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_reactor")

    val rotationOuter by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rot"
    )

    val rotationInner by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rot"
    )

    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_pulse"
    )

    val audioBoost by animateFloatAsState(
        targetValue = if (phase == AssistantPhase.LISTENING) (rmsDb / 12f).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "audio_boost"
    )

    val activeColor: Color = when (phase) {
        AssistantPhase.IDLE -> NilaColors.ArcCyan
        AssistantPhase.LISTENING -> NilaColors.EmeraldPulse
        AssistantPhase.THINKING -> NilaColors.ReactorAmber
        AssistantPhase.SPEAKING -> NilaColors.ArcCyan
        AssistantPhase.ERROR -> NilaColors.CrimsonAlert
    }

    val statusText = when (phase) {
        AssistantPhase.IDLE -> "NILA STANDBY"
        AssistantPhase.LISTENING -> "VOICE CAPTURE"
        AssistantPhase.THINKING -> "NEURAL COMPUTE"
        AssistantPhase.SPEAKING -> "AUDIO SYNTH"
        AssistantPhase.ERROR -> "FAULT DETECTED"
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(216.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onCoreTap
            )
    ) {
        Canvas(modifier = Modifier.size(216.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f
            val dynamicScale = idlePulse + (audioBoost * 0.16f)

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.24f + audioBoost * 0.25f),
                        activeColor.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * dynamicScale
                ),
                radius = maxRadius,
                center = center
            )

            // Outer telemetry tick marks
            val tickCount = 36
            val tickRadiusOuter = maxRadius * 0.94f
            val tickRadiusInner = maxRadius * 0.87f
            for (i in 0 until tickCount) {
                val angleRad = Math.toRadians((i * (360.0 / tickCount)) + rotationOuter * 0.25)
                val start = Offset(
                    x = center.x + (tickRadiusInner * cos(angleRad)).toFloat(),
                    y = center.y + (tickRadiusInner * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (tickRadiusOuter * cos(angleRad)).toFloat(),
                    y = center.y + (tickRadiusOuter * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = activeColor.copy(alpha = if (i % 3 == 0) 0.75f else 0.28f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 3 == 0) 3f else 1.5f,
                    cap = StrokeCap.Round
                )
            }

            // Segmented outer rotating arc
            val outerArcRadius = maxRadius * 0.78f
            val outerTopLeft = Offset(center.x - outerArcRadius, center.y - outerArcRadius)
            val outerSize = Size(outerArcRadius * 2f, outerArcRadius * 2f)
            for (segment in 0..2) {
                drawArc(
                    color = activeColor.copy(alpha = 0.85f),
                    startAngle = rotationOuter + segment * 120f,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner precision ring
            val innerArcRadius = maxRadius * 0.61f
            val innerTopLeft = Offset(center.x - innerArcRadius, center.y - innerArcRadius)
            val innerSize = Size(innerArcRadius * 2f, innerArcRadius * 2f)
            for (segment in 0..3) {
                drawArc(
                    color = activeColor.copy(alpha = 0.55f),
                    startAngle = rotationInner + segment * 90f,
                    sweepAngle = 48f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 3f, cap = StrokeCap.Round)
                )
            }

            // Central reactive reactor core ring
            val coreRadius = maxRadius * (0.40f + audioBoost * 0.08f)
            drawCircle(
                color = NilaColors.HudSurface,
                radius = coreRadius,
                center = center
            )
            drawCircle(
                color = activeColor,
                radius = coreRadius,
                center = center,
                style = Stroke(width = 3.5f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "NILA",
                style = MaterialTheme.typography.headlineSmall,
                color = activeColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = NilaColors.TextSecondary
            )
        }
    }
}
