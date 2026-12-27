package com.torjanan.tjchatt.core

import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Low-end guard: purane/kam-RAM phone par heavy graphics halka.
 *  minSdk 24 (Android 7) se latest tak app chale, premium look
 *  barqarar, sirf mehngi animation/tilt kam ho jati hai. */
object TjPerf {
    @Volatile private var cached: Boolean? = null

    fun isLowEnd(context: Context): Boolean {
        cached?.let { return it }
        val low = try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            (am?.isLowRamDevice == true) || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
        } catch (_: Throwable) {
            false
        }
        cached = low
        return low
    }
}
