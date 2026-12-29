package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.cloud.CloudConstants
import com.example.data.cloud.CloudRepository
import com.example.data.local.UserPreferences
import com.example.data.model.CalculationMethod
import com.example.data.model.CityPresets
import com.example.data.model.PrayerType
import com.example.util.PrayerSchedule
import com.example.util.PrayerTimesCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Coordinates:
 *  - Fajr-only wake-up window (opens at Fajr Adhan, closes at Sunrise).
 *  - One-time-per-Fajr awake lock (once user taps awake/prayed or presses Volume Down,
 *    no further alarms ring today and their request is marked "خلاص صحي ✓").
 */
object FajrWakeHelper {
    private const val PREFS_NAME = "sohba_notified_alerts"
    private const val KEY_FAJR_MIN = "cached_fajr_min"
    private const val KEY_SUNRISE_MIN = "cached_sunrise_min"
    private const val KEY_WINDOW_DATE = "cached_window_date"

    fun currentMinutesOfDay(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    fun cacheFajrWindow(context: Context, schedule: PrayerSchedule) {
        val fajrMin = schedule.timesMinutes[PrayerType.FAJR] ?: return
        val sunriseMin = schedule.timesMinutes[PrayerType.SUNRISE] ?: (fajrMin + 90)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_FAJR_MIN, fajrMin)
            .putInt(KEY_SUNRISE_MIN, sunriseMin)
            .putString(KEY_WINDOW_DATE, CloudConstants.todayDateKey())
            .apply()
    }

    fun isFajrWakeWindowActive(schedule: PrayerSchedule, nowMin: Int = currentMinutesOfDay()): Boolean {
        val fajrMin = schedule.timesMinutes[PrayerType.FAJR] ?: return false
        val sunriseMin = schedule.timesMinutes[PrayerType.SUNRISE] ?: (fajrMin + 90)
        return nowMin in fajrMin until sunriseMin
    }

    /**
     * Checks whether the phone is currently inside the Fajr window (Fajr Adhan -> Sunrise),
     * even inside a background Service when MainActivity is closed.
     */
    fun isFajrWakeWindowActiveNow(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = CloudConstants.todayDateKey()
        val nowMin = currentMinutesOfDay()
        if (prefs.getString(KEY_WINDOW_DATE, null) == today) {
            val fajrMin = prefs.getInt(KEY_FAJR_MIN, -1)
            val sunriseMin = prefs.getInt(KEY_SUNRISE_MIN, -1)
            if (fajrMin in 0..1439 && sunriseMin in 0..1439) {
                return nowMin in fajrMin until sunriseMin
            }
        }
        return runCatching {
            val p = runBlocking(Dispatchers.IO) { UserPreferences(context).state.first() }
            val city = CityPresets.firstOrNull { it.id == p.cityId } ?: CityPresets.first()
            val lat = if (p.useGps) p.gpsLat else city.lat
            val lon = if (p.useGps) p.gpsLon else city.lon
            val nowCal = Calendar.getInstance()
            val tz = if (p.useGps) {
                nowCal.timeZone.getOffset(nowCal.timeInMillis) / 3_600_000.0
            } else {
                PrayerTimesCalculator.tzOffsetHours(city.timeZoneId, nowCal)
            }
            val sched = PrayerTimesCalculator.calculate(
                lat = lat,
                lon = lon,
                tzOffsetHours = tz,
                method = CalculationMethod.fromKey(p.calculationMethod),
                calendar = nowCal
            )
            cacheFajrWindow(context, sched)
            isFajrWakeWindowActive(sched, nowMin)
        }.getOrDefault(false)
    }

    fun windowStatusLabel(schedule: PrayerSchedule, nowMin: Int = currentMinutesOfDay()): String {
        val fajrMin = schedule.timesMinutes[PrayerType.FAJR] ?: 300
        val sunriseMin = schedule.timesMinutes[PrayerType.SUNRISE] ?: (fajrMin + 90)
        val fajrText = PrayerTimesCalculator.formatMinutes12h(fajrMin)
        val sunriseText = PrayerTimesCalculator.formatMinutes12h(sunriseMin)
        return if (nowMin in fajrMin until sunriseMin) {
            "مفتوح الآن حتى الشروق ($sunriseText)"
        } else {
            "مغلق الآن — يُفتح تلقائياً عند أذان الفجر ($fajrText)"
        }
    }

    private fun awakeKey(dateKey: String) = "awake_done_$dateKey"

