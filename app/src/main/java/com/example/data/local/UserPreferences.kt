package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sohba_prefs")

data class UserPrefsState(
    val isLoggedIn: Boolean = false,
    val showWelcomeAfterLogin: Boolean = false,
    val userPhoneOrEmail: String = "",
    val activeAdminName: String = "",
    val userName: String = "المستخدم الصالح",
    val userBio: String = "أحب الثبات على الصلاة ورفقة الخير",
    val avatarIndex: Int = 0,
    val totalXp: Int = 0,
    val weeklyXp: Int = 0,
    val streakDays: Int = 5,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1f,
    val highContrast: Boolean = false,
    val hideFromLeaderboard: Boolean = false,
    val cityId: String = "cairo",
    val useGps: Boolean = false,
    val gpsLat: Double = 30.0444,
    val gpsLon: Double = 31.2357,
    val gpsLabel: String = "",
    val calculationMethod: String = "egypt",
    val preAdhanMinutes: Int = 10,
    val selectedMuadhinId: String = "makkah",
    val prayerNotificationsEnabled: Boolean = true,
    val adhkarRemindersEnabled: Boolean = true,
    val fastingRemindersEnabled: Boolean = true,
    val selectedReciterId: String = "alafasy",
    val khatmahTargetDays: Int = 30,
    val khatmahPagesRead: Int = 24,
    val tasbihLifetimeCount: Int = 462,
    val tasbihSoundEnabled: Boolean = false,
    val tasbihHapticsEnabled: Boolean = true,
    val notifPromptDismissed: Boolean = false,
    val baqarahLastTwoReadDate: String = "",
    val fridaySalawatCount: Int = 0,
    val fajrCheckinDate: String = "",
    val fajrCheckinStatus: String = "",
    val wirdStartSurah: Int = 1,
    val wirdStartPage: Int = 1,
    val wirdPagesCount: Int = 4,
    val wirdCompletedDate: String = "",
    val gender: String = "", // "male" or "female"
    val halfHourDhikrEnabled: Boolean = true,
    val activeUid: String = "",
    val prayerReminderFajr: Boolean = true,
    val prayerReminderDhuhr: Boolean = true,
    val prayerReminderAsr: Boolean = true,
    val prayerReminderMaghrib: Boolean = true,
    val prayerReminderIsha: Boolean = true,
    val autoFajrWakeEnabled: Boolean = true,
    val autoFajrWakeMinutesBefore: Int = 10,
    val autoFajrWakeDurationMinutes: Int = 5, // 0 = continuous until stopped manually
    val autoFajrWakeToneUri: String = "preset:alarm",
    val autoFajrWakeToneLabel: String = "نغمة المنبه الافتراضية"
) {
    fun isPrayerReminderEnabled(prayerKey: String): Boolean = when (prayerKey) {
        "fajr" -> prayerReminderFajr
        "dhuhr" -> prayerReminderDhuhr
        "asr" -> prayerReminderAsr
        "maghrib" -> prayerReminderMaghrib
        "isha" -> prayerReminderIsha
        else -> true
    }
}

