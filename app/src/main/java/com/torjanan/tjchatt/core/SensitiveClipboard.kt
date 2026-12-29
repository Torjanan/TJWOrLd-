package com.torjanan.tjchatt.core

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle

/**
 * Copy sensitive text (debug token, crash log) without showing it in
 * the Android 13+ clipboard preview: EXTRA_IS_SENSITIVE hides the
 * preview content from anyone looking at the screen or a screenshot.
 * Ordinary message/AI copy stays plain and does not use this.
 */
fun copySensitiveText(context: Context, label: String, text: CharSequence?) {
    if (text.isNullOrBlank()) return
    val clip = ClipData.newPlainText(label, text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(clip)
}
