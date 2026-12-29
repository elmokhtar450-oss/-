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
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Local disk cache for the selected Muadhin MP3 so the Adhan starts at 0ms delay
 * synchronized with the full-screen overlay (no 30-60s network buffer hang!).
 */
object AdhanCacheHelper {
    private const val MIN_VALID_BYTES = 15_000L
    const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) SohbaSaliha/1.0"

    fun getCachedFile(context: Context, muadhinId: String): File {
        val safeId = muadhinId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return File(context.applicationContext.filesDir, "adhan_$safeId.mp3")
    }

    fun hasValidCache(context: Context, muadhinId: String): Boolean {
        val f = getCachedFile(context, muadhinId)
        return f.exists() && f.length() >= MIN_VALID_BYTES
    }

    suspend fun precache(
        context: Context,
        muadhinId: String,
        primaryUrl: String,
        fallbackUrl: String
    ): Boolean = withContext(Dispatchers.IO) {
        val target = getCachedFile(context, muadhinId)
        if (target.exists() && target.length() >= MIN_VALID_BYTES) return@withContext true

        val candidates = listOf(
            primaryUrl,
            fallbackUrl,
            "https://cdn.aladhan.com/audio/adhans/a1.mp3",
            "https://cdn.aladhan.com/audio/adhans/a4.mp3",
            "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        ).distinct()

        for (urlStr in candidates) {
            val tmp = File(context.applicationContext.filesDir, "${target.name}.tmp")
            val ok = runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6_000
                    readTimeout = 12_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.5")
                }
                conn.connect()
                val contentType = conn.contentType.orEmpty().lowercase()
                val isHtml = contentType.contains("text/html") || contentType.contains("application/json")
                if (conn.responseCode in 200..299 && !isHtml) {
                    conn.inputStream.use { input ->
                        tmp.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    conn.disconnect()
                    if (tmp.length() >= MIN_VALID_BYTES) {
                        if (target.exists()) target.delete()
                        tmp.renameTo(target)
                    } else {
                        tmp.delete()
                        false
                    }
                } else {
                    conn.disconnect()
                    false
                }
            }.getOrDefault(false)
            if (ok) return@withContext true
            runCatching { if (tmp.exists()) tmp.delete() }
        }
        false
    }
}

/**
 * Foreground service that reliably wakes the CPU/screen, launches the full-screen
 * AdhanOverlayActivity over other apps/lockscreen, requests alarm audio focus,
 * plays the cached Muadhin MP3 INSTANTLY (0ms delay), or streams with a strict
 * 4-second watchdog timeout falling back immediately to loud alarm + Arabic TTS.
 */