class UserPreferences(private val context: Context) {
    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val SHOW_WELCOME = booleanPreferencesKey("show_welcome")
        val PHONE_OR_EMAIL = stringPreferencesKey("phone_or_email")
        val ACTIVE_ADMIN_NAME = stringPreferencesKey("active_admin_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_BIO = stringPreferencesKey("user_bio")
        val AVATAR_INDEX = intPreferencesKey("avatar_index")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val WEEKLY_XP = intPreferencesKey("weekly_xp")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val HIDE_FROM_LEADERBOARD = booleanPreferencesKey("hide_from_leaderboard")
        val CITY_ID = stringPreferencesKey("city_id")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val GPS_LAT = doublePreferencesKey("gps_lat")
        val GPS_LON = doublePreferencesKey("gps_lon")
        val GPS_LABEL = stringPreferencesKey("gps_label")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val PRE_ADHAN_MIN = intPreferencesKey("pre_adhan_min")
        val MUADHIN_ID = stringPreferencesKey("muadhin_id")
        val PRAYER_NOTIF = booleanPreferencesKey("prayer_notif")
        val ADHKAR_REM = booleanPreferencesKey("adhkar_rem")
        val FASTING_REM = booleanPreferencesKey("fasting_rem")
        val RECITER_ID = stringPreferencesKey("reciter_id")
        val KHATMAH_DAYS = intPreferencesKey("khatmah_days")
        val KHATMAH_PAGES = intPreferencesKey("khatmah_pages")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total")
        val TASBIH_SOUND = booleanPreferencesKey("tasbih_sound")
        val TASBIH_HAPTICS = booleanPreferencesKey("tasbih_haptics")
        val NOTIF_PROMPT_DISMISSED = booleanPreferencesKey("notif_prompt_dismissed")
        val BAQARAH_READ_DATE = stringPreferencesKey("baqarah_read_date")
        val FRIDAY_SALAWAT_COUNT = intPreferencesKey("friday_salawat_count")
        val FAJR_CHECKIN_DATE = stringPreferencesKey("fajr_checkin_date")
        val FAJR_CHECKIN_STATUS = stringPreferencesKey("fajr_checkin_status")
        val WIRD_START_SURAH = intPreferencesKey("wird_start_surah")
        val WIRD_START_PAGE = intPreferencesKey("wird_start_page")
        val WIRD_PAGES_COUNT = intPreferencesKey("wird_pages_count")
        val WIRD_COMPLETED_DATE = stringPreferencesKey("wird_completed_date")
        val GENDER = stringPreferencesKey("user_gender")
        val HALF_HOUR_DHIKR = booleanPreferencesKey("half_hour_dhikr_enabled")
        val ACTIVE_UID = stringPreferencesKey("active_uid")
        val REM_FAJR = booleanPreferencesKey("prayer_rem_fajr")
        val REM_DHUHR = booleanPreferencesKey("prayer_rem_dhuhr")
        val REM_ASR = booleanPreferencesKey("prayer_rem_asr")
        val REM_MAGHRIB = booleanPreferencesKey("prayer_rem_maghrib")
        val REM_ISHA = booleanPreferencesKey("prayer_rem_isha")
        val AUTO_FAJR_WAKE_ENABLED = booleanPreferencesKey("auto_fajr_wake_enabled")
        val AUTO_FAJR_WAKE_MINUTES = intPreferencesKey("auto_fajr_wake_minutes")
        val AUTO_FAJR_WAKE_DURATION = intPreferencesKey("auto_fajr_wake_duration")
        val AUTO_FAJR_WAKE_TONE_URI = stringPreferencesKey("auto_fajr_wake_tone_uri")
        val AUTO_FAJR_WAKE_TONE_LABEL = stringPreferencesKey("auto_fajr_wake_tone_label")
    }

