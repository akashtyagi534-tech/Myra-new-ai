package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AiBackendMode
import com.example.model.ApiKeyTestStatus
import com.example.model.GEMINI_MODEL_OPTIONS
import com.example.model.MayraLanguage
import com.example.model.MayraPersonality
import com.example.model.MayraThemeMode
import com.example.model.MayraUiState
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ProGoldStart
import com.example.ui.theme.SoftErrorCyber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiState: MayraUiState,
    focusApiKeySection: Boolean,
    onDismiss: () -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onTestApiKey: (String?) -> Unit,
    onAiModeSelected: (AiBackendMode) -> Unit,
    onGeminiModelChanged: (String) -> Unit,
    onUserNameChanged: (String) -> Unit,
    onNicknameChanged: (String) -> Unit,
    onPreferOfflineSttChanged: (Boolean) -> Unit,
    onCartesiaEnabledChanged: (Boolean) -> Unit,
    onCartesiaVoiceIdChanged: (String) -> Unit,
    onSaveCartesiaApiKey: (String) -> Unit,
    onClearCartesiaApiKey: () -> Unit,
    onLanguageSelected: (MayraLanguage) -> Unit,
    onPersonalitySelected: (MayraPersonality) -> Unit,
    onThemeSelected: (MayraThemeMode) -> Unit,
    onAutoSpeakChanged: (Boolean) -> Unit,
    onPitchChanged: (Float) -> Unit,
    onRateChanged: (Float) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onTestVoice: () -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    onClearCrashLog: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val settings = uiState.settings

    var keyDraft by remember { mutableStateOf("") }
    var showKeyText by remember { mutableStateOf(false) }
    var modelDraft by remember { mutableStateOf(settings.geminiModel) }
    var nameDraft by remember { mutableStateOf(settings.userName) }
    var nicknameDraft by remember { mutableStateOf(settings.nickname) }
    var cartesiaKeyDraft by remember { mutableStateOf("") }
    var cartesiaVoiceDraft by remember { mutableStateOf(settings.cartesiaVoiceId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1A3B),
        contentColor = IceWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("settings_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            // Sheet Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (focusApiKeySection) Icons.Rounded.WorkspacePremium else Icons.Rounded.Key,
                    contentDescription = null,
                    tint = if (focusApiKeySection) ProGoldStart else ElectricCyan,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (focusApiKeySection) "Myra Pro · Gemini API Key" else "Myra Settings & BYOK AI",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = IceWhiteText,
                    )
                    Text(
                        text = if (uiState.hasGeminiApiKey) {
                            "Key saved securely (${uiState.geminiApiKeyMasked})"
                        } else {
                            "Add your Gemini API key to activate Myra"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.hasGeminiApiKey) OnlineGreen else ProGoldStart,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MistBlueText,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // BYOK Gemini API Key Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CyberGlassCard.copy(alpha = 0.72f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.hasGeminiApiKey) OnlineGreen.copy(alpha = 0.5f) else ProGoldStart.copy(alpha = 0.55f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.hasGeminiApiKey) Icons.Rounded.Verified else Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (uiState.hasGeminiApiKey) OnlineGreen else ProGoldStart,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Gemini API Key (Android Keystore Encrypted)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IceWhiteText,
                        )
                    }

                    Text(
                        text = "Google AI Studio (aistudio.google.com) se free Gemini key paste karein. Firebase / google-services.json ki zaroorat nahi hai.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistBlueText,
                    )

                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = {
                            Text(
                                if (uiState.hasGeminiApiKey) "Replace saved key (${uiState.geminiApiKeyMasked})"
                                else "Paste AIza... Gemini API key"
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKeyText = !showKeyText }) {
                                Icon(
                                    imageVector = if (showKeyText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showKeyText) "Hide key" else "Show key",
                                    tint = MistBlueText,
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.55f),
                            focusedTextColor = IceWhiteText,
                            unfocusedTextColor = IceWhiteText,
                            focusedLabelColor = ElectricCyan,
                            unfocusedLabelColor = MistBlueText,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_api_key_input"),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                if (keyDraft.isNotBlank()) {
                                    onSaveApiKey(keyDraft)
                                    keyDraft = ""
                                }
                            },
                            enabled = keyDraft.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = Color(0xFF041C2E),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_api_key_button"),
                        ) {
                            Text("Save Key", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onTestApiKey(keyDraft.takeIf { it.isNotBlank() }) },
                            enabled = uiState.apiKeyTestStatus !is ApiKeyTestStatus.Testing &&
                                (keyDraft.isNotBlank() || uiState.hasGeminiApiKey),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_api_key_button"),
                        ) {
                            if (uiState.apiKeyTestStatus is ApiKeyTestStatus.Testing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = ElectricCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text("Test Key", color = ElectricCyan)
                            }
                        }

                        if (uiState.hasGeminiApiKey) {
                            IconButton(
                                onClick = {
                                    keyDraft = ""
                                    onClearApiKey()
                                },
                                modifier = Modifier.testTag("clear_api_key_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete API Key",
                                    tint = SoftErrorCyber,
                                )
                            }
                        }
                    }

                    // Test Status Banner
                    when (val status = uiState.apiKeyTestStatus) {
                        is ApiKeyTestStatus.Success -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = OnlineGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Connected · ${status.model} (${status.latencyMs}ms) — \"${status.replyPreview}\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnlineGreen,
                                )
                            }
                        }
                        is ApiKeyTestStatus.Error -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = SoftErrorCyber,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = status.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SoftErrorCyber,
                                )
                            }
                        }
                        else -> Unit
                    }

                    // AI Backend Mode Selector
                    SectionTitle("AI Backend Mode")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AiBackendMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.aiMode == mode,
                                onClick = { onAiModeSelected(mode) },
                                label = { Text(mode.displayLabel, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                                    selectedLabelColor = IceWhiteText,
                                    labelColor = MistBlueText,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Model Picker
                    SectionTitle("Gemini Model")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        GEMINI_MODEL_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = settings.geminiModel == option.id,
                                onClick = {
                                    modelDraft = option.id
                                    onGeminiModelChanged(option.id)
                                },
                                label = { Text(option.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                                    selectedLabelColor = IceWhiteText,
                                    labelColor = MistBlueText,
                                ),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = modelDraft,
                        onValueChange = {
                            modelDraft = it
                            if (it.isNotBlank()) onGeminiModelChanged(it.trim())
                        },
                        label = { Text("Custom model ID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.45f),
                            focusedTextColor = IceWhiteText,
                            unfocusedTextColor = IceWhiteText,
                            focusedLabelColor = ElectricViolet,
                            unfocusedLabelColor = MistBlueText,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // User display name
            SectionTitle("Your Name (Myra greets you)")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nameDraft,
                onValueChange = {
                    nameDraft = it
                    if (it.isNotBlank()) onUserNameChanged(it)
                },
                singleLine = true,
                placeholder = { Text("Akash") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.45f),
                    focusedTextColor = IceWhiteText,
                    unfocusedTextColor = IceWhiteText,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(10.dp))
            SectionTitle("Custom Nickname (Optional)")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = nicknameDraft,
                onValueChange = {
                    nicknameDraft = it
                    onNicknameChanged(it)
                },
                singleLine = true,
                placeholder = { Text("Jaise: babu, shona, jaanu, champ") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricViolet,
                    unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.45f),
                    focusedTextColor = IceWhiteText,
                    unfocusedTextColor = IceWhiteText,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Language selection
            SectionTitle(if (settings.language == MayraLanguage.ENGLISH) "Language" else "Bhasha (Language)")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                MayraLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.language == lang,
                        onClick = { onLanguageSelected(lang) },
                        label = { Text(lang.displayLabel) },
                        leadingIcon = if (settings.language == lang) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.28f),
                            selectedLabelColor = IceWhiteText,
                            labelColor = MistBlueText,
                        ),
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .testTag("lang_chip_${lang.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Personality selection
            SectionTitle(if (settings.language == MayraLanguage.ENGLISH) "Personality" else "Myra ka Swabhav")
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Featured Girlfriend Mode full-width card
                val gfSelected = settings.personality == MayraPersonality.GIRLFRIEND
                Surface(
                    onClick = { onPersonalitySelected(MayraPersonality.GIRLFRIEND) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (gfSelected) {
                        Color(0xFF4A1842).copy(alpha = 0.85f)
                    } else {
                        CyberGlassCard.copy(alpha = 0.65f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (gfSelected) 1.5.dp else 1.dp,
                            color = if (gfSelected) Color(0xFFF472B6) else Color(0xFFF472B6).copy(alpha = 0.42f),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .testTag("personality_girlfriend"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFF472B6),
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = MayraPersonality.GIRLFRIEND.displayLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IceWhiteText,
                            )
                            Text(
                                text = if (settings.language == MayraLanguage.ENGLISH) {
                                    MayraPersonality.GIRLFRIEND.subtitleEnglish
                                } else {
                                    MayraPersonality.GIRLFRIEND.subtitleHindi
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MistBlueText,
                            )
                        }
                        if (gfSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active",
                                tint = Color(0xFFF472B6),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                MayraPersonality.entries
                    .filter { it != MayraPersonality.GIRLFRIEND }
                    .chunked(2)
                    .forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        pair.forEach { personality ->
                            val selected = settings.personality == personality
                            Surface(
                                onClick = { onPersonalitySelected(personality) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) {
                                    ElectricViolet.copy(alpha = 0.30f)
                                } else {
                                    CyberGlassCard.copy(alpha = 0.65f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ElectricViolet else CyberBorderGlow.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .testTag("personality_${personality.name.lowercase()}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = personality.displayLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = IceWhiteText,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (settings.language == MayraLanguage.ENGLISH) {
                                            personality.subtitleEnglish
                                        } else {
                                            personality.subtitleHindi
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MistBlueText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = CyberBorderGlow.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(16.dp))

            // Voice Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-speak replies",
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhiteText,
                    )
                    Text(
                        text = "Har reply female Hindi/EN awaaz mein turant play hoga",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistBlueText,
                    )
                }
                Switch(
                    checked = settings.autoSpeak,
                    onCheckedChange = onAutoSpeakChanged,
                    modifier = Modifier.testTag("autospeak_switch"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prefer offline speech recognition",
                        style = MaterialTheme.typography.titleSmall,
                        color = IceWhiteText,
                    )
                    Text(
                        text = "Device par offline Hindi/EN model installed ho to bina net mic sunega",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistBlueText,
                    )
                }
                Switch(
                    checked = settings.preferOfflineStt,
                    onCheckedChange = onPreferOfflineSttChanged,
                    modifier = Modifier.testTag("offline_stt_switch"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CyberGlassCard.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Neural Voice (Cartesia BYOK · Optional)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IceWhiteText,
                            )
                            Text(
                                text = if (uiState.hasCartesiaApiKey) "Key saved · Offline fallback auto-active"
                                else "Key na ho ya offline ho to auto female Android TTS chalegi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistBlueText,
                            )
                        }
                        Switch(
                            checked = settings.cartesiaEnabled,
                            onCheckedChange = onCartesiaEnabledChanged,
                        )
                    }
                    OutlinedTextField(
                        value = cartesiaKeyDraft,
                        onValueChange = { cartesiaKeyDraft = it },
                        label = { Text(if (uiState.hasCartesiaApiKey) "Replace Cartesia API key" else "Cartesia API key (optional)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.4f),
                            focusedTextColor = IceWhiteText,
                            unfocusedTextColor = IceWhiteText,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = cartesiaVoiceDraft,
                        onValueChange = {
                            cartesiaVoiceDraft = it
                            onCartesiaVoiceIdChanged(it)
                        },
                        label = { Text("Cartesia Voice ID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricViolet,
                            unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.4f),
                            focusedTextColor = IceWhiteText,
                            unfocusedTextColor = IceWhiteText,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (cartesiaKeyDraft.isNotBlank()) {
                                    onSaveCartesiaApiKey(cartesiaKeyDraft)
                                    cartesiaKeyDraft = ""
                                }
                            },
                            enabled = cartesiaKeyDraft.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Voice Key", fontSize = 12.sp)
                        }
                        if (uiState.hasCartesiaApiKey) {
                            OutlinedButton(
                                onClick = {
                                    cartesiaKeyDraft = ""
                                    onClearCartesiaApiKey()
                                },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Clear", color = SoftErrorCyber, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.availableVoices.isNotEmpty()) {
                SectionTitle("Voice Profile")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    FilterChip(
                        selected = settings.selectedVoiceName.isBlank(),
                        onClick = { onVoiceSelected("") },
                        label = { Text("Auto Female") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                            selectedLabelColor = IceWhiteText,
                            labelColor = MistBlueText,
                        ),
                    )
                    uiState.availableVoices.forEach { voice ->
                        FilterChip(
                            selected = settings.selectedVoiceName == voice.name,
                            onClick = { onVoiceSelected(voice.name) },
                            label = { Text(voice.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                                selectedLabelColor = IceWhiteText,
                                labelColor = MistBlueText,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Voice Pitch",
                    style = MaterialTheme.typography.labelLarge,
                    color = IceWhiteText,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(settings.voicePitch * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                )
            }
            Slider(
                value = settings.voicePitch,
                onValueChange = onPitchChanged,
                valueRange = 0.85f..1.25f,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("pitch_slider"),
            )

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Speech Speed",
                    style = MaterialTheme.typography.labelLarge,
                    color = IceWhiteText,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${(settings.speechRate * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                )
            }
            Slider(
                value = settings.speechRate,
                onValueChange = onRateChanged,
                valueRange = 0.75f..1.25f,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("speed_slider"),
            )

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onTestVoice,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041C2E),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("test_voice_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_test_voice), fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenPermissionsWizard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFF3B74B).copy(alpha = 0.72f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Permissions & Setup Wizard (All Switches)",
                    color = Color(0xFFF3B74B),
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = CyberBorderGlow.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(16.dp))

            SectionTitle("Appearance")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                MayraThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeSelected(mode) },
                        label = { Text(mode.displayLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.30f),
                            selectedLabelColor = IceWhiteText,
                            labelColor = MistBlueText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .testTag("theme_chip_${mode.name.lowercase()}"),
                    )
                }
            }

            if (uiState.lastCrashLog != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF3E1422).copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, SoftErrorCyber.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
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
                                text = "Last Crash Report",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SoftErrorCyber,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { copyToClipboard(context, uiState.lastCrashLog) },
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                            ) {
                                Text("Copy", color = ElectricCyan, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(onClick = onClearCrashLog) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear crash log",
                                    tint = SoftErrorCyber,
                                )
                            }
                        }
                        Text(
                            text = uiState.lastCrashLog.take(700),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE4E8),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MistBlueText,
    )
}
