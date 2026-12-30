package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class MyraAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Deliberately passive — screen reading only happens on explicit user command.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun readVisibleScreenSummary(maxItems: Int = 18): String {
        val root = rootInActiveWindow ?: return ""
        val collected = mutableListOf<String>()
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null || collected.size >= maxItems) return
            val label = node.text?.toString()?.trim().orEmpty()
                .ifEmpty { node.contentDescription?.toString()?.trim().orEmpty() }
            if (label.isNotEmpty() && label.length <= 120 && !collected.contains(label)) {
                collected.add(label)
            }
            for (i in 0 until node.childCount) {
                walk(node.getChild(i))
            }
        }
        walk(root)
        return collected.joinToString(" | ")
    }

    companion object {
        @Volatile
        var instance: MyraAccessibilityService? = null
            private set

        val isConnected: Boolean get() = instance != null
    }
}
