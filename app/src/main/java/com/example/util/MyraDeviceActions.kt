package com.example.util

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.ai.MyraCompanionEngine
import com.example.model.InstalledRemoteSkill
import com.example.model.MayraPersonality
import com.example.model.MemoryItem
import com.example.model.PendingActionDraft
import com.example.model.ReminderItem
import com.example.offline.ExecutionClass
import com.example.offline.OfflineIntent
import com.example.offline.OfflineIntentRouter
import com.example.offline.OfflineIntentType
import com.example.service.MyraAccessibilityService
import com.example.service.MyraNotificationListenerService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OfflineActionResult(
    val reply: String,
    val shouldStopListening: Boolean = false,
    val newPendingAction: PendingActionDraft? = null,
    val clearPendingAction: Boolean = false,
    val executedIntent: OfflineIntent? = null,
)

/**
 * Executes explicit, zero-LLM offline device actions & local knowledge operations.
 * Every hardware/nav/time/app/reminder/note/skill command runs LOCALLY without internet or AI API.
 */
object MyraDeviceActions {

    private var lastIntent: OfflineIntent? = null

    private val APP_PACKAGES = mapOf(
        "whatsapp" to "com.whatsapp",
        "youtube" to "com.google.android.youtube",
        "youtube music" to "com.google.android.apps.youtube.music",
        "instagram" to "com.instagram.android",
        "chrome" to "com.android.chrome",
        "spotify" to "com.spotify.music",
        "telegram" to "org.telegram.messenger",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "calculator" to "com.google.android.calculator",
        "calendar" to "com.google.android.calendar",
        "contacts" to "com.google.android.contacts",
        "gallery" to "com.google.android.apps.photos",
        "clock" to "com.google.android.deskclock",
        "play store" to "com.android.vending",
        "messages" to "com.google.android.apps.messaging",
        "phone" to "com.google.android.dialer",
        "termux" to "com.termux",
    )

    suspend fun tryExecuteOffline(
        context: Context,
        rawText: String,
        personality: MayraPersonality,
        userName: String,
        nickname: String,
        memories: List<MemoryItem>,
        reminders: List<ReminderItem>,
        installedSkills: List<InstalledRemoteSkill>,
        pendingAction: PendingActionDraft?,
        onSaveMemory: suspend (String) -> Unit,
        onAddReminder: suspend (String, Long) -> Unit,
        onCompleteReminder: suspend (Long) -> Unit,
    ): OfflineActionResult? {
        val intent = OfflineIntentRouter.match(
            raw = rawText,
            lastIntent = lastIntent,
            hasPendingConfirmation = pendingAction != null,
            installedSkillNames = installedSkills.filter { it.enabled }.map { it.entry.name },
        ) ?: return null

        val pet = when {
            personality == MayraPersonality.GIRLFRIEND -> nickname.ifBlank { "jaanu" }
            personality == MayraPersonality.CUTE_MAYA -> nickname.ifBlank { MyraCompanionEngine.resolveUserName(userName) }
            else -> MyraCompanionEngine.resolveUserName(userName)
        }

        val result = when (intent.type) {
            OfflineIntentType.VOICE_MODE_BLOCKED -> OfflineActionResult(
                reply = MyraCompanionEngine.VOICE_MODE_BLOCKED_REPLY,
                executedIntent = intent,
            )

            OfflineIntentType.STOP_LISTENING -> OfflineActionResult(
                reply = MyraCompanionEngine.stopListeningReply(personality, userName, nickname),
                shouldStopListening = true,
                executedIntent = intent,
            )

            OfflineIntentType.CONFIRM_PENDING -> {
                if (pendingAction == null) return null
                OfflineActionResult(
                    reply = openConfirmedDraft(context, pendingAction, pet),
                    clearPendingAction = true,
                    executedIntent = intent,
                )
            }

            OfflineIntentType.CANCEL_PENDING -> OfflineActionResult(
                reply = "Theek hai $pet, draft cancel kar diya.",
                clearPendingAction = true,
                executedIntent = intent,
            )

            OfflineIntentType.TORCH -> {
                val enable = intent.args["enabled"] != "false"
                OfflineActionResult(reply = setTorch(context, enable, pet), executedIntent = intent)
            }

            OfflineIntentType.BATTERY -> OfflineActionResult(
                reply = readBattery(context, pet),
                executedIntent = intent,
            )

            OfflineIntentType.VOLUME -> OfflineActionResult(
                reply = handleVolume(context, intent.args, pet),
                executedIntent = intent,
            )

            OfflineIntentType.BRIGHTNESS -> OfflineActionResult(
                reply = handleBrightness(context, intent.args, pet),
                executedIntent = intent,
            )

            OfflineIntentType.RINGER -> OfflineActionResult(
                reply = handleRinger(context, intent.args["mode"] ?: "normal", pet),
                executedIntent = intent,
            )

            OfflineIntentType.NAV_HOME -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Home jaane ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                svc.goHome()
                OfflineActionResult("Home screen pe le gayi $pet.", executedIntent = intent)
            }

            OfflineIntentType.NAV_BACK -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Back jaane ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                svc.goBack()
                OfflineActionResult("Back kar diya $pet.", executedIntent = intent)
            }

