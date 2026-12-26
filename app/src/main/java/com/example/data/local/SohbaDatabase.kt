package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PrayerLogEntity::class,
        AdhkarItemEntity::class,
        TasbihFormulaEntity::class,
        MemorizedVerseEntity::class,
        BookmarkEntity::class,
        SohbaCircleEntity::class,
        SohbaMemberEntity::class,
        NudgeEntity::class,
        KhatmahJuzEntity::class,
        QuizEntity::class,
        QuizQuestionEntity::class,
        QuizAttemptEntity::class,
        AnnouncementEntity::class,
        AuditLogEntity::class,
        ChallengeDayEntity::class,
        DailyTaskEntity::class,
        AppConfigEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SohbaDatabase : RoomDatabase() {
    abstract fun dao(): SohbaDao

    companion object {
        const val DEFAULT_WHATSAPP_URL = "https://chat.whatsapp.com/BToAgH4dSN51yaaUNNUx83"

        val defaultAppConfigs = listOf(
            AppConfigEntity("app_title", "عنوان التطبيق الرئيسي", "الصحبة الصالحة", "عام"),
            AppConfigEntity("welcome_title", "عنوان رسالة الترحيب", "أهلاً بك في الصحبة الصالحة 🤍", "الترحيب"),
            AppConfigEntity(
                "welcome_message",
                "نص رسالة الترحيب بعد الدخول",
                "نورت عائلة الصحبة الصالحة! انضم الآن إلى جروب واتساب الرسمي لتذكير بعضنا بالصلاة والورد اليومي والمسابقات اليومية.",
                "الترحيب"
            ),
            AppConfigEntity("whatsapp_url", "رابط جروب الواتساب الرسمي", DEFAULT_WHATSAPP_URL, "الترحيب"),
            AppConfigEntity("home_subtitle", "وصف الهيدر في الرئيسية", "رفيقك اليومي للثبات على الطاعة", "الرئيسية"),
            AppConfigEntity("tasks_title", "عنوان قسم المهام اليومية", "مهام الصحبة اليومية", "الرئيسية"),
            AppConfigEntity("daily_ayah_text", "نص آية / حكمة اليوم", "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾", "الرئيسية"),
            AppConfigEntity("daily_ayah_source", "مصدر آية / حكمة اليوم", "سورة الرعد • الآية ٢٨", "الرئيسية"),
            AppConfigEntity("default_nudge_text", "رسالة النكزة الافتراضية", "يلا قوم نصلي يا بطل، الصلاة خير! 🤍", "الصحبة")
        )

        val defaultTasks = listOf(
            DailyTaskEntity(
                title = "صلاة الفجر في وقتها",
                description = "بداية اليوم بالبركة والحفظ في ذمة الله",
                category = "الصلاة",
                xpReward = 30
            ),
            DailyTaskEntity(
                title = "قراءة ورد القرآن (صفحتان)",
                description = "حافظ على وردك اليومي ولو قليل دائم",
                category = "القرآن",
                xpReward = 25
            ),
            DailyTaskEntity(
                title = "أذكار الصباح والمساء",
                description = "حصنك اليومي للطمأنينة والسكينة",
                category = "الأذكار",
                xpReward = 20
            ),
            DailyTaskEntity(
                title = "تذكير صديق من الصحبة",
                description = "أرسل نكزة تشجيع لصاحبك للصلاة أو الذكر",
                category = "الصحبة",
                xpReward = 15
            )
        )

        @Volatile
        private var INSTANCE: SohbaDatabase? = null

        fun getInstance(context: Context): SohbaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SohbaDatabase::class.java,
                    "sohba_saliha.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedInitialData(it.dao()) }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(dao: SohbaDao) {
            if (dao.countAdhkar() == 0) {
                seedInitialData(dao)
            } else {
                if (dao.countDailyTasks() == 0) dao.insertDailyTasks(defaultTasks)
                if (dao.countAppConfig() == 0) dao.insertAppConfigs(defaultAppConfigs)
            }
        }

        private suspend fun seedInitialData(dao: SohbaDao) {
            dao.insertAdhkar(SeedData.initialAdhkar)
            dao.insertTasbihFormulas(SeedData.initialTasbihFormulas)
            dao.saveBookmark(BookmarkEntity(id = 1, surahNumber = 1, surahName = "الفاتحة", ayahNumber = 1))

            val circleId = dao.insertCircle(
                SohbaCircleEntity(
                    name = "رفقة الفجر المباركة",
                    inviteCode = "FAJR-77",
                    description = "نتعاون على صلاة الجماعة وقراءة الورد اليومي والختمة الجماعية"
                )
            ).toInt()
            dao.insertMembers(SeedData.initialMembers(circleId))
            dao.insertNudge(
                NudgeEntity(
                    senderName = "أحمد محمود",
                    receiverName = "أنت",
                    message = "بارك الله في همتك، لا تنسَ أذكار الصباح اليوم 🤍"
                )
            )
            dao.insertAllJuz((1..30).map { juz ->
                when (juz) {
                    1 -> KhatmahJuzEntity(juz, "أنت", "completed")
                    2 -> KhatmahJuzEntity(juz, "أحمد محمود", "completed")
                    3 -> KhatmahJuzEntity(juz, "عمر خالد", "reserved")
                    4 -> KhatmahJuzEntity(juz, "يوسف علي", "reserved")
                    30 -> KhatmahJuzEntity(juz, "بلال حسن", "completed")
                    else -> KhatmahJuzEntity(juz, "", "available")
                }
            })

            SeedData.initialQuizzes.forEach { (quiz, questions) ->
                val quizId = dao.insertQuiz(quiz).toInt()
                dao.insertQuestions(questions.map { it.copy(quizId = quizId) })
            }

            dao.insertAnnouncement(
                AnnouncementEntity(
                    title = "انطلاق تحدي صلاة الفجر (٧ أيام)",
                    body = "شارك رفقتك في المواظبة على الفجر جماعة لمدة ٧ أيام متتالية لتحصل على شهادة الإنجاز ووسام الثبات.",
                    audience = "الجميع"
                )
            )
            dao.insertAuditLog(
                AuditLogEntity(
                    roleLabel = "المشرف العام",
                    action = "تهيئة المحتوى الأولي",
                    details = "إضافة الأذكار، المهام اليومية، المسابقات، وإعدادات النصوص"
                )
            )
            dao.insertChallengeDays(
                listOf(
                    ChallengeDayEntity(1, "اليوم ١: فجر في وقته + أذكار الصباح", true),
                    ChallengeDayEntity(2, "اليوم ٢: ورد القرآن (صفحتان)", true),
                    ChallengeDayEntity(3, "اليوم ٣: صلاة الفجر جماعة", false),
                    ChallengeDayEntity(4, "اليوم ٤: ١٠٠ تسبيحة واستغفار", false),
                    ChallengeDayEntity(5, "اليوم ٥: تشجيع صديق بالصلاة", false),
                    ChallengeDayEntity(6, "اليوم ٦: أذكار المساء كاملة", false),
                    ChallengeDayEntity(7, "اليوم ٧: ختم الأسبوع وصدقة يسيرة", false)
                )
            )
            dao.insertDailyTasks(defaultTasks)
            dao.insertAppConfigs(defaultAppConfigs)
        }
    }
}
