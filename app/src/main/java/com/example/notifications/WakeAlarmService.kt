package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import java.util.Locale

/**
 * Non-stop urgent wake-up alarm ForegroundService.
 * When someone presses "صحّيه", this wakes the screen over ANY app (e.g., TikTok) or lockscreen,
 * loops a loud alarm tone + continuous vibration + repeating Arabic TTS ("يلا اصحى"),
 * and DOES NOT STOP until the user explicitly taps "صحيت" or "صلّيت".
 */
class WakeAlarmService : Service() {

    private var ringtone: Ringtone? = null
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

    private fun startLoopingAlarmTone() {
        runCatching {
            ringtone?.stop()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(applicationContext, uri)?.apply {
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
        runCatching {
            tts?.shutdown()
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS && !isStopped) {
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
                            if (isStopped) return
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
        runCatching { ringtone?.stop() }
        ringtone = null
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
        const val ACTION_STOP = "com.example.notifications.ACTION_STOP_WAKE_ALARM"
        const val EXTRA_DOC_ID = "doc_id"
        const val EXTRA_SENDER_NAME = "sender_name"
        const val EXTRA_MESSAGE = "message"
        const val NOTIFICATION_ID = 9301
        private const val PREFS_NAME = "sohba_wake_prefs"
        private const val KEY_DURATION_MINUTES = "auto_wake_duration_minutes"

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
