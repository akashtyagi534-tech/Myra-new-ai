package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.MayraLanguage
import com.example.model.MayraUiState
import com.example.model.MessageRole
import com.example.model.starterPromptsFor
import com.example.ui.components.MayraOrb
import com.example.ui.components.VoiceDock
import com.example.ui.components.VoiceWaveformStrip

@Composable
fun MayraHomeScreen(
    uiState: MayraUiState,
    onMicClick: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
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
    val language = uiState.settings.language
    val lastMayraMessage = remember(uiState.messages) {
        uiState.messages.lastOrNull { it.role == MessageRole.MAYRA }
    }
    val lastUserMessage = remember(uiState.messages) {
        uiState.messages.lastOrNull { it.role == MessageRole.USER }
    }
    val starters = remember(language) { starterPromptsFor(language) }

    val ambientBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLow,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.background,
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ambientBrush)
            .imePadding(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            val isWide = maxWidth >= 600.dp
            val orbSize = if (maxHeight < 680.dp) 168.dp else if (isWide) 232.dp else 204.dp

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.Center),
            ) {
                // Top minimal header
                HomeHeaderBar(
                    language = language,
                    status = uiState.status,
                    messageCount = uiState.messages.size,
                    activeVoiceLabel = uiState.activeVoiceLabel,
                    onCycleLanguage = onCycleLanguage,
                    onOpenChat = onOpenChat,
                    onOpenSettings = onOpenSettings,
                )

                // Main scrollable voice stage
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    MayraStatusBadge(status = uiState.status, language = language)

                    Spacer(modifier = Modifier.height(6.dp))

                    MayraOrb(
                        status = uiState.status,
                        audioLevel = uiState.audioLevel,
                        orbSize = orbSize,
                        onTap = onMicClick,
                    )

                    VoiceWaveformStrip(
                        status = uiState.status,
                        audioLevel = uiState.audioLevel,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Error banner (transparent error propagation with retry)
                    AnimatedVisibility(
                        visible = uiState.errorMessage != null,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically(),
                    ) {
                        uiState.errorMessage?.let { errText ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("error_banner"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = errText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (uiState.lastFailedPrompt != null) {
                                        TextButton(
                                            onClick = onRetry,
                                            modifier = Modifier.testTag("retry_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(stringResource(R.string.action_retry))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live speech transcript or latest user question
                    val shownTranscript = when {
                        uiState.status == AssistantStatus.LISTENING && uiState.liveTranscript.isNotBlank() ->
                            "“${uiState.liveTranscript}”"
                        uiState.status == AssistantStatus.THINKING && uiState.liveTranscript.isNotBlank() ->
                            "“${uiState.liveTranscript}”"
                        uiState.status == AssistantStatus.LISTENING ->
                            if (language == MayraLanguage.ENGLISH) "Go ahead, I'm listening..." else "बोलिए, मैं सुन रही हूँ..."
                        else -> lastUserMessage?.text?.let { "“$it”" }
                    }

                    if (!shownTranscript.isNullOrBlank()) {
                        Text(
                            text = shownTranscript,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Mayra's active reply / streaming reply / warm greeting
                    val shownReply = when {
                        uiState.streamingReply.isNotBlank() -> uiState.streamingReply
                        lastMayraMessage != null -> lastMayraMessage.text
                        else -> when (language) {
                            MayraLanguage.HINDI ->
                                "नमस्ते! मैं मायरा हूँ। मुझसे विज्ञान, पढ़ाई, कहानियाँ या रोज़ की कोई भी बात पूछिए — बस माइक दबाकर बोलिए!"
                            MayraLanguage.HINGLISH ->
                                "Namaste! Main Mayra hoon. Science, coding, stories ya daily tips — kuch bhi pucho, bas mic tap karke bolo!"
                            MayraLanguage.ENGLISH ->
                                "Hello! I'm Mayra. Ask me about science, history, coding, recipes, or anything on your mind — just tap the mic!"
                        }
                    }

                    val isThisReplySpeaking = lastMayraMessage != null &&
                        uiState.activeSpeakingMessageId == lastMayraMessage.id &&
                        uiState.status == AssistantStatus.SPEAKING

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.86f),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (uiState.status == AssistantStatus.SPEAKING) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(26.dp),
                            )
                            .testTag("mayra_reply_card"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Text(
                                text = shownReply,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            if (lastMayraMessage != null && uiState.streamingReply.isBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (isThisReplySpeaking) {
                                                onStopSpeaking()
                                            } else {
                                                onReplayMessage(lastMayraMessage)
                                            }
                                        },
                                        colors = IconButtonDefaults.iconButtonColors(
                                            contentColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.testTag("home_replay_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (isThisReplySpeaking) {
                                                Icons.Rounded.Stop
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            },
                                            contentDescription = if (isThisReplySpeaking) {
                                                stringResource(R.string.cd_stop_voice)
                                            } else {
                                                stringResource(R.string.cd_replay_voice)
                                            },
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    IconButton(
                                        onClick = { copyToClipboard(context, lastMayraMessage.text) },
                                        colors = IconButtonDefaults.iconButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.testTag("home_copy_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_reply),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    TextButton(
                                        onClick = onOpenChat,
                                        modifier = Modifier.testTag("view_full_chat_button"),
                                    ) {
                                        Text(
                                            text = if (language == MayraLanguage.ENGLISH) "Full Chat" else "पूरी बातचीत",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quick starter prompt chips
                    if (uiState.status == AssistantStatus.IDLE && !uiState.isComposerExpanded) {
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
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    border = AssistChipDefaults.assistChipBorder(
                                        enabled = true,
                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("starter_chip_$index"),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Expandable inline text composer
                AnimatedVisibility(
                    visible = uiState.isComposerExpanded,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        OutlinedTextField(
                            value = uiState.composerText,
                            onValueChange = onComposerTextChange,
                            placeholder = {
                                Text(
                                    text = if (language == MayraLanguage.ENGLISH) {
                                        "Ask Mayra anything..."
                                    } else {
                                        "मायरा से कुछ भी पूछिए..."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onComposerSend() }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_composer_input"),
                        )

                        IconButton(
                            onClick = onComposerSend,
                            enabled = uiState.composerText.isNotBlank() &&
                                uiState.status != AssistantStatus.THINKING,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("home_composer_send_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_message),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // Bottom floating voice dock
                VoiceDock(
                    status = uiState.status,
                    language = language,
                    autoSpeak = uiState.settings.autoSpeak,
                    isComposerExpanded = uiState.isComposerExpanded,
                    onMicClick = onMicClick,
                    onKeyboardToggle = onToggleComposer,
                    onAutoSpeakToggle = onToggleAutoSpeak,
                )
            }
        }
    }
}

@Composable
private fun HomeHeaderBar(
    language: MayraLanguage,
    status: AssistantStatus,
    messageCount: Int,
    activeVoiceLabel: String,
    onCycleLanguage: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Mayra",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (status == AssistantStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            }
                        )
                )
            }
            Text(
                text = activeVoiceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Quick language toggle pill
        Surface(
            onClick = onCycleLanguage,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .testTag("language_cycle_chip"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = language.shortLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onOpenChat,
            modifier = Modifier.testTag("open_chat_button"),
        ) {
            if (messageCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) {
                            Text(
                                text = if (messageCount > 99) "99+" else messageCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = stringResource(R.string.cd_open_chat),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Chat,
                    contentDescription = stringResource(R.string.cd_open_chat),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("open_settings_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.cd_open_settings),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MayraStatusBadge(
    status: AssistantStatus,
    language: MayraLanguage,
) {
    val label = when (status) {
        AssistantStatus.IDLE ->
            if (language == MayraLanguage.ENGLISH) stringResource(R.string.status_ready_en)
            else stringResource(R.string.status_ready)
        AssistantStatus.LISTENING ->
            if (language == MayraLanguage.ENGLISH) stringResource(R.string.status_listening_en)
            else stringResource(R.string.status_listening)
        AssistantStatus.THINKING ->
            if (language == MayraLanguage.ENGLISH) stringResource(R.string.status_thinking_en)
            else stringResource(R.string.status_thinking)
        AssistantStatus.SPEAKING ->
            if (language == MayraLanguage.ENGLISH) stringResource(R.string.status_speaking_en)
            else stringResource(R.string.status_speaking)
        AssistantStatus.ERROR -> stringResource(R.string.status_error)
    }

    val containerColor = when (status) {
        AssistantStatus.LISTENING -> MaterialTheme.colorScheme.tertiaryContainer
        AssistantStatus.SPEAKING -> MaterialTheme.colorScheme.primaryContainer
        AssistantStatus.THINKING -> MaterialTheme.colorScheme.secondaryContainer
        AssistantStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
        AssistantStatus.IDLE -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    }

    val contentColor = when (status) {
        AssistantStatus.LISTENING -> MaterialTheme.colorScheme.onTertiaryContainer
        AssistantStatus.SPEAKING -> MaterialTheme.colorScheme.onPrimaryContainer
        AssistantStatus.THINKING -> MaterialTheme.colorScheme.onSecondaryContainer
        AssistantStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        AssistantStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = Modifier.testTag("mayra_status_badge"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

internal fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Mayra", text))
}
