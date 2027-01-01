package com.example.ui

import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncViewModel(
    private val repo: CloudRepository,
    val uid: String,
    private val appContext: Context
) : ViewModel() {

    val userEmail: String
        get() = try { Firebase.auth.currentUser?.email.orEmpty() } catch (_: Throwable) { "" }

    val userDisplayFallback: String
        get() = try { Firebase.auth.currentUser?.displayName.orEmpty() } catch (_: Throwable) { "" }

    val isPrimaryCloudAdmin: Boolean
        get() = CloudAuthHelper.isCurrentUserAdmin()

    val isCloudAdminState: StateFlow<Boolean> =
        if (isPrimaryCloudAdmin) {
            MutableStateFlow(true)
        } else {
            repo.observeIsAdminDoc(uid)
                .stateIn(viewModelScope, SharingStarted.Eagerly, false)
        }

    val isCloudAdmin: Boolean
        get() = isPrimaryCloudAdmin || isCloudAdminState.value

    val adminUids: StateFlow<Set<String>> =
        if (isPrimaryCloudAdmin) {
            repo.observeAdminUids()
                .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
        } else {
            MutableStateFlow(emptySet())
        }

    val userProfile: StateFlow<CloudUserProfile?> = repo.observeUserProfile(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _profileLoaded = MutableStateFlow(false)
    val profileLoaded: StateFlow<Boolean> = _profileLoaded.asStateFlow()

    val sohbaDirectory: StateFlow<List<CloudSohbaMember>> = repo.observeSohbaDirectory()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _adminUsersError = MutableStateFlow<String?>(null)
    val adminUsersError: StateFlow<String?> = _adminUsersError.asStateFlow()

    private val _adminUsersLoading = MutableStateFlow(false)
    val adminUsersLoading: StateFlow<Boolean> = _adminUsersLoading.asStateFlow()

    private val _adminUsersOverride = MutableStateFlow<List<CloudUserProfile>?>(null)

    private val liveAdminUsers: StateFlow<List<CloudUserProfile>> =
        isCloudAdminState
            .flatMapLatest { allowed ->
                if (allowed) {
                    repo.observeAllUserProfilesForAdmin(
                        onSuccess = { _adminUsersError.value = null },
                        onError = { e -> _adminUsersError.value = friendlyCloudErrorAr(e) }
                    )
                } else {
                    flowOf(emptyList())
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminUsers: StateFlow<List<CloudUserProfile>> =
        combine(liveAdminUsers, _adminUsersOverride) { live, manual ->
            if (live.isNotEmpty()) live else (manual ?: emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun reloadAdminUsers() {
        if (!isCloudAdmin) {
            _adminUsersError.value =
                "هذا الحساب غير مفعّل كمشرف عالمي بعد. يقدر المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL}) يفعّله مرة واحدة من تبويب «الحسابات»."
            return
        }
        viewModelScope.launch {
            _adminUsersLoading.value = true
            _adminUsersError.value = null
            val res = repo.fetchAllUserProfilesForAdmin()
            _adminUsersLoading.value = false
            res.onSuccess { list ->
                _adminUsersOverride.value = list
                _feedbackMessage.value = "تم تحديث الحسابات العالمية (${list.size}) ✓"
            }.onFailure { e ->
                _adminUsersError.value = friendlyCloudErrorAr(e)
            }
        }
        reloadAdminQuizAttempts()
    }

    private val _appConfigsOverride = MutableStateFlow<List<CloudAppConfig>?>(null)
    private val _updatePolicyLoadedFromCloud = MutableStateFlow(false)
    val updatePolicyLoadedFromCloud: StateFlow<Boolean> = _updatePolicyLoadedFromCloud.asStateFlow()

    private val _hasSavedUpdatePolicy = MutableStateFlow(false)
    val hasSavedUpdatePolicy: StateFlow<Boolean> = _hasSavedUpdatePolicy.asStateFlow()

    private val liveAppConfigs: StateFlow<List<CloudAppConfig>> = repo.observeAppConfig()
        .onEach { list ->
            if (list.isNotEmpty()) {
                _appConfigsOverride.value = null
                _updatePolicyLoadedFromCloud.value = true
                _hasSavedUpdatePolicy.value = list.any { it.configKey == AppUpdatePolicy.CONFIG_KEY }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val appConfigs: StateFlow<List<CloudAppConfig>> =
        combine(liveAppConfigs, _appConfigsOverride) { live, override ->
            when {
                override != null -> override
                live.isNotEmpty() -> live
                else -> emptyList()
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val configMap: StateFlow<Map<String, String>> = appConfigs
        .map { list -> list.associate { it.configKey to it.value } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val appUpdatePolicy: StateFlow<AppUpdatePolicy> = configMap
        .map { map -> AppUpdatePolicy.fromJson(map[AppUpdatePolicy.CONFIG_KEY]) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppUpdatePolicy())

    private val _updatePolicySaving = MutableStateFlow(false)
    val updatePolicySaving: StateFlow<Boolean> = _updatePolicySaving.asStateFlow()

    // Pair(isSuccess, messageAr) displayed inline inside AdminUpdatePanel
    private val _updatePolicyStatus = MutableStateFlow<Pair<Boolean, String>?>(null)
    val updatePolicyStatus: StateFlow<Pair<Boolean, String>?> = _updatePolicyStatus.asStateFlow()

    fun refreshAppConfigNow(showToast: Boolean = false) {
        viewModelScope.launch {
            val res = repo.fetchAppConfigOnce()
            res.onSuccess { list ->
                _appConfigsOverride.value = list
                _updatePolicyLoadedFromCloud.value = true
                _hasSavedUpdatePolicy.value = list.any { it.configKey == AppUpdatePolicy.CONFIG_KEY }
                if (showToast) {
                    val saved = list.firstOrNull { it.configKey == AppUpdatePolicy.CONFIG_KEY }
                    val msg = if (saved == null) {
                        "تم الفحص من السحابة ✓ لا يوجد تحديث منشور بعد"
                    } else {
                        val p = AppUpdatePolicy.fromJson(saved.value)
                        if (p.enabled) "السحابة: تحديث مفعّل (v${p.latestVersionName} / كود ${p.latestVersionCode}) ✓"
                        else "السحابة: التحديث متوقف حالياً ✓"
                    }
                    _updatePolicyStatus.value = true to msg
                }
            }.onFailure { e ->
                if (showToast) {
                    _updatePolicyStatus.value = false to friendlyCloudErrorAr(e)
                }
            }
        }
    }

    fun clearUpdatePolicyStatus() {
        _updatePolicyStatus.value = null
    }

    val dailyTasks: StateFlow<List<CloudDailyTask>> = repo.observeDailyTasks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyProgramPosts: StateFlow<List<CloudDailyProgramPost>> = repo.observeDailyProgramPosts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val globalQuizzes: StateFlow<List<com.example.data.cloud.CloudGlobalQuizItem>> = dailyProgramPosts
        .map { com.example.data.cloud.CloudQuizCodec.extractGlobalQuizzes(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val globalAdhkar: StateFlow<List<com.example.data.cloud.CloudGlobalDhikrItem>> = dailyProgramPosts
        .map { com.example.data.cloud.CloudQuizCodec.extractGlobalAdhkar(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _myQuizAttemptsLoaded = MutableStateFlow(false)
    val myQuizAttemptsLoaded: StateFlow<Boolean> = _myQuizAttemptsLoaded.asStateFlow()

    val myQuizAttempts: StateFlow<List<CloudQuizAttempt>> = repo.observeMyQuizAttempts(
        uid = uid,
        onLoaded = { _myQuizAttemptsLoaded.value = true }
    ).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _adminQuizAttemptsError = MutableStateFlow<String?>(null)
    val adminQuizAttemptsError: StateFlow<String?> = _adminQuizAttemptsError.asStateFlow()

    private val _adminQuizAttemptsLoading = MutableStateFlow(false)
    val adminQuizAttemptsLoading: StateFlow<Boolean> = _adminQuizAttemptsLoading.asStateFlow()

    private val _adminQuizAttemptsOverride = MutableStateFlow<List<CloudQuizAttempt>?>(null)

    private val liveAdminQuizAttempts: StateFlow<List<CloudQuizAttempt>> =
        isCloudAdminState
            .flatMapLatest { allowed ->
                if (allowed) {
                    repo.observeAllQuizAttemptsForAdmin(
                        onSuccess = { _adminQuizAttemptsError.value = null },
                        onError = { e -> _adminQuizAttemptsError.value = friendlyCloudErrorAr(e) }
                    )
                } else {
                    flowOf(emptyList())
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val adminQuizAttempts: StateFlow<List<CloudQuizAttempt>> =
        combine(liveAdminQuizAttempts, _adminQuizAttemptsOverride) { live, manual ->
            when {
                manual != null && manual.size >= live.size -> manual
                live.isNotEmpty() -> live
                else -> manual ?: emptyList()
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun reloadAdminQuizAttempts() {
        if (!isCloudAdmin) {
            _adminQuizAttemptsError.value =
                "لعرض سجل مسابقات جميع المستخدمين، يجب تفعيل الحساب كمشرف عالمي من حساب المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL})."
            return
        }
        viewModelScope.launch {
            _adminQuizAttemptsLoading.value = true
            _adminQuizAttemptsError.value = null
            val res = repo.fetchAllQuizAttemptsForAdmin()
            _adminQuizAttemptsLoading.value = false
            res.onSuccess { list ->
                _adminQuizAttemptsOverride.value = list
            }.onFailure { e ->
                _adminQuizAttemptsError.value = friendlyCloudErrorAr(e)
            }
        }
    }

    val announcements: StateFlow<List<CloudAnnouncement>> = repo.observeAnnouncements()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val incomingReminders: StateFlow<List<CloudPrayerReminder>> = repo.observeIncomingReminders(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sentReminders: StateFlow<List<CloudPrayerReminder>> = repo.observeSentReminders(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingIncomingReminders: StateFlow<List<CloudPrayerReminder>> = incomingReminders
        .map { list -> list.filter { it.status == "pending" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val khatmahMeta: StateFlow<CloudKhatmahMeta> = repo.observeKhatmahMeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudKhatmahMeta())

    val khatmahJuzMap: StateFlow<Map<Int, CloudKhatmahJuz>> = khatmahMeta
        .flatMapLatest { meta -> repo.observeKhatmahJuz(meta.roundNumber) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val fajrWakeups: StateFlow<List<CloudFajrWakeup>> = repo.observeFajrWakeupEntries()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val incomingWakeupPings: StateFlow<List<CloudWakeupPing>> = repo.observeIncomingWakeupPings(uid)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sentWakeupPings: StateFlow<List<CloudWakeupPing>> = repo.observeSentWakeupPings(uid)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val adminAllWakeupPings: StateFlow<List<CloudWakeupPing>> =
        isCloudAdminState
            .flatMapLatest { allowed ->
                if (allowed) repo.observeAllWakeupPingsForAdmin() else flowOf(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pendingWakeupPings: StateFlow<List<CloudWakeupPing>> = incomingWakeupPings
        .map { list -> list.filter { it.status == "pending" } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // Track per-member cooldown (3 seconds) after sending a prayer reminder
    private val _reminderCooldownMap = MutableStateFlow<Map<String, Long>>(emptyMap())
    val reminderCooldownMap: StateFlow<Map<String, Long>> = _reminderCooldownMap.asStateFlow()

    // When a user reserves or opens their reserved Juz, open Quran directly at that Surah/Ayah
    private val _activeKhatmahReading = MutableStateFlow<Pair<Int, Int>?>(null) // round to juz
    val activeKhatmahReading: StateFlow<Pair<Int, Int>?> = _activeKhatmahReading.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeUserProfile(uid).firstOrNull()
            _profileLoaded.value = true
        }
    }

    fun consumeFeedback() {
        _feedbackMessage.value = null
    }

    fun postFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    fun saveCompletedProfile(
        displayName: String,
        fullPhone: String,
        country: String,
        governorate: String,
        useGps: Boolean,
        xp: Int,
        streakDays: Int,
        avatarIndex: Int,
        gender: String = "male",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val existing = userProfile.value
            val result = repo.saveUserProfileAndDirectory(
                uid = uid,
                displayName = displayName,
                fullPhone = fullPhone,
                email = userEmail,
                country = country,
                governorate = governorate,
                useGps = useGps,
                xp = existing?.xp ?: xp,
                streakDays = existing?.streakDays ?: streakDays,
                avatarIndex = avatarIndex,
                gender = gender,
                existingActiveAccount = existing?.activeAccount ?: true,
                isNewProfile = (existing == null)
            )
            _isSaving.value = false
            result.onSuccess {
                _feedbackMessage.value = if (gender == "female") {
                    "تم حفظ حسابك بخصوصية تامة — لن يظهر اسمك في الصحبة أبداً 🤍"
                } else {
                    "تم حفظ حسابك وظهورك في قائمة الصحبة العالمية 🤍"
                }
                onDone()
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    private fun myPublicLabel(): String {
        val prof = userProfile.value
        if (prof != null) return prof.publicDisplayLabel()
        return userDisplayFallback.ifBlank { "عضو الصحبة" }
    }

    @Suppress("MissingPermission")
    fun detectCountryAndGovernorate(
        context: Context,
        onDetected: (country: String, governorate: String) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                        ?: return@runCatching null
                    val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                        ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                        ?: return@runCatching null
                    val geocoder = Geocoder(context, Locale("ar"))
                    @Suppress("DEPRECATION")
                    val list = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                    val addr = list?.firstOrNull()
                    if (addr != null) {
                        val country = addr.countryName.orEmpty().ifBlank { "مصر" }
                        val gov = addr.adminArea.orEmpty()
                            .ifBlank { addr.locality.orEmpty() }
                            .ifBlank { "القاهرة" }
                        country to gov
                    } else null
                }.getOrNull()
            }
            if (result != null) {
                onDetected(result.first, result.second)
                _feedbackMessage.value = "تم تحديد الموقع: ${result.second}، ${result.first}"
            } else {
                _feedbackMessage.value = "تعذر تحديد موقعك تلقائياً — اختر البلد والمحافظة يدوياً"
            }
        }
    }

    private var lastSyncedXp: Int? = null
    private var lastSyncedStreak: Int? = null
    private var lastXpSyncAttemptMs: Long = 0L
    private var lastProfileSyncAttemptMs: Long = 0L

    fun hasRecentXpSync(windowMs: Long = 4000L): Boolean =
        System.currentTimeMillis() - lastXpSyncAttemptMs < windowMs

    fun hasRecentProfileSync(windowMs: Long = 5000L): Boolean =
        System.currentTimeMillis() - lastProfileSyncAttemptMs < windowMs

    fun updateDisplayNameAndAvatar(
        displayName: String,
        avatarIndex: Int,
        onDone: () -> Unit = {}
    ) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return
        lastProfileSyncAttemptMs = System.currentTimeMillis()
        viewModelScope.launch {
            val existing = userProfile.value ?: repo.fetchUserProfileOnce(uid)
            val gender = existing?.gender ?: "male"
            val fullPhone = existing?.fullPhone.orEmpty()
            val res = repo.updateUserNameAndAvatar(
                uid = uid,
                displayName = cleanName,
                avatarIndex = avatarIndex,
                gender = gender,
                fullPhone = fullPhone
            )
            res.onSuccess {
                _feedbackMessage.value = if (gender == "female") {
                    "تم حفظ اسمك في حسابك بخصوصية تامة 🤍"
                } else {
                    "تم تحديث اسمك وظهوره للصحبة العالمية فوراً ✓"
                }
                onDone()
            }.onFailure { e ->
                lastProfileSyncAttemptMs = 0L
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun lastKnownSyncedXp(): Int? = lastSyncedXp

    fun markXpHydrated(xp: Int, streakDays: Int) {
        lastSyncedXp = xp.coerceAtLeast(0)
        lastSyncedStreak = streakDays.coerceAtLeast(0)
    }

    fun syncTotalXp(xp: Int, streakDays: Int, force: Boolean = false) {
        val profile = userProfile.value ?: return
        if (!profile.profileCompleted) return
        val safeXp = xp.coerceAtLeast(0)
        val safeStreak = streakDays.coerceAtLeast(0)
        if (!force && lastSyncedXp == safeXp && lastSyncedStreak == safeStreak) return
        lastSyncedXp = safeXp
        lastSyncedStreak = safeStreak
        lastXpSyncAttemptMs = System.currentTimeMillis()
        viewModelScope.launch {
            val res = repo.syncUserXpToCloud(uid, safeXp, safeStreak)
            if (res.isFailure) {
                lastSyncedXp = null
                lastSyncedStreak = null
            }
        }
    }

    fun syncPrayerCheck(prayerKey: String, prayed: Boolean, xp: Int, streakDays: Int) {
        val profile = userProfile.value ?: return
        if (!profile.profileCompleted) return
        lastSyncedXp = xp.coerceAtLeast(0)
        lastSyncedStreak = streakDays.coerceAtLeast(0)
        lastXpSyncAttemptMs = System.currentTimeMillis()
        viewModelScope.launch {
            val today = CloudConstants.todayDateKey()
            repo.syncPrayerStatusToDirectory(
                uid = uid,
                prayerKey = prayerKey,
                prayed = prayed,
                dateKey = today,
                xp = xp,
                streakDays = streakDays
            )
            if (prayerKey == "fajr" && prayed) {
                com.example.notifications.FajrWakeHelper.markAwakeTodayForUid(appContext, uid, today)
                repo.markMyFajrWakeupsAwake(uid, today)
            }
        }
    }

    fun sendPrayerReminder(
        receiver: CloudSohbaMember,
        prayer: PrayerOptionItem,
        customMessage: String,
        prayerHasArrived: Boolean = true,
        onXpAwarded: (Int) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        val myName = myPublicLabel()
        val receiverLabel = receiver.publicDisplayLabel()

        if (!prayerHasArrived) {
            _feedbackMessage.value = "صلاة ${prayer.labelAr} لسه مأذنتش — التذكير متاح بعد دخول وقتها فقط"
            return
        }

        // Enforce 3-second cooldown feedback before re-reminding same member
        val now = System.currentTimeMillis()
        val lastSent = _reminderCooldownMap.value[receiver.userId] ?: 0L
        if (now - lastSent < 3000L) {
            _feedbackMessage.value = "انتظر ثواني قبل إرسال تذكير آخر"
            return
        }

        // Prevent reminding someone who already prayed that prayer today
        val today = CloudConstants.todayDateKey()
        if (receiver.hasPrayedToday(prayer.key, today)) {
            _feedbackMessage.value = "ما شاء الله! $receiverLabel سجّل صلاة ${prayer.labelAr} بالفعل 🤍"
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val res = repo.sendPrayerReminder(
                senderUid = uid,
                senderName = myName,
                receiverUid = receiver.userId,
                receiverName = receiverLabel,
                prayerKey = prayer.key,
                prayerLabel = prayer.labelAr,
                message = customMessage.ifBlank { prayer.defaultMsg }
            )
            _isSaving.value = false
            res.onSuccess {
                _reminderCooldownMap.value = _reminderCooldownMap.value + (receiver.userId to System.currentTimeMillis())
                onXpAwarded(5)
                _feedbackMessage.value = "تم إرسال تذكير صلاة ${prayer.labelAr} إلى $receiverLabel (+5 نقاط) 🤍"
                onSuccess()
                delay(3100L)
                _reminderCooldownMap.value = _reminderCooldownMap.value - receiver.userId
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun acknowledgePrayerReminder(
        reminder: CloudPrayerReminder,
        onPrayedLocally: (prayerKey: String) -> Unit
    ) {
        viewModelScope.launch {
            val res = repo.markReminderPrayed(reminder.id)
            res.onSuccess {
                onPrayedLocally(reminder.prayerKey)
                // Also acknowledge any other pending reminders for the same prayer today
                val today = CloudConstants.todayDateKey()
                incomingReminders.value
                    .filter { it.id != reminder.id && it.status == "pending" && it.prayerKey == reminder.prayerKey && it.dateKey == today }
                    .forEach { extra ->
                        repo.markReminderPrayed(extra.id)
                    }
                _feedbackMessage.value = "تقبل الله صلاة ${reminder.prayerLabel}! لن تصلك تذكيرات لها مجدداً اليوم 🤍"
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    // --- Shared 30-Juz Owner-Locked Auto-Rolling Khatmah ---

    fun reserveKhatmahJuzOnly(juzNumber: Int) {
        val round = khatmahMeta.value.roundNumber
        val myName = myPublicLabel()
        viewModelScope.launch {
            val res = repo.reserveJuz(round, juzNumber, uid, myName)
            res.onSuccess {
                com.example.notifications.ReminderNotifier.scheduleHourlyKhatmahReminder(
                    appContext,
                    round,
                    juzNumber
                )
                _feedbackMessage.value = "تم حجز الجزء $juzNumber باسمك ✓ هنفكّرك كل ساعة بإن عليك ورد لازم تقرأه 📖"
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun onTapKhatmahJuz(
        juzNumber: Int,
        onOpenFullJuzReader: (roundNumber: Int, juzNumber: Int, startPage: Int, endPage: Int) -> Unit
    ) {
        val round = khatmahMeta.value.roundNumber
        val existing = khatmahJuzMap.value[juzNumber]
        val myName = myPublicLabel()
        val pageRange = CloudConstants.JUZ_PAGE_RANGES[juzNumber] ?: (1 to 21)

        when {
            existing == null || existing.status == "available" -> {
                viewModelScope.launch {
                    val res = repo.reserveJuz(round, juzNumber, uid, myName)
                    res.onSuccess {
                        _activeKhatmahReading.value = round to juzNumber
                        com.example.notifications.ReminderNotifier.scheduleHourlyKhatmahReminder(
                            appContext,
                            round,
                            juzNumber
                        )
                        _feedbackMessage.value = "تم حجز الجزء $juzNumber باسمك! جاري فتح الجزء كامل (صفحة ${pageRange.first} – ${pageRange.second})..."
                        onOpenFullJuzReader(round, juzNumber, pageRange.first, pageRange.second)
                    }.onFailure { e ->
                        _feedbackMessage.value = friendlyCloudErrorAr(e)
                    }
                }
            }
            existing.status == "reserved" && existing.ownerUid == uid -> {
                _activeKhatmahReading.value = round to juzNumber
                onOpenFullJuzReader(round, juzNumber, pageRange.first, pageRange.second)
            }
            existing.status == "reserved" -> {
                _feedbackMessage.value = "الجزء $juzNumber محجوز لـ ${existing.ownerName} ولا يمكن لأحد التعديل عليه"
            }
            existing.status == "completed" -> {
                _feedbackMessage.value = "الجزء $juzNumber مكتمل ومغلق نهائياً ✓"
            }
        }
    }

    fun completeActiveKhatmahJuz(
        roundNumber: Int,
        juzNumber: Int,
        onXpAwarded: (Int) -> Unit = {},
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repo.completeJuzAndAutoRollover(roundNumber, juzNumber, uid)
            _isSaving.value = false
            res.onSuccess { rolledOver ->
                if (_activeKhatmahReading.value == (roundNumber to juzNumber)) {
                    _activeKhatmahReading.value = null
                }
                val savedRem = com.example.notifications.ReminderNotifier.getReservedKhatmahJuz(appContext)
                if (savedRem == null || (savedRem.first == roundNumber && savedRem.second == juzNumber)) {
                    com.example.notifications.ReminderNotifier.cancelHourlyKhatmahReminder(appContext)
                }
                onXpAwarded(40)
                _feedbackMessage.value = if (rolledOver) {
                    "ما شاء الله تبارك الله! اكتملت الختمة الـ ٣٠ جزء بالكامل 🎉 (+٤٠ نقطة) وبدأت ختمة جماعية جديدة تلقائياً!"
                } else {
                    "تقبل الله! تم إتمام الجزء $juzNumber وشطبه من الختمة نهائياً (+٤٠ نقطة) ✓"
                }
                onDone()
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun clearActiveKhatmahReading() {
        _activeKhatmahReading.value = null
    }

    // --- Admin Live Global Actions ---

    fun adminSaveConfig(key: String, title: String, value: String, category: String) {
        viewModelScope.launch {
            val res = repo.saveAppConfig(key, title, value, category, uid)
            _feedbackMessage.value = if (res.isSuccess) {
                "تم نشر التعديل لكل المستخدمين في العالم فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminSaveUpdatePolicy(policy: AppUpdatePolicy) {
        viewModelScope.launch {
            _updatePolicySaving.value = true
            _updatePolicyStatus.value = null
            val res = repo.saveAppConfig(
                configKey = AppUpdatePolicy.CONFIG_KEY,
                title = AppUpdatePolicy.CONFIG_TITLE,
                value = policy.toJsonString(),
                category = AppUpdatePolicy.CONFIG_CATEGORY,
                updatedBy = uid
            )
            _updatePolicySaving.value = false
            res.onSuccess {
                // Immediately reflect locally and confirm from Firestore
                val currentList = appConfigs.value.toMutableList()
                val idx = currentList.indexOfFirst { it.configKey == AppUpdatePolicy.CONFIG_KEY }
                val updatedDoc = CloudAppConfig(
                    id = AppUpdatePolicy.CONFIG_KEY,
                    configKey = AppUpdatePolicy.CONFIG_KEY,
                    title = AppUpdatePolicy.CONFIG_TITLE,
                    value = policy.toJsonString(),
                    category = AppUpdatePolicy.CONFIG_CATEGORY,
                    updatedBy = uid
                )
                if (idx >= 0) currentList[idx] = updatedDoc else currentList.add(updatedDoc)
                _appConfigsOverride.value = currentList
                _updatePolicyLoadedFromCloud.value = true
                _hasSavedUpdatePolicy.value = true

                val msg = if (policy.enabled) {
                    "تم حفظ وتفعيل رسالة التحديث لكل المستخدمين فوراً (v${policy.latestVersionName} / كود ${policy.latestVersionCode}) ✓"
                } else {
                    "تم إيقاف رسالة التحديث بنجاح ✓"
                }
                _updatePolicyStatus.value = true to msg
                _feedbackMessage.value = msg
            }.onFailure { e ->
                val msg = friendlyCloudErrorAr(e)
                _updatePolicyStatus.value = false to msg
                _feedbackMessage.value = msg
            }
        }
    }

    fun adminSaveTask(title: String, desc: String, category: String, xpReward: Int) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المشرف لنشر المهمة لكل الحسابات"
            return
        }
        viewModelScope.launch {
            val res = repo.saveDailyTask(
                CloudDailyTask(
                    title = title,
                    description = desc,
                    category = category,
                    xpReward = xpReward,
                    targetCount = 1,
                    sortOrder = dailyTasks.value.size + 1,
                    activeTask = true
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم نشر المهمة لكل الهواتف في العالم فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteTask(taskId: String) {
        viewModelScope.launch {
            val res = repo.deleteDailyTask(taskId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف المهمة عالمياً" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminSaveAnnouncement(title: String, body: String, priority: String = "normal") {
        viewModelScope.launch {
            val res = repo.saveAnnouncement(title, body, priority, uid)
            _feedbackMessage.value = if (res.isSuccess) {
                "تم نشر الإشعار العام لكل المستخدمين ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteAnnouncement(annId: String) {
        viewModelScope.launch {
            val res = repo.deleteAnnouncement(annId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف الإشعار" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminSaveDailyProgramPost(
        sectionKey: String,
        title: String,
        body: String,
        subtitle: String,
        optionsJson: String,
        correctIndex: Int,
        answerText: String = ""
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المشرف لنشر البند لكل الحسابات"
            return
        }
        viewModelScope.launch {
            val res = repo.saveDailyProgramPost(
                CloudDailyProgramPost(
                    sectionKey = sectionKey,
                    title = title,
                    body = body,
                    subtitle = subtitle,
                    optionsJson = optionsJson,
                    correctOptionIndex = correctIndex,
                    answerText = answerText,
                    sortOrder = dailyProgramPosts.value.size + 1
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم نشر البند لكل الأجهزة في العالم فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteDailyProgramPost(postId: String) {
        viewModelScope.launch {
            val res = repo.deleteDailyProgramPost(postId)
            _feedbackMessage.value = if (res.isSuccess) "تم الحذف عالمياً" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminPublishGlobalQuiz(
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        questions: List<com.example.data.local.QuizQuestionEntity>
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المطور لنشر المسابقة عالمياً"
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _feedbackMessage.value = "اكتب عنوان المسابقة أولاً"
            return
        }
        if (questions.isEmpty()) {
            _feedbackMessage.value = "أضف سؤالاً واحداً على الأقل قبل النشر"
            return
        }
        viewModelScope.launch {
            val quizRes = repo.saveDailyProgramPostWithId(
                CloudDailyProgramPost(
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ,
                    title = cleanTitle,
                    body = "",
                    subtitle = com.example.data.cloud.CloudQuizCodec.encodeQuizMeta(category, rewardXp, seconds),
                    optionsJson = "",
                    correctOptionIndex = -1,
                    answerText = "",
                    sortOrder = dailyProgramPosts.value.size + 1
                ),
                updatedBy = uid
            )
            quizRes.onSuccess { quizDocId ->
                var savedCount = 0
                var failedCount = 0
                var lastErr: Throwable? = null
                questions.forEachIndexed { idx, q ->
                    val (cleanOpts, mappedCorrect) = com.example.data.cloud.CloudQuizCodec.remapOptionsAndCorrectIndex(
                        listOf(q.optionA, q.optionB, q.optionC, q.optionD),
                        q.correctIndex
                    )
                    if (cleanOpts.size < 2) {
                        failedCount++
                        return@forEachIndexed
                    }
                    val qRes = repo.saveDailyProgramPost(
                        CloudDailyProgramPost(
                            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
                            title = q.questionText.trim().take(200),
                            body = q.questionText.trim(),
                            subtitle = quizDocId,
                            optionsJson = com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(cleanOpts),
                            correctOptionIndex = mappedCorrect,
                            answerText = q.explanation.trim().take(1000),
                            sortOrder = idx + 1
                        ),
                        updatedBy = uid
                    )
                    if (qRes.isSuccess) {
                        savedCount++
                    } else {
                        failedCount++
                        lastErr = qRes.exceptionOrNull()
                    }
                }
                _feedbackMessage.value = when {
                    savedCount == 0 -> lastErr?.let { friendlyCloudErrorAr(it) }
                        ?: "فشل رفع أسئلة المسابقة — تأكد من الاتصال وحاول مرة أخرى"
                    failedCount > 0 ->
                        "تم نشر المسابقة ($savedCount سؤال) لكن تعذّر رفع $failedCount سؤال — أضفهم من زر الأسئلة"
                    else ->
                        "تم نشر المسابقة لكل الحسابات في العالم فوراً ($savedCount سؤال) ✓"
                }
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun adminAddGlobalQuizQuestion(
        quizCloudId: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المطور لتعديل المسابقات العالمية"
            return
        }
        viewModelScope.launch {
            val (cleanOpts, mappedCorrect) = com.example.data.cloud.CloudQuizCodec.remapOptionsAndCorrectIndex(
                options,
                correctIndex
            )
            if (cleanOpts.size < 2) {
                _feedbackMessage.value = "يجب إدخال خيارين على الأقل"
                return@launch
            }
            val res = repo.saveDailyProgramPost(
                CloudDailyProgramPost(
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
                    title = questionText.trim().take(200),
                    body = questionText.trim(),
                    subtitle = quizCloudId,
                    optionsJson = com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(cleanOpts),
                    correctOptionIndex = mappedCorrect,
                    answerText = explanation.trim().take(1000),
                    sortOrder = dailyProgramPosts.value.size + 1
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم إضافة السؤال للمسابقة لكل الحسابات فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminUpdateDailyProgramPost(
        postId: String,
        sectionKey: String,
        title: String,
        body: String,
        subtitle: String,
        optionsJson: String,
        correctIndex: Int,
        answerText: String = "",
        sortOrder: Int = 0
    ) {
        if (postId.isBlank()) return
        viewModelScope.launch {
            val res = repo.saveDailyProgramPostWithId(
                CloudDailyProgramPost(
                    id = postId,
                    sectionKey = sectionKey,
                    title = title,
                    body = body,
                    subtitle = subtitle,
                    optionsJson = optionsJson,
                    correctOptionIndex = correctIndex,
                    answerText = answerText,
                    sortOrder = sortOrder
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم حفظ التعديل لكل الحسابات فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminUpdateGlobalQuiz(
        quizCloudId: String,
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int
    ) {
        if (quizCloudId.isBlank()) return
        viewModelScope.launch {
            val existingSort = dailyProgramPosts.value.firstOrNull { it.id == quizCloudId }?.sortOrder ?: 1
            val res = repo.saveDailyProgramPostWithId(
                CloudDailyProgramPost(
                    id = quizCloudId,
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ,
                    title = title.trim(),
                    body = "",
                    subtitle = com.example.data.cloud.CloudQuizCodec.encodeQuizMeta(category, rewardXp, seconds),
                    optionsJson = "",
                    correctOptionIndex = -1,
                    answerText = "",
                    sortOrder = existingSort
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم حفظ تعديلات المسابقة لكل الحسابات فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminUpdateGlobalQuizQuestion(
        questionCloudId: String,
        quizCloudId: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String
    ) {
        if (questionCloudId.isBlank()) return
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المطور لتعديل المسابقات العالمية"
            return
        }
        viewModelScope.launch {
            val existingSort = dailyProgramPosts.value.firstOrNull { it.id == questionCloudId }?.sortOrder ?: 1
            val (cleanOpts, mappedCorrect) = com.example.data.cloud.CloudQuizCodec.remapOptionsAndCorrectIndex(
                options,
                correctIndex
            )
            if (cleanOpts.size < 2) {
                _feedbackMessage.value = "يجب إدخال خيارين على الأقل"
                return@launch
            }
            val res = repo.saveDailyProgramPostWithId(
                CloudDailyProgramPost(
                    id = questionCloudId,
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
                    title = questionText.trim().take(200),
                    body = questionText.trim(),
                    subtitle = quizCloudId,
                    optionsJson = com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(cleanOpts),
                    correctOptionIndex = mappedCorrect,
                    answerText = explanation.trim().take(1000),
                    sortOrder = existingSort
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم حفظ تعديل السؤال لكل الحسابات فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteGlobalQuiz(quizCloudId: String) {
        viewModelScope.launch {
            val childIds = dailyProgramPosts.value
                .filter { it.sectionKey == com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q && it.subtitle == quizCloudId }
                .map { it.id }
            childIds.forEach { repo.deleteDailyProgramPost(it) }
            val res = repo.deleteDailyProgramPost(quizCloudId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف المسابقة لكل الحسابات ✓" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteGlobalQuizQuestion(questionCloudId: String) {
        viewModelScope.launch {
            val res = repo.deleteDailyProgramPost(questionCloudId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف السؤال لكل الحسابات ✓" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminAddGlobalDhikr(
        categoryKey: String,
        categoryLabel: String,
        text: String,
        reference: String,
        targetCount: Int,
        benefit: String = ""
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "يجب تسجيل الدخول بحساب المشرف لنشر الذكر لكل الحسابات"
            return
        }
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        viewModelScope.launch {
            val res = repo.saveDailyProgramPost(
                CloudDailyProgramPost(
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_DHIKR,
                    title = benefit.trim().ifBlank { cleanText.take(80) },
                    body = cleanText,
                    subtitle = com.example.data.cloud.CloudQuizCodec.encodeDhikrMeta(categoryKey, categoryLabel, targetCount),
                    optionsJson = "",
                    correctOptionIndex = -1,
                    answerText = reference.trim(),
                    sortOrder = dailyProgramPosts.value.size + 1
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم نشر الذكر لكل المستخدمين فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminUpdateGlobalDhikr(
        dhikrCloudId: String,
        categoryKey: String,
        categoryLabel: String,
        text: String,
        reference: String,
        targetCount: Int,
        benefit: String = ""
    ) {
        if (dhikrCloudId.isBlank() || text.isBlank()) return
        viewModelScope.launch {
            val existingSort = dailyProgramPosts.value.firstOrNull { it.id == dhikrCloudId }?.sortOrder ?: 1
            val res = repo.saveDailyProgramPostWithId(
                CloudDailyProgramPost(
                    id = dhikrCloudId,
                    sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_DHIKR,
                    title = benefit.trim().ifBlank { text.trim().take(80) },
                    body = text.trim(),
                    subtitle = com.example.data.cloud.CloudQuizCodec.encodeDhikrMeta(categoryKey, categoryLabel, targetCount),
                    optionsJson = "",
                    correctOptionIndex = -1,
                    answerText = reference.trim(),
                    sortOrder = existingSort
                ),
                updatedBy = uid
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم تعديل الذكر لكل المستخدمين فوراً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteGlobalDhikr(dhikrCloudId: String) {
        viewModelScope.launch {
            val res = repo.deleteDailyProgramPost(dhikrCloudId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف الذكر لكل المستخدمين ✓" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminToggleAccountActive(targetUid: String, active: Boolean) {
        viewModelScope.launch {
            val res = repo.adminSetAccountActive(targetUid, active)
            _feedbackMessage.value = if (res.isSuccess) {
                if (active) "تم تفعيل الحساب واسترجاعه ✓" else "تم حظر الحساب وإيقافه"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminBanAccount(targetUid: String, memberName: String = "") {
        viewModelScope.launch {
            val res = repo.adminBanAndRemoveFromDirectory(targetUid)
            _feedbackMessage.value = if (res.isSuccess) {
                val label = if (memberName.isNotBlank()) "«$memberName»" else "الحساب"
                "تم حظر $label وحذفه من الصحبة ومنعه من الدخول نهائياً ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminRestoreAccount(profile: CloudUserProfile) {
        viewModelScope.launch {
            val res = repo.adminRestoreAccount(profile)
            _feedbackMessage.value = if (res.isSuccess) {
                "تم فك الحظر واسترجاع حساب «${profile.displayName}» بنجاح ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun refreshProfileStatus(onResult: (CloudUserProfile?) -> Unit = {}) {
        viewModelScope.launch {
            val latest = repo.fetchUserProfileOnce(uid)
            onResult(latest)
            if (latest?.activeAccount == true) {
                _feedbackMessage.value = "تم فك الحظر وتحديث حالة حسابك ✓"
            } else if (latest?.activeAccount == false) {
                _feedbackMessage.value = "الحساب لا يزال محظوراً من المطور عمر مختار"
            }
        }
    }

    fun adminUpdateMemberXp(targetUid: String, newXp: Int) {
        viewModelScope.launch {
            val res = repo.adminUpdateMemberXp(targetUid, newXp)
            _feedbackMessage.value = if (res.isSuccess) "تم تعديل النقاط عالمياً" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminGrantGlobalAdmin(targetUid: String, targetEmail: String, targetName: String) {
        if (!isPrimaryCloudAdmin) {
            _feedbackMessage.value = "منح صلاحية الإشراف العالمي متاح للمشرف الأساسي فقط"
            return
        }
        if (targetUid.isBlank()) return
        viewModelScope.launch {
            val res = repo.adminGrantGlobalAdmin(targetUid, targetEmail, uid)
            _feedbackMessage.value = if (res.isSuccess) {
                "تم تفعيل المزامنة العالمية لحساب $targetName ✓"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminRevokeGlobalAdmin(targetUid: String, targetName: String) {
        if (!isPrimaryCloudAdmin) {
            _feedbackMessage.value = "إلغاء صلاحية الإشراف العالمي متاح للمشرف الأساسي فقط"
            return
        }
        if (targetUid.isBlank()) return
        viewModelScope.launch {
            val res = repo.adminRevokeGlobalAdmin(targetUid)
            _feedbackMessage.value = if (res.isSuccess) {
                "تم إلغاء الإشراف العالمي عن حساب $targetName"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun adminDeleteAllNonAdminUsers(onDone: () -> Unit = {}) {
        if (!isPrimaryCloudAdmin) {
            _feedbackMessage.value = "حذف جميع الحسابات متاح للمشرف الأساسي فقط"
            return
        }
        viewModelScope.launch {
            _adminUsersLoading.value = true
            val res = repo.adminDeleteAllNonAdminUsers(uid, userEmail)
            res.onSuccess { count ->
                _feedbackMessage.value = "تم حذف $count حساب نهائياً والإبقاء على حساب المشرف فقط ✓"
                reloadAdminUsers()
                onDone()
            }.onFailure { e ->
                _adminUsersLoading.value = false
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun postFajrWakeupGlobal(message: String, status: String = "waiting") {
        val prof = userProfile.value ?: return
        val safeName = prof.publicDisplayLabel()
        viewModelScope.launch {
            val res = repo.postFajrWakeup(uid, safeName, prof.governorate, message, status)
            _feedbackMessage.value = if (res.isSuccess) "تم نشر طلب إيقاظك لجميع المستخدمين 🤍" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun deleteFajrWakeup(entryId: String) {
        if (entryId.isBlank()) return
        viewModelScope.launch {
            val res = repo.deleteFajrWakeup(entryId)
            _feedbackMessage.value = if (res.isSuccess) "تم حذف طلبك من قائمة الإيقاظ" else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun isMemberAwakeToday(targetUid: String): Boolean {
        val today = CloudConstants.todayDateKey()
        val wokeFromList = fajrWakeups.value.any {
            it.userId == targetUid && it.dateKey == today &&
                (it.status == "prayed" || it.message.contains("خلاص صحي"))
        }
        val wokeFromSentPing = sentWakeupPings.value.any {
            it.receiverUid == targetUid && it.dateKey == today &&
                it.status in listOf("awake", "prayed")
        }
        val wokeFromAllAdminPings = adminAllWakeupPings.value.any {
            it.receiverUid == targetUid && it.dateKey == today &&
                it.status in listOf("awake", "prayed")
        }
        val prayedFajr = sohbaDirectory.value.any {
            it.userId == targetUid && it.hasPrayedToday("fajr", today)
        }
        return wokeFromList || wokeFromSentPing || wokeFromAllAdminPings || prayedFajr
    }

    fun sendUrgentWakeupAlarm(
        receiverUid: String,
        receiverName: String,
        customMessage: String = "",
        @Suppress("UNUSED_PARAMETER") isFajrWindowOpen: Boolean = true
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "إرسال منبه «أنت صاحي؟» متاح للمشرفين فقط"
            return
        }
        if (receiverUid.isBlank()) return
        if (receiverUid == uid) {
            _feedbackMessage.value = "لا يمكنك إرسال منبه لنفسك"
            return
        }
        if (isMemberAwakeToday(receiverUid)) {
            _feedbackMessage.value = "$receiverName خلاص صحي اليوم ✓ — التصحية مقفولة له"
            return
        }
        val myName = myPublicLabel()
        val msg = customMessage.ifBlank { "يلا قوم اصحى! $myName (الإدارة) بيصحّيك لصلاة الفجر ⏰" }
        viewModelScope.launch {
            val res = repo.sendWakeupPing(
                senderUid = uid,
                senderName = myName,
                receiverUid = receiverUid,
                receiverName = receiverName.ifBlank { "عضو الصحبة" },
                message = msg
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم تشغيل منبه «يلا قوم اصحى» على هاتف $receiverName فوراً 🔔"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun sendWakeupPing(
        receiver: CloudSohbaMember,
        message: String = "يلا قوم اصحى! أنت صاحي ولا لأ عشان صلاة الفجر؟ ⏰",
        @Suppress("UNUSED_PARAMETER") isFajrWindowOpen: Boolean = true
    ) {
        if (!isCloudAdmin) {
            _feedbackMessage.value = "إرسال منبه «أنت صاحي؟» متاح للمشرفين فقط"
            return
        }
        val receiverLabel = receiver.publicDisplayLabel()
        if (receiver.userId == uid) {
            _feedbackMessage.value = "لا يمكنك إرسال منبه لنفسك"
            return
        }
        if (isMemberAwakeToday(receiver.userId)) {
            _feedbackMessage.value = "$receiverLabel خلاص صحي اليوم ✓ — التصحية مقفولة له"
            return
        }
        val myName = myPublicLabel()
        viewModelScope.launch {
            val res = repo.sendWakeupPing(
                senderUid = uid,
                senderName = myName,
                receiverUid = receiver.userId,
                receiverName = receiverLabel,
                message = message
            )
            _feedbackMessage.value = if (res.isSuccess) {
                "تم إرسال منبه «يلا قوم اصحى» إلى $receiverLabel فوراً 🔔"
            } else friendlyCloudErrorAr(res.exceptionOrNull()!!)
        }
    }

    fun replyWakeupPing(ping: CloudWakeupPing, status: String, onPrayedLocally: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.replyWakeupPing(ping.id, status)
            res.onSuccess {
                if (status == "awake" || status == "prayed") {
                    val today = CloudConstants.todayDateKey()
                    com.example.notifications.FajrWakeHelper.markAwakeTodayForUid(appContext, uid, today)
                    repo.markMyFajrWakeupsAwake(uid, today)
                }
                if (status == "prayed") onPrayedLocally()
                val label = when (status) {
                    "awake" -> "تم إبلاغ الإدارة إنك صاحي ✓ — اتقفلت التصحية واتمسح طلبك"
                    "prayed" -> "تقبل الله الفجر! اتقفلت التصحية واتمسح طلبك ✓"
                    else -> "تم إبلاغ ${ping.senderName} إنك نايم شوية 😴"
                }
                _feedbackMessage.value = label
            }.onFailure { e ->
                _feedbackMessage.value = friendlyCloudErrorAr(e)
            }
        }
    }

    fun submitCloudQuizAttempt(
        quizKey: String,
        quizTitle: String,
        categoryLabel: String,
        score: Int,
        total: Int,
        earnedXp: Int,
        isGlobalQuiz: Boolean,
        showFailureToast: Boolean = true
    ) {
        val display = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
            ?: userDisplayFallback.takeIf { it.isNotBlank() }
            ?: myPublicLabel()
        viewModelScope.launch {
            val res = repo.submitQuizAttempt(
                userId = uid,
                userDisplayName = display,
                quizKey = quizKey,
                quizTitle = quizTitle,
                categoryLabel = categoryLabel,
                score = score,
                total = total,
                earnedXp = earnedXp,
                isGlobalQuiz = isGlobalQuiz
            )
            res.onSuccess { created ->
                if (created && isCloudAdmin) {
                    reloadAdminQuizAttempts()
                }
            }.onFailure { e ->
                android.util.Log.w("CloudSyncVM", "submitCloudQuizAttempt failed", e)
                if (showFailureToast) {
                    _feedbackMessage.value = "تعذر مزامنة نتيجة المسابقة: ${friendlyCloudErrorAr(e)}"
                }
            }
        }
    }
}
