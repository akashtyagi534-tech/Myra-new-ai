package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ChatMessage
import com.example.model.MayraMood
import com.example.model.MayraSheet
import com.example.model.MessageRole
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.NeonAqua
import com.example.ui.theme.NeonPinkScript
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ProGoldDark
import com.example.ui.theme.ProGoldEnd
import com.example.ui.theme.ProGoldStart
import com.example.ui.theme.RoyalBubbleBlue
import com.example.ui.theme.RoyalBubbleLight
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerAlpha: Float = 0.62f,
    borderColor: Color = CyberBorderGlow.copy(alpha = 0.48f),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CyberGlassCard.copy(alpha = containerAlpha + 0.10f),
                        Color(0xFF101C40).copy(alpha = containerAlpha),
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        borderColor,
                        ElectricViolet.copy(alpha = 0.30f),
                        ElectricCyan.copy(alpha = 0.28f),
                    )
                ),
                shape = shape,
            ),
        content = content,
    )
}

@Composable
fun MyraLogoMark(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            // Soft glowing radial aura behind emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = 0.45f),
                        ElectricViolet.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.56f,
                ),
                radius = w * 0.56f,
            )

            // Stylized neon M crest
            val mPath = Path().apply {
                moveTo(w * 0.16f, h * 0.78f)
                lineTo(w * 0.16f, h * 0.24f)
                lineTo(w * 0.50f, h * 0.62f)
                lineTo(w * 0.84f, h * 0.24f)
                lineTo(w * 0.84f, h * 0.78f)
            }
            // Outer glow stroke
            drawPath(
                path = mPath,
                brush = Brush.linearGradient(
                    colors = listOf(NeonAqua, ElectricCyan, ElectricViolet),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
                style = Stroke(width = w * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                alpha = 0.30f,
            )
            // Crisp inner neon stroke
            drawPath(
                path = mPath,
                brush = Brush.linearGradient(
                    colors = listOf(NeonAqua, Color(0xFF7DD3FC), ElectricViolet),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Diamond spark at crown
            val spark = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                lineTo(w * 0.57f, h * 0.21f)
                lineTo(w * 0.50f, h * 0.34f)
                lineTo(w * 0.43f, h * 0.21f)
                close()
            }
            drawPath(path = spark, color = Color(0xFFE0F7FF))
        }
    }
}

