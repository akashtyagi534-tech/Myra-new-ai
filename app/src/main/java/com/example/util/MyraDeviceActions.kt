package com.example.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.service.MyraAccessibilityService
import com.example.service.MyraNotificationListenerService

/**
 * Executes explicit, user-requested device actions using granted permissions.
 * Returns a natural Hinglish reply if handled, or null so Gemini handles the prompt normally.
 */
object MyraDeviceActions {

    private val APP_PACKAGES = mapOf(
        "whatsapp" to "com.whatsapp",
        "youtube" to "com.google.android.youtube",
        "instagram" to "com.instagram.android",
        "chrome" to "com.android.chrome",
        "spotify" to "com.spotify.music",
        "telegram" to "org.telegram.messenger",
        "maps" to "com.google.android.apps.maps",
        "google maps" to "com.google.android.apps.maps",
        "calculator" to "com.google.android.calculator",
        "play store" to "com.android.vending",
    )

    fun tryHandleCommand(context: Context, rawText: String, isGfMode: Boolean): String? {
        val text = rawText.trim().lowercase()
        if (text.isEmpty()) return null
        val pet = if (isGfMode) "jaanu" else "ji"

        // Battery status
        if (("battery" in text || "चार्ज" in text || "बैटरी" in text) &&
            ("kitni" in text || "percent" in text || "status" in text || "batao" in text || "कितनी" in text || text == "battery")
        ) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            val charging = bm?.isCharging == true
            return if (pct in 0..100) {
                val chargeNote = if (charging) "aur phone charge ho raha hai" else "aur abhi charging pe nahi hai"
                "Abhi battery $pct percent hai $pet, $chargeNote."
            } else {
                "Battery percentage abhi read nahi ho payi $pet."
            }
        }

        // Read recent notifications
        if (("notification" in text || "notifications" in text || "नोटिफिकेशन" in text || "whatsapp message" in text) &&
            ("padho" in text || "batao" in text || "read" in text || "check" in text || "dikhao" in text || "aaya" in text)
        ) {
            if (!MyraPermissions.isNotificationListenerEnabled(context)) {
                return "Notification access abhi band hai $pet. Settings → Permissions mein jakar Notification access on kar do."
            }
            val list = MyraNotificationListenerService.latestSummary(4)
            if (list.isEmpty()) {
                return "Abhi koi naya notification nahi aaya hai $pet."
            }
            val spoken = list.joinToString(". ") { n ->
                val sender = n.title.ifBlank { n.appPackage.substringAfterLast('.') }
                val body = n.text.take(60)
                if (body.isNotBlank()) "$sender se: $body" else "$sender se notification"
            }
            return "Yeh rahe latest notifications $pet: $spoken"
        }

        // Accessibility navigation
        if (text == "home jao" || text == "go home" || text == "home screen kholo") {
            val svc = MyraAccessibilityService.instance
                ?: return "Home jaane ke liye Accessibility service on kar do $pet."
            svc.goHome()
            return "Home screen pe le gayi $pet."
        }
        if (text == "back jao" || text == "go back" || text == "peeche jao") {
            val svc = MyraAccessibilityService.instance
                ?: return "Back jaane ke liye Accessibility service on kar do $pet."
            svc.goBack()
            return "Back kar diya $pet."
        }
        if ("screen padho" in text || "read screen" in text) {
            val svc = MyraAccessibilityService.instance
                ?: return "Screen padhne ke liye Accessibility service on kar do $pet."
            val summary = svc.readVisibleScreenSummary()
            return if (summary.isNotBlank()) "Screen par yeh dikh raha hai $pet: $summary"
            else "Abhi screen par koi readable text nahi mila $pet."
        }

        // Alarm command (e.g. "alarm 7:30 lagao", "set alarm 6 am")
        if ("alarm" in text || "अलार्म" in text) {
            val timeMatch = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b").find(text)
            if (timeMatch != null) {
                var hour = timeMatch.groupValues[1].toIntOrNull() ?: return null
                val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val ampm = timeMatch.groupValues[3]
                if (ampm == "pm" && hour in 1..11) hour += 12
                if (ampm == "am" && hour == 12) hour = 0
                if (hour in 0..23 && minute in 0..59) {
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_HOUR, hour)
                        putExtra(AlarmClock.EXTRA_MINUTES, minute)
                        putExtra(AlarmClock.EXTRA_MESSAGE, "Myra Alarm")
                        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    return safeStart(context, intent, "Alarm $hour:${minute.toString().padStart(2, '0')} ke liye khol diya $pet!")
                }
            }
        }

        // Open Camera / Settings / Gallery
        if ("camera" in text && ("kholo" in text || "open" in text)) {
            return safeStart(
                context,
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Camera khol diya $pet!",
            )
        }
        if (("settings" in text || "setting" in text) && ("kholo" in text || "open" in text)) {
            return safeStart(
                context,
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Phone settings khol di $pet.",
            )
        }

        // Open known apps
        if ("kholo" in text || "open" in text) {
            APP_PACKAGES.forEach { (label, pkg) ->
                if (label in text) {
                    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                    return if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        safeStart(context, launch, "${label.replaceFirstChar { it.uppercaseChar() }} khol diya $pet!")
                    } else {
                        "${label.replaceFirstChar { it.uppercaseChar() }} is phone mein installed nahi mila $pet."
                    }
                }
            }
        }

        // Play music / song on YouTube
        if ("gaana bajao" in text || "play song" in text || "youtube par" in text) {
            val query = text
                .replace("gaana bajao", "")
                .replace("play song", "")
                .replace("youtube par", "")
                .replace("chalao", "")
                .trim()
                .ifEmpty { "romantic hindi song" }
            val intent = Intent(Intent.ACTION_SEARCH).apply {
                setPackage("com.google.android.youtube")
                putExtra("query", query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                "YouTube par '$query' chala rahi hoon $pet!"
            } catch (_: Exception) {
                safeStart(context, fallback, "YouTube par '$query' search khol diya $pet!")
            }
        }

        // Phone call lookup ("call mummy", "rahul ko call lagao")
        val callQuery = when {
            text.startsWith("call ") -> text.removePrefix("call ").trim()
            "ko call lagao" in text -> text.substringBefore("ko call lagao").trim()
            "ko call karo" in text -> text.substringBefore("ko call karo").trim()
            else -> null
        }
        if (!callQuery.isNullOrBlank()) {
            val digitsOnly = callQuery.replace(Regex("[^0-9+]"), "")
            val number = if (digitsOnly.length >= 6) digitsOnly else findContactPhone(context, callQuery)
            if (number != null) {
                val canDirectCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
                    PackageManager.PERMISSION_GRANTED
                val action = if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL
                val intent = Intent(action, Uri.parse("tel:$number")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val verb = if (canDirectCall) "Call laga rahi hoon" else "Dialer khol diya"
                return safeStart(context, intent, "$verb $callQuery ko $pet.")
            }
            return "Contacts mein '$callQuery' ka number nahi mila $pet (Contacts permission check karo)."
        }

        // Safe SMS draft (never sends silently)
        if (text.startsWith("sms ") || "message bhejo" in text) {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return safeStart(context, intent, "Messages app khol diya $pet, send karne se pehle ek baar check kar lena.")
        }

        return null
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
