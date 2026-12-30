package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.MayraLanguage

@Composable
fun VoiceDock(
    status: AssistantStatus,
    language: MayraLanguage,
    autoSpeak: Boolean,
    isComposerExpanded: Boolean,
    onMicClick: () -> Unit,
    onKeyboardToggle: () -> Unit,
    onAutoSpeakToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isListening = status == AssistantStatus.LISTENING
    val isSpeaking = status == AssistantStatus.SPEAKING
    val isThinking = status == AssistantStatus.THINKING

    val micScale by animateFloatAsState(
        targetValue = if (isListening) 1.08f else 1.0f,
        animationSpec = spring(stiffness = 320f, dampingRatio = 0.65f),
        label = "mic_scale",
    )

    val containerColor by animateColorAsState(
        targetValue = when {
            isListening -> MaterialTheme.colorScheme.tertiary
            isSpeaking -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.primary
        },
        label = "mic_color",
    )

    val hintText = when (status) {
        AssistantStatus.LISTENING -> if (language == MayraLanguage.ENGLISH) "Tap to send" else "भेजने के लिए टैप करें"
        AssistantStatus.SPEAKING -> if (language == MayraLanguage.ENGLISH) "Tap to pause" else "रोकने के लिए टैप करें"
        AssistantStatus.THINKING -> if (language == MayraLanguage.ENGLISH) "Thinking..." else "सोच रही हूँ..."
        else -> if (language == MayraLanguage.ENGLISH) "Tap to speak with Mayra" else "बोलने के लिए माइक दबाएँ"
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(38.dp),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
            tonalElevation = 6.dp,
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(38.dp),
                ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                IconButton(
                    onClick = onKeyboardToggle,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isComposerExpanded) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (isComposerExpanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("toggle_keyboard_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = stringResource(R.string.cd_open_keyboard),
                        modifier = Modifier.size(24.dp),
                    )
                }

                // Primary Hero Mic Action Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .scale(micScale)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    containerColor,
                                    if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                )
                            )
                        )
                        .testTag("primary_mic_wrapper"),
                ) {
                    IconButton(
                        onClick = onMicClick,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("primary_mic_button"),
                    ) {
                        Icon(
                            imageVector = when {
                                isListening || isSpeaking -> Icons.Rounded.Stop
                                isThinking -> Icons.Rounded.Mic
                                else -> Icons.Rounded.Mic
                            },
                            contentDescription = if (isListening || isSpeaking) {
                                stringResource(R.string.cd_mic_stop)
                            } else {
                                stringResource(R.string.cd_mic_start)
                            },
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onAutoSpeakToggle,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (autoSpeak) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (autoSpeak) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("toggle_autospeak_button"),
                ) {
                    Icon(
                        imageVector = if (autoSpeak) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(R.string.cd_toggle_autospeak),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = hintText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