    val state: Flow<UserPrefsState> = context.dataStore.data.map { p ->
        UserPrefsState(
            isLoggedIn = p[Keys.IS_LOGGED_IN] ?: false,
            showWelcomeAfterLogin = p[Keys.SHOW_WELCOME] ?: false,
            userPhoneOrEmail = p[Keys.PHONE_OR_EMAIL] ?: "",
            activeAdminName = p[Keys.ACTIVE_ADMIN_NAME] ?: "",
            userName = p[Keys.USER_NAME] ?: "المستخدم الصالح",
            userBio = p[Keys.USER_BIO] ?: "أحب الثبات على الصلاة ورفقة الخير",
            avatarIndex = p[Keys.AVATAR_INDEX] ?: 0,
            totalXp = p[Keys.TOTAL_XP] ?: 0,
            weeklyXp = p[Keys.WEEKLY_XP] ?: 0,
            streakDays = p[Keys.STREAK_DAYS] ?: 5,
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM),
            fontScale = p[Keys.FONT_SCALE] ?: 1f,
            highContrast = p[Keys.HIGH_CONTRAST] ?: false,
            hideFromLeaderboard = p[Keys.HIDE_FROM_LEADERBOARD] ?: false,
            cityId = p[Keys.CITY_ID] ?: "cairo",
            useGps = p[Keys.USE_GPS] ?: false,
            gpsLat = p[Keys.GPS_LAT] ?: 30.0444,
            gpsLon = p[Keys.GPS_LON] ?: 31.2357,
            gpsLabel = p[Keys.GPS_LABEL] ?: "",
            calculationMethod = p[Keys.CALC_METHOD] ?: "egypt",
            preAdhanMinutes = p[Keys.PRE_ADHAN_MIN] ?: 10,
            selectedMuadhinId = p[Keys.MUADHIN_ID] ?: "makkah",
            prayerNotificationsEnabled = p[Keys.PRAYER_NOTIF] ?: true,
            adhkarRemindersEnabled = p[Keys.ADHKAR_REM] ?: true,
            fastingRemindersEnabled = p[Keys.FASTING_REM] ?: true,
            selectedReciterId = p[Keys.RECITER_ID] ?: "alafasy",
            khatmahTargetDays = p[Keys.KHATMAH_DAYS] ?: 30,
            khatmahPagesRead = p[Keys.KHATMAH_PAGES] ?: 24,
            tasbihLifetimeCount = p[Keys.TASBIH_TOTAL] ?: 462,
            tasbihSoundEnabled = p[Keys.TASBIH_SOUND] ?: false,
            tasbihHapticsEnabled = p[Keys.TASBIH_HAPTICS] ?: true,
            notifPromptDismissed = p[Keys.NOTIF_PROMPT_DISMISSED] ?: false,
            baqarahLastTwoReadDate = p[Keys.BAQARAH_READ_DATE] ?: "",
            fridaySalawatCount = p[Keys.FRIDAY_SALAWAT_COUNT] ?: 0,
            fajrCheckinDate = p[Keys.FAJR_CHECKIN_DATE] ?: "",
            fajrCheckinStatus = p[Keys.FAJR_CHECKIN_STATUS] ?: "",
            wirdStartSurah = p[Keys.WIRD_START_SURAH] ?: 1,
            wirdStartPage = (p[Keys.WIRD_START_PAGE] ?: 1).coerceIn(1, 604),
            wirdPagesCount = (p[Keys.WIRD_PAGES_COUNT] ?: 4).coerceIn(1, 40),
            wirdCompletedDate = p[Keys.WIRD_COMPLETED_DATE] ?: "",
            gender = p[Keys.GENDER] ?: "",
            halfHourDhikrEnabled = p[Keys.HALF_HOUR_DHIKR] ?: true,
            activeUid = p[Keys.ACTIVE_UID] ?: "",
            prayerReminderFajr = p[Keys.REM_FAJR] ?: true,
            prayerReminderDhuhr = p[Keys.REM_DHUHR] ?: true,
            prayerReminderAsr = p[Keys.REM_ASR] ?: true,
            prayerReminderMaghrib = p[Keys.REM_MAGHRIB] ?: true,
            prayerReminderIsha = p[Keys.REM_ISHA] ?: true,
            autoFajrWakeEnabled = p[Keys.AUTO_FAJR_WAKE_ENABLED] ?: true,
            autoFajrWakeMinutesBefore = (p[Keys.AUTO_FAJR_WAKE_MINUTES] ?: 10).coerceIn(5, 60),
            autoFajrWakeDurationMinutes = (p[Keys.AUTO_FAJR_WAKE_DURATION] ?: 5).let { if (it <= 0) 0 else it.coerceIn(1, 30) },
            autoFajrWakeToneUri = p[Keys.AUTO_FAJR_WAKE_TONE_URI] ?: "preset:alarm",
            autoFajrWakeToneLabel = p[Keys.AUTO_FAJR_WAKE_TONE_LABEL] ?: "نغمة المنبه الافتراضية"
        )
    }

    suspend fun completeLogin(name: String, phoneOrEmail: String, cityId: String, avatarIndex: Int) {
        context.dataStore.edit { p ->
            p[Keys.IS_LOGGED_IN] = true
            p[Keys.SHOW_WELCOME] = true
            p[Keys.USER_NAME] = name.trim().ifEmpty { "المستخدم الصالح" }
            p[Keys.PHONE_OR_EMAIL] = phoneOrEmail.trim()
            p[Keys.CITY_ID] = cityId
            p[Keys.AVATAR_INDEX] = avatarIndex
        }
    }

    suspend fun logout() {
        context.dataStore.edit { p ->
            p[Keys.IS_LOGGED_IN] = false
            p[Keys.SHOW_WELCOME] = false
            p[Keys.ACTIVE_ADMIN_NAME] = ""
            p[Keys.ACTIVE_UID] = ""
            p[Keys.USER_NAME] = "المستخدم الصالح"
            p[Keys.PHONE_OR_EMAIL] = ""
            p[Keys.GENDER] = ""
            p[Keys.AVATAR_INDEX] = 0
            p[Keys.TOTAL_XP] = 0
            p[Keys.WEEKLY_XP] = 0
            p[Keys.STREAK_DAYS] = 0
        }
    }

    suspend fun clearForNewAccount(newUid: String) {
        context.dataStore.edit { p ->
            p[Keys.ACTIVE_UID] = newUid
            p[Keys.USER_NAME] = "المستخدم الصالح"
            p[Keys.PHONE_OR_EMAIL] = ""
            p[Keys.ACTIVE_ADMIN_NAME] = ""
            p[Keys.GENDER] = ""
            p[Keys.AVATAR_INDEX] = 0
            p[Keys.TOTAL_XP] = 0
            p[Keys.WEEKLY_XP] = 0
            p[Keys.STREAK_DAYS] = 0
            p[Keys.USER_BIO] = "أحب الثبات على الصلاة ورفقة الخير"
        }
    }

    suspend fun syncAccountProfile(
        uid: String,
        name: String,
        phonePrefix4: String,
        gender: String,
        avatarIndex: Int,
        xp: Int,
        streakDays: Int
    ) {
        context.dataStore.edit { p ->
            p[Keys.ACTIVE_UID] = uid
            p[Keys.IS_LOGGED_IN] = true
            p[Keys.USER_NAME] = name.trim().ifEmpty { "المستخدم الصالح" }
            p[Keys.PHONE_OR_EMAIL] = phonePrefix4.trim()
            p[Keys.GENDER] = if (gender == "female") "female" else "male"
            p[Keys.AVATAR_INDEX] = avatarIndex
            p[Keys.TOTAL_XP] = xp.coerceAtLeast(0)
            p[Keys.STREAK_DAYS] = streakDays.coerceAtLeast(0)
        }
    }

    suspend fun dismissWelcome() {
        context.dataStore.edit { it[Keys.SHOW_WELCOME] = false }
    }

    suspend fun setActiveAdminName(name: String) {
        context.dataStore.edit { it[Keys.ACTIVE_ADMIN_NAME] = name.trim() }
    }

    suspend fun setUserXp(totalXp: Int) {
        context.dataStore.edit { p ->
            p[Keys.TOTAL_XP] = totalXp.coerceAtLeast(0)
        }
    }

    suspend fun setCustomWird(startSurah: Int, pagesCount: Int, startPage: Int? = null) {
        context.dataStore.edit { p ->
            p[Keys.WIRD_START_SURAH] = startSurah.coerceIn(1, 114)
            p[Keys.WIRD_PAGES_COUNT] = pagesCount.coerceIn(1, 40)
            if (startPage != null) {
                p[Keys.WIRD_START_PAGE] = startPage.coerceIn(1, 604)
            }
        }
    }

    suspend fun setWirdStartPage(startPage: Int, startSurah: Int? = null) {
        context.dataStore.edit { p ->
            p[Keys.WIRD_START_PAGE] = startPage.coerceIn(1, 604)
            if (startSurah != null) {
                p[Keys.WIRD_START_SURAH] = startSurah.coerceIn(1, 114)
            }
        }
    }

    suspend fun setWirdCompletedDate(dateKey: String) {
        context.dataStore.edit { p ->
            p[Keys.WIRD_COMPLETED_DATE] = dateKey
        }
    }

    suspend fun setGender(gender: String) {
        context.dataStore.edit { p ->
            p[Keys.GENDER] = if (gender == "female") "female" else "male"
        }
    }

    suspend fun setHalfHourDhikrEnabled(enabled: Boolean) {
        context.dataStore.edit { p ->
            p[Keys.HALF_HOUR_DHIKR] = enabled
        }
    }

    suspend fun addXp(delta: Int) {
        context.dataStore.edit { p ->
            val currentTotal = p[Keys.TOTAL_XP] ?: 0
            val currentWeekly = p[Keys.WEEKLY_XP] ?: 0
            p[Keys.TOTAL_XP] = (currentTotal + delta).coerceAtLeast(0)
            p[Keys.WEEKLY_XP] = (currentWeekly + delta).coerceAtLeast(0)
        }
    }

    suspend fun updateProfile(name: String, bio: String, avatarIndex: Int) {
        context.dataStore.edit { p ->
            p[Keys.USER_NAME] = name.trim().ifEmpty { "المستخدم الصالح" }
            p[Keys.USER_BIO] = bio.trim()
            p[Keys.AVATAR_INDEX] = avatarIndex
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setHideFromLeaderboard(hidden: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_FROM_LEADERBOARD] = hidden }
    }

    suspend fun setCity(cityId: String) {
        context.dataStore.edit {
            it[Keys.CITY_ID] = cityId
            it[Keys.USE_GPS] = false
        }
    }

    suspend fun setGpsLocation(lat: Double, lon: Double, label: String) {
        context.dataStore.edit {
            it[Keys.USE_GPS] = true
            it[Keys.GPS_LAT] = lat
            it[Keys.GPS_LON] = lon
            it[Keys.GPS_LABEL] = label
        }
    }

    suspend fun setCalculationMethod(methodKey: String) {
        context.dataStore.edit { it[Keys.CALC_METHOD] = methodKey }
    }

    suspend fun setPreAdhanMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.PRE_ADHAN_MIN] = minutes }
    }

    suspend fun setMuadhin(muadhinId: String) {
        context.dataStore.edit { it[Keys.MUADHIN_ID] = muadhinId }
    }

    suspend fun setNotificationPrefs(prayer: Boolean, adhkar: Boolean, fasting: Boolean) {
        context.dataStore.edit {
            it[Keys.PRAYER_NOTIF] = prayer
            it[Keys.ADHKAR_REM] = adhkar
            it[Keys.FASTING_REM] = fasting
        }
    }

    suspend fun setReciter(reciterId: String) {
        context.dataStore.edit { it[Keys.RECITER_ID] = reciterId }
    }

    suspend fun updateKhatmah(targetDays: Int, pagesRead: Int) {
        context.dataStore.edit {
            it[Keys.KHATMAH_DAYS] = targetDays.coerceIn(7, 365)
            it[Keys.KHATMAH_PAGES] = pagesRead.coerceIn(0, 604)
        }
    }

    suspend fun incrementTasbihTotal() {
        context.dataStore.edit {
            it[Keys.TASBIH_TOTAL] = (it[Keys.TASBIH_TOTAL] ?: 462) + 1
        }
    }

    suspend fun setTasbihFeedback(sound: Boolean, haptics: Boolean) {
        context.dataStore.edit {
            it[Keys.TASBIH_SOUND] = sound
            it[Keys.TASBIH_HAPTICS] = haptics
        }
    }

    suspend fun setNotifPromptDismissed(dismissed: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_PROMPT_DISMISSED] = dismissed }
    }

    suspend fun setBaqarahLastTwoReadDate(dateKey: String) {
        context.dataStore.edit { it[Keys.BAQARAH_READ_DATE] = dateKey }
    }

    suspend fun incrementFridaySalawat() {
        context.dataStore.edit {
            it[Keys.FRIDAY_SALAWAT_COUNT] = (it[Keys.FRIDAY_SALAWAT_COUNT] ?: 0) + 1
        }
    }

    suspend fun resetFridaySalawat() {
        context.dataStore.edit { it[Keys.FRIDAY_SALAWAT_COUNT] = 0 }
    }

    suspend fun setFajrCheckin(dateKey: String, status: String) {
        context.dataStore.edit {
            it[Keys.FAJR_CHECKIN_DATE] = dateKey
            it[Keys.FAJR_CHECKIN_STATUS] = status
        }
    }

    suspend fun setPrayerReminderEnabled(prayerKey: String, enabled: Boolean) {
        val key = when (prayerKey) {
            "fajr" -> Keys.REM_FAJR
            "dhuhr" -> Keys.REM_DHUHR
            "asr" -> Keys.REM_ASR
            "maghrib" -> Keys.REM_MAGHRIB
            "isha" -> Keys.REM_ISHA
            else -> return
        }
        context.dataStore.edit { p ->
            p[key] = enabled
        }
    }

    suspend fun setAllPrayerRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { p ->
            p[Keys.PRAYER_NOTIF] = enabled
            p[Keys.REM_FAJR] = enabled
            p[Keys.REM_DHUHR] = enabled
            p[Keys.REM_ASR] = enabled
            p[Keys.REM_MAGHRIB] = enabled
            p[Keys.REM_ISHA] = enabled
        }
    }

    suspend fun setAutoFajrWakeSettings(enabled: Boolean, minutesBefore: Int) {
        context.dataStore.edit { p ->
            p[Keys.AUTO_FAJR_WAKE_ENABLED] = enabled
            p[Keys.AUTO_FAJR_WAKE_MINUTES] = minutesBefore.coerceIn(5, 60)
        }
    }

    suspend fun setAutoFajrWakeDuration(durationMinutes: Int) {
        val safe = if (durationMinutes <= 0) 0 else durationMinutes.coerceIn(1, 30)
        context.dataStore.edit { p ->
            p[Keys.AUTO_FAJR_WAKE_DURATION] = safe
        }
    }

    suspend fun setAutoFajrWakeTone(uriString: String, label: String) {
        context.dataStore.edit { p ->
            p[Keys.AUTO_FAJR_WAKE_TONE_URI] = uriString.trim().ifBlank { "preset:alarm" }
            p[Keys.AUTO_FAJR_WAKE_TONE_LABEL] = label.trim().ifBlank { "نغمة المنبه الافتراضية" }
        }
    }
}

