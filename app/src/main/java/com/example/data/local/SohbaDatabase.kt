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
        AppConfigEntity::class,
        DailyProgramPostEntity::class,
        FajrWakeupEntity::class
    ],
    version = 3,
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
            AppConfigEntity("daily_ayah_text", "نص آية / حكمة اليوم (اتركه فارغاً للتجدد اليومي)", "", "الرئيسية"),
            AppConfigEntity("daily_ayah_source", "مصدر آية / حكمة اليوم (اتركه فارغاً للتجدد اليومي)", "", "الرئيسية"),
            AppConfigEntity("default_nudge_text", "رسالة النكزة الافتراضية", "يلا قوم نصلي يا بطل، الصلاة خير! 🤍", "الصحبة"),
            AppConfigEntity(
                "fajr_wakeup_msg",
                "رسالة إيقاظ الفجر الجاهزة",
                "صباح الخير والنور يا صحبة الخير 🤍 مين صاحي عشان صلاة الفجر؟ يلا نتوضأ ونلحق صلاة الجماعة قبل طلوع الشمس!",
                "الفجر"
            )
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

        val defaultDailyPosts = listOf(
            // Hadiths
            DailyProgramPostEntity(
                typeKey = "hadith",
                title = "حديث اليوم • أحب الأعمال",
                content = "قَالَ رَسُولُ اللَّهِ ﷺ: «أَحَبُّ الْأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ».",
                secondaryText = "متفق عليه • الاستمرار على الورد الصغير خير من الانقطاع بعد الجهد الكبير."
            ),
            DailyProgramPostEntity(
                typeKey = "hadith",
                title = "حديث الفجر",
                content = "قَالَ رَسُولُ اللَّهِ ﷺ: «مَنْ صَلَّى الصُّبْحَ فَهُوَ فِي ذِمَّةِ اللَّهِ».",
                secondaryText = "رواه مسلم • حفظ الله ورعايته لمن حافظ على صلاة الفجر."
            ),
            DailyProgramPostEntity(
                typeKey = "hadith",
                title = "فضل الصحبة الصالحة",
                content = "قَالَ رَسُولُ اللَّهِ ﷺ: «الْمَرْءُ عَلَى دِينِ خَلِيلِهِ، فَلْيَنْظُرْ أَحَدُكُمْ مَنْ يُخَالِلُ».",
                secondaryText = "أبو داود والترمذي • الصاحب الصالح يعينك على الخير ويذكّرك بالله."
            ),
            // Names of Allah
            DailyProgramPostEntity(
                typeKey = "allah_name",
                title = "اللَّطِيفُ",
                content = "الذي يلطف بعباده ويوصل إليهم الخير من حيث لا يحتسبون، والعالم بدقائق الأمور وخفايا القلوب.",
                secondaryText = "دعاء: اللَّهُمَّ الْطُفْ بِنَا فِيمَا جَرَتْ بِهِ الْمَقَادِيرُ، وَاصْرِفْ عَنَّا كُلَّ سُوءٍ."
            ),
            DailyProgramPostEntity(
                typeKey = "allah_name",
                title = "الوَدُودُ",
                content = "المحبّ لعباده الصالحين والمحبوب في قلوب أوليائه، يملأ قلوبهم مودةً ورحمةً ورضا.",
                secondaryText = "دعاء: اللَّهُمَّ إِنِّي أَسْأَلُكَ حُبَّكَ وَحُبَّ مَنْ يُحِبُّكَ وَحُبَّ عَمَلٍ يُقَرِّبُنِي إِلَى حُبِّكَ."
            ),
            DailyProgramPostEntity(
                typeKey = "allah_name",
                title = "الرَّزَّاقُ",
                content = "الذي يخلق الأرزاق ويعطيها جميع خلقه بلا انقطاع، رزق الأبدان ورزق القلوب بالهداية والإيمان.",
                secondaryText = "دعاء: اللَّهُمَّ ارْزُقْنِي رِزْقًا حَلَالًا طَيِّبًا وَقَنَاعَةً تُغْنِينِي عَنْ مَنْ سِوَاكَ."
            ),
            DailyProgramPostEntity(
                typeKey = "allah_name",
                title = "الشَّكُورُ",
                content = "الذي يضاعف أجر العمل القليل ويشكر عباده على طاعاتهم بالثواب العظيم والبركة.",
                secondaryText = "دعاء: اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ."
            ),
            DailyProgramPostEntity(
                typeKey = "allah_name",
                title = "الحَفِيظُ",
                content = "الذي يحفظ عباده من الشرور ويحفظ أعمالهم ولا يضيع منها مثقال ذرة.",
                secondaryText = "دعاء: اللَّهُمَّ احْفَظْنِي بِحِفْظِكَ مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي وَمِنْ فَوْقِي."
            ),
            // Daily Religious Questions (2)
            DailyProgramPostEntity(
                typeKey = "quiz_religion",
                title = "السؤال الديني الأول",
                content = "ما هي السورة التي تُعرف بـ «قلب القرآن» أو أيهما تعدل ثلث القرآن في الأجر؟",
                secondaryText = "سورة الإخلاص (قُلْ هُوَ اللَّهُ أَحَدٌ) تعدل ثلث القرآن كما صح في الحديث الشريف.",
                optionsPipe = "سورة الإخلاص|سورة الفلق|سورة الكوثر|سورة الناس",
                correctIndex = 0
            ),
            DailyProgramPostEntity(
                typeKey = "quiz_religion",
                title = "السؤال الديني الثاني",
                content = "كم عدد ركعات صلاة الفجر الفريضة مع ركعتي السنة القبلية؟",
                secondaryText = "سنة الفجر ركعتان قبل الفريضة، وفريضة الفجر ركعتان، فالمجموع ٤ ركعات.",
                optionsPipe = "ركعتان فقط|٣ ركعات|٤ ركعات|٦ ركعات",
                correctIndex = 2
            ),
            // Daily General Knowledge Question (1)
            DailyProgramPostEntity(
                typeKey = "quiz_general",
                title = "سؤال معلومات عامة اليوم",
                content = "ما هو أعمق خندق ومحيط معروف على وجه الأرض؟",
                secondaryText = "خندق ماريانا في المحيط الهادئ هو أعمق نقطة معروفة على سطح الأرض (حوالي ١١ كم).",
                optionsPipe = "المحيط الأطلسي|المحيط الهادئ (خندق ماريانا)|المحيط الهندي|البحر الأحمر",
                correctIndex = 1
            ),
            // Daily Wird
            DailyProgramPostEntity(
                typeKey = "wird",
                title = "الورد اليومي من القرآن الكريم",
                content = "اقرأ اليوم صفحتين (أو ربع حزب) بتدبر وهدوء، فالمداومة على القليل تصنع أثراً عظيماً في القلب.",
                secondaryText = "قال تعالى: ﴿إِنَّ الَّذِينَ يَتْلُونَ كِتَابَ اللَّهِ وَأَقَامُوا الصَّلَاةَ...﴾"
            ),
            // 3x Daily Short Adhkar Slots
            DailyProgramPostEntity(
                typeKey = "dhikr_3x",
                title = "الذكر الأول (الصباح)",
                content = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                secondaryText = "كلمتان خفيفتان على اللسان ثقيلتان في الميزان حبيبتان إلى الرحمن",
                targetCount = 33
            ),
            DailyProgramPostEntity(
                typeKey = "dhikr_3x",
                title = "الذكر الثاني (الظهر)",
                content = "الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ",
                secondaryText = "الذكر في منتصف اليوم يجدد الهمة والبركة في الوقت والعمل",
                targetCount = 33
            ),
            DailyProgramPostEntity(
                typeKey = "dhikr_3x",
                title = "الذكر الثالث (المساء)",
                content = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                secondaryText = "من صلى عليَّ صلاة صلى الله عليه بها عشراً",
                targetCount = 33
            )
        )

        val defaultFajrWakeups = listOf(
            FajrWakeupEntity(personName = "أحمد محمود", minutesBefore = 25, isAwakeNow = true, prayedFajr = false, wantsWakeup = false),
            FajrWakeupEntity(personName = "عمر خالد", minutesBefore = 30, isAwakeNow = false, prayedFajr = false, wantsWakeup = true),
            FajrWakeupEntity(personName = "يوسف علي", minutesBefore = 20, isAwakeNow = false, prayedFajr = false, wantsWakeup = true)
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
                // Deduplicate existing adhkar rows (by normalized category + text) and merge new seed entries
                val existing = dao.getAllAdhkarOnce()
                val seenKeys = HashSet<String>()
                for (item in existing) {
                    val key = SeedData.AdhkarNormalizer.dedupeKey(item.categoryKey, item.text)
                    if (!seenKeys.add(key)) {
                        dao.deleteDhikrById(item.id)
                    }
                }
                val missing = SeedData.initialAdhkar.filter { seed ->
                    val key = SeedData.AdhkarNormalizer.dedupeKey(seed.categoryKey, seed.text)
                    seenKeys.add(key)
                }
                if (missing.isNotEmpty()) {
                    dao.insertAdhkar(missing)
                }
                if (dao.countDailyTasks() == 0) dao.insertDailyTasks(defaultTasks)
                if (dao.countAppConfig() == 0) dao.insertAppConfigs(defaultAppConfigs)
                if (dao.countDailyPosts() == 0) dao.insertDailyPosts(defaultDailyPosts)
                if (dao.countFajrWakeups() == 0) dao.insertFajrWakeups(defaultFajrWakeups)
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

            dao.insertAuditLog(
                AuditLogEntity(
                    roleLabel = "المشرف العام",
                    action = "تهيئة المحتوى الأولي",
                    details = "إضافة الأذكار، البرنامج اليومي، المهام اليومية، المسابقات، وإعدادات النصوص"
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
            dao.insertDailyPosts(defaultDailyPosts)
            dao.insertFajrWakeups(defaultFajrWakeups)
        }
    }
}