    fun isAwakeToday(context: Context, dateKey: String = CloudConstants.todayDateKey()): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(awakeKey(dateKey), false)

    fun markAwakeToday(context: Context, dateKey: String = CloudConstants.todayDateKey()) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(awakeKey(dateKey), true)
            .apply()
    }

    /**
     * Locks user as awake for today locally AND syncs both wakeup_pings and fajr_wakeup
     * in Firestore so nobody can ring them again today and their card shows "خلاص صحي ✓".
     */
    fun markAwakeAndSyncCloud(
        context: Context,
        pingDocId: String = "",
        replyStatus: String = "awake"
    ) {
        val today = CloudConstants.todayDateKey()
        markAwakeToday(context, today)
        val appCtx = context.applicationContext
        val safeStatus = if (replyStatus == "prayed") "prayed" else "awake"
        CoroutineScope(Dispatchers.IO).launch {
            val repo = CloudRepository.getInstance(appCtx)
            if (pingDocId.isNotBlank()) {
                runCatching { repo.replyWakeupPing(pingDocId, safeStatus) }
            }
            val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
            if (!uid.isNullOrBlank()) {
                runCatching { repo.markMyFajrWakeupsAwake(uid, today) }
            }
        }
    }
}

/**
 * Detects hardware Volume Down presses EVEN when the app is in the background,
 * the user is inside another app (e.g., TikTok), or the phone screen is locked.
 * Combines both the system VOLUME_CHANGED_ACTION broadcast and a Settings.System
 * ContentObserver backup for maximum OEM compatibility (Samsung / Xiaomi / Oppo / Pixel).
 */
class VolumeDownDetector(
    private val context: Context,
    private val onVolumeDown: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val fired = AtomicBoolean(false)
    private var startedAtMs = 0L
    private var registered = false

    private var lastAlarmVol = 0
    private var lastMusicVol = 0
    private var lastRingVol = 0

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action != ACTION_VOLUME_CHANGED) return
            if (!isPastGracePeriod()) return
            val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
            if (streamType !in WATCHED_STREAMS) return
            val newVol = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
            val prevVol = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
            if (newVol >= 0 && prevVol >= 0 && (newVol < prevVol || (newVol == 0 && prevVol == 0))) {
                triggerOnce()
            } else {
                checkCurrentVolumes()
            }
        }
    }

    private val settingsObserver = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            if (!isPastGracePeriod()) {
                snapshotVolumes()
                return
            }
            checkCurrentVolumes()
        }
    }

    fun register() {
        if (registered) return
        fired.set(false)
        startedAtMs = System.currentTimeMillis()
        snapshotVolumes()
        runCatching {
            ContextCompat.registerReceiver(
                context,
                volumeReceiver,
                IntentFilter(ACTION_VOLUME_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                settingsObserver
            )
        }
        registered = true
    }

    fun unregister() {
        if (!registered) return
        registered = false
        runCatching { context.unregisterReceiver(volumeReceiver) }
        runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
    }

    private fun isPastGracePeriod(): Boolean =
        System.currentTimeMillis() - startedAtMs >= GRACE_PERIOD_MS

    private fun snapshotVolumes() {
        val am = audioManager ?: return
        lastAlarmVol = runCatching { am.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
        lastMusicVol = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        lastRingVol = runCatching { am.getStreamVolume(AudioManager.STREAM_RING) }.getOrDefault(0)
    }

    private fun checkCurrentVolumes() {
        val am = audioManager ?: return
        val curAlarm = runCatching { am.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(lastAlarmVol)
        val curMusic = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(lastMusicVol)
        val curRing = runCatching { am.getStreamVolume(AudioManager.STREAM_RING) }.getOrDefault(lastRingVol)
        val decreased = curAlarm < lastAlarmVol || curMusic < lastMusicVol || curRing < lastRingVol
        lastAlarmVol = curAlarm
        lastMusicVol = curMusic
        lastRingVol = curRing
        if (decreased) {
            triggerOnce()
        }
    }

    private fun triggerOnce() {
        if (fired.compareAndSet(false, true)) {
            handler.post { onVolumeDown() }
        }
    }

    companion object {
        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"
        private const val GRACE_PERIOD_MS = 700L
        private val WATCHED_STREAMS = setOf(
            AudioManager.STREAM_ALARM,
            AudioManager.STREAM_MUSIC,
            AudioManager.STREAM_RING
        )
    }
}
