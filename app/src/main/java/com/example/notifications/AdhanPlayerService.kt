package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

/**
 * Foreground service that reliably wakes the CPU/screen, launches the full-screen
 * AdhanOverlayActivity over other apps/lockscreen, requests alarm audio focus,
 * streams Adhan MP3 with backup URLs, and falls back to device alarm tone + Arabic TTS
 * so the Adhan ALWAYS sounds unmistakably even offline.
 */
class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioManager: AudioManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAdhanAndSelf()
            return START_NOT_STICKY
        }

        val prayerLabel = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        val prayerTimeText = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val muadhinName = intent?.getStringExtra(EXTRA_MUADHIN_NAME) ?: "أذان الحرم المكي"
        val primaryUrl = intent?.getStringExtra(EXTRA_ADHAN_URL)
            ?: "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        val fallbackUrl = intent?.getStringExtra(EXTRA_FALLBACK_URL)
            ?: "https://cdn.aladhan.com/audio/adhans/a2.mp3"

        acquireWakeLock()
        requestAlarmAudioFocus()
        ReminderNotifier.ensureChannels(this)
        startForeground(
            NOTIFICATION_ID,
            buildAdhanNotification(prayerLabel, prayerTimeText, muadhinName)
        )

        // Launch full-screen Adhan overlay immediately (works over lockscreen and other apps!)
        runCatching {
            startActivity(
                AdhanOverlayActivity.createIntent(this, prayerLabel, prayerTimeText, muadhinName)
            )
        }

        val urls = listOfNotNull(
            primaryUrl,
            fallbackUrl,
            "https://cdn.aladhan.com/audio/adhans/a1.mp3",
            "https://cdn.aladhan.com/audio/adhans/a2.mp3",
            "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ).distinct()
        playAdhanAttempt(urls, index = 0, prayerLabel = prayerLabel)
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(PowerManager::class.java) ?: return
            @Suppress("DEPRECATION")
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "sohba:adhan_wakelock"
            ).apply {
                acquire(4 * 60_000L) // max 4 minutes safety cap
            }
        }
    }

    private fun requestAlarmAudioFocus() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            audioManager = am
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_ALARM, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            }
        }
    }

    private fun playAdhanAttempt(urls: List<String>, index: Int, prayerLabel: String) {
        releaseMediaPlayer()
        if (index >= urls.size) {
            playOfflineFallback(prayerLabel)
            return
        }
        val url = urls[index]
        runCatching {
            val mp = MediaPlayer().apply {
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { player ->
                    runCatching {
                        player.setVolume(1.0f, 1.0f)
                        player.start()
                    }.onFailure {
                        playAdhanAttempt(urls, index + 1, prayerLabel)
                    }
                }
                setOnCompletionListener { stopAdhanAndSelf() }
                setOnErrorListener { _, _, _ ->
                    playAdhanAttempt(urls, index + 1, prayerLabel)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            playAdhanAttempt(urls, index + 1, prayerLabel)
        }
    }

    private fun playOfflineFallback(prayerLabel: String) {
        // 1) Speak the Adhan announcement in Arabic using TTS
        runCatching {
            tts?.shutdown()
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val ar = Locale("ar", "EG")
                    engine.language = ar
                    engine.setSpeechRate(0.84f)
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    val announcement = "اللهُ أكبر، اللهُ أكبر. حانَ الآنَ موعدُ أذانِ $prayerLabel. حيَّ على الصلاة، حيَّ على الفلاح."
                    engine.speak(announcement, TextToSpeech.QUEUE_FLUSH, null, "adhan_tts")
                }
            }
        }
        // 2) Also play the device's built-in alarm ringtone loudly
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            fallbackRingtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        }
    }

    private fun buildAdhanNotification(
        prayerLabel: String,
        prayerTimeText: String,
        muadhinName: String
    ) = run {
        val fullScreenIntent = AdhanOverlayActivity.createIntent(
            this,
            prayerLabel,
            prayerTimeText,
            muadhinName
        )
        val fullScreenPending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            fullScreenIntent,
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
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(android.R.drawable.ic_media_pause, "إيقاف الأذان", stopPending)
            .build()
    }

    private fun releaseMediaPlayer() {
        runCatching {
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.setOnErrorListener(null)
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun releaseAll() {
        releaseMediaPlayer()
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            }
        }
        audioFocusRequest = null
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopAdhanAndSelf() {
        releaseAll()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseAll()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.notifications.ACTION_STOP_ADHAN"
        const val EXTRA_PRAYER_LABEL = "prayer_label"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_MUADHIN_NAME = "muadhin_name"
        const val EXTRA_ADHAN_URL = "adhan_url"
        const val EXTRA_FALLBACK_URL = "fallback_url"
        const val NOTIFICATION_ID = 9001

        fun start(
            context: Context,
            prayerLabel: String,
            prayerTimeText: String = "",
            muadhinName: String = "أذان الحرم المكي",
            adhanUrl: String,
            fallbackUrl: String
        ) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                putExtra(EXTRA_PRAYER_LABEL, prayerLabel)
                putExtra(EXTRA_PRAYER_TIME, prayerTimeText)
                putExtra(EXTRA_MUADHIN_NAME, muadhinName)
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
