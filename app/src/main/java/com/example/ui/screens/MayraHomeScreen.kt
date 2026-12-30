package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.GEMINI_MODEL_OPTIONS
import com.example.model.MayraMood
import com.example.model.MayraPersonality
import com.example.model.MayraSheet
import com.example.model.MayraUiState
import com.example.model.MessageRole
import com.example.model.starterPromptsFor
import com.example.ui.components.AlwaysWithYouBadge
import com.example.ui.components.CompanionAvatarCircle
import com.example.ui.components.CompanionChatBubbleRow
import com.example.ui.components.GlassPanel
import com.example.ui.components.LiveClockDatePill
import com.example.ui.components.MoodExpressionBar
import com.example.ui.components.MyraLogoMark
import com.example.ui.components.MyraProPill
import com.example.ui.components.OnlineStatusPill
import com.example.ui.components.SideNavRail
import com.example.ui.components.SpecialFeaturesCard
import com.example.ui.components.VoiceDock
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.NeonAqua
import com.example.ui.theme.NeonPinkScript
import com.example.ui.theme.SoftErrorContainerCyber
import com.example.ui.theme.SoftErrorCyber

@Composable
fun MayraHomeScreen(
    uiState: MayraUiState,
    onMicClick: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSheet: (MayraSheet) -> Unit,
    onHomeNavClick: () -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleGirlfriendMode: () -> Unit,
    onMoodSelected: (MayraMood) -> Unit,
    onPlayLatest: () -> Unit,
    onStopAll: () -> Unit,
    onClearChat: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onToggleComposer: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onComposerSend: () -> Unit,
    onStarterClick: (String) -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val language = settings.language
    val isGirlfriendMode = settings.personality == MayraPersonality.GIRLFRIEND
    val modelShortLabel = remember(settings.geminiModel) {
        GEMINI_MODEL_OPTIONS.find { it.id == settings.geminiModel }?.label ?: settings.geminiModel
    }

    val previewMessages = remember(uiState.messages, settings.userName, settings.personality) {
        if (uiState.messages.isNotEmpty()) {
            uiState.messages.takeLast(3)
        } else if (settings.personality == MayraPersonality.GIRLFRIEND) {
            listOf(
                ChatMessage(
                    id = -1L,
                    role = MessageRole.MAYRA,
                    text = "Hey jaanu! ❤️ Main tumhari MYRA hoon, mera bachha. Aaj kaisa raha tumhara din, babu?",
                ),
                ChatMessage(
                    id = -2L,
                    role = MessageRole.USER,
                    text = "Thoda thak gaya hoon, pyar se baat karo na",
                ),
                ChatMessage(
                    id = -3L,
                    role = MessageRole.MAYRA,
                    text = "Aww shona, idhar aao na... Main hoon tumhare saath! Thoda paani piyo aur relax karo, mera bachha. Bolo, aaj kya hua? Main soft awaaz mein sun rahi hoon jaanu 💕",
                ),
            )
        } else if (settings.personality == MayraPersonality.CUTE_MAYA) {
            listOf(
                ChatMessage(
                    id = -1L,
                    role = MessageRole.MAYRA,
                    text = "Arre suno ${settings.userName}! Main Myra hoon, Cute Maya mode mein. Aaj kya karna hai?",
                ),
                ChatMessage(
                    id = -2L,
                    role = MessageRole.USER,
                    text = "Torch on kar do bina internet",
                ),
                ChatMessage(
                    id = -3L,
                    role = MessageRole.MAYRA,
                    text = "Accha ji! Torch, battery, volume, apps aur reminders sab offline turant chalte hain — zero API call! 😊",
                ),
            )
        } else {
            listOf(
                ChatMessage(
                    id = -1L,
                    role = MessageRole.MAYRA,
                    text = "Hello ${settings.userName}! I am MYRA. How can I help you today?",
                ),
                ChatMessage(
                    id = -2L,
                    role = MessageRole.USER,
                    text = "Mujhe ek AI assistant ke baare me batao",
                ),
                ChatMessage(
                    id = -3L,
                    role = MessageRole.MAYRA,
                    text = "Zaroor! Main MYRA hoon — aapki offline-first AI assistant. Torch, battery, apps, reminders aur notes bina internet ke chalte hain, aur complex questions Cloud AI handle karta hai.",
                ),
            )
        }
    }

    val moodTint = if (isGirlfriendMode) {
        NeonPinkScript
    } else {
        when (settings.mood) {
            MayraMood.HAPPY -> ElectricCyan
            MayraMood.THINKING -> Color(0xFF60A5FA)
            MayraMood.SURPRISED -> NeonPinkScript
            MayraMood.SAD -> ElectricViolet
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberVoid)
            .imePadding(),
    ) {
        // Full-bleed midnight cyberpunk backdrop with subtle companion artwork
        Image(
            painter = painterResource(R.drawable.myra_hero_companion),
            contentDescription = stringResource(R.string.cd_mayra_avatar),
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )

        // Atmospheric midnight vignette + neon rim tint for crisp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xAA050B1D),
                        0.28f to Color(0x38081330),
                        0.58f to Color(0x6608122E),
                        1f to Color(0xF0050A1B),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            moodTint.copy(alpha = if (uiState.status == AssistantStatus.IDLE) 0.14f else 0.28f),
                            ElectricViolet.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(380f, 520f),
                        radius = 900f,
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            val isLandscapeOrWide = maxWidth >= 600.dp

            if (uiState.isFullScreen) {
                // Full-screen companion showcase mode
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                    ) {
                        MyraLogoMark(size = 38.dp)
                        Column {
                            Text(
                                text = "MYRA",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp,
                                ),
                                color = IceWhiteText,
                            )
                            Text(
                                text = "${settings.mood.emoji} ${settings.mood.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleFullScreen,
                        shape = RoundedCornerShape(50),
                        color = CyberGlassCard.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .testTag("exit_fullscreen_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "Exit full screen",
                                tint = IceWhiteText,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Exit",
                                style = MaterialTheme.typography.labelMedium,
                                color = IceWhiteText,
                            )
                        }
                    }

                    VoiceDock(
                        status = uiState.status,
                        audioLevel = uiState.audioLevel,
                        isFullScreen = true,
                        isComposerExpanded = uiState.isComposerExpanded,
                        hasMessages = uiState.messages.isNotEmpty(),
                        onMicClick = onMicClick,
                        onPlayClick = onPlayLatest,
                        onStopClick = onStopAll,
                        onClearClick = onClearChat,
                        onChatClick = onOpenChat,
                        onFullScreenClick = onToggleFullScreen,
                        onMoreClick = onToggleComposer,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            } else if (isLandscapeOrWide) {
                // 1:1 Reference Layout for Landscape / Tablets
                LandscapeReferenceLayout(
                    uiState = uiState,
                    previewMessages = previewMessages,
                    modelShortLabel = modelShortLabel,
                    onMicClick = onMicClick,
                    onOpenChat = onOpenChat,
                    onOpenSheet = onOpenSheet,
                    onHomeNavClick = onHomeNavClick,
                    onCycleLanguage = onCycleLanguage,
                    onToggleGirlfriendMode = onToggleGirlfriendMode,
                    onMoodSelected = onMoodSelected,
                    onPlayLatest = onPlayLatest,
                    onStopAll = onStopAll,
                    onClearChat = onClearChat,
                    onToggleFullScreen = onToggleFullScreen,
                    onToggleComposer = onToggleComposer,
                    onComposerTextChange = onComposerTextChange,
                    onComposerSend = onComposerSend,
                    onReplayMessage = onReplayMessage,
                    onStopSpeaking = onStopSpeaking,
                    onCopy = { copyToClipboard(context, it) },
                    onRetry = onRetry,
                )
            } else {
                // Phone Portrait Layout preserving full visual identity & zero clipping
                PortraitCompanionLayout(
                    uiState = uiState,
                    previewMessages = previewMessages,
                    modelShortLabel = modelShortLabel,
                    onMicClick = onMicClick,
                    onOpenChat = onOpenChat,
                    onOpenSheet = onOpenSheet,
                    onHomeNavClick = onHomeNavClick,
                    onCycleLanguage = onCycleLanguage,
                    onToggleGirlfriendMode = onToggleGirlfriendMode,
                    onMoodSelected = onMoodSelected,
                    onPlayLatest = onPlayLatest,
                    onStopAll = onStopAll,
                    onClearChat = onClearChat,
                    onToggleFullScreen = onToggleFullScreen,
                    onToggleComposer = onToggleComposer,
                    onComposerTextChange = onComposerTextChange,
                    onComposerSend = onComposerSend,
                    onStarterClick = onStarterClick,
                    onReplayMessage = onReplayMessage,
                    onStopSpeaking = onStopSpeaking,
                    onCopy = { copyToClipboard(context, it) },
                    onRetry = onRetry,
                )
            }
        }
    }
}

