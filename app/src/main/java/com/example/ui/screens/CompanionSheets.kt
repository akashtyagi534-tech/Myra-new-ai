package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MAYRA_SKILLS
import com.example.model.MayraUiState
import com.example.ui.theme.CyberBorderGlow
import com.example.ui.theme.CyberGlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhiteText
import com.example.ui.theme.MistBlueText
import com.example.ui.theme.NeonAqua
import com.example.ui.theme.SoftErrorCyber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkillsSheet(
    onDismiss: () -> Unit,
    onSkillSelected: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                subtitle = "Tap any skill to launch a smart conversation",
                onDismiss = onDismiss,
            )
            Spacer(modifier = Modifier.height(14.dp))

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
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val s = uiState.settings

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
                icon = Icons.Rounded.Extension,
                tint = NeonAqua,
                title = "Companion Plugins",
                subtitle = "Real controls wired directly into Myra",
                onDismiss = onDismiss,
            )

            PluginToggleCard(
                title = "Girlfriend Mode 💖 (Soft Voice)",
                subtitle = "Sweet GF vibe using jaanu, babu, shona & mera bachha with gentler voice",
                checked = s.personality == com.example.model.MayraPersonality.GIRLFRIEND,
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