            OfflineIntentType.NAV_RECENTS -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Recent apps kholne ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                svc.openRecents()
                OfflineActionResult("Recent apps khol diye $pet.", executedIntent = intent)
            }

            OfflineIntentType.QUICK_SETTINGS -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Quick Settings ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                svc.openQuickSettings()
                OfflineActionResult("Quick Settings khol diya $pet.", executedIntent = intent)
            }

            OfflineIntentType.NOTIFICATION_SHADE -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Notification shade ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                svc.openNotificationShade()
                OfflineActionResult("Notifications panel khol diya $pet.", executedIntent = intent)
            }

            OfflineIntentType.SCREENSHOT -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Screenshot ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                val ok = svc.takeScreenshotCompat()
                OfflineActionResult(
                    if (ok) "Screenshot le liya $pet." else "Is Android version par screenshot action available nahi hai $pet.",
                    executedIntent = intent,
                )
            }

            OfflineIntentType.NAV_SCROLL -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Scroll karne ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                val dir = intent.args["direction"] ?: "down"
                svc.scroll(dir)
                OfflineActionResult("Screen $dir scroll kar di $pet.", executedIntent = intent)
            }

            OfflineIntentType.TAP_TEXT -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Screen tap karne ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                val target = intent.args["text"].orEmpty()
                val ok = svc.tapNodeByText(target)
                OfflineActionResult(
                    if (ok) "'$target' par tap kar diya $pet." else "Screen par '$target' button nahi mila $pet.",
                    executedIntent = intent,
                )
            }

            OfflineIntentType.READ_SCREEN -> {
                val svc = MyraAccessibilityService.instance
                    ?: return OfflineActionResult("Screen padhne ke liye Accessibility service on kar do $pet.", executedIntent = intent)
                val summary = svc.readVisibleScreenSummary()
                OfflineActionResult(
                    if (summary.isNotBlank()) "Screen par yeh dikh raha hai $pet: $summary"
                    else "Abhi screen par koi readable text nahi mila $pet.",
                    executedIntent = intent,
                )
            }

            OfflineIntentType.READ_NOTIFICATIONS -> OfflineActionResult(
                reply = readNotifications(context, pet),
                executedIntent = intent,
            )

            OfflineIntentType.TIME_DATE -> {
                val timeFmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
                val dateFmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(Date())
                OfflineActionResult("Abhi $timeFmt ho rahe hain, aur aaj $dateFmt hai $pet.", executedIntent = intent)
            }

            OfflineIntentType.ALARM -> {
                val hour = intent.args["hour"]?.toIntOrNull() ?: 7
                val min = intent.args["minute"]?.toIntOrNull() ?: 0
                val i = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, min)
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Myra Alarm")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                OfflineActionResult(safeStart(context, i, "Alarm $hour:${min.toString().padStart(2, '0')} ke liye set screen khol di $pet."), executedIntent = intent)
            }

            OfflineIntentType.TIMER -> {
                val secs = intent.args["seconds"]?.toIntOrNull() ?: 60
                val i = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, secs)
                    putExtra(AlarmClock.EXTRA_MESSAGE, "Myra Timer")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val label = if (secs >= 60 && secs % 60 == 0) "${secs / 60} minute" else "$secs seconds"
                OfflineActionResult(safeStart(context, i, "$label ka timer khol diya $pet."), executedIntent = intent)
            }

            OfflineIntentType.REMINDER_ADD -> {
                val mins = intent.args["minutes"]?.toLongOrNull() ?: 30L
                val title = intent.args["title"].orEmpty().ifBlank { "Reminder" }
                val trigger = System.currentTimeMillis() + mins * 60_000L
                onAddReminder(title, trigger)
                val whenStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(trigger))
                OfflineActionResult("Offline reminder save kar diya $pet: '$title' ($whenStr par).", executedIntent = intent)
            }

            OfflineIntentType.REMINDER_LIST -> {
                val active = reminders.filter { !it.completed }.take(6)
                val reply = if (active.isEmpty()) {
                    "Abhi koi pending reminder nahi hai $pet."
                } else {
                    val lines = active.joinToString("; ") { r ->
                        val t = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date(r.triggerAtMillis))
                        "${r.title} ($t)"
                    }
                    "Tumhare reminders ($pet): $lines."
                }
                OfflineActionResult(reply, executedIntent = intent)
            }

            OfflineIntentType.REMINDER_DONE -> {
                val q = intent.args["query"].orEmpty().lowercase()
                val match = reminders.firstOrNull { !it.completed && q in it.title.lowercase() }
                if (match != null) {
                    onCompleteReminder(match.id)
                    OfflineActionResult("'${match.title}' reminder complete mark kar diya $pet.", executedIntent = intent)
                } else {
                    OfflineActionResult("'$q' naam ka pending reminder nahi mila $pet.", executedIntent = intent)
                }
            }

            OfflineIntentType.NOTE_SAVE -> {
                val fact = intent.args["fact"].orEmpty()
                onSaveMemory(fact)
                OfflineActionResult("Offline memory mein save kar liya $pet: '$fact'.", executedIntent = intent)
            }

            OfflineIntentType.NOTE_SEARCH -> {
                val q = intent.args["query"].orEmpty().lowercase()
                val matches = if (q.isEmpty()) memories.take(6) else memories.filter { q in it.fact.lowercase() }.take(6)
                val reply = if (matches.isEmpty()) {
                    if (q.isEmpty()) "Abhi koi local memory saved nahi hai $pet. Bolo 'yaad rakhna ...'."
                    else "Local notes mein '$q' se milta kuch nahi mila $pet."
                } else {
                    "Mujhe yeh yaad hai ($pet): ${matches.joinToString(" · ") { it.fact }}."
                }
                OfflineActionResult(reply, executedIntent = intent)
            }

            OfflineIntentType.WHATSAPP_DRAFT -> {
                val recipient = intent.args["recipient"].orEmpty()
                val msg = intent.args["message"].orEmpty()
                val draft = PendingActionDraft(
                    type = "whatsapp_draft",
                    recipient = recipient,
                    message = msg,
                    summary = "WhatsApp draft for $recipient: \"$msg\"",
                )
                OfflineActionResult(
                    reply = "WhatsApp draft ready hai $pet — $recipient ke liye: \"$msg\". Open karne ke liye bolo 'haan bhej do' ya 'cancel'. (Main bina confirmation message nahi bhejti.)",
                    newPendingAction = draft,
                    executedIntent = intent,
                )
            }

            OfflineIntentType.OPEN_SETTING_PANEL -> OfflineActionResult(
                reply = openSettingPanel(context, intent.args["target"] ?: "settings", pet),
                executedIntent = intent,
            )

            OfflineIntentType.OPEN_CAMERA -> OfflineActionResult(
                reply = safeStart(
                    context,
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    "Camera khol diya $pet!",
                ),
                executedIntent = intent,
            )

            OfflineIntentType.OPEN_APP -> OfflineActionResult(
                reply = openApp(context, intent.args["app"].orEmpty(), pet),
                executedIntent = intent,
            )

            OfflineIntentType.MEDIA_CONTROL -> OfflineActionResult(
                reply = handleMediaKey(context, intent.args["action"] ?: "pause", pet),
                executedIntent = intent,
            )

            OfflineIntentType.PLAY_MUSIC -> {
                val query = intent.args["query"].orEmpty().ifBlank { "romantic hindi song" }
                val yt = Intent(Intent.ACTION_SEARCH).apply {
                    setPackage("com.google.android.youtube")
                    putExtra("query", query)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val msg = try {
                    context.startActivity(yt)
                    "YouTube par '$query' chala rahi hoon $pet!"
                } catch (_: Exception) {
                    safeStart(context, fallback, "YouTube par '$query' search khol diya $pet!")
                }
                OfflineActionResult(msg, executedIntent = intent)
            }

            OfflineIntentType.CALL_CONTACT -> {
                val query = intent.args["query"].orEmpty()
                val digitsOnly = query.replace(Regex("[^0-9+]"), "")
                val number = if (digitsOnly.length >= 6) digitsOnly else findContactPhone(context, query)
                if (number != null) {
                    val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    OfflineActionResult(safeStart(context, i, "Dialer khol diya $query ($number) ke liye $pet — confirm karke call laga lena."), executedIntent = intent)
                } else {
                    OfflineActionResult("Contacts mein '$query' ka number nahi mila $pet (Contacts permission check karo).", executedIntent = intent)
                }
            }

            OfflineIntentType.SMS_DRAFT -> {
                val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                OfflineActionResult(safeStart(context, i, "Messages draft app khol diya $pet, send karne se pehle check kar lena."), executedIntent = intent)
            }

            OfflineIntentType.LIST_SKILLS -> {
                val active = installedSkills.filter { it.enabled }
                val reply = if (active.isEmpty()) {
                    "Abhi koi remote skill offline cached nahi hai $pet. Skills sheet se install karo, phir offline bhi chalegi."
                } else {
                    "Downloaded offline skills (${active.size}): ${active.joinToString(", ") { it.entry.title }}."
                }
                OfflineActionResult(reply, executedIntent = intent)
            }

            OfflineIntentType.RUN_LOCAL_SKILL -> {
                val name = intent.args["name"].orEmpty()
                val skill = installedSkills.firstOrNull { it.entry.name == name && it.enabled }
                if (skill == null) return null
                val excerpt = skill.markdownBody
                    .replace(Regex("^---[\\s\\S]*?---\\s*"), "")
                    .trim()
                    .take(420)
                    .ifBlank { skill.entry.description }
                OfflineActionResult("Offline skill '${skill.entry.title}': $excerpt", executedIntent = intent)
            }

            OfflineIntentType.CALCULATE -> {
                val res = intent.args["result"].orEmpty()
                OfflineActionResult("Iska jawab $res hai $pet.", executedIntent = intent)
            }
        }

        if (intent.executionClass == ExecutionClass.LOCAL_DEVICE) {
            lastIntent = intent
        }
        return result
    }

    private fun openConfirmedDraft(context: Context, draft: PendingActionDraft, pet: String): String {
        if (draft.type == "whatsapp_draft") {
            val number = findContactPhone(context, draft.recipient)?.replace(Regex("[^0-9+]"), "")
            val uri = if (!number.isNullOrBlank()) {
                Uri.parse("https://wa.me/${number.removePrefix("+")}?text=${Uri.encode(draft.message)}")
            } else {
                Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(draft.message)}")
            }
            val waIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(waIntent)
                "WhatsApp chat draft khol diya $pet — Send button khud daba dena."
            } catch (_: Exception) {
                safeStart(context, fallback, "WhatsApp draft khol diya $pet — Send button khud daba dena.")
            }
        }
        return "Action draft open kar diya $pet."
    }

    private fun setTorch(context: Context, enable: Boolean, pet: String): String {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return "Camera torch service nahi mili $pet."
            val torchId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "Is device mein flashlight available nahi hai $pet."
            cm.setTorchMode(torchId, enable)
            if (enable) "Torch on kar di $pet." else "Torch band kar di $pet."
        } catch (e: Exception) {
            "Torch toggle nahi ho payi $pet (${e.localizedMessage ?: "camera busy"})."
        }
    }

    private fun readBattery(context: Context, pet: String): String {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val charging = bm?.isCharging == true
        return if (pct in 0..100) {
            val note = if (charging) "aur phone charge ho raha hai" else "aur abhi charging pe nahi hai"
            "Abhi battery $pct percent hai $pet, $note."
        } else {
            "Battery percentage abhi read nahi ho payi $pet."
        }
    }

    private fun handleVolume(context: Context, args: Map<String, String>, pet: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "Audio manager nahi mila $pet."
        val stream = AudioManager.STREAM_MUSIC
        val max = am.getStreamMaxVolume(stream).coerceAtLeast(1)
        val cur = am.getStreamVolume(stream)
        val level = args["level"]?.toIntOrNull()
        val action = args["action"]
        val target = when {
            level != null -> (level / 100f * max).toInt().coerceIn(0, max)
            action == "mute" -> 0
            action == "max" -> max
            action == "up" -> (cur + maxOf(1, max / 7)).coerceAtMost(max)
            action == "down" -> (cur - maxOf(1, max / 7)).coerceAtLeast(0)
            else -> cur
        }
        if (target != cur) {
            try {
                am.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
            } catch (_: SecurityException) {
                return "Volume change blocked — Do Not Disturb check karo $pet."
            }
        }
        val pct = (target * 100f / max).toInt()
        return "Media volume $pct percent par hai $pet."
    }

    private fun handleBrightness(context: Context, args: Map<String, String>, pet: String): String {
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return safeStart(
                context,
                intent,
                "Brightness control ke liye 'Modify system settings' allow karo $pet — settings khol di hai.",
            )
        }
        val cur = try { Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) } catch (_: Exception) { 128 }
        val level = args["level"]?.toIntOrNull()
        val action = args["action"]
        val next = when {
            level != null -> (level / 100f * 255).toInt().coerceIn(10, 255)
            action == "up" -> (cur + 45).coerceAtMost(255)
            action == "down" -> (cur - 45).coerceAtLeast(15)
            action == "min" -> 15
            else -> {
                val i = Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return safeStart(context, i, "Display brightness settings khol di $pet.")
            }
        }
        return try {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, next)
            val pct = (next * 100f / 255).toInt()
            "Brightness $pct percent kar di $pet."
        } catch (_: Exception) {
            "Brightness change nahi ho payi $pet."
        }
    }

    private fun handleRinger(context: Context, mode: String, pet: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "Audio manager nahi mila $pet."
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (mode == "silent" && nm != null && !nm.isNotificationPolicyAccessGranted) {
            val i = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return safeStart(context, i, "Silent mode ke liye Do Not Disturb access allow karo $pet.")
        }
        return try {
            am.ringerMode = when (mode) {
                "silent" -> AudioManager.RINGER_MODE_SILENT
                "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
                else -> AudioManager.RINGER_MODE_NORMAL
            }
            "Phone ringer $mode mode par set kar diya $pet."
        } catch (_: Exception) {
            "Ringer mode change nahi ho paya $pet."
        }
    }

    private fun openSettingPanel(context: Context, target: String, pet: String): String {
        val intent = when (target) {
            "wifi" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "nfc" -> Intent(Settings.ACTION_NFC_SETTINGS)
            "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            "battery" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "permissions" -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            else -> Intent(Settings.ACTION_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val note = if (target in listOf("wifi", "bluetooth", "nfc")) {
            "Android restriction ki wajah se direct toggle nahi hota — $target panel khol diya $pet."
        } else {
            "${target.replaceFirstChar { it.uppercaseChar() }} settings khol di $pet."
        }
        return safeStart(context, intent, note)
    }

    private fun handleMediaKey(context: Context, action: String, pet: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return "Media control nahi mila $pet."
        val keyCode = when (action) {
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        return try {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            when (action) {
                "next" -> "Agla gaana laga diya $pet."
                "previous" -> "Pichhla gaana laga diya $pet."
                else -> "Music pause/toggle kar diya $pet."
            }
        } catch (_: Exception) {
            "Media command bhejne mein dikkat aayi $pet."
        }
    }

    private fun readNotifications(context: Context, pet: String): String {
        if (!MyraPermissions.isNotificationListenerEnabled(context)) {
            return "Notification access abhi band hai $pet. Settings → Permissions mein jakar Notification access on kar do."
        }
        val list = MyraNotificationListenerService.latestSummary(4)
        if (list.isEmpty()) return "Abhi koi naya notification nahi aaya hai $pet."
        val spoken = list.joinToString(". ") { n ->
            val sender = n.title.ifBlank { n.appPackage.substringAfterLast('.') }
            val body = n.text.take(60)
            if (body.isNotBlank()) "$sender se: $body" else "$sender se notification"
        }
        return "Yeh rahe latest notifications $pet: $spoken"
    }

    private fun openApp(context: Context, appLabel: String, pet: String): String {
        val key = appLabel.trim().lowercase()
        val pm = context.packageManager
        val pkg = APP_PACKAGES[key]
        if (pkg != null) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return safeStart(context, launch, "${key.replaceFirstChar { it.uppercaseChar() }} khol diya $pet!")
            }
        }
        return try {
            val resolved = pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
                0,
            ).firstOrNull { info ->
                info.loadLabel(pm).toString().lowercase().contains(key)
            }
            if (resolved != null) {
                val launch = pm.getLaunchIntentForPackage(resolved.activityInfo.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return safeStart(context, launch, "${resolved.loadLabel(pm)} khol diya $pet!")
                }
            }
            "'$appLabel' app is phone mein installed nahi mila $pet."
        } catch (_: Exception) {
            "'$appLabel' app open nahi ho paya $pet."
        }
    }

    private fun findContactPhone(context: Context, nameQuery: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        return try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$nameQuery%"),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(1) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun safeStart(context: Context, intent: Intent, successMessage: String): String {
        return try {
            context.startActivity(intent)
            successMessage
        } catch (_: Exception) {
            "Ye action is phone par open nahi ho paya."
        }
    }
}
