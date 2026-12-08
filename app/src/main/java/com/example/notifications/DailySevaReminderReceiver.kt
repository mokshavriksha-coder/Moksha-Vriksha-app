package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserPreferencesStore
import com.example.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DailySevaReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = UserPreferencesStore(context)
        val settings = prefs.reminderSettingsFlow.first()
        val lang = prefs.languageFlow.first()
        val now = System.currentTimeMillis()

        if (settings.enabled && !settings.isPausedNow(now) && !settings.isSkippedToday() && !settings.isSnoozedNow(now)) {
          showReminderNotification(context, lang)
        }
        // Reschedule for tomorrow
        if (settings.enabled) {
          ReminderScheduler.scheduleDaily(context, settings.hour, settings.minute)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun showReminderNotification(context: Context, language: AppLanguage) {
    ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra("open_tab", "seva")
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      1001,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (language == AppLanguage.KANNADA) {
      "ಇವತ್ತು ಒಂದು ಒಳ್ಳೆಯ ಕೆಲಸ ಮಾಡೋಣವಾ?"
    } else {
      "Shall we do one good deed today?"
    }
    val body = if (language == AppLanguage.KANNADA) {
      "ವಿದ್ಯಾರ್ಥಿಗಳ ಸೇವೆಗೆ ಇವತ್ತು ಒಂದು ರೂಪಾಯಿ ಕೊಡುಗೆ ನೀಡೋಣ. — ಅಭಿನವ ಮುರುಘೇಂದ್ರ ಶಿವಾಚಾರ್ಯರು"
    } else {
      "Contribute ₹1 towards the students' seva today. — Abhinava Murughendra Shivacharya"
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(openPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
  }

  companion object {
    const val CHANNEL_ID = "daily_seva_reminder"
    const val NOTIFICATION_ID = 2001

    fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Daily Seva Reminder / ದಿನದ ಸೇವೆಯ ನೆನಪು",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Gentle daily evening reminder for ₹1 student seva"
        }
        manager.createNotificationChannel(channel)
      }
    }
  }
}
