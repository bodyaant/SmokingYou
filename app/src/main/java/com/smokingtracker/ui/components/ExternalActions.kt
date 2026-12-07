package com.smokingtracker.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.platform.UriHandler

internal fun openSafeUri(
    uriHandler: UriHandler,
    context: Context,
    url: String,
) {
    try {
        uriHandler.openUri(url)
    } catch (_: Exception) {
        Toast.makeText(context, url, Toast.LENGTH_SHORT).show()
    }
}

internal fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    copiedMessage: String,
) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    // Android 13+ already shows a system clipboard preview overlay.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
    }
}
