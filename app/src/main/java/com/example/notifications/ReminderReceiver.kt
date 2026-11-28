package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val title = intent.getStringExtra(EXTRA_TITLE) ?: "Pengingat Keuangan Maruang Kos"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "Yuk cek catatan keuangan dan tagihan kos kamu hari ini!"
    val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
    ReminderNotificationHelper.showNotification(
      context = context,
      notificationId = notificationId,
      title = title,
      body = body,
    )
  }

  companion object {
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  }
}
