package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.CopyOnWriteArrayList

data class CapturedNotification(
    val appPackage: String,
    val title: String,
    val text: String,
    val timestampMillis: Long,
)

class MyraNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        val pkg = posted.packageName.orEmpty()
        if (pkg == packageName) return
        val extras = posted.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        recentNotifications.add(
            0,
            CapturedNotification(
                appPackage = pkg,
                title = title.take(80),
                text = text.take(180),
                timestampMillis = posted.postTime,
            ),
        )
        while (recentNotifications.size > MAX_STORED) {
            recentNotifications.removeAt(recentNotifications.lastIndex)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
    }

    override fun onListenerDisconnected() {
        isConnected = false
        super.onListenerDisconnected()
    }

    companion object {
        private const val MAX_STORED = 20
        val recentNotifications = CopyOnWriteArrayList<CapturedNotification>()

        @Volatile
        var isConnected: Boolean = false
            private set

        fun latestSummary(limit: Int = 5): List<CapturedNotification> =
            recentNotifications.take(limit)
    }
}
