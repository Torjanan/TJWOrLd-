package com.torjanan.tjchatt.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.torjanan.tjchatt.BuildConfig
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Persists uncaught crash stack traces synchronously via SharedPreferences.commit()
 * before handing off to the system default handler, so physical-device crashes
 * can be inspected and copied from Settings -> App Check & Call Diagnostics without ADB.
 */
object CrashReporter {
    private const val PREFS_NAME = "tj_chatt_crash_prefs"
    private const val KEY_LAST_CRASH = "last_crash_log"
    private const val TAG = "CrashReporter"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            installed = true
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                    val report = buildString {
                        appendLine("TJ CHATT v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                        appendLine("Time: $timestamp")
                        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})")
                        appendLine("Thread: ${thread.name}")
                        appendLine("Error: ${throwable.javaClass.name}: ${throwable.message}")
                        appendLine("---")
                        append(sw.toString().lineSequence().take(30).joinToString("\n"))
                    }
                    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LAST_CRASH, report.take(6000))
                        .commit()
                    Log.e(TAG, "Recorded uncaught crash on thread ${thread.name}", throwable)
                } catch (_: Throwable) {
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
        }
    }

    fun getLastCrashReport(context: Context): String? {
        return try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LAST_CRASH, null)
                ?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    fun clearLastCrashReport(context: Context) {
        try {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        } catch (_: Throwable) {
        }
    }
}
