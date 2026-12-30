package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ApiKeyTestStatus
import com.example.model.MayraUiState
import com.example.util.MyraPermissions
import com.example.util.RuntimePermissionItem
import com.example.util.SpecialSwitchItem
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val CosmicTop = Color(0xFF071124)
private val CosmicMid = Color(0xFF0D203C)
private val CosmicBottom = Color(0xFF142D4C)
private val StarGold = Color(0xFFF3B74B)
private val OrbBlue = Color(0xFF60B8FF)
private val GlassFill = Color(0xFF1D3048).copy(alpha = 0.72f)
private val GlassStroke = Color(0xFF6B93BA).copy(alpha = 0.36f)

@Composable
fun OnboardingWizardScreen(
    uiState: MayraUiState,
    initialPage: Int = 0,
    onSaveApiKey: (String) -> Unit,
    onTestApiKey: (String?) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onFinishOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentPage by remember { mutableIntStateOf(initialPage.coerceIn(0, 3)) }
    var refreshTick by remember { mutableIntStateOf(0) }

    // Refresh permission & special-switch badges every time user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CosmicTop, CosmicMid, CosmicBottom))),
    ) {
        CosmicStarfieldCanvas(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar with optional Skip & Sound toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                if (currentPage == 0) {
                    TextButton(onClick = { currentPage = 2 }) {
                        Text("Chhodo", color = Color(0xFF9EB4CC), fontSize = 15.sp)
                    }
                } else {
                    Spacer(modifier = Modifier.width(64.dp))
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { onToggleAutoSpeak(!uiState.settings.autoSpeak) }) {
                    Icon(
                        imageVector = if (uiState.settings.autoSpeak) Icons.AutoMirrored.Rounded.VolumeUp
                        else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Voice toggle",
                        tint = OrbBlue,
                    )
                }
            }

            // Animated Page Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(targetState = currentPage, label = "onboarding_page") { page ->
                    when (page) {
                        0 -> IntroOrbitPage(onNext = { currentPage = 1 })
                        1 -> ApiKeyOnboardingPage(
                            uiState = uiState,
                            onSaveApiKey = onSaveApiKey,
                            onTestApiKey = onTestApiKey,
                            onContinue = { currentPage = 2 },
                            onSkip = { currentPage = 2 },
                        )
                        2 -> RuntimePermissionsPage(
                            refreshTick = refreshTick,
                            onChanged = { refreshTick++ },
                            onContinue = { currentPage = 3 },
                        )
                        else -> SpecialSwitchesPage(
                            refreshTick = refreshTick,
                            onFinish = onFinishOnboarding,
                        )
                    }
                }
            }

            // Bottom progress dots
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                for (i in 0..3) {
                    val active = i == currentPage
                    val passed = i < currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 5.dp)
                            .size(if (active) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    active -> StarGold
                                    passed -> OrbBlue
                                    else -> Color.White.copy(alpha = 0.25f)
                                }
                            )
                            .clickable { currentPage = i }
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroOrbitPage(onNext: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "orbit")
    val angleOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit_angle",
    )

    val nodes = remember {
        listOf(
            "Yaad dilana" to Icons.Rounded.Notifications,
            "Call" to Icons.Rounded.Call,
            "WhatsApp" to Icons.Rounded.Sms,
            "YouTube" to Icons.Rounded.PlayArrow,
            "Alarm" to Icons.Rounded.Alarm,
            "Phone chalana" to Icons.Rounded.TouchApp,
            "Gaane" to Icons.Rounded.MusicNote,
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.weight(0.55f))

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(310.dp)) {
            // Subtle orbital rings & glowing core
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF9AD5FF), Color(0xFF389BFF).copy(alpha = 0.65f), Color.Transparent),
                        center = c,
                        radius = 74.dp.toPx(),
                    ),
                    radius = 74.dp.toPx(),
                    center = c,
                )
                drawCircle(color = Color(0xFFEAF7FF), radius = 15.dp.toPx(), center = c)
                drawCircle(
                    color = OrbBlue.copy(alpha = 0.20f),
                    radius = 112.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = StarGold.copy(alpha = 0.14f),
                    radius = 142.dp.toPx(),
                    center = c,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            nodes.forEachIndexed { idx, (label, icon) ->
                val theta = angleOffset + (idx.toFloat() / nodes.size) * (2f * PI.toFloat())
                val rx = 112f
                val ry = 98f
                val dx = (cos(theta) * rx).dp
                val dy = (sin(theta) * ry).dp
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset {
                        IntOffset(dx.roundToPx(), dy.roundToPx())
                    },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10243D).copy(alpha = 0.85f))
                            .border(1.dp, OrbBlue.copy(alpha = 0.42f), CircleShape),
                    ) {
                        Icon(icon, contentDescription = label, tint = Color(0xFFB7D6F5), modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(label, color = Color(0xFFC9DDF2), fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Namaste! Main Myra hoon",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Soft GF voice, smart Gemini brain aur real phone permissions — sab kuch 2 minute mein set karte hain.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFA9C3DD),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(0.65f))

        PrimaryGlowButton(
            label = "Aage badho",
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            onClick = onNext,
        )
        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun ApiKeyOnboardingPage(
    uiState: MayraUiState,
    onSaveApiKey: (String) -> Unit,
    onTestApiKey: (String?) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    var keyDraft by remember { mutableStateOf("") }
    val keyValid = uiState.apiKeyTestStatus is ApiKeyTestStatus.Success
    val testing = uiState.apiKeyTestStatus is ApiKeyTestStatus.Testing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = if (keyValid) "Chaabi sahi hai! Ab main soch sakti hoon."
            else "Ab mera dimaag jodte hain:",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 32.sp),
            color = if (keyValid) OrbBlue else Color.White,
        )

        StepLine(1, "Neeche \"Free key lo\" dabao. Google AI Studio khulega.")
        StepLine(2, "Apne Google account se sign in karo.")
        StepLine(3, "\"Create API key\" dabao. Koi bhi project chuno. Phir \"Copy\" dabao.")
        StepLine(4, "Myra me wapas aao aur \"Paste karo\" dabao.")

        OutlinedButton(
            onClick = {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, GlassStroke),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = GlassFill, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Free key lo", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        OutlinedTextField(
            value = keyDraft,
            onValueChange = { keyDraft = it },
            placeholder = {
                Text(
                    if (uiState.hasGeminiApiKey) "Saved: ${uiState.geminiApiKeyMasked}"
                    else "Apni key yahan daalo",
                    color = Color(0xFF9EB4CC),
                )
            },
            visualTransformation = PasswordVisualTransformation(),
            trailingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF9EB4CC)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StarGold,
                unfocusedBorderColor = OrbBlue.copy(alpha = 0.55f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedButton(
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                if (clip.isNotEmpty()) {
                    keyDraft = clip
                    onTestApiKey(clip)
                }
            },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, GlassStroke),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = GlassFill, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Paste karo", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        // Validation Banner
        when (val status = uiState.apiKeyTestStatus) {
            is ApiKeyTestStatus.Testing -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = OrbBlue, modifier = Modifier.size(16.dp))
                    Text("Key check kar rahi hoon...", color = Color(0xFFC5D8EC), fontSize = 13.sp)
                }
            }
            is ApiKeyTestStatus.Success -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1A2A3B),
                    border = BorderStroke(1.dp, StarGold.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Ye key chal rahi hai (${status.model}, ${status.latencyMs}ms). Save dabao.",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            is ApiKeyTestStatus.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF421928),
                    border = BorderStroke(1.dp, Color(0xFFFF7A90).copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(status.message, color = Color(0xFFFFE4E8), fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                }
            }
            else -> Unit
        }

        Text(
            text = "Key free hai. Ye Android Keystore encrypted rehti hai aur sirf tumhare liye Myra chalane me use hoti hai.",
            color = Color(0xFFA0B6CE),
            fontSize = 12.5.sp,
        )

        Spacer(modifier = Modifier.height(6.dp))

        PrimaryGlowButton(
            label = if (keyDraft.isNotBlank()) "Save karke aage badho" else "Aage badho",
            icon = Icons.AutoMirrored.Rounded.ArrowForward,
            enabled = keyDraft.isNotBlank() || uiState.hasGeminiApiKey,
            onClick = {
                if (keyDraft.isNotBlank()) onSaveApiKey(keyDraft)
                onContinue()
            },
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onContinue, enabled = uiState.hasGeminiApiKey) {
                Text("Maine key pehle hi daal di hai", color = Color(0xFFA0B6CE), fontSize = 12.sp)
            }
            TextButton(onClick = onSkip) {
                Text("Abhi skip karo", color = Color(0xFFA0B6CE), fontSize = 12.sp)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RuntimePermissionsPage(
    refreshTick: Int,
    onChanged: () -> Unit,
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val items = remember { MyraPermissions.runtimeItems() }
    var showRestrictedGuide by remember { mutableStateOf(false) }

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        onChanged()
    }

    val micGranted = remember(refreshTick) { MyraPermissions.hasMicrophone(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Ab mujhe tumhari awaaz sunni hai",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Text(
                text = "Ek tap — Android ek-ek karke sab poochega. Sirf microphone zaroori hai; baaki se wo kaam ki banti hai.",
                color = Color(0xFFA8C0D8),
                fontSize = 13.sp,
            )

            items.forEach { item ->
                val granted = remember(refreshTick, item.id) { MyraPermissions.isItemGranted(context, item) }
                PermissionGlassCard(
                    icon = iconForPermission(item.id),
                    title = item.title,
                    subtitle = item.subtitle,
                    granted = granted,
                    highlighted = item.isRequired && granted,
                    onClick = {
                        multiLauncher.launch(item.permissions.toTypedArray())
                    },
                )

                // Restricted-settings helper right after SMS (just like reference screenshot)
                if (item.id == "sms") {
                    RestrictedSettingsHelperCard(
                        expanded = showRestrictedGuide,
                        onToggle = { showRestrictedGuide = !showRestrictedGuide },
                        onOpenAppInfo = { MyraPermissions.openAppInfo(context) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        PrimaryGlowButton(
            label = "Sab allow karo",
            icon = Icons.Rounded.Check,
            onClick = { multiLauncher.launch(MyraPermissions.allRuntimePermissionNames()) },
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onContinue,
            enabled = micGranted,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, if (micGranted) OrbBlue.copy(alpha = 0.7f) else GlassStroke),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (micGranted) Color(0xFF16385E) else GlassFill.copy(alpha = 0.45f),
                contentColor = Color.White,
                disabledContentColor = Color(0xFF7D95AE),
            ),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Aage badho", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (micGranted) "Microphone ready hai! Ab aakhri kadam par chalo."
            else "Microphone allow hote hi \"Aage badho\" khul jayega.",
            color = Color(0xFFA0B6CE),
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SpecialSwitchesPage(
    refreshTick: Int,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val switches = remember { MyraPermissions.specialSwitchItems() }
    var showRestrictedGuide by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "Aakhri kadam. Ye switch on karoge, to main tumhare phone pe khud kaam kar paungi.",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, lineHeight = 32.sp),
                color = Color.White,
            )
            Text(
                text = "Battery zaroori hai — isi se screen off hone par wo chup nahi hoti. Baaki optional hain par unse wo kahin zyada kaam ki ho jaati hai.",
                color = Color(0xFFA8C0D8),
                fontSize = 13.sp,
            )

            switches.forEach { item ->
                val granted = remember(refreshTick, item.id) {
                    MyraPermissions.isSpecialSwitchGranted(context, item.id)
                }
                PermissionGlassCard(
                    icon = iconForSpecial(item.id),
                    title = item.title,
                    subtitle = item.subtitle,
                    granted = granted,
                    highlighted = item.isRequired,
                    onClick = { MyraPermissions.openSpecialSwitchSettings(context, item.id) },
                )

                if (item.id == "accessibility") {
                    RestrictedSettingsHelperCard(
                        expanded = showRestrictedGuide,
                        onToggle = { showRestrictedGuide = !showRestrictedGuide },
                        onOpenAppInfo = { MyraPermissions.openAppInfo(context) },
                    )
                }
            }

            Text(
                text = "\"Baaki hai\" wali row par tap karo, uski system screen khulegi — kaam hone par yahan wapas aao. Settings me baad me bhi badal sakte ho.",
                color = Color(0xFF9AB2CA),
                fontSize = 12.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))
        PrimaryGlowButton(
            label = "Ho gaya",
            icon = Icons.Rounded.Check,
            onClick = onFinish,
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun PermissionGlassCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted || granted) Color(0xFF282E3A).copy(alpha = 0.78f) else GlassFill,
        border = BorderStroke(
            width = 1.dp,
            color = if (granted || highlighted) StarGold.copy(alpha = 0.55f) else GlassStroke,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (granted || highlighted) StarGold.copy(alpha = 0.22f) else OrbBlue.copy(alpha = 0.16f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted || highlighted) StarGold else OrbBlue,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, color = Color(0xFFAFC4DA), fontSize = 12.sp, lineHeight = 16.sp)
            }
            if (granted) {
                Icon(Icons.Rounded.Check, contentDescription = "Allowed", tint = StarGold, modifier = Modifier.size(22.dp))
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, StarGold.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = "Baaki hai",
                        color = StarGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RestrictedSettingsHelperCard(
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF282B36).copy(alpha = 0.80f),
        border = BorderStroke(1.dp, StarGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = StarGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Switch grey dikh raha hai?",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (expanded) "Chhupao" else "Kaise theek karein",
                    color = OrbBlue,
                    fontSize = 12.sp,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = OrbBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
                    StepLine(1, "Neeche \"App info kholo\" dabao.")
                    StepLine(2, "Upar right me teen dot (⋮) dabao.")
                    StepLine(3, "\"Allow restricted settings\" chuno.")
                    StepLine(4, "Wapas aa ke switch on karo.")
                    OutlinedButton(
                        onClick = onOpenAppInfo,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlassStroke),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = GlassFill, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("App info kholo", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepLine(num: Int, text: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .border(1.dp, StarGold.copy(alpha = 0.85f), CircleShape),
        ) {
            Text("$num", color = StarGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Text(text, color = Color(0xFFD2E2F2), fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun PrimaryGlowButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF173D68),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF1E324B).copy(alpha = 0.55f),
            disabledContentColor = Color(0xFF7D95AE),
        ),
        border = BorderStroke(1.5.dp, if (enabled) OrbBlue.copy(alpha = 0.85f) else GlassStroke),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun CosmicStarfieldCanvas(modifier: Modifier = Modifier) {
    val stars = remember {
        val rng = Random(42)
        List(78) { Triple(rng.nextFloat(), rng.nextFloat(), 0.9f + rng.nextFloat() * 1.9f) }
    }
    Canvas(modifier = modifier) {
        stars.forEach { (fx, fy, r) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.25f + (r / 4.2f)),
                radius = r.dp.toPx() * 0.55f,
                center = Offset(fx * size.width, fy * size.height),
            )
        }
    }
}

private fun iconForPermission(id: String): ImageVector = when (id) {
    "mic" -> Icons.Rounded.Mic
    "notifications" -> Icons.Rounded.Notifications
    "camera" -> Icons.Rounded.CameraAlt
    "calls" -> Icons.Rounded.Call
    "contacts" -> Icons.Rounded.Contacts
    "sms" -> Icons.Rounded.Sms
    "location" -> Icons.Rounded.LocationOn
    "storage" -> Icons.Rounded.Folder
    "call_handle" -> Icons.Rounded.HeadsetMic
    "bluetooth" -> Icons.Rounded.Bluetooth
    else -> Icons.Rounded.Mic
}

private fun iconForSpecial(id: String): ImageVector = when (id) {
    "battery" -> Icons.Rounded.BatteryChargingFull
    "overlay" -> Icons.Rounded.Layers
    "notif_access" -> Icons.Rounded.NotificationsActive
    "accessibility" -> Icons.Rounded.AccessibilityNew
    "assistant" -> Icons.Rounded.HeadsetMic
    else -> Icons.Rounded.Layers
}