class AdhanPlayerService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioManager: AudioManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var prepareWatchdog: Runnable? = null
    private var audioStarted = false
    private var fallbackActivated = false
    private var volumeDownDetector: VolumeDownDetector? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAdhanAndSelf()
            return START_NOT_STICKY
        }

        audioStarted = false
        fallbackActivated = false
        cancelWatchdog()

        val prayerLabel = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        val prayerTimeText = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val muadhinId = intent?.getStringExtra(EXTRA_MUADHIN_ID) ?: "makkah"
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

        // Listen for hardware Volume Down BOTH inside AND outside the app (lockscreen / TikTok / home)
        volumeDownDetector?.unregister()
        volumeDownDetector = VolumeDownDetector(this) {
            Toast.makeText(applicationContext, "تم إيقاف الأذان ✓", Toast.LENGTH_LONG).show()
            sendBroadcast(Intent(AdhanOverlayActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAdhanAndSelf()
        }.also { it.register() }

        // Start audio FIRST (or simultaneously) so there is zero lag behind the overlay!
        val cachedFile = AdhanCacheHelper.getCachedFile(this, muadhinId)
        val urls = listOfNotNull(
            primaryUrl,
            fallbackUrl,
            "https://cdn.aladhan.com/audio/adhans/a1.mp3",
            "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        ).distinct()

        if (cachedFile.exists() && cachedFile.length() >= 15_000L) {
            playLocalFileImmediately(cachedFile, urls, prayerLabel)
        } else {
            // Stream with strict 2s watchdog so audio NEVER lags behind the overlay!
            startPrepareWatchdog(prayerLabel)
            playAdhanAttempt(urls, index = 0, prayerLabel = prayerLabel)
            // Cache in background with proper headers so future Adhan triggers play at 0ms delay
            Thread {
                runCatching {
                    val conn = (URL(primaryUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6_000
                        readTimeout = 12_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", AdhanCacheHelper.USER_AGENT)
                        setRequestProperty("Accept", "audio/mpeg, audio/*;q=0.9")
                    }
                    conn.connect()
                    val ct = conn.contentType.orEmpty().lowercase()
                    if (conn.responseCode in 200..299 && !ct.contains("text/html")) {
                        val tmp = File(filesDir, "${cachedFile.name}.tmp")
                        conn.inputStream.use { inp -> tmp.outputStream().use { out -> inp.copyTo(out) } }
                        if (tmp.length() >= 15_000L) {
                            if (cachedFile.exists()) cachedFile.delete()
                            tmp.renameTo(cachedFile)
                        } else tmp.delete()
                    }
                    conn.disconnect()
                }
            }.start()
        }

        // Launch full-screen Adhan overlay right with the audio!
        runCatching {
            startActivity(
                AdhanOverlayActivity.createIntent(this, prayerLabel, prayerTimeText, muadhinName)
            )
        }
        return START_NOT_STICKY
    }

    private fun startPrepareWatchdog(prayerLabel: String) {
        cancelWatchdog()
        val runnable = Runnable {
            if (!audioStarted && !fallbackActivated) {
                fallbackActivated = true
                releaseMediaPlayer()
                playOfflineFallback(prayerLabel)
            }
        }
        prepareWatchdog = runnable
        mainHandler.postDelayed(runnable, 2_000L)
    }

    private fun cancelWatchdog() {
        prepareWatchdog?.let { mainHandler.removeCallbacks(it) }
        prepareWatchdog = null
    }

    private fun playLocalFileImmediately(file: File, backupUrls: List<String>, prayerLabel: String) {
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
                // Use FileDescriptor for rock-solid local playback across all Android versions
                FileInputStream(file).use { fis ->
                    setDataSource(fis.fd)
                }
                setOnCompletionListener { stopAdhanAndSelf() }
                setOnErrorListener { _, _, _ ->
                    if (!fallbackActivated) {
                        startPrepareWatchdog(prayerLabel)
                        playAdhanAttempt(backupUrls, 0, prayerLabel)
                    }
                    true
                }
                prepare()
                setVolume(1.0f, 1.0f)
                start()
                audioStarted = true
            }
            mediaPlayer = mp
        }.onFailure {
            startPrepareWatchdog(prayerLabel)
            playAdhanAttempt(backupUrls, 0, prayerLabel)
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
        if (fallbackActivated) return
        releaseMediaPlayer()
        if (index >= urls.size) {
            cancelWatchdog()
            fallbackActivated = true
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
                setDataSource(
                    applicationContext,
                    Uri.parse(url),
                    mapOf("User-Agent" to AdhanCacheHelper.USER_AGENT)
                )
                setOnPreparedListener { player ->
                    if (fallbackActivated) {
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    cancelWatchdog()
                    runCatching {
                        player.setVolume(1.0f, 1.0f)
                        player.start()
                        audioStarted = true
                    }.onFailure {
                        playAdhanAttempt(urls, index + 1, prayerLabel)
                    }
                }
                setOnCompletionListener { stopAdhanAndSelf() }
                setOnErrorListener { _, _, _ ->
                    if (!fallbackActivated) {
                        playAdhanAttempt(urls, index + 1, prayerLabel)
                    }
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
        volumeDownDetector?.unregister()
        volumeDownDetector = null
        cancelWatchdog()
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
            adhanUrl: String,
            fallbackUrl: String,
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
