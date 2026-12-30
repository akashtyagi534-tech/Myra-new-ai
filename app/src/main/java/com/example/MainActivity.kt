package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.model.AssistantStatus
import com.example.ui.MayraViewModel
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.MayraHomeScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.MayraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModel creation.
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge layout.
        enableEdgeToEdge()

        setContent {
            MayraAppRoot()
        }
    }
}

@Composable
private fun MayraAppRoot(
    viewModel: MayraViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setShowMicPermissionRationale(false)
        if (granted) {
            viewModel.startListening()
        } else {
            viewModel.setComposerExpanded(true)
        }
    }

    val handleMicAction: () -> Unit = {
        when (uiState.status) {
            AssistantStatus.LISTENING -> viewModel.stopListening()
            AssistantStatus.SPEAKING -> viewModel.stopSpeaking()
            else -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.startListening()
                } else {
                    viewModel.setShowMicPermissionRationale(true)
                }
            }
        }
    }

    MayraTheme(themeMode = uiState.settings.themeMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = uiState.currentScreen,
                label = "mayra_screen_switch",
            ) { screen ->
                when (screen) {
                    AppScreen.HOME -> MayraHomeScreen(
                        uiState = uiState,
                        onMicClick = handleMicAction,
                        onOpenChat = { viewModel.navigateTo(AppScreen.CHAT) },
                        onOpenSettings = { viewModel.setShowSettingsSheet(true) },
                        onCycleLanguage = viewModel::cycleLanguage,
                        onToggleAutoSpeak = viewModel::toggleAutoSpeak,
                        onToggleComposer = viewModel::toggleComposerExpanded,
                        onComposerTextChange = viewModel::updateComposerText,
                        onComposerSend = viewModel::submitComposerText,
                        onStarterClick = { viewModel.sendPrompt(it) },
                        onReplayMessage = viewModel::speakMessage,
                        onStopSpeaking = viewModel::stopSpeaking,
                        onRetry = viewModel::retryLastFailedPrompt,
                    )

                    AppScreen.CHAT -> ChatHistoryScreen(
                        uiState = uiState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) },
                        onSendText = viewModel::submitComposerText,
                        onComposerTextChange = viewModel::updateComposerText,
                        onMicClick = handleMicAction,
                        onReplayMessage = viewModel::speakMessage,
                        onStopSpeaking = viewModel::stopSpeaking,
                        onRequestClearChat = { viewModel.setShowClearChatDialog(true) },
                        onConfirmClearChat = viewModel::clearConversation,
                        onDismissClearChat = { viewModel.setShowClearChatDialog(false) },
                    )
                }
            }

            if (uiState.showSettingsSheet) {
                SettingsSheet(
                    uiState = uiState,
                    onDismiss = { viewModel.setShowSettingsSheet(false) },
                    onLanguageSelected = viewModel::updateLanguage,
                    onPersonalitySelected = viewModel::updatePersonality,
                    onThemeSelected = viewModel::updateThemeMode,
                    onAutoSpeakChanged = viewModel::updateAutoSpeak,
                    onPitchChanged = viewModel::updateVoicePitch,
                    onRateChanged = viewModel::updateSpeechRate,
                    onVoiceSelected = viewModel::selectVoice,
                    onTestVoice = viewModel::testMayraVoice,
                )
            }

            if (uiState.showMicPermissionRationale) {
                AlertDialog(
                    onDismissRequest = { viewModel.setShowMicPermissionRationale(false) },
                    title = { Text(stringResource(R.string.mic_permission_title)) },
                    text = { Text(stringResource(R.string.mic_permission_rationale)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                        ) {
                            Text(stringResource(R.string.action_allow))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.setShowMicPermissionRationale(false)
                                viewModel.setComposerExpanded(true)
                            },
                        ) {
                            Text(stringResource(R.string.action_cancel))
                        }
                    },
                )
            }
        }
    }
}
