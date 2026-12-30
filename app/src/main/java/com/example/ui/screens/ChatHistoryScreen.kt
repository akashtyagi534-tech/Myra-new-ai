package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraPersonality
import com.example.model.MayraUiState
import com.example.model.MessageRole
import com.example.model.MessageSource
import com.example.ui.components.CompanionAvatarCircle
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.CyberVoid
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.RoyalBubbleBlue
import com.example.ui.theme.RoyalBubbleLight
import com.example.ui.theme.SoftErrorCyber

@Composable
fun ChatHistoryScreen(
    uiState: MayraUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSendText: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onMicClick: () -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onRequestClearChat: () -> Unit,
    onConfirmClearChat: () -> Unit,
    onDismissClearChat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val language = uiState.settings.language

    LaunchedEffect(uiState.messages.size, uiState.streamingReply.length) {
        val total = uiState.messages.size +
            if (uiState.streamingReply.isNotBlank() || uiState.status == AssistantStatus.THINKING) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    if (uiState.showClearChatDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearChat,
            containerColor = Color(0xFF101C40),
            titleContentColor = IceWhiteText,
            textContentColor = MistBlueText,
            title = {
                Text(if (language == MayraLanguage.ENGLISH) "Start a fresh chat?" else "Nayi baat-cheet shuru karein?")
            },
            text = {
                Text(
                    if (language == MayraLanguage.ENGLISH) {
                        "This will clear your saved conversation with Myra on this device."
                    } else {
                        "Kya aap Myra ke saath purani chat history clear karna chahte hain?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmClearChat,
                    modifier = Modifier.testTag("confirm_clear_chat_button"),
                ) {
                    Text(stringResource(R.string.action_clear), color = SoftErrorCyber)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissClearChat) {
                    Text(stringResource(R.string.action_cancel), color = ElectricCyan)
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberVoid)
            .imePadding(),
    ) {
        // Subtle ambient portrait glow behind chat
        Image(
            painter = painterResource(R.drawable.myra_hero_companion),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.16f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xD8060C1E),
                            Color(0xCC0A1432),
                            Color(0xEE050A1B),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.Center),
        ) {
            // Glass Top Bar
            Surface(
                color = CyberGlassCard.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = IceWhiteText,
                        )
                    }
                    CompanionAvatarCircle(size = 38.dp, glowing = uiState.status == AssistantStatus.SPEAKING)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MYRA · AI Companion",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IceWhiteText,
                        )
                        val modeTag = when (uiState.settings.personality) {
                            MayraPersonality.GIRLFRIEND -> "Girlfriend Mode 💖 · Soft Voice"
                            MayraPersonality.CUTE_MAYA -> "Cute Maya ✨ · Soft Voice"
                            MayraPersonality.PROFESSIONAL -> "Assistant 💼 · Pro Mode"
                            else -> "${uiState.settings.mood.emoji} ${uiState.settings.mood.label}"
                        }
                        Text(
                            text = "${language.shortLabel} · $modeTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.settings.personality == MayraPersonality.GIRLFRIEND) {
                                Color(0xFFF472B6)
                            } else {
                                ElectricCyan
                            },
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MistBlueText,
                        )
                    }
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onRequestClearChat,
                            modifier = Modifier.testTag("clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_clear_chat),
                                tint = MistBlueText,
                            )
                        }
                    }
                }
            }

            if (uiState.messages.isEmpty() && uiState.streamingReply.isBlank() && uiState.status != AssistantStatus.THINKING) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                ) {
                    CompanionAvatarCircle(size = 84.dp, glowing = true)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Hello ${uiState.settings.userName}!",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IceWhiteText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (language == MayraLanguage.ENGLISH) {
                            "Type below or tap the mic to start talking with Myra."
                        } else {
                            "Neeche message likhein ya mic dabakar Myra se baat shuru karein."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistBlueText,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    items(uiState.messages, key = { it.id }) { message ->
                        val isSpeakingThis = uiState.activeSpeakingMessageId == message.id &&
                            uiState.status == AssistantStatus.SPEAKING
                        ChatBubble(
                            message = message,
                            isSpeaking = isSpeakingThis,
                            onPlayToggle = {
                                if (isSpeakingThis) onStopSpeaking() else onReplayMessage(message)
                            },
                            onCopy = { copyToClipboard(context, message.text) },
                        )
                    }

                    if (uiState.status == AssistantStatus.THINKING || uiState.streamingReply.isNotBlank()) {
                        item(key = "streaming_item") {
                            StreamingMayraBubble(text = uiState.streamingReply)
                        }
                    }
                }
            }

            if (uiState.pendingAction != null) {
                Surface(
                    color = Color(0xFF1F2A56).copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Draft pending: ${uiState.pendingAction.summary} · Bolo 'haan bhej do' ya 'cancel'.",
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhiteText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // Bottom glass composer bar
            Surface(
                color = Color(0xFF0E1B3E).copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    IconButton(
                        onClick = onMicClick,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (uiState.status == AssistantStatus.LISTENING) {
                                ElectricViolet
                            } else {
                                CyberGlassCard
                            },
                            contentColor = if (uiState.status == AssistantStatus.LISTENING) {
                                Color.White
                            } else {
                                ElectricCyan
                            },
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.dp, ElectricCyan.copy(alpha = 0.5f), CircleShape)
                            .testTag("chat_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.status == AssistantStatus.LISTENING) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.Mic
                            },
                            contentDescription = stringResource(R.string.cd_mic_start),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    OutlinedTextField(
                        value = uiState.composerText,
                        onValueChange = onComposerTextChange,
                        placeholder = {
                            Text(
                                text = if (language == MayraLanguage.ENGLISH) {
                                    "Write to Myra..."
                                } else {
                                    "Myra ko message likhein..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistBlueText,
                            )
                        },
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CyberGlassCard.copy(alpha = 0.9f),
                            unfocusedContainerColor = CyberGlassCard.copy(alpha = 0.65f),
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.45f),
                            focusedTextColor = IceWhiteText,
                            unfocusedTextColor = IceWhiteText,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendText() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_composer_input"),
                    )

                    IconButton(
                        onClick = onSendText,
                        enabled = uiState.composerText.isNotBlank() && uiState.status != AssistantStatus.THINKING,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = RoyalBubbleLight,
                            contentColor = Color.White,
                            disabledContainerColor = CyberGlassCard,
                            disabledContentColor = MistBlueText.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .testTag("chat_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isSpeaking: Boolean,
    onPlayToggle: () -> Unit,
    onCopy: () -> Unit,
) {
    val isUser = message.role == MessageRole.USER
    val shape = RoundedCornerShape(
        topStart = if (isUser) 20.dp else 6.dp,
        topEnd = if (isUser) 6.dp else 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp,
    )

    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (!isUser) {
            CompanionAvatarCircle(size = 34.dp, glowing = isSpeaking)
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(shape)
                .background(
                    brush = if (isUser) {
                        Brush.linearGradient(listOf(RoyalBubbleLight, RoyalBubbleBlue))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                CyberGlassCard.copy(alpha = 0.90f),
                                Color(0xFF132048).copy(alpha = 0.92f),
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> Color(0xFF93C5FD).copy(alpha = 0.55f)
                        isSpeaking -> ElectricCyan.copy(alpha = 0.9f)
                        else -> CyberBorderGlow.copy(alpha = 0.45f)
                    },
                    shape = shape,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = IceWhiteText,
            )
            if (!isUser) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val isOffline = message.source == MessageSource.OFFLINE
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isOffline) Color(0xFF064E3B).copy(alpha = 0.85f) else ElectricViolet.copy(alpha = 0.28f),
                        border = BorderStroke(
                            width = 0.8.dp,
                            color = if (isOffline) Color(0xFF34D399) else ElectricViolet.copy(alpha = 0.7f),
                        ),
                    ) {
                        Text(
                            text = if (isOffline) "⚡ Offline" else "☁️ Cloud",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = if (isOffline) Color(0xFF6EE7B7) else IceWhiteText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onPlayToggle,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isSpeaking) "Stop" else "Play",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy",
                            tint = MistBlueText,
                            modifier = Modifier.size(16.dp),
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
private fun StreamingMayraBubble(text: String) {
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CompanionAvatarCircle(size = 34.dp, glowing = true)
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(shape)
                .background(CyberGlassCard.copy(alpha = 0.88f))
                .border(1.dp, ElectricViolet.copy(alpha = 0.65f), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (text.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = ElectricCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.status_thinking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistBlueText,
                    )
                }
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = IceWhiteText,
                )
            }
        }
    }
}
