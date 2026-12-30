package com.example.data

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val CRASH_FILE_NAME = "last_crash.txt"

object CrashLogStore {
    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    val report = buildString {
                        appendLine("Time: $stamp")
                        appendLine("Thread: ${thread.name}")
                        appendLine(sw.toString().lines().take(28).joinToString("\n"))
                    }
                    File(appCtx.filesDir, CRASH_FILE_NAME).writeText(report)
                } catch (_: Exception) {
                }
                previous?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun read(context: Context): String? {
        return try {
            val file = File(context.applicationContext.filesDir, CRASH_FILE_NAME)
            if (file.exists()) file.readText().trim().takeIf { it.isNotEmpty() } else null
        } catch (_: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        try {
            File(context.applicationContext.filesDir, CRASH_FILE_NAME).delete()
        } catch (_: Exception) {
        }
    }
}
