package com.example.util

import android.Manifest
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.service.MyraAccessibilityService
import com.example.service.MyraNotificationListenerService

data class RuntimePermissionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val permissions: List<String>,
    val isRequired: Boolean = false,
)

data class SpecialSwitchItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isRequired: Boolean = false,
)

object MyraPermissions {

    fun runtimeItems(): List<RuntimePermissionItem> = buildList {
        add(
            RuntimePermissionItem(
                id = "mic",
                title = "Microphone",
                subtitle = "Taaki tum Myra se baat kar sako. Zaroori hai.",
                permissions = listOf(Manifest.permission.RECORD_AUDIO),
                isRequired = true,
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(
                RuntimePermissionItem(
                    id = "notifications",
                    title = "Notifications",
                    subtitle = "Myra ki apni notification, jo use background me chalu rakhti hai.",
                    permissions = listOf(Manifest.permission.POST_NOTIFICATIONS),
                )
            )
        }
        add(
            RuntimePermissionItem(
                id = "camera",
                title = "Camera",
                subtitle = "Taaki wo photo le sake ya jo tum phone se dikhao wo dekh sake.",
                permissions = listOf(Manifest.permission.CAMERA),
            )
        )
        add(
            RuntimePermissionItem(
                id = "calls",
                title = "Phone calls",
                subtitle = "Taaki wo tumhare liye call laga sake.",
                permissions = listOf(Manifest.permission.CALL_PHONE),
            )
        )
        add(
            RuntimePermissionItem(
                id = "contacts",
                title = "Contacts",
                subtitle = "Taaki sirf naam kaafi ho — number wo khud dhoondh legi.",
                permissions = listOf(Manifest.permission.READ_CONTACTS),
            )
        )
        add(
            RuntimePermissionItem(
                id = "sms",
                title = "SMS",
                subtitle = "Taaki wo text message draft/bhej sake.",
                permissions = listOf(Manifest.permission.SEND_SMS),
            )
        )
        add(
            RuntimePermissionItem(
                id = "location",
                title = "Location",
                subtitle = "Mausam, raasta, aur tum kahan ho.",
                permissions = listOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
            )
        )
        val mediaPerms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        add(
            RuntimePermissionItem(
                id = "storage",
                title = "Gallery aur files",
                subtitle = "Taaki wo koi photo ya file dhoondh kar bhej sake.",
                permissions = mediaPerms,
            )
        )
        val phoneStatePerms = buildList {
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
        }
        add(
            RuntimePermissionItem(
                id = "call_handle",
                title = "Call uthana aur sambhalna",
                subtitle = "Taaki wo bata sake kaun call kar raha hai aur call utha ya kaat sake.",
                permissions = phoneStatePerms,
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(
                RuntimePermissionItem(
                    id = "bluetooth",
                    title = "Bluetooth",
                    subtitle = "Taaki uski awaaz tumhare earbuds ya speaker par aaye.",
                    permissions = listOf(Manifest.permission.BLUETOOTH_CONNECT),
                )
            )
        }
    }

    fun allRuntimePermissionNames(): Array<String> =
        runtimeItems().flatMap { it.permissions }.distinct().toTypedArray()

    fun isItemGranted(context: Context, item: RuntimePermissionItem): Boolean {
        return if (item.id == "location") {
            item.permissions.any {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        } else {
            item.permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    fun hasMicrophone(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun specialSwitchItems(): List<SpecialSwitchItem> = listOf(
        SpecialSwitchItem(
            id = "battery",
            title = "Battery – optimisation band",
            subtitle = "Zaroori hai. Iske bina phone background me Myra ko band kar deta hai aur wo chup ho jaati hai. Tap karo, phir Allow chuno.",
            isRequired = true,
        ),
        SpecialSwitchItem(
            id = "overlay",
            title = "Dusre apps ke upar dikhna",
            subtitle = "Taaki uska orb tum jo bhi kar rahe ho uske upar tair sake.",
        ),
        SpecialSwitchItem(
            id = "notif_access",
            title = "Notification access",
            subtitle = "WhatsApp messages padhne aur kaun call kar raha hai ye jaanne ke liye. List me \"Myra\" on karo.",
        ),
        SpecialSwitchItem(
            id = "accessibility",
            title = "Accessibility service",
            subtitle = "Taaki wo apps khol sake, tap kar sake aur tumhare liye screen padh sake. List me \"Myra\" on karo.",
        ),
        SpecialSwitchItem(
            id = "assistant",
            title = "Default assistant",
            subtitle = "Power button long-press karo ya kone se swipe karo aur use bulao, lock screen par bhi.",
        ),
    )

    fun isSpecialSwitchGranted(context: Context, id: String): Boolean = when (id) {
        "battery" -> isBatteryOptimizationIgnored(context)
        "overlay" -> Settings.canDrawOverlays(context)
        "notif_access" -> isNotificationListenerEnabled(context)
        "accessibility" -> isAccessibilityEnabled(context)
        "assistant" -> isDefaultAssistant(context)
        else -> false
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        if (MyraNotificationListenerService.isConnected) return true
        return try {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            val expected = ComponentName(context, MyraNotificationListenerService::class.java).flattenToString()
            flat.contains(expected) || flat.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        if (MyraAccessibilityService.isConnected) return true
        return try {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
            val expected = ComponentName(context, MyraAccessibilityService::class.java).flattenToString()
            flat.contains(expected, ignoreCase = true) ||
                flat.contains("${context.packageName}/.service.MyraAccessibilityService", ignoreCase = true)
        } catch (_: Exception) {
            false
        }
    }

    fun isDefaultAssistant(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                    return rm.isRoleHeld(RoleManager.ROLE_ASSISTANT)
                }
            }
            val current = Settings.Secure.getString(context.contentResolver, "assistant").orEmpty()
            current.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    fun openSpecialSwitchSettings(context: Context, id: String) {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val intent = when (id) {
            "battery" -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri)
            "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri)
            "notif_access" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "assistant" -> Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppInfo(context)
        }
    }

    fun openAppInfo(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