@Composable
private fun LandscapeReferenceLayout(
    uiState: MayraUiState,
    previewMessages: List<ChatMessage>,
    modelShortLabel: String,
    onMicClick: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSheet: (MayraSheet) -> Unit,
    onHomeNavClick: () -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleGirlfriendMode: () -> Unit,
    onMoodSelected: (MayraMood) -> Unit,
    onPlayLatest: () -> Unit,
    onStopAll: () -> Unit,
    onClearChat: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onToggleComposer: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onComposerSend: () -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopy: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val settings = uiState.settings

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle right-side gradient so chat + feature card pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0x88060D21),
                        0.45f to Color.Transparent,
                        0.68f to Color(0x99060E24),
                        1f to Color(0xCC060C1E),
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                BrandTitleCluster(compact = false)
                Spacer(modifier = Modifier.weight(1f))
                GirlfriendModeChip(
                    active = settings.personality == MayraPersonality.GIRLFRIEND,
                    onClick = onToggleGirlfriendMode,
                )
                Spacer(modifier = Modifier.width(8.dp))
                LanguageMiniChip(languageShort = settings.language.shortLabel, onClick = onCycleLanguage)
                Spacer(modifier = Modifier.width(8.dp))
                if (uiState.lastResponseSource != null) {
                    val isOff = uiState.lastResponseSource == com.example.model.MessageSource.OFFLINE
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOff) Color(0xFF064E3B).copy(alpha = 0.85f) else ElectricViolet.copy(alpha = 0.32f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isOff) Color(0xFF34D399) else ElectricViolet.copy(alpha = 0.72f),
                        ),
                    ) {
                        Text(
                            text = if (isOff) "⚡ Offline" else "☁️ Cloud",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (isOff) Color(0xFF6EE7B7) else IceWhiteText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                OnlineStatusPill(
                    isOnline = uiState.isOnline,
                    hasApiKey = uiState.hasGeminiApiKey,
                    onClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                )
                Spacer(modifier = Modifier.width(8.dp))
                LiveClockDatePill()
            }

            // Main 3-zone body
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                // Left floating nav rail
                SideNavRail(
                    activeSheet = uiState.activeSheet,
                    hasApiKey = uiState.hasGeminiApiKey,
                    compact = false,
                    onHomeClick = onHomeNavClick,
                    onSkillsClick = { onOpenSheet(MayraSheet.SKILLS) },
                    onPluginsClick = { onOpenSheet(MayraSheet.PLUGINS) },
                    onMemoryClick = { onOpenSheet(MayraSheet.MEMORY) },
                    onSettingsClick = { onOpenSheet(MayraSheet.SETTINGS) },
                    onProClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                    modifier = Modifier.align(Alignment.CenterVertically),
                )

                // Center hero breathing space for Myra portrait + subtle neon ring arcs
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                ) {
                    CurvedOrbitAccent(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .padding(bottom = 16.dp),
                    )
                }

                // Right companion chat, features card & mood bar
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 6.dp, end = 6.dp, bottom = 12.dp),
                ) {
                    ErrorBannerIfPresent(
                        errorMessage = uiState.errorMessage,
                        canRetry = uiState.lastFailedPrompt != null,
                        onRetry = onRetry,
                    )

                    previewMessages.forEach { msg ->
                        val isSpeakingThis = uiState.activeSpeakingMessageId == msg.id &&
                            uiState.status == AssistantStatus.SPEAKING
                        CompanionChatBubbleRow(
                            message = msg,
                            isSpeaking = isSpeakingThis,
                            showActions = msg.id > 0L,
                            onPlayToggle = {
                                if (isSpeakingThis) onStopSpeaking() else onReplayMessage(msg)
                            },
                            onCopy = { onCopy(msg.text) },
                            onOpenChat = onOpenChat,
                        )
                    }

                    if (uiState.status == AssistantStatus.THINKING || uiState.streamingReply.isNotBlank()) {
                        StreamingHomeBubble(text = uiState.streamingReply)
                    }

                    if (settings.showFeaturesCard) {
                        SpecialFeaturesCard(
                            hasApiKey = uiState.hasGeminiApiKey,
                            memoryCount = uiState.memories.size,
                        )
                    }

                    AlwaysWithYouBadge(modifier = Modifier.align(Alignment.End))

                    MoodExpressionBar(
                        selectedMood = settings.mood,
                        onMoodSelected = onMoodSelected,
                    )
                }
            }

            InlineComposerBar(
                visible = uiState.isComposerExpanded,
                text = uiState.composerText,
                isThinking = uiState.status == AssistantStatus.THINKING,
                onTextChange = onComposerTextChange,
                onSend = onComposerSend,
            )

            // Bottom dock with corner Myra Pro pill
            Box(modifier = Modifier.fillMaxWidth()) {
                VoiceDock(
                    status = uiState.status,
                    audioLevel = uiState.audioLevel,
                    isFullScreen = false,
                    isComposerExpanded = uiState.isComposerExpanded,
                    hasMessages = uiState.messages.isNotEmpty(),
                    onMicClick = onMicClick,
                    onPlayClick = onPlayLatest,
                    onStopClick = onStopAll,
                    onClearClick = onClearChat,
                    onChatClick = onOpenChat,
                    onFullScreenClick = onToggleFullScreen,
                    onMoreClick = onToggleComposer,
                )
                MyraProPill(
                    hasApiKey = uiState.hasGeminiApiKey,
                    modelLabel = modelShortLabel,
                    onClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 70.dp),
                )
            }
        }
    }
}

