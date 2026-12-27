package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Foreground service that reliably plays the Adhan audio when an exact prayer-time
 * alarm fires — even when the app is in the background or screen is off.
 * Includes a persistent "إيقاف الأذان" action, backup stream URL, and offline alarm tone fallback.
 */
class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAdhanAndSelf()
            return START_NOT_STICKY
        }

        val prayerLabel = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        val primaryUrl = intent?.getStringExtra(EXTRA_ADHAN_URL)
            ?: "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        val fallbackUrl = intent?.getStringExtra(EXTRA_FALLBACK_URL)
            ?: "https://cdn.aladhan.com/audio/adhans/a2.mp3"

        ReminderNotifier.ensureChannels(this)
        startForeground(NOTIFICATION_ID, buildAdhanNotification(prayerLabel))

        playAdhanStream(primaryUrl, fallbackUrl, isFallback = false)
        return START_NOT_STICKY
    }

    private fun playAdhanStream(url: String, fallbackUrl: String?, isFallback: Boolean) {
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { player ->
                    runCatching { player.start() }
                        .onFailure { handleFailure(fallbackUrl, isFallback) }
                }
                setOnCompletionListener { stopAdhanAndSelf() }
                setOnErrorListener { _, _, _ ->
                    handleFailure(fallbackUrl, isFallback)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            handleFailure(fallbackUrl, isFallback)
        }
    }

    private fun handleFailure(fallbackUrl: String?, wasFallback: Boolean) {
        releasePlayer()
        if (!wasFallback && !fallbackUrl.isNullOrBlank()) {
            playAdhanStream(fallbackUrl, null, isFallback = true)
            return
        }
        // Offline fallback: play the device alarm ringtone gently so prayer time is never missed
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            fallbackRingtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = false
                }
                play()
            }
        }
    }

    private fun buildAdhanNotification(prayerLabel: String) =
        run {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                this,
                NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopIntent = Intent(this, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPending = PendingIntent.getService(
                this,
                NOTIFICATION_ID + 1,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Builder(this, ReminderNotifier.CHANNEL_ADHAN)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("حان الآن موعد أذان $prayerLabel")
                .setContentText("حيَّ على الصلاة • حيَّ على الفلاح 🤍")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setContentIntent(openPending)
                .addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPending)
                .build()
        }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnErrorListener(null)
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
    }

    private fun stopAdhanAndSelf() {
        releasePlayer()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.notifications.ACTION_STOP_ADHAN"
        const val EXTRA_PRAYER_LABEL = "prayer_label"
        const val EXTRA_ADHAN_URL = "adhan_url"
        const val EXTRA_FALLBACK_URL = "fallback_url"
        const val NOTIFICATION_ID = 9001

        fun start(
            context: Context,
            prayerLabel: String,
            adhanUrl: String,
            fallbackUrl: String
        ) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                putExtra(EXTRA_PRAYER_LABEL, prayerLabel)
                putExtra(EXTRA_ADHAN_URL, adhanUrl)
                putExtra(EXTRA_FALLBACK_URL, fallbackUrl)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
