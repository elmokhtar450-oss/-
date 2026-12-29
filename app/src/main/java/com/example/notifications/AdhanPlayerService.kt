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
import android.widget.Toast
import androidx.annotation.RawRes
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

/**
 * Keeps compatibility with callers checking whether the selected Muadhin audio
 * is ready offline. All 11 Muadhin voices are bundled directly in res/raw/.
 */
object AdhanCacheHelper {
    @Suppress("UNUSED_PARAMETER")
    fun hasValidCache(context: Context, muadhinId: String): Boolean = true

    @Suppress("UNUSED_PARAMETER")
    suspend fun precache(
        context: Context,
        muadhinId: String,
        primaryUrl: String,
        fallbackUrl: String
    ): Boolean {
        AdhanAudioResolver.cleanupLegacyCache(context)
        return true
    }
}

/**
 * Foreground service that wakes the CPU/screen, launches the full-screen
 * AdhanOverlayActivity over other apps/lockscreen, requests alarm audio focus,
 * and plays the exact selected Muadhin's bundled offline MP3 from res/raw/
 * using prepareAsync() for 0ms lag, zero network buffering, and zero hanging.
 */
class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioManager: AudioManager? = null
    private var volumeDownDetector: VolumeDownDetector? = null
    private var activePlaybackToken: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAdhanAndSelf()
            return START_NOT_STICKY
        }

        // Cleanly stop any prior playback before starting a new Muadhin/Adhan
        stopAudioOnly()
        val token = ++activePlaybackToken

        val prayerLabel = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        val prayerTimeText = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val rawMuadhinId = intent?.getStringExtra(EXTRA_MUADHIN_ID)
        val muadhin = AdhanAudioResolver.muadhinFor(rawMuadhinId)
        val muadhinName = intent?.getStringExtra(EXTRA_MUADHIN_NAME)?.takeIf { it.isNotBlank() }
            ?: muadhin.nameAr
        val rawResId = AdhanAudioResolver.rawResFor(muadhin.id)

        acquireWakeLock()
        requestAlarmAudioFocus()
        ReminderNotifier.ensureChannels(this)
        startForeground(
            NOTIFICATION_ID,
            buildAdhanNotification(prayerLabel, prayerTimeText, muadhinName)
        )

        // Listen for hardware Volume Down BOTH inside AND outside the app
        volumeDownDetector?.unregister()
        volumeDownDetector = VolumeDownDetector(this) {
            Toast.makeText(applicationContext, "تم إيقاف الأذان ✓", Toast.LENGTH_LONG).show()
            sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAdhanAndSelf()
        }.also { it.register() }

        // Play the exact bundled offline MP3 asynchronously so the main thread never hangs
        playBundledAdhan(rawResId, prayerLabel, token)

        // Launch full-screen Adhan overlay right alongside audio start
        runCatching {
            startActivity(
                AdhanOverlayActivity.createIntent(this, prayerLabel, prayerTimeText, muadhinName)
            )
        }
        return START_NOT_STICKY
    }

    private fun playBundledAdhan(@RawRes rawResId: Int, prayerLabel: String, token: Long) {
        releaseMediaPlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                resources.openRawResourceFd(rawResId).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnPreparedListener { player ->
                    if (token != activePlaybackToken) {
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    runCatching {
                        player.setVolume(1.0f, 1.0f)
                        player.start()
                    }.onFailure {
                        playOfflineFallback(prayerLabel, token)
                    }
                }
                setOnCompletionListener {
                    if (token == activePlaybackToken) {
                        sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
                        stopAdhanAndSelf()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (token == activePlaybackToken) {
                        playOfflineFallback(prayerLabel, token)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            if (token == activePlaybackToken) {
                playOfflineFallback(prayerLabel, token)
            }
        }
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
                acquire(5 * 60_000L) // safety cap covers longest bundled Adhan (4:17)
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

    private fun playOfflineFallback(prayerLabel: String, token: Long) {
        if (token != activePlaybackToken) return
        releaseMediaPlayer()
        runCatching {
            tts?.shutdown()
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS && token == activePlaybackToken) {
                    val engine = tts ?: return@TextToSpeech
                    engine.language = Locale("ar", "EG")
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
            .setContentText("$muadhinName • حيَّ على الصلاة 🤍")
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
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.stop()
            }
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun stopAudioOnly() {
        activePlaybackToken++
        releaseMediaPlayer()
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun releaseAll() {
        volumeDownDetector?.unregister()
        volumeDownDetector = null
        stopAudioOnly()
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
        const val EXTRA_MUADHIN_ID = "muadhin_id"
        const val EXTRA_MUADHIN_NAME = "muadhin_name"
        const val EXTRA_ADHAN_URL = "adhan_url"
        const val EXTRA_FALLBACK_URL = "fallback_url"
        const val NOTIFICATION_ID = 9001

        fun start(
            context: Context,
            prayerLabel: String,
            prayerTimeText: String = "",
            muadhinName: String = "أذان الحرم المكي",
            adhanUrl: String = "",
            fallbackUrl: String = "",
            muadhinId: String = "makkah"
        ) {
            val intent = Intent(context, AdhanPlayerService::class.java).apply {
                putExtra(EXTRA_PRAYER_LABEL, prayerLabel)
                putExtra(EXTRA_PRAYER_TIME, prayerTimeText)
                putExtra(EXTRA_MUADHIN_ID, muadhinId)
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
