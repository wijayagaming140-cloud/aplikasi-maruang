package com.example.dana

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

object DanaAppLauncher {
  private const val DANA_PACKAGE = "id.dana"
  private const val PLAY_STORE_WEB_URL = "https://play.google.com/store/apps/details?id=id.dana"

  fun isDanaInstalled(context: Context): Boolean {
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
          DANA_PACKAGE,
          PackageManager.PackageInfoFlags.of(0),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(DANA_PACKAGE, 0)
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Launches the official DANA app if installed, or optionally opens a saved personal DANA link,
   * falling back to Google Play Store so the user is never stuck with a dead button.
   * Returns a human-readable Indonesian status message for snackbar feedback.
   */
  fun openDanaApp(context: Context, danaLink: String? = null): String {
    val cleanLink = danaLink?.trim()?.takeIf {
      it.startsWith("https://link.dana.id") ||
        it.startsWith("https://m.dana.id") ||
        it.startsWith("https://danaid.link") ||
        it.startsWith("danaid://")
    }

    if (cleanLink != null) {
      val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanLink)).apply {
        setPackage(DANA_PACKAGE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (deepLinkIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(deepLinkIntent)
        return "Membuka tautan di aplikasi DANA..."
      }
    }

    val launchIntent = context.packageManager.getLaunchIntentForPackage(DANA_PACKAGE)
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(launchIntent)
      return "Membuka aplikasi DANA..."
    }

    val playIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_WEB_URL)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
      context.startActivity(playIntent)
      "Aplikasi DANA belum terpasang. Membuka halaman DANA di Play Store."
    } catch (_: Exception) {
      "Aplikasi DANA belum terpasang di perangkat ini."
    }
  }

  fun copyToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
  }
}
