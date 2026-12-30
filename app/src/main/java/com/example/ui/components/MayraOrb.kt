package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AssistantStatus
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun MayraOrb(
    status: AssistantStatus,
    audioLevel: Float,
    orbSize: Dp = 216.dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val errorColor = MaterialTheme.colorScheme.error

    val infiniteTransition = rememberInfiniteTransition(label = "mayra_orb_motion")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.LISTENING -> 950
                    AssistantStatus.SPEAKING -> 1150
                    AssistantStatus.THINKING -> 1400
                    else -> 3200
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath_phase",
    )

    val ringRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2600
                    AssistantStatus.SPEAKING -> 4200
                    AssistantStatus.LISTENING -> 5400
                    else -> 14000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_rotation",
    )

    val smoothedAudio by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING) audioLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.65f),
        label = "smoothed_audio",
    )

    val orbScale by animateFloatAsState(
        targetValue = when (status) {
            AssistantStatus.LISTENING -> 1.0f + (smoothedAudio * 0.14f) + (breathPhase * 0.03f)
            AssistantStatus.SPEAKING -> 1.0f + (breathPhase * 0.07f)
            AssistantStatus.THINKING -> 0.96f + (breathPhase * 0.06f)
            else -> 0.98f + (breathPhase * 0.03f)
        },
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.72f),
        label = "orb_scale",
    )

    val activeAccent = when (status) {
        AssistantStatus.ERROR -> errorColor
        AssistantStatus.LISTENING -> tertiaryColor
        AssistantStatus.SPEAKING -> primaryColor
        AssistantStatus.THINKING -> secondaryColor
        AssistantStatus.IDLE -> primaryColor
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mayra_orb_art_1798612728201)
    } else {
        null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize + 72.dp)
            .testTag("mayra_orb_container"),
    ) {
        // Luminous animated aura & harmonic rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.36f
            val auraRadius = baseRadius * (1.18f + breathPhase * 0.16f + smoothedAudio * 0.22f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.36f + smoothedAudio * 0.22f),
                        secondaryColor.copy(alpha = 0.16f),
                        activeAccent.copy(alpha = 0f),
                    ),
                    center = center,
                    radius = auraRadius,
                ),
                radius = auraRadius,
                center = center,
            )

            // Outer rotating silk arc
            rotate(degrees = ringRotation, pivot = center) {
                val ringRadius = baseRadius * (1.07f + smoothedAudio * 0.12f)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.05f),
                            activeAccent.copy(alpha = 0.72f),
                            tertiaryColor.copy(alpha = 0.85f),
                            secondaryColor.copy(alpha = 0.4f),
                            activeAccent.copy(alpha = 0.05f),
                        ),
                        center = center,
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(
                        width = if (status == AssistantStatus.THINKING) 5.dp.toPx() else 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    ),
                )
            }

            // Counter-rotating delicate halo ring
            rotate(degrees = -ringRotation * 0.65f, pivot = center) {
                val innerRing = baseRadius * (1.17f + breathPhase * 0.05f)
                drawArc(
                    color = secondaryColor.copy(alpha = if (status == AssistantStatus.IDLE) 0.22f else 0.45f),
                    startAngle = 35f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRing, center.y - innerRing),
                    size = Size(innerRing * 2f, innerRing * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = tertiaryColor.copy(alpha = if (status == AssistantStatus.IDLE) 0.18f else 0.40f),
                    startAngle = 215f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRing, center.y - innerRing),
                    size = Size(innerRing * 2f, innerRing * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        // Core ethereal lotus glass orb image
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(orbSize)
                .scale(orbScale)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = tertiaryColor),
                    onClick = onTap,
                )
                .testTag("mayra_orb_button"),
        ) {
            AsyncImage(
                model = R.drawable.img_mayra_orb_art_1798612728201,
                contentDescription = stringResource(R.string.cd_mayra_avatar),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(1f),
            )
        }
    }
}

@Composable
fun VoiceWaveformStrip(
    status: AssistantStatus,
    audioLevel: Float,
    modifier: Modifier = Modifier,
) {
    val active = status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING
    val primaryColor = if (status == AssistantStatus.LISTENING) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.height(34.dp),
    ) {
        Canvas(modifier = Modifier.size(width = 160.dp, height = 30.dp)) {
            val barCount = 13
            val barWidth = 4.dp.toPx()
            val gap = (size.width - barCount * barWidth) / (barCount - 1)
            val centerY = size.height / 2f

            for (i in 0 until barCount) {
                val centerWeight = 1f - kotlin.math.abs((i - (barCount - 1) / 2f) / ((barCount - 1) / 2f))
                val wave = ((sin(wavePhase + i * 0.72f) + 1f) / 2f)
                val heightFraction = when {
                    status == AssistantStatus.LISTENING ->
                        (0.18f + (0.35f + audioLevel * 0.7f) * wave * (0.45f + centerWeight * 0.55f))
                    status == AssistantStatus.SPEAKING ->
                        (0.20f + 0.72f * wave * (0.4f + centerWeight * 0.6f))
                    status == AssistantStatus.THINKING ->
                        (0.18f + 0.34f * wave * centerWeight)
                    else -> 0.14f + 0.08f * centerWeight
                }.coerceIn(0.14f, 1f)

                val barHeight = size.height * heightFraction
                val left = i * (barWidth + gap)
                val color = if (i % 2 == 0) primaryColor else secondaryColor
                drawRoundRect(
                    color = color.copy(alpha = if (active) 0.92f else 0.35f),
                    topLeft = Offset(left, centerY - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }
    }
}
