package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CatalogSource
import com.example.model.MAYRA_SKILLS
import com.example.model.MayraPersonality
import com.example.model.MayraUiState
import com.example.model.RemoteMarketPlugin
import com.example.model.RemoteSkillEntry
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.NeonAqua
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ProGoldStart
import com.example.ui.theme.SoftErrorCyber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsSheet(
    uiState: MayraUiState,
    onDismiss: () -> Unit,
    onSkillSelected: (String) -> Unit,
    onSelectCatalogSource: (CatalogSource) -> Unit,
    onRefreshCatalog: () -> Unit,
    onInstallSkill: (RemoteSkillEntry) -> Unit,
    onToggleSkill: (String, Boolean) -> Unit,
    onRemoveSkill: (String) -> Unit,
    onClearCache: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    val store = uiState.remoteStore

    LaunchedEffect(tabIndex, store.selectedSkillSource) {
        if (tabIndex == 1 && store.catalogSkills.isEmpty() && !store.isLoadingSkills) {
            onRefreshCatalog()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1A3B),
        contentColor = IceWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeaderRow(
                icon = Icons.Rounded.SmartToy,
                tint = Color(0xFF60A5FA),
                title = "Myra Skills",
                subtitle = "On-demand remote pipeline · zero APK bloat (${store.cacheSizeKb} KB cached)",
                onDismiss = onDismiss,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tab Switcher: Quick | Repo Store
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    label = { Text("Quick Prompts") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.28f),
                        selectedLabelColor = IceWhiteText,
                        labelColor = MistBlueText,
                    ),
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    label = {
                        val count = store.installedSkills.count { it.enabled }
                        Text(if (count > 0) "Repo Store ($count)" else "Repo Store")
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricViolet.copy(alpha = 0.34f),
                        selectedLabelColor = IceWhiteText,
                        labelColor = MistBlueText,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (tabIndex == 0) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MAYRA_SKILLS.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            pair.forEach { skill ->
                                Surface(
                                    onClick = { onSkillSelected(skill.prompt) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = CyberGlassCard.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.48f)),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(14.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = NeonAqua,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ElectricViolet.copy(alpha = 0.28f),
                                            ) {
                                                Text(
                                                    text = skill.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = IceWhiteText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = skill.title,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = IceWhiteText,
                                        )
                                        Text(
                                            text = skill.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MistBlueText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Source switcher + Refresh + Clear Cache
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    listOf(CatalogSource.MAYA_SKILLS, CatalogSource.DILRUBA_SKILLS).forEach { src ->
                        FilterChip(
                            selected = store.selectedSkillSource == src,
                            onClick = { onSelectCatalogSource(src) },
                            label = { Text(src.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.28f),
                                selectedLabelColor = IceWhiteText,
                                labelColor = MistBlueText,
                            ),
                        )
                    }
                    IconButton(onClick = onRefreshCatalog, enabled = !store.isLoadingSkills) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = ElectricCyan)
                    }
                    TextButton(onClick = onClearCache) {
                        Text("Clear Cache", color = MistBlueText, fontSize = 11.sp)
                    }
                }

                // Security verification note
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E2C36).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, OnlineGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = "SHA-256 verified · Only safe SKILL.md playbooks from your GitHub repo (no executable code).",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhiteText.copy(alpha = 0.90f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                store.statusNotice?.let { notice ->
                    Text(notice, style = MaterialTheme.typography.labelSmall, color = OnlineGreen)
                    Spacer(modifier = Modifier.height(4.dp))
                }
                store.skillsError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = SoftErrorCyber)
                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (store.isLoadingSkills) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 20.dp),
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = ElectricCyan, modifier = Modifier.size(20.dp))
                        Text("Fetching skills index from GitHub...", color = MistBlueText)
                    }
                } else if (store.catalogSkills.isEmpty()) {
                    Text(
                        text = "Refresh dabao — skills repo se live load hongi.",
                        color = MistBlueText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        store.catalogSkills.forEach { entry ->
                            val installed = store.installedSkills.find { it.entry.key == entry.key }
                            val isBusy = store.busyItemKey == entry.key
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CyberGlassCard.copy(alpha = 0.68f),
                                border = BorderStroke(
                                    1.dp,
                                    if (installed?.enabled == true) OnlineGreen.copy(alpha = 0.55f)
                                    else CyberBorderGlow.copy(alpha = 0.40f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                                color = IceWhiteText,
                                            )
                                            Text(
                                                text = "v${entry.version} · ${entry.category} · ${entry.license}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = ElectricCyan,
                                            )
                                        }
                                        if (installed != null) {
                                            Switch(
                                                checked = installed.enabled,
                                                onCheckedChange = { onToggleSkill(entry.key, it) },
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MistBlueText,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (installed == null) {
                                            Button(
                                                onClick = { onInstallSkill(entry) },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ElectricCyan,
                                                    contentColor = Color(0xFF041C2E),
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                if (isBusy) {
                                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp), color = Color(0xFF041C2E))
                                                } else {
                                                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Install", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    onSkillSelected("Use skill '${entry.title}': ${entry.description}")
                                                },
                                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Use", color = ElectricCyan, fontSize = 12.sp)
                                            }
                                            IconButton(onClick = { onRemoveSkill(entry.key) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = SoftErrorCyber, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        Text(
                                            text = "sha256: ${entry.sha256.take(8)}…",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = MistBlueText.copy(alpha = 0.72f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginsSheet(
    uiState: MayraUiState,
    onDismiss: () -> Unit,
    onToggleGirlfriendMode: (Boolean) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleFeaturesCard: (Boolean) -> Unit,
    onToggleConciseVoice: (Boolean) -> Unit,
    onToggleMemoryRecall: (Boolean) -> Unit,
    onOpenApiKey: () -> Unit,
    onRefreshMarket: () -> Unit,
    onInstallMarketPlugin: (RemoteMarketPlugin) -> Unit,
    onToggleMarketPlugin: (String, Boolean) -> Unit,
    onRemoveMarketPlugin: (String) -> Unit,
    onUseMarketPluginPrompt: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val s = uiState.settings
    val store = uiState.remoteStore
    var tabIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(tabIndex) {
        if (tabIndex == 1 && store.marketPlugins.isEmpty() && !store.isLoadingMarket) {
            onRefreshMarket()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1A3B),
        contentColor = IceWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeaderRow(
                icon = Icons.Rounded.Extension,
                tint = NeonAqua,
                title = "Plugins & Maya Market",
                subtitle = "On-demand remote pipeline · safe metadata mode",
                onDismiss = onDismiss,
            )

            // Tab Switcher: Controls | Maya Market
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    label = { Text("Controls") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.28f),
                        selectedLabelColor = IceWhiteText,
                        labelColor = MistBlueText,
                    ),
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    label = {
                        val active = store.installedMarketPlugins.count { it.enabled }
                        Text(if (active > 0) "Maya Market ($active)" else "Maya Market")
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ProGoldStart.copy(alpha = 0.28f),
                        selectedLabelColor = IceWhiteText,
                        labelColor = MistBlueText,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            if (tabIndex == 0) {
                PluginToggleCard(
                    title = "Girlfriend Mode 💖 (Soft Voice)",
                    subtitle = "Sweet GF vibe using jaanu, babu, shona & mera bachha with gentler voice",
                    checked = s.personality == MayraPersonality.GIRLFRIEND,
                    onCheckedChange = onToggleGirlfriendMode,
                )
                PluginToggleCard(
                    title = "Auto-Speak Replies",
                    subtitle = "Read every Myra reply aloud in female voice automatically",
                    checked = s.autoSpeak,
                    onCheckedChange = onToggleAutoSpeak,
                )
                PluginToggleCard(
                    title = "My Special Features Card",
                    subtitle = "Show or hide the features card on the Home screen",
                    checked = s.showFeaturesCard,
                    onCheckedChange = onToggleFeaturesCard,
                )
                PluginToggleCard(
                    title = "Concise Voice Mode",
                    subtitle = "Keep replies short (1–2 sentences) for snappy voice chat",
                    checked = s.conciseVoiceMode,
                    onCheckedChange = onToggleConciseVoice,
                )
                PluginToggleCard(
                    title = "Memory Recall",
                    subtitle = "Include your saved facts in Myra's Gemini system prompt",
                    checked = s.memoryRecallEnabled,
                    onCheckedChange = onToggleMemoryRecall,
                )

                Surface(
                    onClick = onOpenApiKey,
                    shape = RoundedCornerShape(18.dp),
                    color = CyberGlassCard.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gemini BYOK Connector",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IceWhiteText,
                            )
                            Text(
                                text = if (uiState.hasGeminiApiKey) {
                                    "Active · ${s.geminiModel}"
                                } else {
                                    "Tap to add your Gemini API key"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.hasGeminiApiKey) ElectricCyan else MistBlueText,
                            )
                        }
                    }
                }
            } else {
                // Safe Maya Market Pipeline Header
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0E2C36).copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, OnlineGreen.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = OnlineGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Safe Mode: Fetches index metadata from maya-plugins-marketplace only. Remote .py scripts are NEVER downloaded or executed on Android.",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhiteText.copy(alpha = 0.92f),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onRefreshMarket, enabled = !store.isLoadingMarket) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Market", tint = ElectricCyan)
                        }
                    }
                }

                store.marketError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = SoftErrorCyber)
                }

                if (store.isLoadingMarket) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 20.dp),
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = ProGoldStart, modifier = Modifier.size(20.dp))
                        Text("Fetching Maya Market from GitHub...", color = MistBlueText)
                    }
                } else if (store.marketPlugins.isEmpty()) {
                    Text(
                        text = "Refresh dabao — Maya Market plugins live repo se load honge.",
                        color = MistBlueText,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    store.marketPlugins.forEach { plugin ->
                        val installed = store.installedMarketPlugins.find { it.plugin.name == plugin.name }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CyberGlassCard.copy(alpha = 0.70f),
                            border = BorderStroke(
                                1.dp,
                                if (installed?.enabled == true) ProGoldStart.copy(alpha = 0.65f)
                                else CyberBorderGlow.copy(alpha = 0.42f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = plugin.name.replace('_', ' ').split(' ').joinToString(" ") {
                                                it.replaceFirstChar { c -> c.uppercaseChar() }
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = IceWhiteText,
                                        )
                                        Text(
                                            text = "by ${plugin.author} · ${if (plugin.isScriptBacked) "Safe Metadata Only" else "Declarative"}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (plugin.isScriptBacked) OnlineGreen else ElectricCyan,
                                        )
                                    }
                                    if (installed != null) {
                                        Switch(
                                            checked = installed.enabled,
                                            onCheckedChange = { onToggleMarketPlugin(plugin.name, it) },
                                        )
                                    }
                                }
                                Text(
                                    text = plugin.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MistBlueText,
                                )
                                if (plugin.tools.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    ) {
                                        plugin.tools.forEach { tool ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ElectricViolet.copy(alpha = 0.25f),
                                            ) {
                                                Text(
                                                    text = tool,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = IceWhiteText,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (installed == null) {
                                        Button(
                                            onClick = { onInstallMarketPlugin(plugin) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ProGoldStart,
                                                contentColor = Color(0xFF3A2504),
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Add Safely", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = {
                                                onUseMarketPluginPrompt("Use '${plugin.name}' helper (${plugin.tools.joinToString(", ")}) to help me right now: ${plugin.description}")
                                            },
                                            border = BorderStroke(1.dp, ProGoldStart.copy(alpha = 0.7f)),
                                            shape = RoundedCornerShape(10.dp),
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ProGoldStart, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Try", color = ProGoldStart, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = { onRemoveMarketPlugin(plugin.name) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = SoftErrorCyber, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CyberGlassCard.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Bold),
                    color = IceWhiteText,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistBlueText,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorySheet(
    uiState: MayraUiState,
    onDismiss: () -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearMemories: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var memoryInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1A3B),
        contentColor = IceWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeaderRow(
                icon = Icons.Rounded.Psychology,
                tint = Color(0xFFE879F9),
                title = "Myra Memory",
                subtitle = "Stored locally on your phone · guides every reply",
                onDismiss = onDismiss,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = memoryInput,
                    onValueChange = { memoryInput = it },
                    placeholder = {
                        Text("e.g., Mujhe short Hinglish replies pasand hain", color = MistBlueText)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = CyberBorderGlow.copy(alpha = 0.5f),
                        focusedTextColor = IceWhiteText,
                        unfocusedTextColor = IceWhiteText,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (memoryInput.isNotBlank()) {
                            onAddMemory(memoryInput)
                            memoryInput = ""
                        }
                    },
                    enabled = memoryInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricViolet,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                }
            }

            if (uiState.memories.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CyberGlassCard.copy(alpha = 0.50f),
                    border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Abhi koi memory saved nahi hai. Upar koi bhi preference ya fact add karein — Myra har chat mein usse yaad rakhegi!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistBlueText,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Saved Memories (${uiState.memories.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MistBlueText,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onClearMemories) {
                        Text("Clear All", color = SoftErrorCyber)
                    }
                }

                uiState.memories.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CyberGlassCard.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, CyberBorderGlow.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        ) {
                            Text(
                                text = item.fact,
                                style = MaterialTheme.typography.bodyMedium,
                                color = IceWhiteText,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onDeleteMemory(item.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete memory",
                                    tint = SoftErrorCyber,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetHeaderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(26.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = IceWhiteText,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MistBlueText,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MistBlueText,
            )
        }
    }
}
