package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SohbaApp
import com.example.data.cloud.CloudConstants
import com.example.data.local.*
import com.example.data.model.*
import com.example.notifications.AdhanAudioResolver
import com.example.notifications.AdhanCacheHelper
import com.example.notifications.AdhanPlayerService
import com.example.notifications.FajrWakeHelper
import com.example.notifications.ReminderNotifier
import com.example.notifications.WakeAlarmService
import com.example.ui.theme.ThemeMode
import com.example.util.AdminAccessLevel
import com.example.util.AdminAuthHelper
import com.example.util.AudioPlaybackState
import com.example.util.PrayerSchedule
import com.example.util.PrayerTimesCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab(val route: String, val labelAr: String) {
    PRAYERS("prayers", "الصلاة"),
    QURAN("quran", "القرآن"),
    ADHKAR("adhkar", "اليوميات"),
    SOHBA("sohba", "الصحبة"),
    PROFILE("profile", "حسابي")
}

sealed class SubScreen {
    data object None : SubScreen()
    data object Qibla : SubScreen()
    data object PrayerReminders : SubScreen()
    data object Admin : SubScreen()
    data class QuizPlay(
        val quiz: QuizEntity,
        val questions: List<QuizQuestionEntity>,
        val quizKey: String = "local_${quiz.id}"
    ) : SubScreen()
    data class WirdReader(
        val startPage: Int,
        val endPage: Int,
        val khatmahRound: Int? = null,
        val khatmahJuz: Int? = null
    ) : SubScreen()
}

class SohbaViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SohbaApp
    private val repo = app.repository
    val audio = app.audioHelper

    val prefs: StateFlow<UserPrefsState> = repo.prefs.state
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrefsState())

    val prefsLoaded: StateFlow<Boolean> = repo.prefs.state
        .map { true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _todayDateKey = MutableStateFlow(repo.todayKey())
    val todayDateKey: StateFlow<String> = _todayDateKey.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _todayPrayersRaw: StateFlow<List<PrayerLogEntity>?> = _todayDateKey
        .flatMapLatest { key ->
            repo.observePrayersForDate(key).map<List<PrayerLogEntity>, List<PrayerLogEntity>?> { it }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val todayPrayers: StateFlow<List<PrayerLogEntity>> = _todayPrayersRaw
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayPrayersLoaded: StateFlow<Boolean> = _todayPrayersRaw
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val prayerHistory: StateFlow<List<PrayerLogEntity>> = repo.observePrayerHistory(30)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adhkar: StateFlow<List<AdhkarItemEntity>> = repo.allAdhkar
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasbihFormulas: StateFlow<List<TasbihFormulaEntity>> = repo.tasbihFormulas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memorizedVerses: StateFlow<List<MemorizedVerseEntity>> = repo.memorizedVerses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmark: StateFlow<BookmarkEntity?> = repo.bookmark
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val circles: StateFlow<List<SohbaCircleEntity>> = repo.circles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val members: StateFlow<List<SohbaMemberEntity>> = repo.members
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nudges: StateFlow<List<NudgeEntity>> = repo.nudges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val khatmahJuz: StateFlow<List<KhatmahJuzEntity>> = repo.khatmahJuz
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizzes: StateFlow<List<QuizEntity>> = repo.quizzes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repo.quizAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuestions: StateFlow<List<QuizQuestionEntity>> = repo.allQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repo.announcements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repo.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challengeDays: StateFlow<List<ChallengeDayEntity>> = repo.challengeDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyTasks: StateFlow<List<DailyTaskEntity>> = repo.dailyTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appConfigs: StateFlow<List<AppConfigEntity>> = repo.appConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailyPosts: StateFlow<List<DailyProgramPostEntity>> = repo.dailyPosts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fajrWakeups: StateFlow<List<FajrWakeupEntity>> = repo.fajrWakeups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val configMap: StateFlow<Map<String, String>> = appConfigs
        .map { list -> list.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val audioState: StateFlow<AudioPlaybackState> = audio.state

    private val _currentTab = MutableStateFlow(MainTab.PRAYERS)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val tabHistory = ArrayDeque<MainTab>()
    private val _canNavigateBackTab = MutableStateFlow(false)
    val canNavigateBackTab: StateFlow<Boolean> = _canNavigateBackTab.asStateFlow()

    private val _subScreen = MutableStateFlow<SubScreen>(SubScreen.None)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _adminAccessLevel = MutableStateFlow(AdminAccessLevel.NONE)
    val adminAccessLevel: StateFlow<AdminAccessLevel> = _adminAccessLevel.asStateFlow()

    private val _tick = MutableStateFlow(System.currentTimeMillis())
    val tick: StateFlow<Long> = _tick.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _refreshTick = MutableStateFlow(0)
    val refreshTick: StateFlow<Int> = _refreshTick.asStateFlow()

    private val _isAdhanCached = MutableStateFlow(true)
    val isAdhanCached: StateFlow<Boolean> = _isAdhanCached.asStateFlow()

    private val _isCachingAdhan = MutableStateFlow(false)
    val isCachingAdhan: StateFlow<Boolean> = _isCachingAdhan.asStateFlow()

    private val _syncedLocalUid = MutableStateFlow<String?>(null)
    val syncedLocalUid: StateFlow<String?> = _syncedLocalUid.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _quizAttemptsTick = MutableStateFlow(0)
    val quizAttemptsTick: StateFlow<Int> = _quizAttemptsTick.asStateFlow()

    private val _requestedAdhkarMode = MutableStateFlow<Int?>(null)
    val requestedAdhkarMode: StateFlow<Int?> = _requestedAdhkarMode.asStateFlow()

    private val _requestedDailyTab = MutableStateFlow<Int?>(null)
    val requestedDailyTab: StateFlow<Int?> = _requestedDailyTab.asStateFlow()

    private val _requestedSohbaSection = MutableStateFlow<Int?>(null)
    val requestedSohbaSection: StateFlow<Int?> = _requestedSohbaSection.asStateFlow()

    private val _requestedQuranTarget = MutableStateFlow<Pair<Int, Int>?>(null)
    val requestedQuranTarget: StateFlow<Pair<Int, Int>?> = _requestedQuranTarget.asStateFlow()

    val schedule: StateFlow<PrayerSchedule> = combine(prefs, _tick) { p, _ ->
        val city = CityPresets.firstOrNull { it.id == p.cityId } ?: CityPresets.first()
        val lat = if (p.useGps) p.gpsLat else city.lat
        val lon = if (p.useGps) p.gpsLon else city.lon
        val nowCal = Calendar.getInstance()
        val tz = if (p.useGps) {
            nowCal.timeZone.getOffset(nowCal.timeInMillis) / 3_600_000.0
        } else {
            PrayerTimesCalculator.tzOffsetHours(city.timeZoneId, nowCal)
        }
        PrayerTimesCalculator.calculate(
            lat = lat,
            lon = lon,
            tzOffsetHours = tz,
            method = CalculationMethod.fromKey(p.calculationMethod),
            calendar = nowCal
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PrayerTimesCalculator.calculate(
            30.0444,
            31.2357,
            PrayerTimesCalculator.tzOffsetHours("Africa/Cairo"),
            CalculationMethod.EGYPT
        )
    )

    private val _activeCustomWirdMode = MutableStateFlow(false)
    val activeCustomWirdMode: StateFlow<Boolean> = _activeCustomWirdMode.asStateFlow()

    private var lastAutoAdhanKey: String = ""

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _tick.value = System.currentTimeMillis()
                val newDay = repo.todayKey()
                if (newDay != _todayDateKey.value) {
                    _todayDateKey.value = newDay
                    scheduleAllExactAdhanAlarms()
                }
                checkAndTriggerForegroundAdhan()
            }
        }
        viewModelScope.launch {
            // Keep exact Adhan alarms, auto-Fajr wake, weekly fasting & adhkar synced whenever prefs change
            prefs.distinctUntilChanged { old, new ->
                old.cityId == new.cityId &&
                    old.useGps == new.useGps &&
                    old.gpsLat == new.gpsLat &&
                    old.gpsLon == new.gpsLon &&
                    old.calculationMethod == new.calculationMethod &&
                    old.selectedMuadhinId == new.selectedMuadhinId &&
                    old.prayerNotificationsEnabled == new.prayerNotificationsEnabled &&
                    old.preAdhanMinutes == new.preAdhanMinutes &&
                    old.prayerReminderFajr == new.prayerReminderFajr &&
                    old.prayerReminderDhuhr == new.prayerReminderDhuhr &&
                    old.prayerReminderAsr == new.prayerReminderAsr &&
                    old.prayerReminderMaghrib == new.prayerReminderMaghrib &&
                    old.prayerReminderIsha == new.prayerReminderIsha &&
                    old.autoFajrWakeEnabled == new.autoFajrWakeEnabled &&
                    old.autoFajrWakeMinutesBefore == new.autoFajrWakeMinutesBefore &&
                    old.autoFajrWakeDurationMinutes == new.autoFajrWakeDurationMinutes &&
                    old.autoFajrWakeToneUri == new.autoFajrWakeToneUri &&
                    old.adhkarRemindersEnabled == new.adhkarRemindersEnabled &&
                    old.fastingRemindersEnabled == new.fastingRemindersEnabled &&
                    old.halfHourDhikrEnabled == new.halfHourDhikrEnabled
            }.collect { p ->
                com.example.notifications.WakeAlarmService.saveDurationMinutes(app, p.autoFajrWakeDurationMinutes)
                com.example.notifications.WakeAlarmService.saveAlarmTone(
                    app,
                    p.autoFajrWakeToneUri,
                    p.autoFajrWakeToneLabel
                )
                ReminderNotifier.ensureChannels(app)
                precacheMuadhinAudio(p.selectedMuadhinId)
                // Single unified scheduler using exact computed schedule for `p` (never stale Cairo default)
                scheduleAllExactAdhanAlarms(
                    overridePrefs = p,
                    resetHalfHourTimer = false
                )
            }
        }
    }

    private fun precacheMuadhinAudio(muadhinId: String, notifyResult: Boolean = false) {
        val muadhin = AdhanAudioResolver.muadhinFor(muadhinId)
        AdhanAudioResolver.cleanupLegacyCache(app)
        _isCachingAdhan.value = false
        _isAdhanCached.value = true
        if (notifyResult) {
            _toastMessage.value = "✓ صوت ${muadhin.nameAr} مدمج وجاهز فوراً بدون إنترنت"
        }
    }

    fun downloadSelectedMuadhinNow() {
        precacheMuadhinAudio(prefs.value.selectedMuadhinId, notifyResult = true)
    }

    fun refreshAppData(onExtraRefresh: () -> Unit = {}) {
        viewModelScope.launch {
            _isRefreshing.value = true
            _tick.value = System.currentTimeMillis()
            _todayDateKey.value = repo.todayKey()
            _refreshTick.value += 1
            onExtraRefresh()
            precacheMuadhinAudio(prefs.value.selectedMuadhinId)
            if (prefs.value.prayerNotificationsEnabled) {
                scheduleAllExactAdhanAlarms()
            }
            delay(450L)
            _isRefreshing.value = false
            _toastMessage.value = "تم تحديث التطبيق والمواقيت والمحتوى اليومي ✓"
        }
    }

    private var lastAutoFajrWakeKey: String = ""

    private fun checkAndTriggerForegroundAdhan() {
        val p = prefs.value
        val sched = schedule.value
        val nowCal = Calendar.getInstance()
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val today = repo.todayKey()

        // Automatic full-screen wake alarm before Fajr (configurable minutes, default ON & 10 min)
        if (p.autoFajrWakeEnabled) {
            sched.timesMinutes[PrayerType.FAJR]?.let { fajrMin ->
                val minutesBefore = p.autoFajrWakeMinutesBefore.coerceIn(5, 60)
                val wakeMin = ((fajrMin - minutesBefore) % 1440 + 1440) % 1440
                val activeUid = p.activeUid.ifBlank { "local" }
                val wakeKey = "${activeUid}_${today}_auto_fajr_wake"
                if (nowMin == wakeMin && lastAutoFajrWakeKey != wakeKey && !FajrWakeHelper.isAwakeTodayForUid(app, activeUid, today)) {
                    lastAutoFajrWakeKey = wakeKey
                    val tomorrowFajrMin = ReminderNotifier.computePrayerSchedule(p, dayOffset = 1)
                        .timesMinutes[PrayerType.FAJR] ?: fajrMin
                    ReminderNotifier.scheduleAutoFajrWakeAlarm(app, tomorrowFajrMin, minutesBefore)
                    WakeAlarmService.start(
                        context = app,
                        docId = "",
                        senderName = "الصُحْبَة الصَّالِحَة",
                        message = "باقي $minutesBefore دقايق على أذان الفجر — يلا اصحى وتوضأ 🤍"
                    )
                }
            }
        }

        if (!p.prayerNotificationsEnabled) return

        for (prayer in PrayerType.entries.filter { it.isTrackable }) {
            if (!p.isPrayerReminderEnabled(prayer.key)) continue
            val prayerMin = sched.timesMinutes[prayer] ?: continue
            if (nowMin == prayerMin) {
                val triggerKey = "${today}_${prayer.key}"
                if (lastAutoAdhanKey != triggerKey) {
                    lastAutoAdhanKey = triggerKey
                    val muadhin = SeedData.muadhins.firstOrNull { it.id == p.selectedMuadhinId }
                        ?: SeedData.muadhins.first()
                    val fallback = if (muadhin.id == "makkah") {
                        "https://cdn.aladhan.com/audio/adhans/a2.mp3"
                    } else {
                        "https://cdn.aladhan.com/audio/adhans/a1.mp3"
                    }
                    val timeText = PrayerTimesCalculator.formatMinutes12h(prayerMin)
                    AdhanPlayerService.start(
                        context = app,
                        prayerLabel = prayer.labelAr,
                        prayerTimeText = timeText,
                        muadhinName = muadhin.nameAr,
                        adhanUrl = muadhin.sampleUrl,
                        fallbackUrl = fallback,
                        muadhinId = muadhin.id
                    )
                    _toastMessage.value = "حان الآن موعد أذان ${prayer.labelAr} 🕌"
                    // Re-schedule tomorrow's alarm for this prayer
                    scheduleAllExactAdhanAlarms()
                }
                break
            }
        }
    }

    fun testFullScreenAdhan() {
        val p = prefs.value
        val sched = schedule.value
        val next = sched.nextPrayer
        val nextMin = sched.timesMinutes[next] ?: 12 * 60
        val muadhin = AdhanAudioResolver.muadhinFor(p.selectedMuadhinId)
        val fallback = if (muadhin.id == "makkah") {
            "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        } else {
            "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        }
        AdhanPlayerService.start(
            context = app,
            prayerLabel = next.labelAr,
            prayerTimeText = PrayerTimesCalculator.formatMinutes12h(nextMin),
            muadhinName = muadhin.nameAr,
            adhanUrl = muadhin.sampleUrl,
            fallbackUrl = fallback,
            muadhinId = muadhin.id
        )
    }

    fun scheduleAllExactAdhanAlarms(
        overrideMuadhinId: String? = null,
        overridePrefs: UserPrefsState? = null,
        resetHalfHourTimer: Boolean = false
    ) {
        val p = overridePrefs ?: prefs.value
        val sched = ReminderNotifier.computePrayerSchedule(p, dayOffset = 0)
        val muadhin = AdhanAudioResolver.muadhinFor(overrideMuadhinId ?: p.selectedMuadhinId)
        val fallback = if (muadhin.id == "makkah") {
            "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        } else {
            "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        }
        val nowCal = Calendar.getInstance()
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, prayer ->
            val prayerMin = sched.timesMinutes[prayer] ?: return@forEachIndexed
            if (prayer == PrayerType.FAJR) {
                if (p.autoFajrWakeEnabled) {
                    ReminderNotifier.scheduleAutoFajrWakeAlarm(app, prayerMin, p.autoFajrWakeMinutesBefore)
                } else {
                    ReminderNotifier.cancelAutoFajrWakeAlarm(app)
                }
            }
            if (!p.prayerNotificationsEnabled || !p.isPrayerReminderEnabled(prayer.key)) {
                ReminderNotifier.cancelAlarm(app, 6000 + idx)
                ReminderNotifier.cancelAlarm(app, 1100 + idx)
            } else {
                val targetCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, prayerMin / 60)
                    set(Calendar.MINUTE, prayerMin % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (prayerMin <= nowMin) add(Calendar.DAY_OF_YEAR, 1)
                }
                ReminderNotifier.scheduleExactAdhanAlarm(
                    context = app,
                    requestCode = 6000 + idx,
                    triggerAtMillis = targetCal.timeInMillis,
                    prayerLabel = prayer.labelAr,
                    prayerTimeText = PrayerTimesCalculator.formatMinutes12h(prayerMin),
                    muadhinName = muadhin.nameAr,
                    adhanUrl = muadhin.sampleUrl,
                    fallbackUrl = fallback,
                    muadhinId = muadhin.id
                )

                // Pre-prayer reminder (e.g. 10 minutes before Adhan)
                if (p.preAdhanMinutes > 0) {
                    ReminderNotifier.schedulePrePrayerAlarm(
                        context = app,
                        requestCode = 1100 + idx,
                        prayerLabel = prayer.labelAr,
                        prayerMinOfDay = prayerMin,
                        preMinutes = p.preAdhanMinutes
                    )
                } else {
                    ReminderNotifier.cancelAlarm(app, 1100 + idx)
                }
            }

            // Daily self-rescheduling Adhkar reminders (independent of Adhan mute toggle!)
            if (p.adhkarRemindersEnabled) {
                ReminderNotifier.scheduleDailyClockAlarm(
                    context = app,
                    requestCode = 6200 + idx,
                    targetMinOfDay = (prayerMin + 10) % 1440,
                    title = "أذكار بعد صلاة ${prayer.labelAr} 🤍",
                    body = "أستغفر الله (٣ مرات) • اللهم أنت السلام ومنك السلام • سبحان الله (٣٣) والحمد لله (٣٣) والله أكبر (٣٣)"
                )
                if (prayer == PrayerType.FAJR) {
                    ReminderNotifier.scheduleDailyClockAlarm(
                        context = app,
                        requestCode = 6300,
                        targetMinOfDay = (prayerMin + 20) % 1440,
                        title = "أذكار الصباح بعد صلاة الفجر 🌅",
                        body = "أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له — افتح أذكار الصباح الآن"
                    )
                }
                if (prayer == PrayerType.ASR) {
                    ReminderNotifier.scheduleDailyClockAlarm(
                        context = app,
                        requestCode = 6301,
                        targetMinOfDay = (prayerMin + 20) % 1440,
                        title = "أذكار المساء 🌇",
                        body = "أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له — حصّن ليلتك بأذكار المساء 🤍"
                    )
                }
            } else {
                ReminderNotifier.cancelAlarm(app, 6200 + idx)
                if (prayer == PrayerType.FAJR) {
                    ReminderNotifier.cancelAlarm(app, 6300)
                }
                if (prayer == PrayerType.ASR) {
                    ReminderNotifier.cancelAlarm(app, 6301)
                }
            }
        }
        if (p.adhkarRemindersEnabled) {
            listOf(
                Triple(1501, 8 * 60 + 30, "ذكر الصباح • سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"),
                Triple(1502, 13 * 60 + 30, "ذكر الظهر • الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا"),
                Triple(1503, 19 * 60 + 0, "ذكر المساء • اللَّهُمَّ صَلِّ عَلَى نَبِيِّنَا مُحَمَّدٍ")
            ).forEach { (reqId, minOfDay, title) ->
                ReminderNotifier.scheduleDailyClockAlarm(
                    context = app,
                    requestCode = reqId,
                    targetMinOfDay = minOfDay,
                    title = title,
                    body = "دقيقة واحدة تملأ ميزانك بالحسنات — افتح التطبيق وسبّح الآن 🤍"
                )
            }
            ReminderNotifier.scheduleSingleWeeklyReminder(
                context = app,
                requestCode = 1305,
                dayOfWeek = Calendar.FRIDAY,
                hour = 9,
                minute = 0,
                title = "جمعة مباركة 🌿 أكثروا من الصلاة على النبي ﷺ",
                body = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ • لا تنسَ سورة الكهف والدعاء في ساعة الإجابة"
            )
        } else {
            listOf(1501, 1502, 1503, 1305).forEach { ReminderNotifier.cancelAlarm(app, it) }
        }
        if (p.halfHourDhikrEnabled) {
            ReminderNotifier.scheduleHalfHourDhikr(
                app,
                stepIndex = if (resetHalfHourTimer) 0 else -1,
                onlyIfNotScheduled = !resetHalfHourTimer
            )
        } else {
            ReminderNotifier.cancelHalfHourDhikr(app)
        }
        if (p.fastingRemindersEnabled) {
            ReminderNotifier.scheduleBothFastingReminders(app)
        } else {
            ReminderNotifier.cancelBothFastingReminders(app)
        }
    }

    fun setPrayerReminderEnabled(prayerKey: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setPrayerReminderEnabled(prayerKey, enabled)
            scheduleAllExactAdhanAlarms()
            val label = PrayerType.entries.firstOrNull { it.key == prayerKey }?.labelAr ?: "الصلاة"
            _toastMessage.value = if (enabled) {
                "تم تفعيل تذكير صلاة $label (الأذان وقبله بـ ${prefs.value.preAdhanMinutes} د) ✓"
            } else {
                "تم تعطيل تذكير صلاة $label"
            }
        }
    }

    fun setAllPrayerRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setAllPrayerRemindersEnabled(enabled)
            if (enabled) {
                scheduleAllExactAdhanAlarms()
                _toastMessage.value = "أنت فعّلت تذكير كل الصلوات الخمس ✓"
            } else {
                PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, _ ->
                    ReminderNotifier.cancelAlarm(app, 6000 + idx)
                    ReminderNotifier.cancelAlarm(app, 1100 + idx)
                }
                _toastMessage.value = "تم تعطيل تذكير كل الصلوات"
            }
        }
    }

    fun setAutoFajrWakeSettings(enabled: Boolean, minutesBefore: Int) {
        viewModelScope.launch {
            val safeMin = minutesBefore.coerceIn(5, 60)
            repo.prefs.setAutoFajrWakeSettings(enabled, safeMin)
            val fajrMin = schedule.value.timesMinutes[PrayerType.FAJR]
            if (enabled && fajrMin != null) {
                ReminderNotifier.scheduleAutoFajrWakeAlarm(app, fajrMin, safeMin)
                _toastMessage.value = "تم ضبط منبه الفجر قبل الأذان بـ $safeMin دقايق ✓"
            } else {
                ReminderNotifier.cancelAutoFajrWakeAlarm(app)
                _toastMessage.value = "تم إيقاف منبه الفجر التلقائي"
            }
        }
    }

    fun setAutoFajrWakeDuration(durationMinutes: Int) {
        viewModelScope.launch {
            val safe = if (durationMinutes <= 0) 0 else durationMinutes.coerceIn(1, 30)
            com.example.notifications.WakeAlarmService.saveDurationMinutes(app, safe)
            repo.prefs.setAutoFajrWakeDuration(safe)
            _toastMessage.value = if (safe == 0) {
                "المنبه هيفضل يرن لحد ما توقفه بنفسك أو بزرار التوطية ✓"
            } else {
                "تم ضبط مدة رن المنبه على $safe ${if (safe == 1) "دقيقة" else "دقائق"} ✓"
            }
        }
    }

    fun setAutoFajrWakeTone(uriString: String, label: String) {
        viewModelScope.launch {
            val safeUri = uriString.trim().ifBlank { com.example.notifications.WakeAlarmService.TONE_PRESET_ALARM }
            val safeLabel = label.trim().ifBlank { com.example.notifications.WakeAlarmService.DEFAULT_TONE_LABEL }
            com.example.notifications.WakeAlarmService.saveAlarmTone(app, safeUri, safeLabel)
            repo.prefs.setAutoFajrWakeTone(safeUri, safeLabel)
            _toastMessage.value = "تم اختيار نغمة منبه الفجر: $safeLabel ✓"
        }
    }

    fun setAdhkarRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val p = prefs.value
            repo.prefs.setNotificationPrefs(p.prayerNotificationsEnabled, enabled, p.fastingRemindersEnabled)
            if (enabled) {
                scheduleAllExactAdhanAlarms()
                scheduleThreeTimesDhikrReminders()
            } else {
                listOf(1501, 1502, 1503, 6300, 6301, 1305).forEach { ReminderNotifier.cancelAlarm(app, it) }
                PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, _ ->
                    ReminderNotifier.cancelAlarm(app, 6200 + idx)
                }
                _toastMessage.value = "تم إيقاف تذكيرات أذكار الصباح والمساء"
            }
        }
    }

    fun setFastingRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val p = prefs.value
            repo.prefs.setNotificationPrefs(p.prayerNotificationsEnabled, p.adhkarRemindersEnabled, enabled)
            if (enabled) {
                ReminderNotifier.scheduleBothFastingReminders(app)
                _toastMessage.value = "تم تفعيل تذكير صيام الإثنين والخميس (كل أحد وأربعاء ٨:٣٠ م) 🌙"
            } else {
                ReminderNotifier.cancelBothFastingReminders(app)
                _toastMessage.value = "تم إيقاف تذكير صيام الإثنين والخميس"
            }
        }
    }

    fun setGender(gender: String) {
        viewModelScope.launch {
            repo.prefs.setGender(gender)
        }
    }

    fun setHalfHourDhikrEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setHalfHourDhikrEnabled(enabled)
            if (enabled) {
                ReminderNotifier.scheduleHalfHourDhikr(app, 0)
                _toastMessage.value = "تم تفعيل تذكير الصلاة على النبي والذكر كل ٣٠ دقيقة 🤍"
            } else {
                ReminderNotifier.cancelHalfHourDhikr(app)
                _toastMessage.value = "تم إيقاف تذكير كل ٣٠ دقيقة"
            }
        }
    }

    fun setCustomWird(startSurah: Int, pagesCount: Int) {
        viewModelScope.launch {
            val startPage = QuranOfflineStore.firstPageOfSurah(app, startSurah)
            val safePages = pagesCount.coerceIn(1, 40)
            repo.prefs.setCustomWird(startSurah, safePages, startPage)
            val sName = QuranCatalog.allSurahs.firstOrNull { it.number == startSurah }?.nameAr ?: "الفاتحة"
            val endPage = (startPage + safePages - 1).coerceAtMost(604)
            _toastMessage.value = "تم تحديد وردك اليومي: من صفحة $startPage إلى $endPage (بدءاً من سورة $sName) 🤍"
        }
    }

    fun setWirdPagesCount(pagesCount: Int) {
        viewModelScope.launch {
            val p = prefs.value
            val safePages = pagesCount.coerceIn(1, 40)
            repo.prefs.setCustomWird(p.wirdStartSurah, safePages, p.wirdStartPage)
            val endPage = (p.wirdStartPage + safePages - 1).coerceAtMost(604)
            _toastMessage.value = "تم تحديد $safePages صفحات يومياً: من صفحة ${p.wirdStartPage} إلى $endPage 🤍"
        }
    }

    fun resetWirdToFatihah() {
        viewModelScope.launch {
            val safePages = prefs.value.wirdPagesCount.coerceIn(1, 40)
            repo.prefs.setCustomWird(1, safePages, 1)
            val endPage = safePages.coerceAtMost(604)
            _toastMessage.value = "تم ضبط بداية وردك من الفاتحة: صفحة 1 إلى $endPage 🤍"
        }
    }

    fun openWirdReader(startPage: Int, endPage: Int) {
        val safeStart = startPage.coerceIn(1, 604)
        val safeEnd = endPage.coerceIn(safeStart, 604)
        _subScreen.value = SubScreen.WirdReader(safeStart, safeEnd)
    }

    fun openKhatmahJuzReader(roundNumber: Int, juzNumber: Int, startPage: Int, endPage: Int) {
        val safeStart = startPage.coerceIn(1, 604)
        val safeEnd = endPage.coerceIn(safeStart, 604)
        _subScreen.value = SubScreen.WirdReader(
            startPage = safeStart,
            endPage = safeEnd,
            khatmahRound = roundNumber,
            khatmahJuz = juzNumber
        )
    }

    fun openCustomWird() {
        val p = prefs.value
        val startPage = p.wirdStartPage.coerceIn(1, 604)
        val endPage = (startPage + p.wirdPagesCount.coerceIn(1, 40) - 1).coerceAtMost(604)
        openWirdReader(startPage, endPage)
    }

    fun clearActiveCustomWirdMode() {
        _activeCustomWirdMode.value = false
    }

    fun completeWirdWithSavedAyah(saved: WirdPageAyah, pagesReadInWird: Int) {
        viewModelScope.launch {
            val p = prefs.value
            val today = repo.todayKey()
            repo.saveBookmark(saved.surahNumber, saved.surahNameAr, saved.ayah.numberInSurah)
            val nextPage = if (saved.page >= 604) 1 else (saved.page + 1)
            repo.prefs.setWirdStartPage(nextPage, saved.surahNumber)
            repo.prefs.setWirdCompletedDate(today)
            // addKhatmahPages awards +10 XP; add +30 XP more for total +40 XP
            repo.addKhatmahPages(p.khatmahTargetDays, p.khatmahPagesRead, pagesReadInWird.coerceAtLeast(1))
            repo.prefs.addXp(30)
            _activeCustomWirdMode.value = false
            audio.playGentleChime()
            _toastMessage.value = "تقبل الله! أتممت وردك اليومي (+٤٠ نقطة) وتم حفظ علامة الوقف لليوم القادم ✓"
        }
    }

    fun completeTodayCustomWird() {
        viewModelScope.launch {
            val p = prefs.value
            val today = repo.todayKey()
            repo.addKhatmahPages(p.khatmahTargetDays, p.khatmahPagesRead, p.wirdPagesCount)
            repo.prefs.setWirdCompletedDate(today)
            _activeCustomWirdMode.value = false
            audio.playGentleChime()
            _toastMessage.value = "تقبل الله! أتممت وردك اليومي (${p.wirdPagesCount} صفحات) ✓"
        }
    }

    fun cfg(key: String, fallback: String): String =
        configMap.value[key]?.takeIf { it.isNotBlank() } ?: fallback

    fun whatsappUrl(): String =
        cfg("whatsapp_url", SohbaDatabase.DEFAULT_WHATSAPP_URL)

    fun openWhatsAppGroup(context: Context) {
        val url = whatsappUrl()
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            _toastMessage.value = "تعذر فتح الرابط — يمكنك نسخه ومشاركته"
        }
    }

    fun shareApp(context: Context) {
        com.example.util.ShareHelper.shareApp(context, whatsappUrl())
    }

    private var lastHydratedXpUid: String? = null
    private val answeredPrefs by lazy {
        app.getSharedPreferences("sohba_answered_questions", Context.MODE_PRIVATE)
    }

    fun awardBonusXp(delta: Int, toastMessage: String? = null) {
        if (delta == 0) return
        viewModelScope.launch {
            repo.prefs.addXp(delta)
            if (!toastMessage.isNullOrBlank()) {
                _toastMessage.value = toastMessage
            }
        }
    }

    fun isQuestionRewarded(key: String): Boolean {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        return answeredPrefs.getBoolean("${uid}_$key", false)
    }

    fun isCloudTaskDoneToday(taskId: String): Boolean {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        return answeredPrefs.getBoolean("${uid}_${repo.todayKey()}_cloud_task_$taskId", false)
    }

    fun markCloudTaskDoneToday(taskId: String, xpReward: Int): Boolean {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val key = "${uid}_${repo.todayKey()}_cloud_task_$taskId"
        if (answeredPrefs.getBoolean(key, false)) return false
        answeredPrefs.edit().putBoolean(key, true).apply()
        awardBonusXp(xpReward.coerceAtLeast(5))
        return true
    }

    fun getCloudDhikrCountToday(dhikrId: Int): Int {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        return answeredPrefs.getInt("${uid}_${repo.todayKey()}_cloud_dhikr_count_$dhikrId", 0)
    }

    fun recordCloudDhikrTap(dhikrId: Int, targetCount: Int): Int {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val safeTarget = targetCount.coerceAtLeast(1)
        val today = repo.todayKey()
        val countKey = "${uid}_${today}_cloud_dhikr_count_$dhikrId"
        val rewardedKey = "${uid}_${today}_cloud_dhikr_rewarded_$dhikrId"
        val current = answeredPrefs.getInt(countKey, 0)
        if (current >= safeTarget) return safeTarget
        val next = (current + 1).coerceAtMost(safeTarget)
        val editor = answeredPrefs.edit().putInt(countKey, next)
        if (next == safeTarget && !answeredPrefs.getBoolean(rewardedKey, false)) {
            editor.putBoolean(rewardedKey, true)
            editor.apply()
            awardBonusXp(5)
            _toastMessage.value = "أحسنت! أتممت الذكر (+٥ نقاط) 🤍"
        } else {
            editor.apply()
            if (next == safeTarget) {
                _toastMessage.value = "أحسنت! أتممت الذكر 🤍"
            }
        }
        return next
    }

    fun resetCloudDhikrCategoryToday(dhikrIds: List<Int>) {
        if (dhikrIds.isEmpty()) return
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val today = repo.todayKey()
        val editor = answeredPrefs.edit()
        dhikrIds.forEach { id ->
            editor.putInt("${uid}_${today}_cloud_dhikr_count_$id", 0)
        }
        editor.apply()
    }

    fun getSavedCloudPostAnswer(key: String): Int {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        return answeredPrefs.getInt("${uid}_post_answer_$key", -1)
    }

    fun saveCloudPostAnswer(key: String, idx: Int) {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        answeredPrefs.edit().putInt("${uid}_post_answer_$key", idx).apply()
    }

    fun recordQuestionAnswerXp(
        key: String,
        selectedIndex: Int,
        correctIndex: Int,
        xpReward: Int = 15,
        correctToast: String = "أحسنت! إجابة صحيحة (+$xpReward نقطة) 🤍",
        wrongToast: String = "حاول في السؤال القادم — راجع الشرح لتثبيت المعلومة"
    ) {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val prefKey = "${uid}_$key"
        val alreadyRewarded = answeredPrefs.getBoolean(prefKey, false)
        if (selectedIndex == correctIndex) {
            if (!alreadyRewarded) {
                answeredPrefs.edit().putBoolean(prefKey, true).apply()
                viewModelScope.launch {
                    repo.prefs.addXp(xpReward)
                    audio.playGentleChime()
                }
                _toastMessage.value = correctToast
            } else {
                _toastMessage.value = "أحسنت! إجابة صحيحة ✓"
            }
        } else {
            _toastMessage.value = wrongToast
        }
    }

    private fun awardQuranListenXpIfFirstToday(surahNumber: Int) {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val today = repo.todayKey()
        val key = "${uid}_quran_listen_${today}_$surahNumber"
        if (!answeredPrefs.getBoolean(key, false)) {
            answeredPrefs.edit().putBoolean(key, true).apply()
            viewModelScope.launch {
                repo.prefs.addXp(5)
            }
        }
    }

    fun syncCloudAccountProfile(
        uid: String,
        profile: com.example.data.cloud.CloudUserProfile,
        allowXpOverwrite: Boolean = false
    ) {
        viewModelScope.launch {
            val targetXp = when {
                allowXpOverwrite -> {
                    lastHydratedXpUid = uid
                    profile.xp
                }
                lastHydratedXpUid != uid -> {
                    lastHydratedXpUid = uid
                    if (prefs.value.activeUid == uid) maxOf(prefs.value.totalXp, profile.xp)
                    else profile.xp
                }
                else -> maxOf(prefs.value.totalXp, profile.xp)
            }
            repo.prefs.syncAccountProfile(
                uid = uid,
                name = profile.displayName,
                phonePrefix4 = CloudConstants.extractFirstFourDigits(profile.fullPhone),
                gender = profile.gender,
                avatarIndex = prefs.value.avatarIndex,
                xp = targetXp,
                streakDays = maxOf(prefs.value.streakDays, profile.streakDays)
            )
        }
    }

    fun prepareLocalAccountForUid(
        uid: String,
        cloudRepo: com.example.data.cloud.CloudRepository
    ) {
        viewModelScope.launch {
            val actualPrefs = repo.prefs.state.first()
            if (actualPrefs.activeUid != uid) {
                _syncedLocalUid.value = null
                lastHydratedXpUid = null
                repo.clearAllPrayerLogs()
                repo.clearAllQuizAttempts()
                repo.prefs.clearForNewAccount(uid)
                val cloudProfile = runCatching { cloudRepo.fetchUserProfileOnce(uid) }.getOrNull()
                if (cloudProfile != null && cloudProfile.profileCompleted) {
                    repo.prefs.syncAccountProfile(
                        uid = uid,
                        name = cloudProfile.displayName,
                        phonePrefix4 = CloudConstants.extractFirstFourDigits(cloudProfile.fullPhone),
                        gender = cloudProfile.gender,
                        avatarIndex = 0,
                        xp = cloudProfile.xp,
                        streakDays = cloudProfile.streakDays
                    )
                    lastHydratedXpUid = uid
                }
                val prayedToday = runCatching {
                    cloudRepo.fetchTodayPrayedKeysForUser(uid, repo.todayKey())
                }.getOrDefault(emptyList())
                if (prayedToday.isNotEmpty()) {
                    repo.restoreTodayPrayedKeys(prayedToday)
                }
            }
            _syncedLocalUid.value = uid
        }
    }

    fun clearLocalAccountIfDifferentUid(uid: String) {
        viewModelScope.launch {
            val actualPrefs = repo.prefs.state.first()
            if (actualPrefs.activeUid != uid) {
                _syncedLocalUid.value = null
                repo.clearAllPrayerLogs()
                repo.clearAllQuizAttempts()
                repo.prefs.clearForNewAccount(uid)
            }
            _syncedLocalUid.value = uid
        }
    }

    fun completeLogin(name: String, phoneOrEmail: String, cityId: String, avatarIndex: Int) {
        viewModelScope.launch {
            repo.prefs.completeLogin(name, phoneOrEmail, cityId, avatarIndex)
            _currentTab.value = MainTab.PRAYERS
        }
    }

    fun logout() {
        viewModelScope.launch {
            _syncedLocalUid.value = null
            repo.clearAllPrayerLogs()
            repo.clearAllQuizAttempts()
            com.example.data.cloud.CloudAuthHelper.signOutCloud(app)
            repo.prefs.logout()
            _subScreen.value = SubScreen.None
        }
    }

    fun dismissWelcome() {
        viewModelScope.launch { repo.prefs.dismissWelcome() }
    }

    fun verifyAndOpenAdmin(adminName: String, password: String): Boolean {
        val level = AdminAuthHelper.resolveAccessLevel(password)
        if (level == AdminAccessLevel.NONE) return false
        val cleanName = adminName.trim().ifBlank {
            if (level == AdminAccessLevel.SUPER_ADMIN) "الإدارة" else "مشرف المحتوى"
        }
        _adminAccessLevel.value = level
        viewModelScope.launch {
            repo.prefs.setActiveAdminName(cleanName)
        }
        _subScreen.value = SubScreen.Admin
        _toastMessage.value = "مرحباً بك يا $cleanName"
        return true
    }

    fun selectTab(tab: MainTab) {
        _subScreen.value = SubScreen.None
        val prev = _currentTab.value
        if (prev != tab) {
            if (tabHistory.lastOrNull() != prev) {
                tabHistory.addLast(prev)
                while (tabHistory.size > 20) tabHistory.removeFirst()
            }
            _currentTab.value = tab
            _canNavigateBackTab.value = tabHistory.isNotEmpty() || tab != MainTab.PRAYERS
        }
    }

    fun navigateBack(): Boolean {
        if (_subScreen.value != SubScreen.None) {
            _subScreen.value = SubScreen.None
            return true
        }
        if (tabHistory.isNotEmpty()) {
            val prev = tabHistory.removeLast()
            _currentTab.value = prev
            _canNavigateBackTab.value = tabHistory.isNotEmpty() || prev != MainTab.PRAYERS
            return true
        }
        if (_currentTab.value != MainTab.PRAYERS) {
            _currentTab.value = MainTab.PRAYERS
            _canNavigateBackTab.value = false
            return true
        }
        return false
    }

    fun openAdhkarWithMode(mode: Int) {
        _requestedAdhkarMode.value = mode
        selectTab(MainTab.ADHKAR)
    }

    fun consumeRequestedAdhkarMode() { _requestedAdhkarMode.value = null }

    fun openDailyProgramTab(dailyTabIndex: Int) {
        _requestedDailyTab.value = dailyTabIndex
        _requestedAdhkarMode.value = 0
        selectTab(MainTab.ADHKAR)
    }

    fun consumeRequestedDailyTab() { _requestedDailyTab.value = null }

    fun openSohbaSection(section: Int) {
        _requestedSohbaSection.value = section.coerceIn(0, 2)
        selectTab(MainTab.SOHBA)
    }

    fun consumeRequestedSohbaSection() { _requestedSohbaSection.value = null }

    fun openQuranAt(surahNumber: Int, ayahNumber: Int) {
        _requestedQuranTarget.value = surahNumber to ayahNumber
        selectTab(MainTab.QURAN)
    }

    fun consumeRequestedQuranTarget() { _requestedQuranTarget.value = null }

    fun logPrayerByKey(prayerKey: String) {
        val type = PrayerType.entries.firstOrNull { it.key == prayerKey && it.isTrackable } ?: return
        logPrayer(type, PrayerStatus.ON_TIME)
    }

    fun openQibla() { _subScreen.value = SubScreen.Qibla }
    fun openPrayerReminders() { _subScreen.value = SubScreen.PrayerReminders }
    fun closeSubScreen() { _subScreen.value = SubScreen.None }

    fun consumeToast() { _toastMessage.value = null }
    fun showToast(msg: String) { _toastMessage.value = msg }

    fun currentCoordinates(): Pair<Double, Double> {
        val p = prefs.value
        val city = CityPresets.firstOrNull { it.id == p.cityId } ?: CityPresets.first()
        return if (p.useGps) p.gpsLat to p.gpsLon else city.lat to city.lon
    }

    fun currentLocationLabel(): String {
        val p = prefs.value
        if (p.useGps && p.gpsLabel.isNotBlank()) return p.gpsLabel
        val city = CityPresets.firstOrNull { it.id == p.cityId } ?: CityPresets.first()
        return "${city.nameAr}، ${city.countryAr}"
    }

    fun logPrayer(prayer: PrayerType, status: PrayerStatus) {
        viewModelScope.launch {
            val old = todayPrayers.value.firstOrNull { it.prayerKey == prayer.key }
                ?.let { PrayerStatus.fromKey(it.statusKey) } ?: PrayerStatus.PENDING
            repo.logPrayer(prayer, status, old)
            val msg = when (status) {
                PrayerStatus.IN_MOSQUE -> "تقبل الله! +25 نقطة لصلاة ${prayer.labelAr} جماعة"
                PrayerStatus.ON_TIME -> "بارك الله فيك! +15 نقطة لصلاة ${prayer.labelAr}"
                PrayerStatus.MISSED -> "عوضك الله خيراً — حافظ على الصلاة القادمة"
                PrayerStatus.PENDING -> "تم إلغاء التسجيل"
            }
            _toastMessage.value = msg
        }
    }

    fun toggleDailyTask(task: DailyTaskEntity) {
        viewModelScope.launch {
            repo.toggleDailyTask(task)
            _toastMessage.value = if (!task.completed) "بارك الله في همتك! +${task.xpReward} نقطة 🤍" else "تم تحديث المهمة"
        }
    }

    fun incrementDhikr(item: AdhkarItemEntity) {
        viewModelScope.launch {
            val completedNow = repo.incrementDhikr(item)
            if (completedNow) {
                audio.playGentleChime()
                _toastMessage.value = "أتممت الذكر! +10 نقاط 🤍"
            }
        }
    }

    fun resetAdhkarCategory(categoryKey: String) {
        viewModelScope.launch {
            repo.resetAdhkarCategory(categoryKey)
            _toastMessage.value = "تم تصفير عدّاد القسم"
        }
    }

    fun addTasbihFormula(text: String, target: Int) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repo.addTasbihFormula(text, target)
            _toastMessage.value = "تمت إضافة صيغة التسبيح"
        }
    }

    fun recordTasbihTap(formula: TasbihFormulaEntity, sessionCount: Int, target: Int) {
        viewModelScope.launch {
            repo.incrementTasbih(formula.id)
            if (sessionCount > 0 && (sessionCount % 33 == 0 || sessionCount == target)) {
                repo.prefs.addXp(5)
                if (prefs.value.tasbihSoundEnabled) audio.playGentleChime()
            }
        }
    }

    fun toggleMemorizedVerse(surahNumber: Int, ayahNumber: Int, memorized: Boolean) {
        viewModelScope.launch {
            repo.toggleMemorizedVerse(surahNumber, ayahNumber, memorized)
            _toastMessage.value = if (memorized) "أُزيل التظليل من الآية" else "حُفظت الآية في المحفوظات (+5 نقاط)"
        }
    }

    fun saveBookmark(surahNumber: Int, surahName: String, ayahNumber: Int) {
        viewModelScope.launch {
            repo.saveBookmark(surahNumber, surahName, ayahNumber)
            _toastMessage.value = "تم حفظ العلامة المرجعية عند سورة $surahName"
        }
    }

    fun addKhatmahPages(pages: Int) {
        viewModelScope.launch {
            val p = prefs.value
            repo.addKhatmahPages(p.khatmahTargetDays, p.khatmahPagesRead, pages)
            _toastMessage.value = "بارك الله في وردك! تمت إضافة $pages صفحات (+10 نقاط)"
        }
    }

    fun setKhatmahTargetDays(days: Int) {
        viewModelScope.launch {
            val p = prefs.value
            repo.prefs.updateKhatmah(days, p.khatmahPagesRead)
        }
    }

    fun createCircle(name: String, desc: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val code = repo.createCircle(name, desc)
            _toastMessage.value = "تم إنشاء المجموعة بكود الدعوة: $code"
        }
    }

    fun sendNudge(member: SohbaMemberEntity, customMessage: String) {
        val defaultText = cfg("default_nudge_text", "يلا قوم نصلي يا بطل، الصلاة خير! 🤍")
        val message = customMessage.ifBlank { defaultText }
        viewModelScope.launch {
            repo.sendNudge(prefs.value.userName, member.name, message)
            ReminderNotifier.showNotification(
                app,
                ReminderNotifier.CHANNEL_SOHBA,
                2000 + member.id,
                "نكزة صحبة إلى ${member.name}",
                message
            )
            _toastMessage.value = "أُرسلت نكزة التشجيع إلى ${member.name} (+5 نقاط)"
        }
    }

    fun cheerMember(member: SohbaMemberEntity) {
        viewModelScope.launch {
            repo.cheerMember(member.id)
            _toastMessage.value = "أرسلت 🤍 تشجيع لـ ${member.name}"
        }
    }

    fun cycleJuzStatus(item: KhatmahJuzEntity) {
        viewModelScope.launch {
            val next = when (item.status) {
                "available" -> "reserved"
                "reserved" -> "completed"
                else -> "available"
            }
            repo.updateJuz(item, next, prefs.value.userName)
            val label = when (next) {
                "reserved" -> "تم حجز الجزء ${item.juzNumber} باسمك"
                "completed" -> "ما شاء الله! أتممت الجزء ${item.juzNumber} (+40 نقطة)"
                else -> "أصبح الجزء ${item.juzNumber} متاحاً"
            }
            _toastMessage.value = label
        }
    }

    fun resetKhatmahJuz() {
        viewModelScope.launch {
            repo.resetKhatmahJuz()
            _toastMessage.value = "بدأت ختمة جماعية جديدة"
        }
    }

    fun quizKeyFor(quiz: QuizEntity, cloudId: String? = null): String =
        if (!cloudId.isNullOrBlank()) "cloud_${cloudId.trim()}" else "local_${quiz.id}"

    fun hasCompletedQuiz(quizKey: String): Boolean {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        return answeredPrefs.getBoolean("${uid}_quiz_done_$quizKey", false)
    }

    fun getCompletedQuizResult(quizKey: String): Triple<Int, Int, Int>? {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        if (!answeredPrefs.getBoolean("${uid}_quiz_done_$quizKey", false)) return null
        val s = answeredPrefs.getInt("${uid}_quiz_score_$quizKey", 0)
        val t = answeredPrefs.getInt("${uid}_quiz_total_$quizKey", 0)
        val xp = answeredPrefs.getInt("${uid}_quiz_xp_$quizKey", 0)
        return Triple(s, t, xp)
    }

    /**
     * Hydrates server-side immutable quiz attempts into local per-uid locks so reinstalling
     * the app or switching devices still enforces one attempt per account.
     */
    fun hydrateCompletedQuizzesFromCloud(
        uid: String,
        attempts: List<com.example.data.cloud.CloudQuizAttempt>
    ) {
        if (uid.isBlank() || attempts.isEmpty()) return
        val editor = answeredPrefs.edit()
        var changed = false
        attempts.forEach { a ->
            val key = a.quizKey.trim()
            if (key.isEmpty()) return@forEach
            val doneKey = "${uid}_quiz_done_$key"
            if (!answeredPrefs.getBoolean(doneKey, false)) {
                editor.putBoolean(doneKey, true)
                    .putInt("${uid}_quiz_score_$key", a.score)
                    .putInt("${uid}_quiz_total_$key", a.total)
                    .putInt("${uid}_quiz_xp_$key", a.earnedXp)
                changed = true
            }
        }
        if (changed) {
            editor.apply()
            _quizAttemptsTick.value += 1
        }
    }

    data class LocalQuizAttemptBackfill(
        val quizKey: String,
        val quizTitle: String,
        val categoryLabel: String,
        val score: Int,
        val total: Int,
        val earnedXp: Int,
        val isGlobalQuiz: Boolean
    )

    fun getLocalCompletedQuizzesForBackfill(
        uid: String,
        cloudQuizzes: List<com.example.data.cloud.CloudGlobalQuizItem>,
        alreadyInCloudKeys: Set<String>
    ): List<LocalQuizAttemptBackfill> {
        if (uid.isBlank()) return emptyList()
        val result = mutableListOf<LocalQuizAttemptBackfill>()
        val seenKeys = mutableSetOf<String>()

        fun consider(
            quizKey: String,
            quizTitle: String,
            categoryLabel: String,
            isGlobalQuiz: Boolean
        ) {
            if (quizKey in alreadyInCloudKeys || !seenKeys.add(quizKey)) return
            val doneKey = "${uid}_quiz_done_$quizKey"
            if (!answeredPrefs.getBoolean(doneKey, false)) return
            val score = answeredPrefs.getInt("${uid}_quiz_score_$quizKey", 0)
            val total = answeredPrefs.getInt("${uid}_quiz_total_$quizKey", 0).coerceAtLeast(1)
            val xp = answeredPrefs.getInt("${uid}_quiz_xp_$quizKey", 0).coerceIn(0, 5000)
            result += LocalQuizAttemptBackfill(
                quizKey = quizKey,
                quizTitle = quizTitle.ifBlank { "مسابقة" },
                categoryLabel = categoryLabel,
                score = score.coerceIn(0, total),
                total = total,
                earnedXp = xp,
                isGlobalQuiz = isGlobalQuiz
            )
        }

        cloudQuizzes.forEach { item ->
            consider(
                quizKey = quizKeyFor(item.quiz, item.cloudId),
                quizTitle = item.quiz.title,
                categoryLabel = item.quiz.categoryLabel,
                isGlobalQuiz = true
            )
        }

        quizzes.value.forEach { localQuiz ->
            consider(
                quizKey = quizKeyFor(localQuiz),
                quizTitle = localQuiz.title,
                categoryLabel = localQuiz.categoryLabel,
                isGlobalQuiz = localQuiz.id < 0
            )
        }

        // Also cover any legacy local Room QuizAttemptEntity not yet keyed in answeredPrefs
        quizAttempts.value.forEach { attempt ->
            val key = if (attempt.quizId < 0) "cloud_legacy_${-attempt.quizId}" else "local_${attempt.quizId}"
            if (key in alreadyInCloudKeys || !seenKeys.add(key)) return@forEach
            val total = attempt.total.coerceAtLeast(1)
            result += LocalQuizAttemptBackfill(
                quizKey = key,
                quizTitle = attempt.quizTitle.ifBlank { "مسابقة" },
                categoryLabel = "",
                score = attempt.score.coerceIn(0, total),
                total = total,
                earnedXp = attempt.earnedXp.coerceIn(0, 5000),
                isGlobalQuiz = attempt.quizId < 0
            )
        }

        return result
    }

    fun startQuiz(quiz: QuizEntity) {
        val key = quizKeyFor(quiz)
        if (hasCompletedQuiz(key)) {
            _toastMessage.value = "لقد أكملت هذه المسابقة من قبل — لكل حساب محاولة واحدة فقط ✓"
            return
        }
        viewModelScope.launch {
            val questions = repo.getQuizQuestions(quiz.id)
            if (questions.isEmpty()) {
                _toastMessage.value = "لا توجد أسئلة في هذه المسابقة حالياً"
            } else {
                _subScreen.value = SubScreen.QuizPlay(quiz, questions, key)
            }
        }
    }

    fun startCloudQuiz(quiz: QuizEntity, questions: List<QuizQuestionEntity>, cloudId: String? = null) {
        val key = quizKeyFor(quiz, cloudId)
        if (hasCompletedQuiz(key)) {
            _toastMessage.value = "لقد أكملت هذه المسابقة من قبل — لكل حساب محاولة واحدة فقط ✓"
            return
        }
        if (questions.isEmpty()) {
            _toastMessage.value = "لا توجد أسئلة في هذه المسابقة حالياً"
        } else {
            _subScreen.value = SubScreen.QuizPlay(quiz, questions, key)
        }
    }

    fun finishQuiz(
        quiz: QuizEntity,
        score: Int,
        total: Int,
        quizKey: String = quizKeyFor(quiz),
        onEarned: (Int) -> Unit
    ) {
        val uid = prefs.value.activeUid.ifBlank { "local" }
        val doneKey = "${uid}_quiz_done_$quizKey"
        if (answeredPrefs.getBoolean(doneKey, false)) {
            _toastMessage.value = "لقد أكملت هذه المسابقة من قبل — لكل حساب محاولة واحدة فقط ✓"
            onEarned(0)
            return
        }
        val expectedEarned = ((score.toFloat() / total.coerceAtLeast(1)) * quiz.rewardXp).toInt()
        answeredPrefs.edit()
            .putBoolean(doneKey, true)
            .putInt("${uid}_quiz_score_$quizKey", score)
            .putInt("${uid}_quiz_total_$quizKey", total)
            .putInt("${uid}_quiz_xp_$quizKey", expectedEarned)
            .apply()
        _quizAttemptsTick.value += 1
        viewModelScope.launch {
            val earned = repo.saveQuizAttempt(quiz, score, total)
            onEarned(earned)
        }
    }

    fun toggleChallengeDay(day: ChallengeDayEntity) {
        viewModelScope.launch {
            repo.toggleChallengeDay(day)
            _toastMessage.value = if (!day.completed) "أحسنت! أتممت ${day.title} (+20 نقطة)" else "تم تحديث التحدي"
        }
    }

    fun previewAdhan(muadhin: MuadhinInfo) {
        audio.playRawResource(
            key = "adhan_${muadhin.id}",
            rawResId = AdhanAudioResolver.rawResFor(muadhin.id),
            title = "أذان: ${muadhin.nameAr}"
        )
    }

    fun toggleRecitation(reciter: ReciterInfo, surah: SurahMeta) {
        val code = surah.number.toString().padStart(3, '0')
        val url = "${reciter.serverBaseUrl}$code.mp3"
        val fallback = reciter.fallbackUrlProvider?.invoke(surah.number)
        audio.playStream(
            key = "quran_${reciter.id}_$code",
            url = url,
            title = "سورة ${surah.nameAr} • ${reciter.nameAr}",
            fallbackUrl = fallback
        )
        awardQuranListenXpIfFirstToday(surah.number)
    }

    fun speakDhikr(text: String) {
        audio.speakArabic(text)
    }

    fun scheduleNextPrayerNotification() {
        val sched = schedule.value
        val preMin = prefs.value.preAdhanMinutes
        val next = sched.nextPrayer
        val delaySec = (sched.secondsUntilNext - preMin * 60).coerceAtLeast(10)
        val triggerMs = System.currentTimeMillis() + delaySec * 1000L
        ReminderNotifier.schedulePrayerReminder(
            app,
            1001,
            triggerMs,
            "اقترب وقت صلاة ${next.labelAr}",
            "متبقي $preMin دقائق على أذان ${next.labelAr} — استعد للصلاة في الجماعة"
        )
        scheduleAllExactAdhanAlarms()
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_PRAYER,
            1002,
            "تم تفعيل الأذان التلقائي والتذكير بصلاة ${next.labelAr}",
            "سيؤذن تلقائياً في وقت كل صلاة ويذكّرك قبلها بـ $preMin دقائق إن شاء الله"
        )
        _toastMessage.value = "تم تفعيل الأذان التلقائي والتذكير لصلاة ${next.labelAr} 🕌"
    }

    fun todayKey(): String = repo.todayKey()

    fun dismissNotifPrompt() {
        viewModelScope.launch { repo.prefs.setNotifPromptDismissed(true) }
    }

    fun scheduleSpecificReminder(
        requestCode: Int,
        delayMinutes: Long,
        title: String,
        body: String,
        toastMessage: String
    ) {
        val triggerMs = System.currentTimeMillis() + (delayMinutes.coerceAtLeast(1L) * 60_000L)
        ReminderNotifier.schedulePrayerReminder(app, requestCode, triggerMs, title, body)
        _toastMessage.value = toastMessage
    }

    fun scheduleAllPrePrayerReminders() {
        val preMin = prefs.value.preAdhanMinutes
        val scheduledCount = PrayerType.entries.count { it.isTrackable && prefs.value.isPrayerReminderEnabled(it.key) }
        scheduleAllExactAdhanAlarms()
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_PRAYER,
            1199,
            "تم تفعيل الأذان والتذكير للصلوات الخمس",
            "سيؤذن تلقائياً في وقت كل صلاة ويذكّرك قبلها بـ $preMin دقائق ($scheduledCount صلوات مجدولة)"
        )
        _toastMessage.value = "تم تفعيل الأذان التلقائي والتذكير قبل كل صلاة بـ $preMin دقائق"
    }

    fun scheduleMonThuFastingReminder() {
        ReminderNotifier.scheduleBothFastingReminders(app)
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_SOHBA,
            1302,
            "تم تفعيل تذكير صيام الإثنين والخميس",
            "سيصلك تذكير كل ليلة أحد وأربعاء الساعة ٨:٣٠ مساءً إن شاء الله 🌙"
        )
        _toastMessage.value = "تم تفعيل تذكير صيام الإثنين والخميس (ليلة الأحد والأربعاء ٨:٣٠ م)"
    }

    fun scheduleFridaySalawatReminder() {
        ReminderNotifier.scheduleSingleWeeklyReminder(
            context = app,
            requestCode = 1305,
            dayOfWeek = Calendar.FRIDAY,
            hour = 9,
            minute = 0,
            title = "جمعة مباركة 🌿 أكثروا من الصلاة على النبي ﷺ",
            body = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ • لا تنسَ سورة الكهف والدعاء في ساعة الإجابة"
        )
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_SOHBA,
            1306,
            "تم تفعيل تذكير يوم الجمعة",
            "سنذكّرك كل جمعة الساعة ٩:٠٠ صباحاً بالإكثار من الصلاة على النبي ﷺ وسورة الكهف"
        )
        _toastMessage.value = "تم جدولة تذكير الصلاة على النبي يوم الجمعة"
    }

    fun scheduleFajrWakeupAlarm(minutesBefore: Int) {
        val safeMin = minutesBefore.coerceIn(5, 60)
        val p = prefs.value
        val sched = ReminderNotifier.computePrayerSchedule(p, dayOffset = 0)
        val fajrMin = sched.timesMinutes[PrayerType.FAJR] ?: (4 * 60 + 45)
        viewModelScope.launch {
            repo.prefs.setAutoFajrWakeSettings(true, safeMin)
        }
        ReminderNotifier.scheduleAutoFajrWakeAlarm(app, fajrMin, safeMin)
        _toastMessage.value = "تم ضبط منبه الفجر قبل الأذان بـ $safeMin دقيقة ✓"
    }

    fun scheduleThreeTimesDhikrReminders() {
        val slots = listOf(
            Triple(1501, 8 to 30, "ذكر الصباح • سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"),
            Triple(1502, 13 to 30, "ذكر الظهر • الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا"),
            Triple(1503, 19 to 0, "ذكر المساء • اللَّهُمَّ صَلِّ عَلَى نَبِيِّنَا مُحَمَّدٍ")
        )
        slots.forEach { (id, hm, title) ->
            ReminderNotifier.scheduleDailyClockAlarm(
                context = app,
                requestCode = id,
                targetMinOfDay = hm.first * 60 + hm.second,
                title = title,
                body = "دقيقة واحدة تملأ ميزانك بالحسنات — افتح التطبيق وسبّح الآن 🤍"
            )
        }
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_SOHBA,
            1510,
            "تم تفعيل تذكيرات الذكر ٣ مرات يومياً",
            "صباحاً ٨:٣٠ • ظهراً ١:٣٠ • مساءً ٧:٠٠ بإذن الله (تتكرر يومياً تلقائياً)"
        )
        _toastMessage.value = "تم تفعيل تذكير الأذكار ٣ مرات يومياً"
    }

    fun markBaqarahLastTwoRead() {
        viewModelScope.launch {
            val today = repo.todayKey()
            if (prefs.value.baqarahLastTwoReadDate != today) {
                repo.prefs.setBaqarahLastTwoReadDate(today)
                repo.prefs.addXp(15)
                audio.playGentleChime()
                _toastMessage.value = "بارك الله فيك! كفتاك من كل سوء الليلة (+15 نقطة) 🤍"
            } else {
                _toastMessage.value = "أتممت قراءة آخر آيتين من سورة البقرة اليوم ✓"
            }
        }
    }

    fun playBaqarahAudio() {
        val reciter = SeedData.reciters.firstOrNull { it.id == prefs.value.selectedReciterId } ?: SeedData.reciters.first()
        val url = "${reciter.serverBaseUrl}002.mp3"
        val fallback = reciter.fallbackUrlProvider?.invoke(2)
        audio.playStream("quran_${reciter.id}_002", url, "سورة البقرة • ${reciter.nameAr}", fallback)
        awardQuranListenXpIfFirstToday(2)
    }

    fun incrementFridaySalawat() {
        viewModelScope.launch {
            repo.prefs.incrementFridaySalawat()
            val next = prefs.value.fridaySalawatCount + 1
            if (next % 10 == 0) {
                repo.prefs.addXp(10)
                if (prefs.value.tasbihSoundEnabled) audio.playGentleChime()
            }
        }
    }

    fun resetFridaySalawat() {
        viewModelScope.launch {
            repo.prefs.resetFridaySalawat()
            _toastMessage.value = "تم تصفير عداد الصلاة على النبي ﷺ"
        }
    }

    fun answerDailyPost(post: DailyProgramPostEntity, selectedIndex: Int) {
        viewModelScope.launch {
            val correct = repo.answerDailyPost(post, selectedIndex)
            if (correct) {
                audio.playGentleChime()
                _toastMessage.value = "إجابة صحيحة ما شاء الله! +15 نقطة 🤍"
            } else {
                _toastMessage.value = "حاول في السؤال القادم — راجع الشرح لتثبيت المعلومة"
            }
        }
    }

    fun toggleDailyPostCompleted(post: DailyProgramPostEntity) {
        viewModelScope.launch {
            repo.toggleDailyPostCompleted(post)
            _toastMessage.value = if (!post.isCompleted) "بارك الله فيك! +10 نقاط 🤍" else "تم تحديث الحالة"
        }
    }

    fun tapDhikr3x(post: DailyProgramPostEntity) {
        viewModelScope.launch {
            val doneNow = repo.tapDhikr3x(post)
            if (doneNow) {
                audio.playGentleChime()
                _toastMessage.value = "تقبل الله! أتممت ${post.title} (+10 نقاط) 🤍"
            }
        }
    }

    fun resetDhikr3x(post: DailyProgramPostEntity) {
        viewModelScope.launch { repo.resetDhikr3x(post) }
    }

    private fun currentPublicLabel(): String {
        val p = prefs.value
        return CloudConstants.publicLabelFor(p.gender, p.userName, p.userPhoneOrEmail)
    }

    fun checkInFajrAwake() {
        viewModelScope.launch {
            val name = currentPublicLabel()
            val today = repo.todayKey()
            repo.prefs.setFajrCheckin(today, "awake")
            val existing = fajrWakeups.value.firstOrNull { it.personName == name }
            if (existing == null) {
                repo.addFajrWakeupEntry(name, 20, isAwakeNow = true, prayedFajr = false, wantsWakeup = false)
            } else if (!existing.isAwakeNow) {
                repo.toggleFajrAwake(existing)
            }
            _toastMessage.value = "الحمد لله إنك صاحي! سُجل حضورك في نداء الفجر 🤍"
        }
    }

    fun checkInFajrPrayed() {
        viewModelScope.launch {
            val name = currentPublicLabel()
            val today = repo.todayKey()
            repo.prefs.setFajrCheckin(today, "prayed")
            val existing = fajrWakeups.value.firstOrNull { it.personName == name }
            if (existing == null) {
                repo.addFajrWakeupEntry(name, 20, isAwakeNow = true, prayedFajr = true, wantsWakeup = false)
            } else if (!existing.prayedFajr) {
                repo.toggleFajrPrayed(existing)
            }
            audio.playGentleChime()
            _toastMessage.value = "تقبل الله صلاة الفجر! أنت في ذمة الله اليوم (+15 نقطة) 🤍"
        }
    }

    fun addFajrWakeupRequest(name: String, minutesBefore: Int) {
        val p = prefs.value
        val publicSafeName = if (p.gender == "female") {
            CloudConstants.publicLabelFor("female", "", p.userPhoneOrEmail)
        } else {
            name.trim().ifBlank { p.userName.ifBlank { "عضو الصحبة" } }
        }
        viewModelScope.launch {
            repo.addFajrWakeupEntry(publicSafeName, minutesBefore, isAwakeNow = false, prayedFajr = false, wantsWakeup = true)
            scheduleFajrWakeupAlarm(minutesBefore)
            _toastMessage.value = "تم تسجيل طلب إيقاظ الفجر قبل الأذان بـ $minutesBefore دقيقة"
        }
    }

    fun toggleFajrEntryAwake(entry: FajrWakeupEntity) {
        viewModelScope.launch { repo.toggleFajrAwake(entry) }
    }

    fun toggleFajrEntryPrayed(entry: FajrWakeupEntity) {
        viewModelScope.launch { repo.toggleFajrPrayed(entry) }
    }

    fun sendFajrWakeupNudge(entry: FajrWakeupEntity) {
        val msg = cfg("fajr_wakeup_msg", "يلا قوم يا ${entry.personName} عشان صلاة الفجر! الصلاة خير من النوم 🤍")
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_PRAYER,
            2500 + entry.id,
            "⏰ نداء إيقاظ الفجر لـ ${entry.personName}",
            msg
        )
        viewModelScope.launch {
            repo.sendNudge(prefs.value.userName, entry.personName, msg)
        }
        _toastMessage.value = "تم إرسال تنبيه إيقاظ الفجر إلى ${entry.personName} 🤍"
    }

    fun deleteFajrEntry(entry: FajrWakeupEntity) {
        viewModelScope.launch { repo.deleteFajrWakeup(entry.id) }
    }

    @Suppress("MissingPermission")
    fun detectLastKnownLocation(context: Context) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            _toastMessage.value = "خدمة الموقع غير متاحة"
            return
        }
        val loc = runCatching {
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        }.getOrNull()
        if (loc != null) {
            viewModelScope.launch {
                repo.prefs.setGpsLocation(loc.latitude, loc.longitude, "موقعك الحالي (GPS)")
                _toastMessage.value = "تم تحديث المواقيت حسب موقعك الحالي"
            }
        } else {
            _toastMessage.value = "تعذر تحديد الموقع حالياً — يمكنك اختيار مدينتك من الإعدادات"
        }
    }

    // Settings
    fun updateProfile(name: String, bio: String, avatarIndex: Int) {
        viewModelScope.launch {
            repo.prefs.updateProfile(name, bio, avatarIndex)
            _toastMessage.value = "تم تحديث الملف الشخصي"
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repo.setThemeMode(mode) }
    fun setFontScale(scale: Float) = viewModelScope.launch { repo.prefs.setFontScale(scale) }
    fun setHighContrast(enabled: Boolean) = viewModelScope.launch { repo.prefs.setHighContrast(enabled) }
    fun setHideFromLeaderboard(hidden: Boolean) = viewModelScope.launch { repo.prefs.setHideFromLeaderboard(hidden) }
    fun setCity(cityId: String) = viewModelScope.launch { repo.prefs.setCity(cityId) }
    fun setCalculationMethod(key: String) = viewModelScope.launch { repo.prefs.setCalculationMethod(key) }
    fun setPreAdhanMinutes(min: Int) = viewModelScope.launch {
        repo.prefs.setPreAdhanMinutes(min)
        scheduleAllExactAdhanAlarms()
        _toastMessage.value = "تم تحديث التذكير إلى قبل الأذان بـ $min دقائق ✓"
    }
    fun setMuadhin(id: String) = viewModelScope.launch {
        val muadhin = AdhanAudioResolver.muadhinFor(id)
        repo.prefs.setMuadhin(muadhin.id)
        _isAdhanCached.value = true
        _isCachingAdhan.value = false
        scheduleAllExactAdhanAlarms(overrideMuadhinId = muadhin.id)
        if (audio.state.value.activeKey?.startsWith("adhan_") == true) {
            audio.playRawResource(
                key = "adhan_${muadhin.id}",
                rawResId = AdhanAudioResolver.rawResFor(muadhin.id),
                title = "أذان: ${muadhin.nameAr}"
            )
        }
        _toastMessage.value = "✓ تم اختيار ${muadhin.nameAr} — جاهز فوراً بدون إنترنت"
    }
    fun setNotificationPrefs(prayer: Boolean, adhkar: Boolean, fasting: Boolean) =
        viewModelScope.launch { repo.prefs.setNotificationPrefs(prayer, adhkar, fasting) }
    fun setReciter(id: String) = viewModelScope.launch { repo.prefs.setReciter(id) }
    fun setTasbihFeedback(sound: Boolean, haptics: Boolean) =
        viewModelScope.launch { repo.prefs.setTasbihFeedback(sound, haptics) }

    // Full Admin Actions (logged with activeAdminName!)
    private fun adminLabel(fallback: AdminRole): String =
        prefs.value.activeAdminName.ifBlank { fallback.labelAr }

    fun adminAddTask(title: String, desc: String, category: String, xpReward: Int, role: AdminRole) {
        viewModelScope.launch {
            repo.addDailyTask(title, desc, category, xpReward, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تمت إضافة المهمة اليومية ونشرها فوراً"
        }
    }

    fun adminDeleteTask(id: Int, role: AdminRole) = viewModelScope.launch {
        repo.deleteDailyTask(id, "${adminLabel(role)} (${role.labelAr})")
        _toastMessage.value = "تم حذف المهمة"
    }

    fun adminUpdateConfig(entry: AppConfigEntity, newValue: String, role: AdminRole) {
        viewModelScope.launch {
            repo.updateAppConfig(entry, newValue, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم تحديث النص في التطبيق فوراً"
        }
    }

    fun adminAddDhikr(catKey: String, catLabel: String, text: String, ref: String, count: Int, benefit: String, role: AdminRole) {
        viewModelScope.launch {
            repo.addDhikr(catKey, catLabel, text, ref, count, benefit, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تمت إضافة الذكر وحفظه في سجل المشرفين"
        }
    }

    fun adminDeleteDhikr(id: Int, role: AdminRole) = viewModelScope.launch {
        repo.deleteDhikr(id, "${adminLabel(role)} (${role.labelAr})")
        _toastMessage.value = "تم حذف الذكر"
    }

    fun adminCreateQuiz(
        title: String, category: String, rewardXp: Int, seconds: Int,
        questionText: String, options: List<String>, correctIndex: Int, explanation: String,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.createQuizWithQuestion(title, category, rewardXp, seconds, questionText, options, correctIndex, explanation, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم نشر المسابقة الجديدة بنجاح"
        }
    }

    fun adminCreateQuizWithQuestions(
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        questions: List<QuizQuestionEntity>,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.createQuizWithQuestions(
                title = title,
                category = category,
                rewardXp = rewardXp,
                seconds = seconds,
                questions = questions,
                roleLabel = "${adminLabel(role)} (${role.labelAr})"
            )
            _toastMessage.value = "تم نشر المسابقة (${questions.size} أسئلة) بنجاح"
        }
    }

    fun adminAddQuestionToQuiz(
        quizId: Int,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.addQuestionToQuiz(
                quizId = quizId,
                questionText = questionText,
                options = options,
                correctIndex = correctIndex,
                explanation = explanation,
                roleLabel = "${adminLabel(role)} (${role.labelAr})"
            )
            _toastMessage.value = "تمت إضافة السؤال للمسابقة بنجاح"
        }
    }

    fun adminUpdateQuiz(
        quiz: QuizEntity,
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.updateQuiz(quiz, title, category, rewardXp, seconds, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم حفظ تعديلات المسابقة بنجاح ✓"
        }
    }

    fun adminUpdateQuizQuestion(
        question: QuizQuestionEntity,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.updateQuizQuestion(question, questionText, options, correctIndex, explanation, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم حفظ تعديل السؤال بنجاح ✓"
        }
    }

    fun adminDeleteQuizQuestion(questionId: Int, role: AdminRole) {
        viewModelScope.launch {
            repo.deleteQuizQuestion(questionId, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم حذف السؤال"
        }
    }

    fun adminDeleteQuiz(id: Int, role: AdminRole) = viewModelScope.launch {
        repo.deleteQuiz(id, "${adminLabel(role)} (${role.labelAr})")
        _toastMessage.value = "تم حذف المسابقة"
    }

    fun adminSendAnnouncement(title: String, body: String, audience: String, role: AdminRole) {
        viewModelScope.launch {
            repo.addAnnouncement(title, body, audience, "${adminLabel(role)} (${role.labelAr})")
            ReminderNotifier.showNotification(app, ReminderNotifier.CHANNEL_SOHBA, 3001, title, body)
            _toastMessage.value = "تم إرسال الإشعار العام بنجاح"
        }
    }

    fun adminDeleteAnnouncement(id: Int, role: AdminRole) = viewModelScope.launch {
        repo.deleteAnnouncement(id, "${adminLabel(role)} (${role.labelAr})")
    }

    fun adminAddMember(name: String, xp: Int, streak: Int, role: AdminRole) {
        viewModelScope.launch {
            repo.addMember(name, xp, streak, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تمت إضافة الحساب الجديد"
        }
    }

    fun adminUpdateMember(member: SohbaMemberEntity, name: String, xp: Int, streak: Int, role: AdminRole) {
        viewModelScope.launch {
            repo.updateMemberDetails(member, name, xp, streak, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم تحديث بيانات ${name}"
        }
    }

    fun adminDeleteMember(member: SohbaMemberEntity, role: AdminRole) {
        viewModelScope.launch {
            repo.deleteMember(member, "${adminLabel(role)} (${role.labelAr})")
            _toastMessage.value = "تم حذف حساب ${member.name}"
        }
    }

    fun adminToggleMember(member: SohbaMemberEntity, role: AdminRole) = viewModelScope.launch {
        repo.toggleMemberActive(member, "${adminLabel(role)} (${role.labelAr})")
    }

    fun adminAdjustMemberXp(member: SohbaMemberEntity, delta: Int, role: AdminRole) = viewModelScope.launch {
        repo.adjustMemberXp(member, delta, "${adminLabel(role)} (${role.labelAr})")
        _toastMessage.value = "تم تعديل نقاط ${member.name}"
    }

    fun adminSetCurrentUserXp(newXp: Int) = viewModelScope.launch {
        repo.prefs.setUserXp(newXp)
        _toastMessage.value = "تم تعديل نقاط الحساب الحالي إلى $newXp"
    }

    fun adminAddDailyPost(
        typeKey: String,
        title: String,
        content: String,
        secondaryText: String,
        optionsPipe: String,
        correctIndex: Int,
        targetCount: Int,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.addDailyPost(
                typeKey = typeKey,
                title = title,
                content = content,
                secondaryText = secondaryText,
                optionsPipe = optionsPipe,
                correctIndex = correctIndex,
                targetCount = targetCount,
                adminName = "${adminLabel(role)} (${role.labelAr})"
            )
            _toastMessage.value = "تم نشر المحتوى في البرنامج اليومي فوراً"
        }
    }

    fun adminUpdateDailyPost(
        post: DailyProgramPostEntity,
        typeKey: String,
        title: String,
        content: String,
        secondaryText: String,
        optionsPipe: String,
        correctIndex: Int,
        targetCount: Int,
        role: AdminRole
    ) {
        viewModelScope.launch {
            repo.updateDailyPost(
                post = post,
                typeKey = typeKey,
                title = title,
                content = content,
                secondaryText = secondaryText,
                optionsPipe = optionsPipe,
                correctIndex = correctIndex,
                targetCount = targetCount,
                adminName = "${adminLabel(role)} (${role.labelAr})"
            )
            _toastMessage.value = "تم حفظ تعديل البند بنجاح ✓"
        }
    }

    fun adminDeleteDailyPost(id: Int, role: AdminRole) = viewModelScope.launch {
        repo.deleteDailyPost(id, "${adminLabel(role)} (${role.labelAr})")
        _toastMessage.value = "تم حذف البند من البرنامج اليومي"
    }

    fun adminSendWakeupBroadcast(role: AdminRole) {
        val msg = cfg("fajr_wakeup_msg", "مين صاحي عشان صلاة الفجر؟ يلا نتوضأ ونلحق الصلاة 🤍")
        viewModelScope.launch {
            repo.addAnnouncement("نداء الفجر من ${adminLabel(role)}", msg, "قائمة إيقاظ الفجر", "${adminLabel(role)} (${role.labelAr})")
            ReminderNotifier.showNotification(app, ReminderNotifier.CHANNEL_PRAYER, 3500, "⏰ نداء الفجر • مين صاحي؟", msg)
            _toastMessage.value = "تم إرسال نداء إيقاظ الفجر للجميع"
        }
    }

    fun adminClearLogs() = viewModelScope.launch {
        repo.clearAuditLogs()
        _toastMessage.value = "تم مسح سجل العمليات"
    }

    override fun onCleared() {
        super.onCleared()
        // Keep app-scoped AudioHelper alive when a Quran recitation is streaming in background
        if (audio.state.value.activeKey?.startsWith("quran_") != true) {
            audio.stop()
        }
    }
}

