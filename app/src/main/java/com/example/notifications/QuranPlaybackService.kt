package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.SohbaApp
import com.example.data.local.QuranCatalog
import com.example.data.local.SeedData
import com.example.util.AudioPlaybackState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground mediaPlayback service that keeps Quran recitation playing seamlessly
 * in the background and with the screen off, showing interactive MediaStyle controls
 * (Previous Surah, Play/Pause, Next Surah, Stop) in the phone's notification shade
 * and lock screen synchronized live with AudioHelper and the in-app MiniAudioPlayerBar.
 */
class QuranPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var stateJob: Job? = null
    private var mediaSession: MediaSession? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isForegroundActive = false
    private var lastRenderedKey: String? = null
    private var lastRenderedPlaying: Boolean? = null
    private var lastRenderedPreparing: Boolean? = null
    private var lastRenderedPaused: Boolean? = null
    private var lastRenderedDuration: Int = -1
    private var lastRenderedStatus: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannels(this)
        val audio = (application as SohbaApp).audioHelper

        mediaSession = MediaSession(this, "SohbaQuranSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    val st = audio.state.value
                    when {
                        st.isPaused -> audio.resume()
                        st.isError -> audio.retryLastStream()
                    }
                }

                override fun onPause() {
                    if (audio.state.value.isPlaying) {
                        audio.pause()
                    }
                }

                override fun onStop() {
                    audio.stop()
                    stopPlaybackAndSelf()
                }

                override fun onSkipToNext() {
                    audio.skipQuranSurah(+1)
                }

                override fun onSkipToPrevious() {
                    audio.skipQuranSurah(-1)
                }

                override fun onSeekTo(pos: Long) {
                    audio.seekTo(pos.toInt())
                }
            })
            isActive = true
        }

        stateJob = serviceScope.launch {
            audio.state.collectLatest { st ->
                val isQuran = st.activeKey?.startsWith("quran_") == true
                if (!isQuran) {
                    if (isForegroundActive) {
                        stopPlaybackAndSelf()
                    }
                    return@collectLatest
                }
                if (st.isPlaying || st.isPreparing) {
                    acquireWakeLock()
                } else {
                    releaseWakeLock()
                }
                updateMediaSession(st)
                // Only rebuild the shade notification on meaningful state changes to avoid flicker
                val needsNotify = !isForegroundActive ||
                    lastRenderedKey != st.activeKey ||
                    lastRenderedPlaying != st.isPlaying ||
                    lastRenderedPreparing != st.isPreparing ||
                    lastRenderedPaused != st.isPaused ||
                    lastRenderedDuration != st.durationMs ||
                    lastRenderedStatus != st.statusNote
                if (needsNotify) {
                    lastRenderedKey = st.activeKey
                    lastRenderedPlaying = st.isPlaying
                    lastRenderedPreparing = st.isPreparing
                    lastRenderedPaused = st.isPaused
                    lastRenderedDuration = st.durationMs
                    lastRenderedStatus = st.statusNote
                    showOrUpdateForeground(st)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val audio = (application as SohbaApp).audioHelper
        when (intent?.action) {
            ACTION_STOP -> {
                audio.stop()
                stopPlaybackAndSelf()
                return START_NOT_STICKY
            }
            ACTION_PLAY_PAUSE -> {
                val st = audio.state.value
                when {
                    st.isPlaying -> audio.pause()
                    st.isPaused -> audio.resume()
                    st.isError -> audio.retryLastStream()
                    else -> {
                        stopPlaybackAndSelf()
                        return START_NOT_STICKY
                    }
                }
            }
            ACTION_NEXT -> audio.skipQuranSurah(+1)
            ACTION_PREV -> audio.skipQuranSurah(-1)
            else -> {
                // Ensure startForeground is called immediately to satisfy Android 8+ / 14+ contracts
                val st = audio.state.value
                if (st.activeKey?.startsWith("quran_") == true) {
                    updateMediaSession(st)
                    showOrUpdateForeground(st)
                } else {
                    // Brief placeholder then stop if stream was already cancelled
                    showOrUpdateForeground(
                        AudioPlaybackState(
                            activeKey = "quran_starting",
                            title = "جارٍ تجهيز التلاوة...",
                            isPreparing = true,
                            statusNote = "القرآن الكريم"
                        )
                    )
                    stopPlaybackAndSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun showOrUpdateForeground(st: AudioPlaybackState) {
        val notification = buildNotification(st)
        runCatching {
            if (!isForegroundActive) {
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
                isForegroundActive = true
            } else {
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
                manager?.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun updateMediaSession(st: AudioPlaybackState) {
        val session = mediaSession ?: return
        val parsed = parseQuranKey(st.activeKey)
        val surahName = parsed?.second?.let { num ->
            QuranCatalog.allSurahs.firstOrNull { it.number == num }?.let { "سورة ${it.nameAr}" }
        } ?: st.title.substringBefore(" • ").ifBlank { "القرآن الكريم" }
        val reciterName = parsed?.first?.let { id ->
            SeedData.reciters.firstOrNull { it.id == id }?.nameAr
        } ?: st.title.substringAfter(" • ", "الصحبة الصالحة")

        val metadata = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, surahName)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, reciterName)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, "القرآن الكريم • الصحبة الصالحة")
            .putLong(MediaMetadata.METADATA_KEY_DURATION, st.durationMs.toLong().coerceAtLeast(0L))
            .build()
        session.setMetadata(metadata)

        val pbState = when {
            st.isPreparing -> PlaybackState.STATE_BUFFERING
            st.isPlaying -> PlaybackState.STATE_PLAYING
            st.isPaused -> PlaybackState.STATE_PAUSED
            st.isError -> PlaybackState.STATE_ERROR
            else -> PlaybackState.STATE_STOPPED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_STOP or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO

        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(pbState, st.positionMs.toLong().coerceAtLeast(0L), if (st.isPlaying) 1f else 0f)
                .build()
        )
    }

    private fun buildNotification(st: AudioPlaybackState): Notification {
        val parsed = parseQuranKey(st.activeKey)
        val surahTitle = parsed?.second?.let { num ->
            QuranCatalog.allSurahs.firstOrNull { it.number == num }?.let { "سورة ${it.nameAr}" }
        } ?: st.title.substringBefore(" • ").ifBlank { "القرآن الكريم" }
        val reciterSubtitle = parsed?.first?.let { id ->
            SeedData.reciters.firstOrNull { it.id == id }?.nameAr
        } ?: st.title.substringAfter(" • ", "الصحبة الصالحة")

        val statusSuffix = when {
            st.isPreparing -> "جارٍ التحميل..."
            st.isPaused -> "متوقف مؤقتاً"
            else -> "جارٍ التلاوة"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevIntent = servicePendingIntent(ACTION_PREV, 1)
        val playPauseIntent = servicePendingIntent(ACTION_PLAY_PAUSE, 2)
        val nextIntent = servicePendingIntent(ACTION_NEXT, 3)
        val stopIntent = servicePendingIntent(ACTION_STOP, 4)

        val playPauseIcon = if (st.isPlaying || st.isPreparing) {
            android.R.drawable.ic_media_pause
        } else {
            android.R.drawable.ic_media_play
        }
        val playPauseLabel = if (st.isPlaying || st.isPreparing) "إيقاف مؤقت" else "تشغيل"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, ReminderNotifier.CHANNEL_QURAN_MEDIA)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val largeIcon = runCatching {
            BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)
        }.getOrNull()

        builder
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(surahTitle)
            .setContentText("$reciterSubtitle • $statusSuffix")
            .setSubText("الصحبة الصالحة")
            .setContentIntent(openAppIntent)
            .setDeleteIntent(stopIntent)
            .setOngoing(st.isPlaying || st.isPreparing)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(
                @Suppress("DEPRECATION")
                Notification.Action.Builder(android.R.drawable.ic_media_previous, "السابقة", prevIntent).build()
            )
            .addAction(
                @Suppress("DEPRECATION")
                Notification.Action.Builder(playPauseIcon, playPauseLabel, playPauseIntent).build()
            )
            .addAction(
                @Suppress("DEPRECATION")
                Notification.Action.Builder(android.R.drawable.ic_media_next, "التالية", nextIntent).build()
            )
            .addAction(
                @Suppress("DEPRECATION")
                Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "إيقاف", stopIntent).build()
            )

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }

        mediaSession?.sessionToken?.let { token ->
            builder.setStyle(
                Notification.MediaStyle()
                    .setMediaSession(token)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }

        return builder.build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, QuranPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "sohba:quran_playback").apply {
            setReferenceCounted(false)
            runCatching { acquire(3 * 60 * 60 * 1000L) }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun stopPlaybackAndSelf() {
        releaseWakeLock()
        isForegroundActive = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep recitation playing cleanly if user swipes away recent apps while playing
        val isPlaying = (application as SohbaApp).audioHelper.state.value.let {
            it.activeKey?.startsWith("quran_") == true && (it.isPlaying || it.isPreparing)
        }
        if (!isPlaying) {
            stopPlaybackAndSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stateJob?.cancel()
        releaseWakeLock()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 8201
        const val ACTION_START_OR_UPDATE = "com.example.action.QURAN_START"
        const val ACTION_PLAY_PAUSE = "com.example.action.QURAN_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.action.QURAN_NEXT"
        const val ACTION_PREV = "com.example.action.QURAN_PREV"
        const val ACTION_STOP = "com.example.action.QURAN_STOP"

        @Volatile
        private var isRunning = false

        fun parseQuranKey(key: String?): Pair<String, Int>? {
            if (key == null || !key.startsWith("quran_")) return null
            val body = key.removePrefix("quran_")
            val sep = body.lastIndexOf('_')
            if (sep <= 0 || sep >= body.lastIndex) return null
            val reciterId = body.substring(0, sep)
            val surahNum = body.substring(sep + 1).toIntOrNull() ?: return null
            if (surahNum !in 1..114) return null
            return reciterId to surahNum
        }

        fun ensureStarted(context: Context) {
            val intent = Intent(context, QuranPlaybackService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
                isRunning = true
            }
        }

        fun stop(context: Context) {
            if (!isRunning) return
            isRunning = false
            val intent = Intent(context, QuranPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