@Composable
private fun PortraitCompanionLayout(
    uiState: MayraUiState,
    previewMessages: List<ChatMessage>,
    modelShortLabel: String,
    onMicClick: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSheet: (MayraSheet) -> Unit,
    onHomeNavClick: () -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleGirlfriendMode: () -> Unit,
    onMoodSelected: (MayraMood) -> Unit,
    onPlayLatest: () -> Unit,
    onStopAll: () -> Unit,
    onClearChat: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onToggleComposer: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onComposerSend: () -> Unit,
    onStarterClick: (String) -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopy: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val settings = uiState.settings
    val starters = remember(settings.language) { starterPromptsFor(settings.language) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top header bar matching reference
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            BrandTitleCluster(compact = true)
            Spacer(modifier = Modifier.weight(1f))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LanguageMiniChip(languageShort = settings.language.shortLabel, onClick = onCycleLanguage)
                    OnlineStatusPill(
                        isOnline = uiState.isOnline,
                        hasApiKey = uiState.hasGeminiApiKey,
                        onClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GirlfriendModeChip(
                        active = settings.personality == MayraPersonality.GIRLFRIEND,
                        onClick = onToggleGirlfriendMode,
                    )
                    LiveClockDatePill()
                }
            }
        }

        // Scrollable companion stage
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
        ) {
            // Hero stage row: left glass nav rail + Myra portrait showcase + live status badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(368.dp),
            ) {
                SideNavRail(
                    activeSheet = uiState.activeSheet,
                    hasApiKey = uiState.hasGeminiApiKey,
                    compact = true,
                    onHomeClick = onHomeNavClick,
                    onSkillsClick = { onOpenSheet(MayraSheet.SKILLS) },
                    onPluginsClick = { onOpenSheet(MayraSheet.PLUGINS) },
                    onMemoryClick = { onOpenSheet(MayraSheet.MEMORY) },
                    onSettingsClick = { onOpenSheet(MayraSheet.SETTINGS) },
                    onProClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                    modifier = Modifier.align(Alignment.CenterStart),
                )

                // Live listening/status pill floating near bottom-right of hero portrait
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 6.dp),
                ) {
                    AlwaysWithYouBadge()
                    MyraProPill(
                        hasApiKey = uiState.hasGeminiApiKey,
                        modelLabel = modelShortLabel,
                        onClick = { onOpenSheet(MayraSheet.PRO_API_KEY) },
                    )
                }

                // Live speech transcript pill when listening
                if (uiState.status == AssistantStatus.LISTENING || uiState.status == AssistantStatus.SPEAKING) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CyberGlassCard.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 4.dp, top = 4.dp)
                            .testTag("mayra_status_badge"),
                    ) {
                        Text(
                            text = when {
                                uiState.status == AssistantStatus.LISTENING && uiState.liveTranscript.isNotBlank() ->
                                    "“${uiState.liveTranscript}”"
                                uiState.status == AssistantStatus.LISTENING && uiState.voiceLoopActive ->
                                    "Listening (Hands-free)..."
                                uiState.status == AssistantStatus.LISTENING -> "Listening..."
                                uiState.voiceLoopActive -> "Speaking · bol kar roko"
                                else -> "Speaking..."
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IceWhiteText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            ErrorBannerIfPresent(
                errorMessage = uiState.errorMessage,
                canRetry = uiState.lastFailedPrompt != null,
                onRetry = onRetry,
            )

            // Glass chat preview panel with asymmetric bubbles
            GlassPanel(
                shape = RoundedCornerShape(22.dp),
                containerAlpha = 0.56f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mayra_reply_card"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (uiState.messages.isEmpty()) "Companion Preview" else "Recent Chat",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IceWhiteText,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (uiState.messages.isEmpty()) "Open Chat" else "Full Chat (${uiState.messages.size})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenChat)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("view_full_chat_button"),
                        )
                    }

                    previewMessages.forEach { msg ->
                        val isSpeakingThis = uiState.activeSpeakingMessageId == msg.id &&
                            uiState.status == AssistantStatus.SPEAKING
                        CompanionChatBubbleRow(
                            message = msg,
                            isSpeaking = isSpeakingThis,
                            showActions = msg.id > 0L,
                            onPlayToggle = {
                                if (isSpeakingThis) onStopSpeaking() else onReplayMessage(msg)
                            },
                            onCopy = { onCopy(msg.text) },
                            onOpenChat = onOpenChat,
                        )
                    }

                    if (uiState.status == AssistantStatus.THINKING || uiState.streamingReply.isNotBlank()) {
                        StreamingHomeBubble(text = uiState.streamingReply)
                    }
                }
            }

            // Quick starter chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                starters.forEachIndexed { index, starter ->
                    AssistChip(
                        onClick = { onStarterClick(starter.prompt) },
                        label = {
                            Text(
                                text = starter.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = IceWhiteText,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = NeonAqua,
                                modifier = Modifier.size(15.dp),
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CyberGlassCard.copy(alpha = 0.72f),
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = CyberBorderGlow.copy(alpha = 0.50f),
                        ),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("starter_chip_$index"),
                    )
                }
            }

            // Mood & Expressions bar
            MoodExpressionBar(
                selectedMood = settings.mood,
                onMoodSelected = onMoodSelected,
            )

            // Signature "My Special Features:" glass card (toggleable in Plugins)
            if (settings.showFeaturesCard) {
                SpecialFeaturesCard(
                    hasApiKey = uiState.hasGeminiApiKey,
                    memoryCount = uiState.memories.size,
                )
            }

            Spacer(modifier = Modifier.height(64.dp))
        }

        InlineComposerBar(
            visible = uiState.isComposerExpanded,
            text = uiState.composerText,
            isThinking = uiState.status == AssistantStatus.THINKING,
            onTextChange = onComposerTextChange,
            onSend = onComposerSend,
        )

        VoiceDock(
            status = uiState.status,
            audioLevel = uiState.audioLevel,
            isFullScreen = false,
            isComposerExpanded = uiState.isComposerExpanded,
            hasMessages = uiState.messages.isNotEmpty(),
            onMicClick = onMicClick,
            onPlayClick = onPlayLatest,
            onStopClick = onStopAll,
            onClearClick = onClearChat,
            onChatClick = onOpenChat,
            onFullScreenClick = onToggleFullScreen,
            onMoreClick = onToggleComposer,
        )
    }
}

