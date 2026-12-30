package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.data.local.QuranCatalog
import com.example.data.local.SeedData
import com.example.notifications.QuranPlaybackService
import java.util.Locale

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isPreparing: Boolean = false,
    val activeKey: String? = null,
    val title: String = "",
    val statusNote: String? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isError: Boolean = false
)

class AudioHelper(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private val toneGenerator by lazy {
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60) }.getOrNull()
    }

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> stop()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1f, 1f) }
            }
        }
    }

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    // Prefer highest-quality Arabic voice available on the device (ar-SA / ar-EG / ar)
                    val preferredLocales = listOf(Locale("ar", "SA"), Locale("ar", "EG"), Locale("ar"))
                    var matched = false
                    for (loc in preferredLocales) {
                        val res = engine.setLanguage(loc)
                        if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                            matched = true
                            break
                        }
                    }
                    if (matched) {
                        runCatching {
                            val bestVoice = engine.voices
                                ?.filter { it.locale.language.equals("ar", ignoreCase = true) }
                                ?.sortedWith(
                                    compareByDescending<android.speech.tts.Voice> { it.quality }
                                        .thenByDescending { it.locale.country.equals("SA", ignoreCase = true) }
                                        .thenBy { it.isNetworkConnectionRequired }
                                )
                                ?.firstOrNull()
                            if (bestVoice != null) {
                                engine.voice = bestVoice
                            }
                        }
                        // Calm, dignified speed so Arabic Tashkeel (diacritics) is clearly articulated
                        engine.setSpeechRate(0.80f)
                        engine.setPitch(0.98f)
                    }
                    engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.value = _state.value.copy(
                                isPlaying = true,
                                isPreparing = false,
                                statusNote = "يتم القراءة الآن بصوت عربي واضح بالتشكيل..."
                            )
                        }
                        override fun onDone(utteranceId: String?) {
                            _state.value = AudioPlaybackState()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.value = AudioPlaybackState(
                                statusNote = "تعذرت القراءة الصوتية — تأكد من توفر حزمة الصوت العربي",
                                isError = true
                            )
                        }
                    })
                    ttsReady = matched
                }
            }
        }
    }

    private var lastKey: String? = null
    private var lastUrl: String? = null
    private var lastTitle: String = ""
    private var lastFallbackUrl: String? = null

    fun playStream(key: String, url: String, title: String, fallbackUrl: String? = null) {
        val current = _state.value
        if (current.activeKey == key) {
            when {
                current.isPlaying -> { pause(); return }
                current.isPaused -> { resume(); return }
                current.isPreparing -> { stop(); return }
            }
        }
        lastKey = key
        lastUrl = url
        lastTitle = title
        lastFallbackUrl = fallbackUrl
        stop()
        startStreamAttempt(key, url, title, fallbackUrl, isFallback = false)
    }

    fun playRawResource(key: String, @androidx.annotation.RawRes rawResId: Int, title: String) {
        val current = _state.value
        if (current.activeKey == key) {
            when {
                current.isPlaying -> { stop(); return }
                current.isPaused -> { resume(); return }
                current.isPreparing -> { stop(); return }
            }
        }
        lastKey = key
        lastUrl = null
        lastTitle = title
        lastFallbackUrl = null
        stop()
        _state.value = AudioPlaybackState(
            isPlaying = false,
            isPaused = false,
            isPreparing = true,
            activeKey = key,
            title = title,
            statusNote = "تشغيل فوري بدون إنترنت...",
            isError = false
        )
        requestAudioFocus()
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                context.resources.openRawResourceFd(rawResId).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnPreparedListener { player ->
                    runCatching {
                        player.start()
                        _state.value = AudioPlaybackState(
                            isPlaying = true,
                            isPaused = false,
                            isPreparing = false,
                            activeKey = key,
                            title = title,
                            statusNote = "يتم التشغيل الآن بدون إنترنت ✓",
                            positionMs = player.currentPosition,
                            durationMs = player.duration.coerceAtLeast(0),
                            isError = false
                        )
                        startProgressUpdates()
                    }.onFailure {
                        stop()
                        _state.value = AudioPlaybackState(
                            title = title,
                            statusNote = "تعذر تشغيل الصوت المدمج",
                            isError = true
                        )
                    }
                }
                setOnCompletionListener { stop() }
                setOnErrorListener { _, _, _ ->
                    stop()
                    _state.value = AudioPlaybackState(
                        title = title,
                        statusNote = "تعذر تشغيل الصوت المدمج",
                        isError = true
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            abandonAudioFocus()
            _state.value = AudioPlaybackState(
                title = title,
                statusNote = "تعذر فتح ملف الصوت المدمج",
                isError = true
            )
        }
    }

    fun retryLastStream() {
        val k = lastKey ?: return
        val u = lastUrl ?: return
        stop()
        startStreamAttempt(k, u, lastTitle, lastFallbackUrl, isFallback = false)
    }

    private fun startStreamAttempt(
        key: String,
        url: String,
        title: String,
        fallbackUrl: String?,
        isFallback: Boolean
    ) {
        _state.value = AudioPlaybackState(
            isPlaying = false,
            isPaused = false,
            isPreparing = true,
            activeKey = key,
            title = title,
            statusNote = if (isFallback) "جارٍ الاتصال بالسيرفر البديل..." else "جارٍ التحميل والتشغيل...",
            isError = false
        )

        if (key.startsWith("quran_")) {
            QuranPlaybackService.ensureStarted(context)
        }

        requestAudioFocus()

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { player ->
                    runCatching {
                        player.start()
                        _state.value = AudioPlaybackState(
                            isPlaying = true,
                            isPaused = false,
                            isPreparing = false,
                            activeKey = key,
                            title = title,
                            statusNote = "يتم التشغيل الآن",
                            positionMs = player.currentPosition,
                            durationMs = player.duration.coerceAtLeast(0),
                            isError = false
                        )
                        startProgressUpdates()
                    }.onFailure {
                        handleStreamFailure(key, title, fallbackUrl, isFallback, "تعذر بدء الصوت")
                    }
                }
                setOnBufferingUpdateListener { _, _ -> }
                setOnInfoListener { _, what, _ ->
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            _state.value = _state.value.copy(statusNote = "جارٍ التخزين المؤقت...")
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            if (_state.value.isPlaying) {
                                _state.value = _state.value.copy(statusNote = "يتم التشغيل الآن")
                            }
                        }
                    }
                    false
                }
                setOnCompletionListener {
                    if (key.startsWith("quran_")) {
                        // Automatically advance to the next Surah when a Surah finishes
                        skipQuranSurah(+1)
                    } else {
                        stop()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    handleStreamFailure(
                        key,
                        title,
                        fallbackUrl,
                        isFallback,
                        "تعذر تشغيل الصوت — تأكد من الاتصال بالإنترنت"
                    )
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            handleStreamFailure(
                key,
                title,
                fallbackUrl,
                isFallback,
                "تعذر فتح رابط الصوت حالياً"
            )
        }
    }

    private fun handleStreamFailure(
        key: String,
        title: String,
        fallbackUrl: String?,
        wasFallback: Boolean,
        errorMessage: String
    ) {
        releasePlayer()
        if (!wasFallback && !fallbackUrl.isNullOrBlank()) {
            startStreamAttempt(key, fallbackUrl, title, null, isFallback = true)
            return
        }
        abandonAudioFocus()
        _state.value = AudioPlaybackState(
            isPlaying = false,
            isPaused = false,
            isPreparing = false,
            activeKey = null,
            title = title,
            statusNote = errorMessage,
            isError = true
        )
        if (key.startsWith("quran_")) {
            QuranPlaybackService.stop(context)
        }
    }

    fun skipQuranSurah(delta: Int) {
        val currentKey = _state.value.activeKey ?: lastKey
        val parsed = QuranPlaybackService.parseQuranKey(currentKey) ?: return
        val (reciterId, currentSurah) = parsed
        val reciter = SeedData.reciters.firstOrNull { it.id == reciterId } ?: SeedData.reciters.firstOrNull() ?: return
        val nextNum = ((currentSurah - 1 + delta) % 114 + 114) % 114 + 1
        val nextSurah = QuranCatalog.allSurahs.firstOrNull { it.number == nextNum } ?: return
        val code = nextSurah.number.toString().padStart(3, '0')
        val url = "${reciter.serverBaseUrl}$code.mp3"
        val fallback = reciter.fallbackUrlProvider?.invoke(nextSurah.number)
        lastKey = "quran_${reciter.id}_$code"
        lastUrl = url
        lastTitle = "سورة ${nextSurah.nameAr} • ${reciter.nameAr}"
        lastFallbackUrl = fallback
        releasePlayer()
        progressJob?.cancel()
        startStreamAttempt(lastKey!!, url, lastTitle, fallback, isFallback = false)
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                progressJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isPaused = true,
                    statusNote = "متوقف مؤقتاً"
                )
            }
        }
    }

    fun resume() {
        val mp = mediaPlayer ?: return
        runCatching {
            requestAudioFocus()
            mp.start()
            _state.value = _state.value.copy(
                isPlaying = true,
                isPaused = false,
                statusNote = "يتم التشغيل الآن"
            )
            startProgressUpdates()
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        runCatching {
            val dur = mp.duration.takeIf { it > 0 } ?: _state.value.durationMs
            val maxSeek = if (dur > 500) dur - 250 else dur.coerceAtLeast(0)
            val safeTarget = positionMs.coerceIn(0, maxSeek)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(safeTarget.toLong(), MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(safeTarget)
            }
            _state.value = _state.value.copy(positionMs = safeTarget)
        }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer ?: break
                runCatching {
                    if (mp.isPlaying) {
                        _state.value = _state.value.copy(
                            positionMs = mp.currentPosition,
                            durationMs = mp.duration.coerceAtLeast(0)
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    fun speakArabic(text: String) {
        stop()
        val prepared = prepareArabicTashkeelForSpeech(text)
        if (ttsReady) {
            _state.value = AudioPlaybackState(
                isPlaying = false,
                isPreparing = true,
                activeKey = "tts_arabic",
                title = "قراءة عربية بالتشكيل",
                statusNote = "جارٍ تجهيز الصوت العربي..."
            )
            tts?.speak(prepared, TextToSpeech.QUEUE_FLUSH, null, "dhikr_${System.currentTimeMillis()}")
        } else {
            playGentleChime()
            _state.value = AudioPlaybackState(
                title = "قراءة عربية بالتشكيل",
                statusNote = "حزمة الصوت العربي غير مثبّتة على الهاتف — فعّلها من إعدادات النص إلى كلام",
                isError = true
            )
        }
    }

    private fun prepareArabicTashkeelForSpeech(raw: String): String {
        return raw
            .replace("ﷺ", " صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ ")
            .replace("رضي الله عنه", " رَضِيَ اللَّهُ عَنْهُ ")
            .replace("رضي الله عنهما", " رَضِيَ اللَّهُ عَنْهُمَا ")
            .replace("رضي الله عنها", " رَضِيَ اللَّهُ عَنْهَا ")
            .replace("﴿", " ").replace("﴾", " ")
            .replace("«", " ").replace("»", " ")
            .replace("۝", " ").replace("•", " ، ")
            .replace("۞", " ").replace("ۖ", " ").replace("ۗ", " ").replace("ۚ", " ")
            .replace(Regex("[0-9٠-٩]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun playGentleChime() {
        runCatching {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
        }
    }

    fun stop() {
        val wasQuran = _state.value.activeKey?.startsWith("quran_") == true
        progressJob?.cancel()
        runCatching { tts?.stop() }
        releasePlayer()
        abandonAudioFocus()
        _state.value = AudioPlaybackState()
        if (wasQuran) {
            QuranPlaybackService.stop(context)
        }
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.setOnPreparedListener(null)
            mediaPlayer?.setOnErrorListener(null)
            mediaPlayer?.setOnCompletionListener(null)
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    private fun requestAudioFocus() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { focusRequest = it }
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        }
    }

    fun release() {
        stop()
        runCatching {
            tts?.shutdown()
            toneGenerator?.release()
        }
    }

    companion object {
        fun formatTimeMs(ms: Int): String {
            val totalSec = (ms / 1000).coerceAtLeast(0)
            val m = totalSec / 60
            val s = totalSec % 60
            return String.format(Locale.US, "%02d:%02d", m, s)
        }
    }
}