@Composable
fun OnlineStatusPill(
    isOnline: Boolean,
    hasApiKey: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor = when {
        !isOnline -> Color(0xFFF59E0B)
        !hasApiKey -> Color(0xFF38BDF8)
        else -> OnlineGreen
    }
    val label = when {
        !isOnline -> "Offline"
        !hasApiKey -> "Add Key"
        else -> "Online"
    }

    val pulse = rememberInfiniteTransition(label = "online_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "online_dot_alpha",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = CyberGlassCard.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
        modifier = modifier.testTag("online_status_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = IceWhiteText,
                maxLines = 1,
            )
            Icon(
                imageVector = when {
                    !isOnline -> Icons.Rounded.WifiOff
                    !hasApiKey -> Icons.Rounded.Key
                    else -> Icons.Rounded.Wifi
                },
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
fun LiveClockDatePill(modifier: Modifier = Modifier) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val delayMs = 30_000L - (nowMillis % 30_000L)
            delay(delayMs.coerceAtLeast(1000L))
        }
    }
    val timeText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(nowMillis))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CyberGlassCard.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.42f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                ),
                color = IceWhiteText,
                maxLines = 1,
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                ),
                color = MistBlueText,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SideNavRail(
    activeSheet: MayraSheet,
    hasApiKey: Boolean,
    compact: Boolean,
    onHomeClick: () -> Unit,
    onSkillsClick: () -> Unit,
    onPluginsClick: () -> Unit,
    onMemoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onProClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val railWidth = if (compact) 56.dp else 78.dp
    val tileSize = if (compact) 34.dp else 48.dp

    GlassPanel(
        shape = RoundedCornerShape(if (compact) 18.dp else 26.dp),
        containerAlpha = 0.56f,
        modifier = modifier
            .width(railWidth)
            .padding(vertical = 2.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (compact) 6.dp else 12.dp, horizontal = 3.dp),
        ) {
            NavRailItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = activeSheet == MayraSheet.NONE,
                accentColor = ElectricCyan,
                tileSize = tileSize,
                compact = compact,
                onClick = onHomeClick,
                tag = "nav_home",
            )
            NavRailItem(
                label = "Skills",
                icon = Icons.Rounded.SmartToy,
                selected = activeSheet == MayraSheet.SKILLS,
                accentColor = Color(0xFF60A5FA),
                tileSize = tileSize,
                compact = compact,
                onClick = onSkillsClick,
                tag = "nav_skills",
            )
            NavRailItem(
                label = "Plugins",
                icon = Icons.Rounded.Extension,
                selected = activeSheet == MayraSheet.PLUGINS,
                accentColor = NeonAqua,
                tileSize = tileSize,
                compact = compact,
                onClick = onPluginsClick,
                tag = "nav_plugins",
            )
            NavRailItem(
                label = "Memory",
                icon = Icons.Rounded.Psychology,
                selected = activeSheet == MayraSheet.MEMORY,
                accentColor = Color(0xFFE879F9),
                tileSize = tileSize,
                compact = compact,
                onClick = onMemoryClick,
                tag = "nav_memory",
            )
            NavRailItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = activeSheet == MayraSheet.SETTINGS,
                accentColor = Color(0xFFC4B5FD),
                tileSize = tileSize,
                compact = compact,
                onClick = onSettingsClick,
                tag = "nav_settings",
            )
            NavRailItem(
                label = if (hasApiKey) "Pro" else "Key",
                icon = Icons.Rounded.WorkspacePremium,
                selected = activeSheet == MayraSheet.PRO_API_KEY,
                accentColor = ProGoldStart,
                tileSize = tileSize,
                compact = compact,
                showBadgeDot = !hasApiKey,
                onClick = onProClick,
                tag = "nav_pro",
            )
        }
    }
}

