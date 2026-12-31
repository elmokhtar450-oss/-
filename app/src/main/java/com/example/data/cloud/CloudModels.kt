package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val fullPhone: String = "",
    val email: String = "",
    val country: String = "مصر",
    val governorate: String = "القاهرة",
    val useGps: Boolean = false,
    val xp: Int = 0,
    val streakDays: Int = 0,
    val activeAccount: Boolean = true,
    val profileCompleted: Boolean = false,
    val gender: String = "male", // "male" or "female"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun publicDisplayLabel(): String =
        CloudConstants.publicLabelFor(gender, displayName, fullPhone)
}

@Keep
@IgnoreExtraProperties
data class CloudSohbaMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val phonePrefix4: String = "",
    val country: String = "",
    val governorate: String = "",
    val xp: Int = 0,
    val streakDays: Int = 0,
    val activeAccount: Boolean = true,
    val prayedFajr: Boolean = false,
    val prayedDhuhr: Boolean = false,
    val prayedAsr: Boolean = false,
    val prayedMaghrib: Boolean = false,
    val prayedIsha: Boolean = false,
    val lastPrayerDate: String = "",
    val avatarIndex: Int = 0,
    val gender: String = "male",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun maskedPhoneDisplay(): String {
        val digits = phonePrefix4.filter { it.isDigit() }.take(4)
        return if (digits.isEmpty()) "••••" else "$digits••••"
    }

    /**
     * Strict female privacy guarantee: NEVER expose a female member's name anywhere
     * in Sohba, leaderboard, wake-up alerts, reminders, or Khatmah! Only first 4 digits.
     */
    fun publicDisplayLabel(): String =
        CloudConstants.publicLabelFor(gender, displayName, phonePrefix4)

    fun hasPrayedToday(prayerKey: String, todayKey: String): Boolean {
        if (lastPrayerDate != todayKey) return false
        return when (prayerKey) {
            "fajr" -> prayedFajr
            "dhuhr" -> prayedDhuhr
            "asr" -> prayedAsr
            "maghrib" -> prayedMaghrib
            "isha" -> prayedIsha
            else -> false
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CloudAppConfig(
    @DocumentId val id: String = "",
    val configKey: String = "",
    val title: String = "",
    val value: String = "",
    val category: String = "texts",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDailyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "عام",
    val xpReward: Int = 10,
    val targetCount: Int = 1,
    val sortOrder: Int = 0,
    val activeTask: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDailyProgramPost(
    @DocumentId val id: String = "",
    val sectionKey: String = "",
    val title: String = "",
    val body: String = "",
    val subtitle: String = "",
    val optionsJson: String = "",
    val correctOptionIndex: Int = -1,
    val answerText: String = "",
    val sortOrder: Int = 0,
    val dateKey: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = "normal",
    val activeAnnouncement: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPrayerReminder(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val receiverUid: String = "",
    val receiverName: String = "",
    val prayerKey: String = "fajr",
    val prayerLabel: String = "الفجر",
    val message: String = "",
    val status: String = "pending",
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudKhatmahMeta(
    @DocumentId val id: String = "",
    val roundNumber: Int = 1,
    val completedCount: Int = 0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudKhatmahJuz(
    @DocumentId val id: String = "",
    val roundNumber: Int = 1,
    val juzNumber: Int = 1,
    val status: String = "available",
    val ownerUid: String = "",
    val ownerName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFajrWakeup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val governorate: String = "",
    val message: String = "",
    val status: String = "waiting",
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudWakeupPing(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val receiverUid: String = "",
    val receiverName: String = "",
    val message: String = "",
    val status: String = "pending", // pending, awake, prayed, sleeping
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudQuizAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userDisplayName: String = "",
    val quizKey: String = "",
    val quizTitle: String = "",
    val categoryLabel: String = "",
    val score: Int = 0,
    val total: Int = 1,
    val earnedXp: Int = 0,
    val isGlobalQuiz: Boolean = false,
    @ServerTimestamp val completedAt: Timestamp? = null
)

data class PrayerOptionItem(
    val key: String,
    val labelAr: String,
    val defaultMsg: String
)

object CloudConstants {
    const val ADMIN_BOOTSTRAP_EMAIL = "elmokhtar450@gmail.com"

    val FIVE_PRAYERS = listOf(
        PrayerOptionItem("fajr", "الفجر", "يلا قوم صلي الفجر 🤍 جزاك الله خيراً"),
        PrayerOptionItem("dhuhr", "الظهر", "تذكير بصلاة الظهر 🤍 لا تؤخرها"),
        PrayerOptionItem("asr", "العصر", "تذكير بصلاة العصر 🤍 حافظ على الصلاة الوسطى"),
        PrayerOptionItem("maghrib", "المغرب", "أذن المغرب 🤍 يلا قوم صلي في وقتها"),
        PrayerOptionItem("isha", "العشاء", "تذكير بصلاة العشاء 🤍 اختم يومك بخشوع")
    )

    val JUZ_START_MAP: Map<Int, Pair<Int, Int>> = mapOf(
        1 to (1 to 1),
        2 to (2 to 142),
        3 to (2 to 253),
        4 to (3 to 93),
        5 to (4 to 24),
        6 to (4 to 148),
        7 to (5 to 82),
        8 to (6 to 111),
        9 to (7 to 88),
        10 to (8 to 41),
        11 to (9 to 93),
        12 to (11 to 6),
        13 to (12 to 53),
        14 to (15 to 1),
        15 to (17 to 1),
        16 to (18 to 75),
        17 to (21 to 1),
        18 to (23 to 1),
        19 to (25 to 21),
        20 to (27 to 56),
        21 to (29 to 46),
        22 to (33 to 31),
        23 to (36 to 28),
        24 to (39 to 32),
        25 to (41 to 47),
        26 to (46 to 1),
        27 to (51 to 31),
        28 to (58 to 1),
        29 to (67 to 1),
        30 to (78 to 1)
    )

    /**
     * Exact standard Madani Mushaf (604-page) start..end page ranges for every Juz (1..30).
     */
    val JUZ_PAGE_RANGES: Map<Int, Pair<Int, Int>> = mapOf(
        1 to (1 to 21),
        2 to (22 to 41),
        3 to (42 to 61),
        4 to (62 to 81),
        5 to (82 to 101),
        6 to (102 to 121),
        7 to (122 to 141),
        8 to (142 to 161),
        9 to (162 to 181),
        10 to (182 to 201),
        11 to (202 to 221),
        12 to (222 to 241),
        13 to (242 to 261),
        14 to (262 to 281),
        15 to (282 to 301),
        16 to (302 to 321),
        17 to (322 to 341),
        18 to (342 to 361),
        19 to (362 to 381),
        20 to (382 to 401),
        21 to (402 to 421),
        22 to (422 to 441),
        23 to (442 to 461),
        24 to (462 to 481),
        25 to (482 to 501),
        26 to (502 to 521),
        27 to (522 to 541),
        28 to (542 to 561),
        29 to (562 to 581),
        30 to (582 to 604)
    )

    val COUNTRIES_AND_GOVERNORATES: Map<String, List<String>> = linkedMapOf(
        "مصر" to listOf(
            "القاهرة", "الجيزة", "الإسكندرية", "القليوبية", "الدقهلية", "الشرقية",
            "الغربية", "المنوفية", "البحيرة", "كفر الشيخ", "دمياط", "بورسعيد",
            "الإسماعيلية", "السويس", "الفيوم", "بني سويف", "المنيا", "أسيوط",
            "سوهاج", "قنا", "الأقصر", "أسوان", "البحر الأحمر", "مطروح", "شمال سيناء", "جنوب سيناء"
        ),
        "السعودية" to listOf("الرياض", "مكة المكرمة", "المدينة المنورة", "جدة", "الدمام", "الخبر", "تبوك", "أبها", "القصيم", "الطائف"),
        "الإمارات" to listOf("دبي", "أبوظبي", "الشارقة", "عجمان", "رأس الخيمة", "الفجيرة", "أم القيوين"),
        "الكويت" to listOf("العاصمة", "حولي", "الأحمدي", "الفروانية", "الجهراء", "مبارك الكبير"),
        "قطر" to listOf("الدوحة", "الريان", "الوكرة", "الخور", "الشمال"),
        "البحرين" to listOf("المنامة", "المحرق", "الشمالية", "الجنوبية"),
        "عمان" to listOf("مسقط", "صلالة", "صحار", "نزوى", "صور"),
        "الأردن" to listOf("عمان", "إربد", "الزرقاء", "العقبة", "الكرك", "السلط"),
        "فلسطين" to listOf("القدس", "غزة", "رام الله", "نابلس", "الخليل", "جنين", "بيـت لحم"),
        "العراق" to listOf("بغداد", "البصرة", "الموصل", "أربيل", "النجف", "كربلاء"),
        "سوريا" to listOf("دمشق", "حلب", "حمص", "اللاذقية", "حماة"),
        "لبنان" to listOf("بيروت", "طرابلس", "صيدا", "صور", "زحلة"),
        "المغرب" to listOf("الرباط", "الدار البيضاء", "فاس", "مراكش", "طنجة", "أكادير"),
        "الجزائر" to listOf("الجزائر العاصمة", "وهران", "قسنطينة", "عنابة", "سطيف"),
        "تونس" to listOf("تونس العاصمة", "صفاقس", "سوسة", "القيروان", "بنزرت"),
        "ليبيا" to listOf("طرابلس", "بنغازي", "مصراتة", "سبها"),
        "السودان" to listOf("الخرطوم", "أم درمان", "بورتسودان", "مدني", "الأبيض"),
        "اليمن" to listOf("صنعاء", "عدن", "تعز", "حضرموت", "إب"),
        "أخرى" to listOf("المدينة الرئيسية", "خارج الوطن العربي")
    )

    fun extractFirstFourDigits(rawPhone: String): String {
        return rawPhone.filter { it.isDigit() }.take(4)
    }

    fun publicLabelFor(gender: String, realName: String, phoneOrPrefix: String): String {
        val prefix4 = extractFirstFourDigits(phoneOrPrefix)
        return if (gender == "female") {
            if (prefix4.isNotEmpty()) prefix4 else "••••"
        } else {
            realName.trim().ifBlank { if (prefix4.isNotEmpty()) prefix4 else "عضو الصحبة" }
        }
    }

    fun todayDateKey(): String {
        val cal = java.util.Calendar.getInstance()
        val y = cal.get(java.util.Calendar.YEAR)
        val m = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(java.util.Locale.US, y, m, d)
    }
}
