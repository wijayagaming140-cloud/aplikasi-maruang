package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ReminderItemRecord
import com.example.data.model.ReminderKind
import java.util.Calendar

object ReminderNotificationHelper {
  const val CHANNEL_ID = "kosku_reminders"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          context.getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = context.getString(R.string.notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showNotification(
    context: Context,
    notificationId: Int,
    title: String,
    body: String,
  ) {
    ensureChannel(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }

  fun syncReminderSchedules(context: Context, reminders: List<ReminderItemRecord>) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

    reminders.forEach { item ->
      val requestCode = item.id.hashCode()
      val intent = Intent(context, ReminderReceiver::class.java).apply {
        putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        putExtra(ReminderReceiver.EXTRA_TITLE, buildNotificationTitle(item))
        putExtra(ReminderReceiver.EXTRA_BODY, buildNotificationBody(item))
      }
      val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      alarmManager.cancel(pendingIntent)
      if (!item.enabled) return@forEach

      val triggerAtMillis = computeNextTriggerMillis(item)
      when (item.reminderKind) {
        ReminderKind.DAILY_EXPENSE -> {
          alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent,
          )
        }
        ReminderKind.WEEKLY_SAVINGS -> {
          alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            AlarmManager.INTERVAL_DAY * 7L,
            pendingIntent,
          )
        }
        ReminderKind.KOS_BILL -> {
          alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
          )
        }
      }
    }
  }

  private fun buildNotificationTitle(item: ReminderItemRecord): String = when (item.reminderKind) {
    ReminderKind.DAILY_EXPENSE -> "Waktunya Catat Pengeluaran!"
    ReminderKind.WEEKLY_SAVINGS -> "Waktunya Setor Tabungan!"
    ReminderKind.KOS_BILL -> "Pengingat Tagihan: ${item.title}"
  }

  private fun buildNotificationBody(item: ReminderItemRecord): String = when (item.reminderKind) {
    ReminderKind.DAILY_EXPENSE -> "Jangan lupa catat jajan & transaksi hari ini di Maruang Kos biar uang bulanan tetap aman."
    ReminderKind.WEEKLY_SAVINGS -> "Sisihkan tabungan mingguanmu hari ini agar target impian anak kos cepat tercapai."
    ReminderKind.KOS_BILL -> "Tagihan ${item.title} jatuh tempo setiap tanggal ${item.dayOfMonth}. Siapkan saldo ${item.preferredWallet.defaultLabel} ya!"
  }

  private fun computeNextTriggerMillis(item: ReminderItemRecord): Long {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, item.hour.coerceIn(0, 23))
      set(Calendar.MINUTE, item.minute.coerceIn(0, 59))
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    when (item.reminderKind) {
      ReminderKind.DAILY_EXPENSE -> {
        if (!target.after(now)) {
          target.add(Calendar.DAY_OF_YEAR, 1)
        }
      }
      ReminderKind.WEEKLY_SAVINGS -> {
        // item.dayOfWeek: 1 = Mon .. 7 = Sun -> Calendar: Sun=1, Mon=2 .. Sat=7
        val calendarDow = if (item.dayOfWeek == 7) Calendar.SUNDAY else item.dayOfWeek + 1
        target.set(Calendar.DAY_OF_WEEK, calendarDow)
        if (!target.after(now)) {
          target.add(Calendar.WEEK_OF_YEAR, 1)
        }
      }
      ReminderKind.KOS_BILL -> {
        val maxDay = target.getActualMaximum(Calendar.DAY_OF_MONTH)
        target.set(Calendar.DAY_OF_MONTH, item.dayOfMonth.coerceIn(1, maxDay))
        if (!target.after(now)) {
          target.add(Calendar.MONTH, 1)
          val nextMax = target.getActualMaximum(Calendar.DAY_OF_MONTH)
          target.set(Calendar.DAY_OF_MONTH, item.dayOfMonth.coerceIn(1, nextMax))
        }
      }
    }
    return target.timeInMillis
  }
}
