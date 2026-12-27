package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object ReminderNotifier {
    const val CHANNEL_PRAYER = "sohba_prayer_channel"
    const val CHANNEL_ADHAN = "sohba_adhan_channel"
    const val CHANNEL_SOHBA = "sohba_social_channel"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                context.getString(R.string.prayer_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.prayer_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 200, 450, 200, 450)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                "أذان الصلاة المباشر",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تشغيل الأذان التلقائي في وقت كل صلاة"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 250, 600)
                // Audio is played by AdhanPlayerService directly; keep channel silent to avoid double sound
                setSound(null, null)
            }
            val sohbaChannel = NotificationChannel(
                CHANNEL_SOHBA,
                context.getString(R.string.sohba_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.sohba_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(adhanChannel)
            manager.createNotificationChannel(sohbaChannel)
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_PRAYER || channelId == CHANNEL_ADHAN) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun schedulePrayerReminder(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", requestCode)
            putExtra("isAdhanTime", false)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    /**
     * Schedules an exact alarm clock wakeup at the exact prayer time to trigger AdhanPlayerService
     * even when the phone is locked or in Doze mode.
     */
    fun scheduleExactAdhanAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        prayerLabel: String,
        adhanUrl: String,
        fallbackUrl: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isAdhanTime", true)
            putExtra("prayerLabel", prayerLabel)
            putExtra("adhanUrl", adhanUrl)
            putExtra("fallbackUrl", fallbackUrl)
            putExtra("id", requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = Intent(context, MainActivity::class.java)
        val showPending = PendingIntent.getActivity(
            context,
            requestCode + 500,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
            alarmManager.setAlarmClock(info, pending)
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isAdhanTime = intent.getBooleanExtra("isAdhanTime", false)
        if (isAdhanTime) {
            val prayerLabel = intent.getStringExtra("prayerLabel") ?: "الصلاة"
            val adhanUrl = intent.getStringExtra("adhanUrl") ?: "https://cdn.aladhan.com/audio/adhans/a1.mp3"
            val fallbackUrl = intent.getStringExtra("fallbackUrl") ?: "https://cdn.aladhan.com/audio/adhans/a2.mp3"
            AdhanPlayerService.start(context, prayerLabel, adhanUrl, fallbackUrl)
            // Also show visible notification summary
            ReminderNotifier.showNotification(
                context,
                ReminderNotifier.CHANNEL_PRAYER,
                intent.getIntExtra("id", 5001),
                "حان الآن أذان $prayerLabel",
                "حيَّ على الصلاة • حيَّ على الفلاح 🤍"
            )
            return
        }
        val title = intent.getStringExtra("title") ?: "تذكير بالصلاة"
        val body = intent.getStringExtra("body") ?: "حان وقت الصلاة — حيَّ على الفلاح"
        val id = intent.getIntExtra("id", 1001)
        ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
    }
}
