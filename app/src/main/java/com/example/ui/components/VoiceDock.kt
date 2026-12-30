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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AssistantStatus
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.NeonAqua
import com.example.ui.theme.RoyalBubbleBlue

@Composable
fun VoiceDock(
    status: AssistantStatus,
    audioLevel: Float,
    isFullScreen: Boolean,
    isComposerExpanded: Boolean,
    hasMessages: Boolean,
    onMicClick: () -> Unit,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    onClearClick: () -> Unit,
    onChatClick: () -> Unit,
    onFullScreenClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isListening = status == AssistantStatus.LISTENING
    val isSpeaking = status == AssistantStatus.SPEAKING
    val isThinking = status == AssistantStatus.THINKING

    val pillLabel = when (status) {
        AssistantStatus.LISTENING -> "LISTENING..."
        AssistantStatus.SPEAKING -> "SPEAKING..."
        AssistantStatus.THINKING -> "THINKING..."
        AssistantStatus.ERROR -> "TAP TO SPEAK"
        AssistantStatus.IDLE -> "TAP TO SPEAK"
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
    ) {
        // Bottom glass dock shelf
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A2A58).copy(alpha = 0.78f),
                            Color(0xFF0A1432).copy(alpha = 0.94f),
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CyberBorderGlow.copy(alpha = 0.55f),
                            ElectricCyan.copy(alpha = 0.70f),
                            ElectricViolet.copy(alpha = 0.65f),
                            CyberBorderGlow.copy(alpha = 0.55f),
                            Color.Transparent,
                        )
                    ),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                )
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            // Left trio: Play, Stop, Clear
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                DockCircleButton(
                    icon = Icons.Rounded.PlayArrow,
                    label = "Play",
                    highlighted = isSpeaking,
                    onClick = onPlayClick,
                    tag = "dock_play_button",
                )
                DockCircleButton(
                    icon = Icons.Rounded.Stop,
                    label = "Stop",
                    highlighted = isListening || isSpeaking || isThinking,
                    onClick = onStopClick,
                    tag = "dock_stop_button",
                )
                DockCircleButton(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Clear",
                    highlighted = false,
                    enabled = hasMessages,
                    onClick = onClearClick,
                    tag = "dock_clear_button",
                )
            }

            // Center spacer reserved for protruding chibi mic orb
            Spacer(modifier = Modifier.width(114.dp))

            // Right trio: Chat, Full, More
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                DockCircleButton(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    label = "Chat",
                    highlighted = false,
                    onClick = onChatClick,
                    tag = "dock_chat_button",
                )
                DockCircleButton(
                    icon = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    label = "Full",
                    highlighted = isFullScreen,
                    onClick = onFullScreenClick,
                    tag = "dock_fullscreen_button",
                )
                DockCircleButton(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "More",
                    highlighted = isComposerExpanded,
                    onClick = onMoreClick,
                    tag = "toggle_keyboard_button",
                )
            }
        }

        // Protruding central glowing Chibi Myra Mic Orb + TAP TO SPEAK pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-6).dp),
        ) {
            ChibiMicOrb(
                status = status,
                audioLevel = audioLevel,
                orbSize = 96.dp,
                onTap = onMicClick,
            )
            // Overlapping electric-blue TAP TO SPEAK pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = (-14).dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = when (status) {
                                AssistantStatus.LISTENING -> listOf(Color(0xFF06B6D4), ElectricViolet)
                                AssistantStatus.SPEAKING -> listOf(ElectricViolet, RoyalBubbleBlue)
                                AssistantStatus.THINKING -> listOf(Color(0xFF4F46E5), ElectricCyan)
                                else -> listOf(Color(0xFF1E40AF), Color(0xFF2563EB), Color(0xFF0284C7))
                            }
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = Color(0xFFBAE6FD).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(50),
                    )
                    .clickable(onClick = onMicClick)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("primary_mic_button"),
            ) {
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.9.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ChibiMicOrb(
    status: AssistantStatus,
    audioLevel: Float,
    orbSize: Dp = 96.dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "chibi_orb")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2200
                    AssistantStatus.LISTENING -> 3200
                    AssistantStatus.SPEAKING -> 3800
                    else -> 12000
                },
                easing = LinearEasing,
            ),
            RepeatMode.Restart,
        ),
        label = "chibi_ring_rot",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = if (status == AssistantStatus.IDLE) 2400 else 950,
                easing = FastOutSlowInEasing,
            ),
            RepeatMode.Reverse,
        ),
        label = "chibi_pulse",
    )
    val smoothAudio by animateFloatAsState(
        targetValue = if (status == AssistantStatus.LISTENING) audioLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.65f),
        label = "chibi_audio",
    )
    val scale by animateFloatAsState(
        targetValue = when (status) {
            AssistantStatus.LISTENING -> 1.03f + smoothAudio * 0.10f + pulse * 0.02f
            AssistantStatus.SPEAKING -> 1.01f + pulse * 0.05f
            AssistantStatus.THINKING -> 0.99f + pulse * 0.03f
            else -> 1f + pulse * 0.015f
        },
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.72f),
        label = "chibi_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(orbSize + 20.dp)
            .testTag("primary_mic_wrapper"),
    ) {
        Canvas(modifier = Modifier.size(orbSize + 20.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = (orbSize.toPx() / 2f) + 2.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonAqua.copy(alpha = 0.42f + smoothAudio * 0.28f),
                        ElectricViolet.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = r * (1.28f + pulse * 0.12f),
                ),
                radius = r * (1.28f + pulse * 0.12f),
                center = c,
            )

            rotate(degrees = ringRotation, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(NeonAqua, ElectricCyan, ElectricViolet, NeonAqua),
                        center = c,
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        Image(
            painter = painterResource(R.drawable.myra_mic_orb),
            contentDescription = "Tap to speak with Myra",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(orbSize)
                .scale(scale)
                .clip(CircleShape)
                .border(2.dp, Color(0xFFE0F2FE).copy(alpha = 0.65f), CircleShape)
                .clickable(onClick = onTap),
        )
    }
}

@Composable
private fun DockCircleButton(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    tag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(tag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (highlighted) {
                        Brush.linearGradient(
                            listOf(ElectricCyan.copy(alpha = 0.45f), ElectricViolet.copy(alpha = 0.45f))
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(Color(0xFF3E568E).copy(alpha = 0.48f), Color(0xFF20315D).copy(alpha = 0.56f))
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = if (highlighted) ElectricCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.24f),
                    shape = CircleShape,
                ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> MistBlueText.copy(alpha = 0.45f)
                    highlighted -> Color.White
                    else -> IceWhiteText.copy(alpha = 0.95f)
                },
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = if (enabled) MistBlueText else MistBlueText.copy(alpha = 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}
