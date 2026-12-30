package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppScreen
import com.example.model.AssistantStatus
import com.example.model.MayraSheet
import com.example.ui.MayraViewModel
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.MayraHomeScreen
import com.example.ui.screens.MemorySheet
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.PluginsSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SkillsSheet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MayraTheme
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.SoftErrorCyber

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        com.example.data.CrashLogStore.install(this)
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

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
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
            val shouldShowOnboarding = uiState.showOnboardingOverride ||
                (uiState.settingsLoaded && !uiState.settings.onboardingCompleted)

            if (shouldShowOnboarding) {
                OnboardingWizardScreen(
                    uiState = uiState,
                    initialPage = if (uiState.showOnboardingOverride) uiState.onboardingInitialPage else 0,
                    onSaveApiKey = viewModel::saveGeminiApiKey,
                    onTestApiKey = viewModel::testGeminiApiKey,
                    onToggleAutoSpeak = viewModel::updateAutoSpeak,
                    onFinishOnboarding = viewModel::completeOnboarding,
                )
            } else {
            Crossfade(
                targetState = uiState.currentScreen,
                label = "mayra_screen_switch",
            ) { screen ->
                when (screen) {
                    AppScreen.HOME -> MayraHomeScreen(
                        uiState = uiState,
                        onMicClick = handleMicAction,
                        onOpenChat = { viewModel.navigateTo(AppScreen.CHAT) },
                        onOpenSheet = viewModel::openSheet,
                        onHomeNavClick = { viewModel.dismissSheet() },
                        onCycleLanguage = viewModel::cycleLanguage,
                        onToggleGirlfriendMode = viewModel::toggleGirlfriendMode,
                        onMoodSelected = viewModel::updateMood,
                        onPlayLatest = viewModel::replayLatestReply,
                        onStopAll = viewModel::stopAllActiveMedia,
                        onClearChat = { viewModel.setShowClearChatDialog(true) },
                        onToggleFullScreen = viewModel::toggleFullScreen,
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
                        onOpenSettings = { viewModel.openSheet(MayraSheet.SETTINGS) },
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

            when (uiState.activeSheet) {
                MayraSheet.SETTINGS, MayraSheet.PRO_API_KEY -> SettingsSheet(
                    uiState = uiState,
                    focusApiKeySection = uiState.activeSheet == MayraSheet.PRO_API_KEY,
                    onDismiss = viewModel::dismissSheet,
                    onSaveApiKey = viewModel::saveGeminiApiKey,
                    onClearApiKey = viewModel::clearGeminiApiKey,
                    onTestApiKey = viewModel::testGeminiApiKey,
                    onAiModeSelected = viewModel::updateAiMode,
                    onGeminiModelChanged = viewModel::updateGeminiModel,
                    onUserNameChanged = viewModel::updateUserName,
                    onNicknameChanged = viewModel::updateNickname,
                    onPreferOfflineSttChanged = viewModel::updatePreferOfflineStt,
                    onCartesiaEnabledChanged = viewModel::updateCartesiaEnabled,
                    onCartesiaVoiceIdChanged = viewModel::updateCartesiaVoiceId,
                    onSaveCartesiaApiKey = viewModel::saveCartesiaApiKey,
                    onClearCartesiaApiKey = viewModel::clearCartesiaApiKey,
                    onLanguageSelected = viewModel::updateLanguage,
                    onPersonalitySelected = viewModel::updatePersonality,
                    onThemeSelected = viewModel::updateThemeMode,
                    onAutoSpeakChanged = viewModel::updateAutoSpeak,
                    onPitchChanged = viewModel::updateVoicePitch,
                    onRateChanged = viewModel::updateSpeechRate,
                    onVoiceSelected = viewModel::selectVoice,
                    onTestVoice = viewModel::testMayraVoice,
                    onOpenPermissionsWizard = { viewModel.openOnboarding(2) },
                    onClearCrashLog = viewModel::clearCrashLog,
                )

                MayraSheet.SKILLS -> SkillsSheet(
                    uiState = uiState,
                    onDismiss = viewModel::dismissSheet,
                    onSkillSelected = { prompt -> viewModel.sendPrompt(prompt) },
                    onSelectCatalogSource = viewModel::selectSkillCatalogSource,
                    onRefreshCatalog = { viewModel.refreshSkillsCatalog() },
                    onInstallSkill = viewModel::installRemoteSkill,
                    onToggleSkill = viewModel::toggleRemoteSkill,
                    onRemoveSkill = viewModel::removeRemoteSkill,
                    onClearCache = viewModel::clearRemoteCache,
                )

                MayraSheet.PLUGINS -> PluginsSheet(
                    uiState = uiState,
                    onDismiss = viewModel::dismissSheet,
                    onToggleGirlfriendMode = viewModel::setGirlfriendMode,
                    onToggleAutoSpeak = viewModel::updateAutoSpeak,
                    onToggleFeaturesCard = viewModel::updateShowFeaturesCard,
                    onToggleConciseVoice = viewModel::updateConciseVoiceMode,
                    onToggleMemoryRecall = viewModel::updateMemoryRecallEnabled,
                    onOpenApiKey = { viewModel.openSheet(MayraSheet.PRO_API_KEY) },
                    onRefreshMarket = viewModel::refreshMayaMarket,
                    onInstallMarketPlugin = viewModel::installMarketPlugin,
                    onToggleMarketPlugin = viewModel::toggleMarketPlugin,
                    onRemoveMarketPlugin = viewModel::removeMarketPlugin,
                    onUseMarketPluginPrompt = { prompt -> viewModel.sendPrompt(prompt) },
                )

                MayraSheet.MEMORY -> MemorySheet(
                    uiState = uiState,
                    onDismiss = viewModel::dismissSheet,
                    onAddMemory = viewModel::addMemory,
                    onDeleteMemory = viewModel::deleteMemory,
                    onClearMemories = viewModel::clearMemories,
                )

                MayraSheet.NONE -> Unit
            }

            // Shared clear-chat confirmation accessible from both Home dock and Chat screen
            if (uiState.showClearChatDialog && uiState.currentScreen == AppScreen.HOME) {
                AlertDialog(
                    onDismissRequest = { viewModel.setShowClearChatDialog(false) },
                    containerColor = Color(0xFF101C40),
                    titleContentColor = IceWhiteText,
                    textContentColor = MistBlueText,
                    title = { Text("Start a fresh chat?") },
                    text = { Text("Kya aap Myra ki saved chat history clear karna chahte hain?") },
                    confirmButton = {
                        TextButton(onClick = viewModel::clearConversation) {
                            Text(stringResource(R.string.action_clear), color = SoftErrorCyber)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.setShowClearChatDialog(false) }) {
                            Text(stringResource(R.string.action_cancel), color = ElectricCyan)
                        }
                    },
                )
            }

            if (uiState.showMicPermissionRationale) {
                AlertDialog(
                    onDismissRequest = { viewModel.setShowMicPermissionRationale(false) },
                    containerColor = Color(0xFF101C40),
                    titleContentColor = IceWhiteText,
                    textContentColor = MistBlueText,
                    title = { Text(stringResource(R.string.mic_permission_title)) },
                    text = { Text(stringResource(R.string.mic_permission_rationale)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                        ) {
                            Text(stringResource(R.string.action_allow), color = ElectricCyan)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.setShowMicPermissionRationale(false)
                                viewModel.setComposerExpanded(true)
                            },
                        ) {
                            Text(stringResource(R.string.action_cancel), color = MistBlueText)
                        }
                    },
                )
            }
            }
        }
    }
}
