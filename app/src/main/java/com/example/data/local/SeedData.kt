package com.example.data.local

import com.example.data.model.DailyInspiration
import com.example.data.model.MuadhinInfo
import com.example.data.model.ReciterInfo

object SeedData {

    val muadhins = listOf(
        MuadhinInfo(
            id = "makkah",
            nameAr = "أذان الحرم المكي",
            originAr = "أذان المسجد الحرام",
            sampleUrl = "https://cdn.aladhan.com/audio/adhans/a1.mp3"
        ),
        MuadhinInfo(
            id = "madinah",
            nameAr = "أذان الحرم المدني",
            originAr = "أذان المسجد النبوي",
            sampleUrl = "https://cdn.aladhan.com/audio/adhans/a2.mp3"
        ),
        MuadhinInfo(
            id = "egypt",
            nameAr = "أذان مصري خاشع",
            originAr = "المقام المصري",
            sampleUrl = "https://cdn.aladhan.com/audio/adhans/a4.mp3"
        ),
        MuadhinInfo(
            id = "alafasy",
            nameAr = "أذان مشاري العفاسي",
            originAr = "الكويت",
            sampleUrl = "https://cdn.aladhan.com/audio/adhans/a7.mp3"
        ),
        MuadhinInfo(
            id = "aqsa",
            nameAr = "أذان خاشع (مقام حجاز)",
            originAr = "تسجيل نقي عالي الجودة",
            sampleUrl = "https://cdn.aladhan.com/audio/adhans/a9.mp3"
        ),
        MuadhinInfo(
            id = "abdulbasit",
            nameAr = "أذان عبد الباسط عبد الصمد",
            originAr = "مصر • صوت خاشع مميز",
            sampleUrl = ""
        ),
        MuadhinInfo(
            id = "refaat",
            nameAr = "أذان محمد رفعت",
            originAr = "القاهرة • تراث إذاعي أصيل",
            sampleUrl = ""
        ),
        MuadhinInfo(
            id = "minshawi",
            nameAr = "أذان محمد صديق المنشاوي",
            originAr = "مصر • نبرة روحانية",
            sampleUrl = ""
        ),
        MuadhinInfo(
            id = "naqshbandi",
            nameAr = "أذان سيد النقشبندي",
            originAr = "مصر • أداء عذب ومؤثر",
            sampleUrl = ""
        ),
        MuadhinInfo(
            id = "dosari",
            nameAr = "أذان ياسر الدوسري",
            originAr = "السعودية • الحرم المكي",
            sampleUrl = ""
        ),
        MuadhinInfo(
            id = "qatami",
            nameAr = "أذان ناصر القطامي",
            originAr = "السعودية • صوت ندي",
            sampleUrl = ""
        )
    )

    private fun pad3(n: Int): String = n.toString().padStart(3, '0')

