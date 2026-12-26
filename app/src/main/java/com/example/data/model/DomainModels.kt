package com.example.data.model

enum class PrayerType(val key: String, val labelAr: String, val isTrackable: Boolean = true) {
    FAJR("fajr", "الفجر"),
    SUNRISE("sunrise", "الشروق", isTrackable = false),
    DHUHR("dhuhr", "الظهر"),
    ASR("asr", "العصر"),
    MAGHRIB("maghrib", "المغرب"),
    ISHA("isha", "العشاء")
}

enum class PrayerStatus(val key: String, val labelAr: String, val points: Int) {
    PENDING("pending", "لم تُسجَّل", 0),
    ON_TIME("on_time", "في وقتها", 15),
    IN_MOSQUE("in_mosque", "في الجماعة", 25),
    MISSED("missed", "فاتت", 0);

    companion object {
        fun fromKey(key: String): PrayerStatus =
            entries.firstOrNull { it.key == key } ?: PENDING
    }
}

enum class CalculationMethod(
    val key: String,
    val labelAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null
) {
    EGYPT("egypt", "الهيئة المصرية للمساحة", 19.5, 17.5),
    MAKKAH("makkah", "أم القرى (مكة المكرمة)", 18.5, 0.0, 90),
    MWL("mwl", "رابطة العالم الإسلامي", 18.0, 17.0),
    KARACHI("karachi", "جامعة العلوم الإسلامية (كراتشي)", 18.0, 18.0),
    ISNA("isna", "الجمعية الإسلامية (ISNA)", 15.0, 15.0);

    companion object {
        fun fromKey(key: String): CalculationMethod =
            entries.firstOrNull { it.key == key } ?: EGYPT
    }
}

data class CityPreset(
    val id: String,
    val nameAr: String,
    val countryAr: String,
    val lat: Double,
    val lon: Double,
    val timeZoneId: String
)

val CityPresets = listOf(
    CityPreset("cairo", "القاهرة", "مصر", 30.0444, 31.2357, "Africa/Cairo"),
    CityPreset("alex", "الإسكندرية", "مصر", 31.2001, 29.9187, "Africa/Cairo"),
    CityPreset("makkah", "مكة المكرمة", "السعودية", 21.4225, 39.8262, "Asia/Riyadh"),
    CityPreset("madinah", "المدينة المنورة", "السعودية", 24.4672, 39.6112, "Asia/Riyadh"),
    CityPreset("riyadh", "الرياض", "السعودية", 24.7136, 46.6753, "Asia/Riyadh"),
    CityPreset("dubai", "دبي", "الإمارات", 25.2048, 55.2708, "Asia/Dubai"),
    CityPreset("amman", "عمّان", "الأردن", 31.9454, 35.9284, "Asia/Amman"),
    CityPreset("rabat", "الرباط", "المغرب", 34.0209, -6.8416, "Africa/Casablanca"),
    CityPreset("istanbul", "إسطنبول", "تركيا", 41.0082, 28.9784, "Europe/Istanbul")
)

data class UserLevelInfo(
    val titleAr: String,
    val badgeTitle: String,
    val minXp: Int,
    val nextXp: Int,
    val levelNumber: Int
)

fun computeLevel(xp: Int): UserLevelInfo = when {
    xp >= 2500 -> UserLevelInfo("نجم الصحبة", "وسام الثريا", 2500, 5000, 5)
    xp >= 1200 -> UserLevelInfo("مميز", "وسام النور", 1200, 2500, 4)
    xp >= 600 -> UserLevelInfo("متقدم", "وسام المثابرة", 600, 1200, 3)
    xp >= 200 -> UserLevelInfo("مجتهد", "وسام الهمة", 200, 600, 2)
    else -> UserLevelInfo("مبتدئ", "بذرة الخير", 0, 200, 1)
}

enum class AdminRole(val key: String, val labelAr: String, val descAr: String) {
    SUPER_ADMIN("super", "المشرف العام", "كامل الصلاحيات وإدارة المشرفين والسجل"),
    CONTENT_ADMIN("content", "مشرف المحتوى", "إدارة الأذكار والمؤذنين والتلاوات"),
    QUIZ_ADMIN("quiz", "مشرف المسابقات", "إنشاء المسابقات وإدارة الأسئلة والجوائز"),
    MOD_ADMIN("mod", "مشرف الإشراف", "إدارة الحسابات والتنبيهات العامة")
}

data class MuadhinInfo(
    val id: String,
    val nameAr: String,
    val originAr: String,
    val sampleUrl: String
)

data class ReciterInfo(
    val id: String,
    val nameAr: String,
    val styleAr: String,
    val serverBaseUrl: String,
    val fallbackUrlProvider: ((Int) -> String)? = null
)

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val revelationType: String,
    val ayahCount: Int,
    val juzStart: Int,
    val hasFullText: Boolean = true
)

data class AyahItem(
    val numberInSurah: Int,
    val text: String,
    val tafsir: String,
    val reflection: String,
    val juz: Int = 0,
    val page: Int = 0
)

data class DailyInspiration(
    val id: Int,
    val typeLabel: String,
    val text: String,
    val source: String
)

data class BadgeItem(
    val id: String,
    val titleAr: String,
    val descAr: String,
    val unlocked: Boolean
)