@Composable
private fun NavRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    tileSize: Dp,
    compact: Boolean,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit,
    tag: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp)
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(tileSize)
                    .clip(RoundedCornerShape(if (compact) 12.dp else 15.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = if (selected) {
                                listOf(
                                    accentColor.copy(alpha = 0.42f),
                                    ElectricViolet.copy(alpha = 0.34f),
                                )
                            } else {
                                listOf(
                                    Color(0xFF4A66A6).copy(alpha = 0.34f),
                                    Color(0xFF233262).copy(alpha = 0.36f),
                                )
                            }
                        )
                    )
                    .border(
                        width = if (selected) 1.4.dp else 0.8.dp,
                        color = if (selected) accentColor.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(if (compact) 12.dp else 15.dp),
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else accentColor.copy(alpha = 0.95f),
                    modifier = Modifier.size(if (compact) 18.dp else 24.dp),
                )
            }
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(ProGoldEnd)
                        .border(1.dp, Color(0xFF0A1430), CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 8.5.sp else 11.sp,
                lineHeight = if (compact) 10.sp else 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) IceWhiteText else MistBlueText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SpecialFeaturesCard(
    hasApiKey: Boolean,
    memoryCount: Int,
    modifier: Modifier = Modifier,
) {
    val features = remember(hasApiKey, memoryCount) {
        listOf(
            "Natural Hindi + English Voice",
            "3D Companion Avatar & Chibi Orb",
            if (hasApiKey) "Gemini BYOK AI Connected" else "Gemini BYOK AI (Add Key)",
            "Voice & Chat Assistant",
            "Skills & Companion Plugins",
            "Moods & Expressions",
            if (memoryCount > 0) "Memory Recall ($memoryCount saved)" else "Private On-Device Memory",
        )
    }

    GlassPanel(
        shape = RoundedCornerShape(18.dp),
        containerAlpha = 0.62f,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = ProGoldStart,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "My Special Features:",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                    ),
                    color = IceWhiteText,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            features.forEach { feature ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = OnlineGreen,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = feature,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 16.sp),
                        color = IceWhiteText.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun MoodExpressionBar(
    selectedMood: MayraMood,
    onMoodSelected: (MayraMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPanel(
        shape = RoundedCornerShape(20.dp),
        containerAlpha = 0.58f,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            MayraMood.entries.forEach { mood ->
                val active = mood == selectedMood
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) {
                                Brush.linearGradient(
                                    listOf(
                                        ElectricCyan.copy(alpha = 0.28f),
                                        ElectricViolet.copy(alpha = 0.34f),
                                    )
                                )
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .border(
                            width = if (active) 1.dp else 0.dp,
                            color = if (active) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onMoodSelected(mood) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("mood_${mood.name.lowercase()}"),
                ) {
                    Text(
                        text = mood.emoji,
                        fontSize = 22.sp,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) IceWhiteText else MistBlueText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun AlwaysWithYouBadge(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Text(
            text = "Always with you...",
            style = MaterialTheme.typography.labelLarge.copy(
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                letterSpacing = 0.3.sp,
            ),
            color = NeonPinkScript,
        )
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color(0xFFFB7185),
            modifier = Modifier.size(13.dp),
        )
    }
}

@Composable
fun CompanionAvatarCircle(
    size: Dp = 36.dp,
    glowing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(
                width = if (glowing) 2.dp else 1.4.dp,
                brush = Brush.linearGradient(listOf(NeonAqua, ElectricViolet)),
                shape = CircleShape,
            ),
    ) {
        Image(
            painter = painterResource(R.drawable.myra_avatar_face),
            contentDescription = "Myra",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
fun UserAvatarCircle(
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8)))
            )
            .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = "User",
            tint = Color.White,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@Composable
fun CompanionChatBubbleRow(
    message: ChatMessage,
    isSpeaking: Boolean,
    showActions: Boolean,
    onPlayToggle: () -> Unit,
    onCopy: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUser = message.role == MessageRole.USER
    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
        modifier = modifier.fillMaxWidth(),
    ) {
        if (!isUser) {
            CompanionAvatarCircle(size = 34.dp, glowing = isSpeaking)
            Spacer(modifier = Modifier.width(8.dp))
        }

        val shape = RoundedCornerShape(
            topStart = if (isUser) 18.dp else 6.dp,
            topEnd = if (isUser) 6.dp else 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 18.dp,
        )

        Column(
            modifier = Modifier
                .widthIn(max = 285.dp)
                .clip(shape)
                .background(
                    brush = if (isUser) {
                        Brush.linearGradient(listOf(RoyalBubbleLight, RoyalBubbleBlue))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                CyberGlassCard.copy(alpha = 0.86f),
                                Color(0xFF132048).copy(alpha = 0.88f),
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> Color(0xFF93C5FD).copy(alpha = 0.55f)
                        isSpeaking -> ElectricCyan.copy(alpha = 0.85f)
                        else -> CyberBorderGlow.copy(alpha = 0.45f)
                    },
                    shape = shape,
                )
                .clickable(onClick = onOpenChat)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                ),
                color = IceWhiteText,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
            if (!isUser && showActions) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPlayToggle)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("home_replay_button"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) "Stop" else "Play",
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isSpeaking) "Stop" else "Play",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onCopy)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("home_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = MistBlueText,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistBlueText,
                        )
                    }
                }
            }
        }

        if (isUser) {
            Spacer(modifier = Modifier.width(8.dp))
            UserAvatarCircle(size = 32.dp)
        }
    }
}

@Composable
fun MyraProPill(
    hasApiKey: Boolean,
    modelLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color(0xFF1F1C36).copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(listOf(ProGoldStart, ProGoldEnd)),
        ),
        modifier = modifier.testTag("myra_pro_pill"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(ProGoldStart, ProGoldEnd))),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = ProGoldDark,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column {
                Text(
                    text = if (hasApiKey) "MYRA Pro · Active" else "MYRA Pro · BYOK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        lineHeight = 12.sp,
                    ),
                    color = ProGoldStart,
                    maxLines = 1,
                )
                Text(
                    text = if (hasApiKey) modelLabel else "Tap to add Gemini API Key",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                    ),
                    color = IceWhiteText.copy(alpha = 0.86f),
                    maxLines = 1,
                )
            }
        }
    }
}
