package com.smokingtracker.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.smokingtracker.R
import com.smokingtracker.data.manager.GitHubAsset
import com.smokingtracker.data.manager.GitHubRelease
import java.net.URI

object UpdateDownloadHelper {

    internal fun isAllowedUpdateUrl(url: String?): Boolean {
        val raw = url?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val uri = runCatching { URI(raw) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase()?.trimEnd('.')?.takeIf { it.isNotEmpty() } ?: return false
        return host == "github.com" ||
            host.endsWith(".github.com") ||
            host == "githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    fun findApkAsset(release: GitHubRelease): GitHubAsset? {
        return release.assets?.firstOrNull { it.name?.endsWith(".apk", ignoreCase = true) == true }
    }

    fun getDownloadUrl(release: GitHubRelease): String? {
        val apkAsset = findApkAsset(release)
        return apkAsset?.browserDownloadUrl ?: release.htmlUrl
    }

    fun openUpdateDownload(context: Context, release: GitHubRelease): Boolean {
        val downloadUrl = getDownloadUrl(release)
        return openUrl(context = context, url = downloadUrl)
    }

    fun openUrl(context: Context, url: String?): Boolean {
        if (!isAllowedUpdateUrl(url)) {
            Toast.makeText(
                context,
                context.getString(R.string.update_error, "Invalid URL"),
                Toast.LENGTH_SHORT
            ).show()
            return false
        }
        val cleanUrl = url!!.trim()
        return try {
            val intent = Intent(Intent.ACTION_VIEW, cleanUrl.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.update_error, e.localizedMessage ?: cleanUrl),
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }
}