@Composable
private fun BrandTitleCluster(compact: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
    ) {
        MyraLogoMark(size = if (compact) 40.dp else 50.dp)
        Column {
            Text(
                text = "MYRA",
                style = (if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayLarge).copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 25.sp else 32.sp,
                    lineHeight = if (compact) 26.sp else 33.sp,
                    letterSpacing = 1.6.sp,
                ),
                color = IceWhiteText,
            )
            Text(
                text = "Your AI Companion",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 13.sp,
                ),
                color = IceWhiteText.copy(alpha = 0.90f),
            )
            if (!compact) {
                Text(
                    text = "Always with you...",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontStyle = FontStyle.Italic,
                        fontSize = 11.sp,
                    ),
                    color = MistBlueText,
                )
            }
        }
    }
}

@Composable
private fun LanguageMiniChip(
    languageShort: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = CyberGlassCard.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.48f)),
        modifier = Modifier.testTag("language_cycle_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Translate,
                contentDescription = "Language",
                tint = ElectricCyan,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = languageShort,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = IceWhiteText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GirlfriendModeChip(
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (active) Color(0xFF6B1B54).copy(alpha = 0.88f) else CyberGlassCard.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (active) 1.3.dp else 1.dp,
            color = if (active) NeonPinkScript else NeonPinkScript.copy(alpha = 0.45f),
        ),
        modifier = Modifier.testTag("gf_mode_chip"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Girlfriend Mode",
                tint = NeonPinkScript,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = if (active) "GF On" else "GF Mode",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = IceWhiteText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StreamingHomeBubble(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompanionAvatarCircle(size = 34.dp, glowing = true)
        Spacer(modifier = Modifier.width(8.dp))
        val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .clip(shape)
                .background(CyberGlassCard.copy(alpha = 0.88f))
                .border(1.dp, ElectricViolet.copy(alpha = 0.75f), shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (text.isBlank()) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = ElectricCyan,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Thinking...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistBlueText,
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = IceWhiteText,
                )
            }
        }
    }
}

