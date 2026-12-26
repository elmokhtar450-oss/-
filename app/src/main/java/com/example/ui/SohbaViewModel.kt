package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SohbaApp
import com.example.data.local.*
import com.example.data.model.*
import com.example.notifications.ReminderNotifier
import com.example.ui.theme.ThemeMode
import com.example.util.AdminAuthHelper
import com.example.util.AudioPlaybackState
import com.example.util.PrayerSchedule
import com.example.util.PrayerTimesCalculator
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab(val route: String, val labelAr: String) {
    PRAYERS("prayers", "الصلاة"),
    QURAN("quran", "القرآن"),
    ADHKAR("adhkar", "الأذكار"),
    SOHBA("sohba", "الصحبة"),
    PROFILE("profile", "حسابي")
}

sealed class SubScreen {
    data object None : SubScreen()
    data object Qibla : SubScreen()
    data object Admin : SubScreen()
    data class QuizPlay(val quiz: QuizEntity, val questions: List<QuizQuestionEntity>) : SubScreen()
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

    val todayPrayers: StateFlow<List<PrayerLogEntity>> = repo.observeTodayPrayers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    val configMap: StateFlow<Map<String, String>> = appConfigs
        .map { list -> list.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val audioState: StateFlow<AudioPlaybackState> = audio.state

    private val _currentTab = MutableStateFlow(MainTab.PRAYERS)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _subScreen = MutableStateFlow<SubScreen>(SubScreen.None)
    val subScreen: StateFlow<SubScreen> = _subScreen.asStateFlow()

    private val _tick = MutableStateFlow(System.currentTimeMillis())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _requestedAdhkarMode = MutableStateFlow<Int?>(null)
    val requestedAdhkarMode: StateFlow<Int?> = _requestedAdhkarMode.asStateFlow()

    private val _requestedSohbaSection = MutableStateFlow<Int?>(null)
    val requestedSohbaSection: StateFlow<Int?> = _requestedSohbaSection.asStateFlow()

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

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _tick.value = System.currentTimeMillis()
            }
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

    fun completeLogin(name: String, phoneOrEmail: String, cityId: String, avatarIndex: Int) {
        viewModelScope.launch {
            repo.prefs.completeLogin(name, phoneOrEmail, cityId, avatarIndex)
            _currentTab.value = MainTab.PRAYERS
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.prefs.logout()
            _subScreen.value = SubScreen.None
        }
    }

    fun dismissWelcome() {
        viewModelScope.launch { repo.prefs.dismissWelcome() }
    }

    fun verifyAndOpenAdmin(adminName: String, password: String): Boolean {
        val cleanName = adminName.trim()
        if (cleanName.isBlank()) return false
        return if (AdminAuthHelper.verifyPasscode(password)) {
            viewModelScope.launch {
                repo.prefs.setActiveAdminName(cleanName)
            }
            _subScreen.value = SubScreen.Admin
            _toastMessage.value = "أهلاً بك يا $cleanName في لوحة المشرفين"
            true
        } else {
            false
        }
    }

    fun selectTab(tab: MainTab) {
        _subScreen.value = SubScreen.None
        _currentTab.value = tab
    }

    fun openAdhkarWithMode(mode: Int) {
        _requestedAdhkarMode.value = mode
        selectTab(MainTab.ADHKAR)
    }

    fun consumeRequestedAdhkarMode() { _requestedAdhkarMode.value = null }

    fun openSohbaSection(section: Int) {
        _requestedSohbaSection.value = section
        selectTab(MainTab.SOHBA)
    }

    fun consumeRequestedSohbaSection() { _requestedSohbaSection.value = null }

    fun openQibla() { _subScreen.value = SubScreen.Qibla }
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

    fun startQuiz(quiz: QuizEntity) {
        viewModelScope.launch {
            val questions = repo.getQuizQuestions(quiz.id)
            if (questions.isEmpty()) {
                _toastMessage.value = "لا توجد أسئلة في هذه المسابقة حالياً"
            } else {
                _subScreen.value = SubScreen.QuizPlay(quiz, questions)
            }
        }
    }

    fun finishQuiz(quiz: QuizEntity, score: Int, total: Int, onEarned: (Int) -> Unit) {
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
        audio.playStream("adhan_${muadhin.id}", muadhin.sampleUrl, "أذان: ${muadhin.nameAr}")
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
        ReminderNotifier.showNotification(
            app,
            ReminderNotifier.CHANNEL_PRAYER,
            1002,
            "تم تفعيل التذكير بصلاة ${next.labelAr}",
            "سنذكّرك قبل أذان ${next.labelAr} بـ $preMin دقائق إن شاء الله"
        )
        _toastMessage.value = "تم تفعيل إشعار التذكير لصلاة ${next.labelAr}"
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
    fun setPreAdhanMinutes(min: Int) = viewModelScope.launch { repo.prefs.setPreAdhanMinutes(min) }
    fun setMuadhin(id: String) = viewModelScope.launch { repo.prefs.setMuadhin(id) }
    fun setFullAdhan(full: Boolean) = viewModelScope.launch { repo.prefs.setFullAdhan(full) }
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

    fun adminClearLogs() = viewModelScope.launch {
        repo.clearAuditLogs()
        _toastMessage.value = "تم مسح سجل العمليات"
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