    val reciters = listOf(
        ReciterInfo(
            id = "alafasy",
            nameAr = "مشاري راشد العفاسي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/",
            fallbackUrlProvider = { n -> "https://cdn.islamic.network/quran/audio-surah/128/ar.alafasy/$n.mp3" }
        ),
        ReciterInfo(
            id = "yasser",
            nameAr = "ياسر الدوسري",
            styleAr = "إمام الحرم المكي - مرتل",
            serverBaseUrl = "https://server11.mp3quran.net/yasser/",
            fallbackUrlProvider = { n -> "https://download.quranicaudio.com/quran/yasser_ad-dussary/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "maher",
            nameAr = "ماهر المعيقلي",
            styleAr = "إمام الحرم المكي",
            serverBaseUrl = "https://download.quranicaudio.com/quran/maher_256/"
        ),
        ReciterInfo(
            id = "sudais",
            nameAr = "عبد الرحمن السديس",
            styleAr = "إمام الحرم المكي",
            serverBaseUrl = "https://download.quranicaudio.com/quran/abdurrahmaan_as-sudays/"
        ),
        ReciterInfo(
            id = "husary",
            nameAr = "محمود خليل الحصري",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/mahmood_khaleel_al-husaree/"
        ),
        ReciterInfo(
            id = "minshawi",
            nameAr = "محمد صديق المنشاوي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/muhammad_siddeeq_al-minshaawee/"
        ),
        ReciterInfo(
            id = "abdulbasit",
            nameAr = "عبد الباسط عبد الصمد",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/abdul_basit_murattal/",
            fallbackUrlProvider = { n -> "https://cdn.islamic.network/quran/audio-surah/128/ar.abdulbasitmurattal/$n.mp3" }
        ),
        ReciterInfo(
            id = "qatami",
            nameAr = "ناصر القطامي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server6.mp3quran.net/qtm/",
            fallbackUrlProvider = { n -> "https://download.quranicaudio.com/quran/nasser_alqatami/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "ghamdi",
            nameAr = "سعد الغامدي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/sa3d_al-ghaamidi/complete/",
            fallbackUrlProvider = { n -> "https://server7.mp3quran.net/s_gmd/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "shuraim",
            nameAr = "سعود الشريم",
            styleAr = "إمام الحرم المكي",
            serverBaseUrl = "https://download.quranicaudio.com/quran/sa3ood_al-shuraym/",
            fallbackUrlProvider = { n -> "https://server7.mp3quran.net/shur/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "ajmi",
            nameAr = "أحمد بن علي العجمي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/ahmed_ibn_3ali_al-3ajamy/",
            fallbackUrlProvider = { n -> "https://server10.mp3quran.net/ajm/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "fares",
            nameAr = "فارس عباد",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server8.mp3quran.net/frs_a/",
            fallbackUrlProvider = { n -> "https://download.quranicaudio.com/quran/fares/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "jleel",
            nameAr = "خالد الجليل",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server10.mp3quran.net/jleel/"
        ),
        ReciterInfo(
            id = "shatri",
            nameAr = "أبو بكر الشاطري",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server11.mp3quran.net/shatri/",
            fallbackUrlProvider = { n -> "https://download.quranicaudio.com/quran/abu_bakr_ash-shatree/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "balilah",
            nameAr = "بندر بليلة",
            styleAr = "إمام الحرم المكي",
            serverBaseUrl = "https://server6.mp3quran.net/balilah/"
        ),
        ReciterInfo(
            id = "ayyub",
            nameAr = "محمد أيوب",
            styleAr = "إمام المسجد النبوي سابقاً",
            serverBaseUrl = "https://download.quranicaudio.com/quran/muhammad_ayyoob/",
            fallbackUrlProvider = { n -> "https://server8.mp3quran.net/ayyub/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "rifai",
            nameAr = "هاني الرفاعي",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server8.mp3quran.net/hani/",
            fallbackUrlProvider = { n -> "https://download.quranicaudio.com/quran/hani_ar_rifai/${pad3(n)}.mp3" }
        ),
        ReciterInfo(
            id = "banna",
            nameAr = "محمود علي البنا",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://server8.mp3quran.net/bna/"
        ),
        ReciterInfo(
            id = "jibreel",
            nameAr = "محمد جبريل",
            styleAr = "حفص عن عاصم - مرتل",
            serverBaseUrl = "https://download.quranicaudio.com/quran/muhammad_jibreel/complete/",
            fallbackUrlProvider = { n -> "https://server8.mp3quran.net/jbrl/${pad3(n)}.mp3" }
        )
    )

    val dailyInspirations = listOf(
        DailyInspiration(
            1, "آية اليوم",
            "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
            "سورة الرعد • الآية ٢٨"
        ),
        DailyInspiration(
            2, "آية اليوم",
            "﴿إِنَّ مَعَ الْعُسْرِ يُسْرًا﴾",
            "سورة الشرح • الآية ٦"
        ),
        DailyInspiration(
            3, "حديث اليوم",
            "«المؤمنُ للمؤمنِ كالبنيانِ يشدُّ بعضُه بعضًا»",
            "متفق عليه"
        ),
        DailyInspiration(
            4, "آية اليوم",
            "﴿وَاصْبِرْ نَفْسَكَ مَعَ الَّذِينَ يَدْعُونَ رَبَّهُم بِالْغَدَاةِ وَالْعَشِيِّ يُرِيدُونَ وَجْهَهُ﴾",
            "سورة الكهف • الآية ٢٨"
        ),
        DailyInspiration(
            5, "حديث اليوم",
            "«أحبُّ الأعمالِ إلى اللهِ أدومُها وإنْ قلَّ»",
            "متفق عليه"
        ),
        DailyInspiration(
            6, "آية اليوم",
            "﴿فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ﴾",
            "سورة البقرة • الآية ١٥٢"
        )
    )

    val initialTasbihFormulas = listOf(
        TasbihFormulaEntity(text = "سبحان الله", defaultTarget = 33, totalCount = 132),
        TasbihFormulaEntity(text = "الحمد لله", defaultTarget = 33, totalCount = 132),
        TasbihFormulaEntity(text = "الله أكبر", defaultTarget = 34, totalCount = 102),
        TasbihFormulaEntity(text = "لا إله إلا الله", defaultTarget = 100, totalCount = 48),
        TasbihFormulaEntity(text = "أستغفر الله وأتوب إليه", defaultTarget = 100, totalCount = 30),
        TasbihFormulaEntity(text = "اللهم صلِّ وسلم على نبينا محمد", defaultTarget = 100, totalCount = 18)
    )

    val adhkarCategories = listOf(
        "morning" to "الصباح",
        "evening" to "المساء",
        "prayer" to "بعد الصلاة",
        "sleep" to "النوم",
        "wakeup" to "الاستيقاظ",
        "food" to "الطعام",
        "travel" to "السفر",
        "mosque" to "المسجد",
        "general" to "مناسبات وأدعية"
    )

    val initialAdhkar = listOf(
        // Morning
        AdhkarItemEntity(
            categoryKey = "morning", categoryLabel = "الصباح",
            text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            reference = "صحيح مسلم", targetCount = 1,
            benefit = "استهلال اليوم بالتوحيد والحمد وسؤال خير اليوم"
        ),
        AdhkarItemEntity(
            categoryKey = "morning", categoryLabel = "الصباح",
            text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
            reference = "سيد الاستغفار • البخاري", targetCount = 1,
            benefit = "من قالها موقناً بها حين يصبح ومات من يومه دخل الجنة"
        ),
        AdhkarItemEntity(
            categoryKey = "morning", categoryLabel = "الصباح",
            text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
            reference = "متفق عليه", targetCount = 100,
            benefit = "حُطَّت خطاياه وإن كانت مثل زبد البحر"
        ),
        AdhkarItemEntity(
            categoryKey = "morning", categoryLabel = "الصباح",
            text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
            reference = "أبو داود والترمذي", targetCount = 3,
            benefit = "حفظ بإذن الله من كل ضرر"
        ),
        AdhkarItemEntity(
            categoryKey = "morning", categoryLabel = "الصباح",
            text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
            reference = "أبو داود", targetCount = 3,
            benefit = "حق على الله أن يرضيه يوم القيامة"
        ),
        // Evening
        AdhkarItemEntity(
            categoryKey = "evening", categoryLabel = "المساء",
            text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
            reference = "صحيح مسلم", targetCount = 1,
            benefit = "حفظ وسكينة عند دخول المساء"
        ),
        AdhkarItemEntity(
            categoryKey = "evening", categoryLabel = "المساء",
            text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
            reference = "صحيح مسلم", targetCount = 3,
            benefit = "وقاية وحفظ من الشرور بإذن الله"
        ),
        AdhkarItemEntity(
            categoryKey = "evening", categoryLabel = "المساء",
            text = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
            reference = "الترمذي", targetCount = 1,
            benefit = "تجديد التوكل على الله في كل حين"
        ),
        AdhkarItemEntity(
            categoryKey = "evening", categoryLabel = "المساء",
            text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
            reference = "سورة التوبة", targetCount = 7,
            benefit = "كفاية الله للعبد مما أهمه"
        ),
        // After Prayer
        AdhkarItemEntity(
            categoryKey = "prayer", categoryLabel = "بعد الصلاة",
            text = "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
            reference = "صحيح مسلم", targetCount = 1,
            benefit = "أول ما يُقال دبر كل صلاة مكتوبة"
        ),
        AdhkarItemEntity(
            categoryKey = "prayer", categoryLabel = "بعد الصلاة",
            text = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَاللَّهُ أَكْبَرُ.",
            reference = "صحيح مسلم", targetCount = 33,
            benefit = "ختامها: لا إله إلا الله وحده لا شريك له"
        ),
        AdhkarItemEntity(
            categoryKey = "prayer", categoryLabel = "بعد الصلاة",
            text = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
            reference = "أبو داود", targetCount = 1,
            benefit = "وصية النبي ﷺ لمعاذ بن جبل رضي الله عنه"
        ),
        // Sleep
        AdhkarItemEntity(
            categoryKey = "sleep", categoryLabel = "النوم",
            text = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
            reference = "صحيح البخاري", targetCount = 1,
            benefit = "دعاء النوم المأثور"
        ),
        AdhkarItemEntity(
            categoryKey = "sleep", categoryLabel = "النوم",
            text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
            reference = "أبو داود", targetCount = 3,
            benefit = "يُقال عند وضع اليد اليمنى تحت الخد"
        ),
        // Wakeup
        AdhkarItemEntity(
            categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
            text = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
            reference = "صحيح البخاري", targetCount = 1,
            benefit = "شكر الله على نعمة الحياة الجديدة"
        ),
        // Food
        AdhkarItemEntity(
            categoryKey = "food", categoryLabel = "الطعام",
            text = "بِسْمِ اللَّهِ، وَعِنْدَ الْفَرَاغِ: الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.",
            reference = "الترمذي", targetCount = 1,
            benefit = "بركة الطعام وشكر المنعم"
        ),
        // Travel
        AdhkarItemEntity(
            categoryKey = "travel", categoryLabel = "السفر",
            text = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ.",
            reference = "سورة الزخرف", targetCount = 1,
            benefit = "دعاء الركوب والسفر"
        ),
        // Mosque
        AdhkarItemEntity(
            categoryKey = "mosque", categoryLabel = "المسجد",
            text = "عِنْدَ الدُّخُولِ: اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ. وَعِنْدَ الْخُرُوجِ: اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ.",
            reference = "صحيح مسلم", targetCount = 1,
            benefit = "سنة دخول المسجد والخروج منه"
        ),
        // General
        AdhkarItemEntity(
            categoryKey = "general", categoryLabel = "مناسبات وأدعية",
            text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
            reference = "النسائي", targetCount = 1,
            benefit = "دعاء جامع للخير والتوفيق"
        ),
        AdhkarItemEntity(
            categoryKey = "general", categoryLabel = "مناسبات وأدعية",
            text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
            reference = "سورة البقرة", targetCount = 1,
            benefit = "من أكثر أدعية النبي ﷺ"
        )
    )

    fun initialMembers(circleId: Int): List<SohbaMemberEntity> = listOf(
        SohbaMemberEntity(
            circleId = circleId, name = "أحمد محمود", xp = 1480, weeklyXp = 310,
            streakDays = 14, fajrDone = true, dhuhrDone = true, asrDone = true,
            maghribDone = true, ishaDone = false, cheersCount = 12, avatarIndex = 1
        ),
        SohbaMemberEntity(
            circleId = circleId, name = "عمر خالد", xp = 980, weeklyXp = 245,
            streakDays = 9, fajrDone = true, dhuhrDone = true, asrDone = true,
            maghribDone = false, ishaDone = false, cheersCount = 8, avatarIndex = 2
        ),
        SohbaMemberEntity(
            circleId = circleId, name = "يوسف علي", xp = 720, weeklyXp = 195,
            streakDays = 6, fajrDone = true, dhuhrDone = true, asrDone = false,
            maghribDone = false, ishaDone = false, cheersCount = 5, avatarIndex = 3
        ),
        SohbaMemberEntity(
            circleId = circleId, name = "بلال حسن", xp = 460, weeklyXp = 140,
            streakDays = 4, fajrDone = false, dhuhrDone = true, asrDone = true,
            maghribDone = false, ishaDone = false, cheersCount = 4, avatarIndex = 4
        )
    )

    val initialQuizzes: List<Pair<QuizEntity, List<QuizQuestionEntity>>> = listOf(
        QuizEntity(
            title = "مسابقة حفظ القرآن الكريم",
            categoryLabel = "القرآن الكريم",
            durationSecondsPerQuestion = 20,
            rewardXp = 120,
            description = "اختبر معرفتك بالسور والآيات المكية والمدنية ومعاني الكلمات"
        ) to listOf(
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما هي السورة التي تُسمى «قلب القرآن»؟",
                optionA = "سورة الكهف", optionB = "سورة يس",
                optionC = "سورة الملك", optionD = "سورة الواقعة",
                correctIndex = 1,
                explanation = "سورة يس اشتهرت بين العلماء بلقب قلب القرآن."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "كم عدد آيات سورة الفاتحة؟",
                optionA = "٥ آيات", optionB = "٦ آيات",
                optionC = "٧ آيات", optionD = "٨ آيات",
                correctIndex = 2,
                explanation = "سورة الفاتحة سبع آيات وتُسمى بالسبع المثاني."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "في أي سورة وردت آية الكرسي؟",
                optionA = "آل عمران", optionB = "النساء",
                optionC = "المائدة", optionD = "البقرة",
                correctIndex = 3,
                explanation = "آية الكرسي هي الآية ٢٥٥ من سورة البقرة."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما هي السورة التي تعدل ثلث القرآن في الأجر؟",
                optionA = "الإخلاص", optionB = "الفلق",
                optionC = "الكوثر", optionD = "النصر",
                correctIndex = 0,
                explanation = "ثبت في الصحيح أن سورة الإخلاص (قل هو الله أحد) تعدل ثلث القرآن."
            )
        ),
        QuizEntity(
            title = "معلومات دينية وسيرة نبوية",
            categoryLabel = "معلومات دينية",
            durationSecondsPerQuestion = 25,
            rewardXp = 100,
            description = "أسئلة ممتعة في السيرة النبوية وأحكام الصلاة والصيام"
        ) to listOf(
            QuizQuestionEntity(
                quizId = 0,
                questionText = "كم عدد ركعات صلاة الفجر الفريضة؟",
                optionA = "ركعة واحدة", optionB = "ركعتان",
                optionC = "ثلاث ركعات", optionD = "أربع ركعات",
                correctIndex = 1,
                explanation = "صلاة الفجر الفريضة ركعتان جهريتان."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما هي الأيام البيض في كل شهر هجري؟",
                optionA = "١ و٢ و٣", optionB = "١٠ و١١ و١٢",
                optionC = "١٣ و١٤ و١٥", optionD = "٢٧ و٢٨ و٢٩",
                correctIndex = 2,
                explanation = "الأيام البيض هي الثالث عشر والرابع عشر والخامس عشر من كل شهر هجري."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما اسم الغار الذي كان يتعبد فيه النبي ﷺ قبل البعثة؟",
                optionA = "غار ثور", optionB = "غار حراء",
                optionC = "غار أحد", optionD = "غار بدر",
                correctIndex = 1,
                explanation = "كان النبي ﷺ يتحنث في غار حراء بجبل النور."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما هو أول مسجد بُني في الإسلام؟",
                optionA = "المسجد النبوي", optionB = "المسجد الأقصى",
                optionC = "مسجد قباء", optionD = "مسجد القبلتين",
                correctIndex = 2,
                explanation = "مسجد قباء هو أول مسجد أُسس على التقوى في المدينة المنورة."
            )
        ),
        QuizEntity(
            title = "تحدي الأذكار وآداب المسلم",
            categoryLabel = "الأذكار والختمات",
            durationSecondsPerQuestion = 20,
            rewardXp = 80,
            description = "رسّخ حفظك للأذكار اليومية وآداب المسجد والصحبة"
        ) to listOf(
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ما الذكر الذي يُسمى «سيد الاستغفار»؟",
                optionA = "أستغفر الله العظيم",
                optionB = "اللهم أنت ربي لا إله إلا أنت خلقتني...",
                optionC = "سبحان الله وبحمده",
                optionD = "لا حول ولا قوة إلا بالله",
                correctIndex = 1,
                explanation = "سيد الاستغفار: اللهم أنت ربي لا إله إلا أنت، خلقتني وأنا عبدك..."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "كم مرة يُستحب قول «سبحان الله» و«الحمد لله» بعد الصلاة؟",
                optionA = "١٠ مرات", optionB = "٢١ مرة",
                optionC = "٣٣ مرة", optionD = "٧٠ مرة",
                correctIndex = 2,
                explanation = "التسبيح والتحميد والتكبير ٣٣ مرة ثم التهليل تمام المائة."
            ),
            QuizQuestionEntity(
                quizId = 0,
                questionText = "ماذا يقول المسلم عند دخول المسجد؟",
                optionA = "اللهم افتح لي أبواب رحمتك",
                optionB = "اللهم إني أسألك من فضلك",
                optionC = "باسمك اللهم أموت وأحيا",
                optionD = "الحمد لله على كل حال",
                correctIndex = 0,
                explanation = "السنة عند دخول المسجد: اللهم افتح لي أبواب رحمتك."
            )
        )
    )
}