@Composable
private fun ErrorBannerIfPresent(
    errorMessage: String?,
    canRetry: Boolean,
    onRetry: () -> Unit,
) {
    AnimatedVisibility(
        visible = errorMessage != null,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
    ) {
        errorMessage?.let { errText ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftErrorContainerCyber.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, SoftErrorCyber.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("error_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = errText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = Color(0xFFFFE4E8),
                        modifier = Modifier.weight(1f),
                    )
                    if (canRetry) {
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Retry", color = ElectricCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineComposerBar(
    visible: Boolean,
    text: String,
    isThinking: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xE00A1432))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "Myra se kuch bhi pucho...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistBlueText,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CyberGlassCard.copy(alpha = 0.85f),
                    unfocusedContainerColor = CyberGlassCard.copy(alpha = 0.65f),
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.5f),
                    focusedTextColor = IceWhiteText,
                    unfocusedTextColor = IceWhiteText,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_composer_input"),
            )
            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank() && !isThinking,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041C2E),
                    disabledContainerColor = CyberGlassCard,
                    disabledContentColor = MistBlueText.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .testTag("home_composer_send_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CurvedOrbitAccent(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawArc(
            brush = Brush.horizontalGradient(listOf(NeonAqua.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.5f))),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.1f),
            size = Size(w * 0.84f, h * 0.8f),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

internal fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Myra", text))
}
