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
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

/**
 * Non-stop urgent wake-up alarm ForegroundService.
 * Uses the user's chosen alarm tone URI (with MediaPlayer + Ringtone + ToneGenerator fallback
 * chain so it can NEVER ring silently), continuous vibration, and repeating Arabic TTS.
 */
class WakeAlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneLoop: Runnable? = null
    private var tts: TextToSpeech? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var audioManager: AudioManager? = null
    private var vibrator: Vibrator? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speakLoop: Runnable? = null
    private var autoStopRunnable: Runnable? = null
    private var currentPhrase = "يلا اصحى"
    private var currentDocId = ""
    private var volumeDownDetector: VolumeDownDetector? = null
    private var isStopped = false
    private var playbackToken = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isStopped = true
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        isStopped = false
        val docId = intent?.getStringExtra(EXTRA_DOC_ID).orEmpty()
        currentDocId = docId
        val senderName = intent?.getStringExtra(EXTRA_SENDER_NAME) ?: "صحبة الخير"
        val message = intent?.getStringExtra(EXTRA_MESSAGE) ?: "يلا اصحى"
        currentPhrase = "يلا اصحى"

        acquireWakeLock()
        requestAlarmFocus()
        ensureAudibleAlarmVolume()
        ReminderNotifier.ensureChannels(this)

        // Allow silencing the wake alarm with hardware Volume Down BOTH outside and inside the app
        volumeDownDetector?.unregister()
        volumeDownDetector = VolumeDownDetector(this) {
            isStopped = true
            FajrWakeHelper.markAwakeAndSyncCloud(applicationContext, currentDocId, "awake")
            Toast.makeText(applicationContext, "تم إطفاء المنبه وتسجيل إنك صحيت خلاص ✓", Toast.LENGTH_LONG).show()
            sendBroadcast(Intent(WakePromptActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
            stopAlarmAndSelf()
        }.also { it.register() }

        val overlayIntent = WakePromptActivity.createIntent(
            context = this,
            mode = WakePromptActivity.MODE_URGENT_ALARM,
            docId = docId,
            senderName = senderName,
            prayerLabel = "الفجر",
            message = message
        )
        val fullScreenPending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            overlayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, ReminderNotifier.CHANNEL_WAKE_ALARM)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("يلا قوم اصحى! • $senderName")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .build()

        startForeground(NOTIFICATION_ID, notification)

        startLoopingAlarmTone()
        startContinuousVibration()
        startRepeatingArabicVoice()

        // Enforce user-configured ring duration (0 = keep ringing until manually stopped)
        autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        val durationMin = getDurationMinutes(applicationContext)
        if (durationMin > 0) {
            autoStopRunnable = Runnable {
                if (!isStopped) {
                    isStopped = true
                    sendBroadcast(Intent(WakePromptActivity.ACTION_CLOSE_OVERLAY).setPackage(packageName))
                    stopAlarmAndSelf()
                }
            }.also { mainHandler.postDelayed(it, durationMin * 60_000L) }
        }

        // Pop the full-screen WakePromptActivity immediately over TikTok / lockscreen
        runCatching { startActivity(overlayIntent) }
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(PowerManager::class.java) ?: return
            val durationMin = getDurationMinutes(applicationContext)
            val capMs = if (durationMin > 0) (durationMin * 60_000L + 30_000L) else 30 * 60_000L
            @Suppress("DEPRECATION")
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "sohba:urgent_wake_wl"
            ).apply {
                acquire(capMs)
            }
        }
    }

    private fun requestAlarmFocus() {
        runCatching {
            val am = getSystemService(AudioManager::class.java) ?: return
            audioManager = am
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            }
        }
    }

    private fun ensureAudibleAlarmVolume() {
        runCatching {
            val am = audioManager ?: getSystemService(AudioManager::class.java) ?: return
            val current = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            if (current == 0 && max > 0) {
                val target = (max * 0.7f).toInt().coerceAtLeast(1)
                am.setStreamVolume(AudioManager.STREAM_ALARM, target, 0)
            }
        }
    }

    private fun startLoopingAlarmTone() {
        stopTonePlayers()
        val token = ++playbackToken
        val candidateUris = buildCandidateAlarmUris(applicationContext, getAlarmToneUri(applicationContext))
        tryStartAlarmUriAsync(candidateUris, 0, token)
    }

    private fun tryStartAlarmUriAsync(candidateUris: List<Uri>, index: Int, token: Long) {
        if (isStopped || token != playbackToken) return
        if (index >= candidateUris.size) {
            startRingtoneOrToneFallback(candidateUris, token)
            return
        }
        val uri = candidateUris[index]
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                setVolume(1f, 1f)
                setOnPreparedListener { player ->
                    if (isStopped || token != playbackToken) {
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    runCatching { player.start() }.onFailure { e ->
                        Log.w(TAG, "MediaPlayer start failed for alarm uri=$uri", e)
                        releaseCurrentMediaPlayer()
                        tryStartAlarmUriAsync(candidateUris, index + 1, token)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (token == playbackToken && !isStopped) {
                        releaseCurrentMediaPlayer()
                        tryStartAlarmUriAsync(candidateUris, index + 1, token)
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure { e ->
            Log.w(TAG, "MediaPlayer setup failed for alarm uri=$uri", e)
            releaseCurrentMediaPlayer()
            tryStartAlarmUriAsync(candidateUris, index + 1, token)
        }
    }

    private fun releaseCurrentMediaPlayer() {
        runCatching {
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnErrorListener(null)
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun startRingtoneOrToneFallback(candidateUris: List<Uri>, token: Long) {
        if (isStopped || token != playbackToken) return
        // Layer 2: Ringtone API fallback
        for (uri in candidateUris) {
            val started = runCatching {
                val rt = RingtoneManager.getRingtone(applicationContext, uri) ?: return@runCatching false
                rt.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    rt.isLooping = true
                }
                rt.play()
                ringtone = rt
                true
            }.onFailure { e ->
                Log.w(TAG, "Ringtone fallback failed for uri=$uri", e)
            }.getOrDefault(false)
            if (started) return
        }

        // Layer 3: Guaranteed audible ToneGenerator beep loop if device has no working ringtone URI
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)
            toneGenerator = tg
            toneLoop = object : Runnable {
                override fun run() {
                    if (isStopped || token != playbackToken) return
                    runCatching { tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 650) }
                    mainHandler.postDelayed(this, 1_100L)
                }
            }
            mainHandler.post(toneLoop!!)
        }.onFailure { e ->
            Log.w(TAG, "ToneGenerator fallback failed", e)
        }
    }

    private fun stopTonePlayers() {
        playbackToken++
        toneLoop?.let { mainHandler.removeCallbacks(it) }
        toneLoop = null
        releaseCurrentMediaPlayer()
        runCatching { ringtone?.stop() }
        ringtone = null
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }

    private fun startContinuousVibration() {
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Vibrator::class.java)
            } ?: return
            vibrator = vib
            val pattern = longArrayOf(0, 700, 350, 700, 350)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        }
    }

    private fun startRepeatingArabicVoice() {
        speakLoop?.let { mainHandler.removeCallbacks(it) }
        speakLoop = null
        val voiceToken = playbackToken
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isStopped && voiceToken == playbackToken) {
                    val engine = tts ?: return@TextToSpeech
                    engine.language = Locale("ar", "EG")
                    engine.setSpeechRate(0.92f)
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    speakLoop = object : Runnable {
                        override fun run() {
                            if (isStopped || voiceToken != playbackToken) return
                            runCatching {
                                engine.speak(currentPhrase, TextToSpeech.QUEUE_FLUSH, null, "wake_tts")
                            }
                            mainHandler.postDelayed(this, 4_000L)
                        }
                    }
                    mainHandler.post(speakLoop!!)
                }
            }
        }
    }

    private fun stopAlarmAndSelf() {
        volumeDownDetector?.unregister()
        volumeDownDetector = null
        autoStopRunnable?.let { mainHandler.removeCallbacks(it) }
        autoStopRunnable = null
        speakLoop?.let { mainHandler.removeCallbacks(it) }
        speakLoop = null
        stopTonePlayers()
        runCatching { vibrator?.cancel() }
        vibrator = null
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
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isStopped = true
        stopAlarmAndSelf()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "WakeAlarmService"
        const val ACTION_STOP = "com.example.notifications.ACTION_STOP_WAKE_ALARM"
        const val EXTRA_DOC_ID = "doc_id"
        const val EXTRA_SENDER_NAME = "sender_name"
        const val EXTRA_MESSAGE = "message"
        const val NOTIFICATION_ID = 9301
        private const val PREFS_NAME = "sohba_wake_prefs"
        private const val KEY_DURATION_MINUTES = "auto_wake_duration_minutes"
        private const val KEY_TONE_URI = "auto_wake_tone_uri"
        private const val KEY_TONE_LABEL = "auto_wake_tone_label"

        const val TONE_PRESET_ALARM = "preset:alarm"
        const val TONE_PRESET_RINGTONE = "preset:ringtone"
        const val TONE_PRESET_NOTIFICATION = "preset:notification"
        const val DEFAULT_TONE_LABEL = "نغمة المنبه الافتراضية"

        private var previewMediaPlayer: MediaPlayer? = null
        private var previewRingtone: Ringtone? = null
        private var previewToneGen: ToneGenerator? = null

        fun saveDurationMinutes(context: Context, minutes: Int) {
            val safe = if (minutes <= 0) 0 else minutes.coerceIn(1, 30)
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_DURATION_MINUTES, safe)
                .apply()
        }

        fun getDurationMinutes(context: Context): Int =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_DURATION_MINUTES, 5)
                .let { if (it <= 0) 0 else it.coerceIn(1, 30) }

        fun saveAlarmTone(context: Context, uriString: String, label: String) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TONE_URI, uriString.trim())
                .putString(KEY_TONE_LABEL, label.trim().ifBlank { DEFAULT_TONE_LABEL })
                .apply()
        }

        fun getAlarmToneUri(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_TONE_URI, TONE_PRESET_ALARM)
                .orEmpty()
                .ifBlank { TONE_PRESET_ALARM }

        fun getAlarmToneLabel(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_TONE_LABEL, DEFAULT_TONE_LABEL)
                .orEmpty()
                .ifBlank { DEFAULT_TONE_LABEL }

        fun resolveAlarmSoundUri(context: Context, toneSpec: String = getAlarmToneUri(context)): Uri? {
            return buildCandidateAlarmUris(context, toneSpec).firstOrNull()
        }

        fun buildCandidateAlarmUris(context: Context, toneSpec: String): List<Uri> {
            val list = mutableListOf<Uri>()
            when (toneSpec) {
                "", TONE_PRESET_ALARM -> {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { list += it }
                }
                TONE_PRESET_RINGTONE -> {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { list += it }
                }
                TONE_PRESET_NOTIFICATION -> {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { list += it }
                }
                else -> {
                    runCatching { Uri.parse(toneSpec) }.getOrNull()?.let { list += it }
                }
            }
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)?.let { list += it }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { list += it }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { list += it }
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { list += it }
            return list.distinct()
        }

        fun isAlarmVolumeMuted(context: Context): Boolean {
            val am = context.getSystemService(AudioManager::class.java) ?: return false
            return runCatching { am.getStreamVolume(AudioManager.STREAM_ALARM) == 0 }.getOrDefault(false)
        }

        private var previewToken = 0L

        fun previewAlarmTone(context: Context, toneSpec: String = getAlarmToneUri(context)): Boolean {
            stopTonePreview()
            val token = ++previewToken
            val appCtx = context.applicationContext
            val uris = buildCandidateAlarmUris(appCtx, toneSpec)
            return startPreviewAsync(appCtx, uris, 0, token)
        }

        private fun startPreviewAsync(appCtx: Context, uris: List<Uri>, index: Int, token: Long): Boolean {
            if (token != previewToken) return false
            if (index >= uris.size) {
                return startPreviewFallback(appCtx, uris, token)
            }
            val uri = uris[index]
            val started = runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appCtx, uri)
                    isLooping = true
                    setVolume(1f, 1f)
                    setOnPreparedListener { player ->
                        if (token != previewToken) {
                            runCatching { player.release() }
                            return@setOnPreparedListener
                        }
                        runCatching { player.start() }.onFailure {
                            runCatching {
                                previewMediaPlayer?.release()
                            }
                            previewMediaPlayer = null
                            startPreviewAsync(appCtx, uris, index + 1, token)
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (token == previewToken) {
                            runCatching { previewMediaPlayer?.release() }
                            previewMediaPlayer = null
                            startPreviewAsync(appCtx, uris, index + 1, token)
                        }
                        true
                    }
                    prepareAsync()
                }
                previewMediaPlayer = mp
                true
            }.getOrDefault(false)
            return if (started) true else startPreviewAsync(appCtx, uris, index + 1, token)
        }

        private fun startPreviewFallback(appCtx: Context, uris: List<Uri>, token: Long): Boolean {
            if (token != previewToken) return false
            for (uri in uris) {
                val ok = runCatching {
                    val rt = RingtoneManager.getRingtone(appCtx, uri) ?: return@runCatching false
                    rt.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    rt.play()
                    previewRingtone = rt
                    true
                }.getOrDefault(false)
                if (ok) return true
            }
            return runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                previewToneGen = tg
                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1200)
                true
            }.getOrDefault(false)
        }

        fun stopTonePreview() {
            previewToken++
            runCatching {
                previewMediaPlayer?.setOnPreparedListener(null)
                previewMediaPlayer?.setOnErrorListener(null)
                if (previewMediaPlayer?.isPlaying == true) previewMediaPlayer?.stop()
                previewMediaPlayer?.release()
            }
            previewMediaPlayer = null
            runCatching { previewRingtone?.stop() }
            previewRingtone = null
            runCatching { previewToneGen?.release() }
            previewToneGen = null
        }

        fun start(
            context: Context,
            docId: String,
            senderName: String,
            message: String
        ) {
            val intent = Intent(context, WakeAlarmService::class.java).apply {
                putExtra(EXTRA_DOC_ID, docId)
                putExtra(EXTRA_SENDER_NAME, senderName)
                putExtra(EXTRA_MESSAGE, message)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, WakeAlarmService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
