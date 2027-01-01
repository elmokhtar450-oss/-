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

    object AdhkarNormalizer {
        private val tashkeelAndTatweel = Regex("[\\u064B-\\u065F\\u0670\\u0640\\u06D6-\\u06ED]")
        private val punctuation = Regex("[\\p{Punct}«»،؛؟…•ـ﴿﴾()\\[\\]{}]")
        private val whitespace = Regex("\\s+")

        fun normalize(text: String): String {
            return text
                .replace(tashkeelAndTatweel, "")
                .replace(Regex("[أإآٱ]"), "ا")
                .replace("ة", "ه")
                .replace("ى", "ي")
                .replace(punctuation, " ")
                .replace(whitespace, " ")
                .trim()
                .lowercase()
        }

        fun dedupeKey(categoryKey: String, text: String): String =
            "${categoryKey.trim().lowercase()}::${normalize(text)}"

        /**
         * Removes duplicate adhkar both within the same category and exact duplicates
         * (by normalized Arabic text) while keeping the first occurrence (cloud overrides local).
         */
        fun deduplicate(items: List<AdhkarItemEntity>): List<AdhkarItemEntity> {
            val seenPerCategory = HashSet<String>()
            return items.filter { item ->
                val norm = normalize(item.text)
                if (norm.isEmpty()) false
                else seenPerCategory.add("${item.categoryKey.trim().lowercase()}::$norm")
            }
        }

        /**
         * Returns strictly globally unique items by normalized text (useful when displaying
         * combined multi-category views like "daily_all" or total counts).
         */
        fun deduplicateGlobally(items: List<AdhkarItemEntity>): List<AdhkarItemEntity> {
            val seen = HashSet<String>()
            return items.filter { item ->
                val norm = normalize(item.text)
                if (norm.isEmpty()) false else seen.add(norm)
            }
        }
    }

    val adhkarCategories = listOf(
        "morning" to "الصباح",
        "evening" to "المساء",
        "prayer" to "بعد الصلاة",
        "sleep" to "النوم",
        "wakeup" to "الاستيقاظ",
        "mosque" to "المسجد والوضوء",
        "food" to "الطعام والشراب",
        "travel" to "السفر والركوب",
        "general" to "المنزل والكرب والأدعية"
    )

    val initialAdhkar: List<AdhkarItemEntity> = AdhkarNormalizer.deduplicate(
        listOf(
            // =====================================================
            // أذكار الصباح (Morning) — 18 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ، لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ، لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ، مَنْ ذَا الَّذِي يَشْفَعُ عِنْدَهُ إِلَّا بِإِذْنِهِ، يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ، وَلَا يُحِيطُونَ بِشَيْءٍ مِنْ عِلْمِهِ إِلَّا بِمَا شَاءَ، وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ، وَلَا يَئُودُهُ حِفْظُهُمَا وَهُوَ الْعَلِيُّ الْعَظِيمُ.",
                reference = "آية الكرسي • البقرة ٢٥٥", targetCount = 1,
                benefit = "من قالها حين يصبح أُجير من الجن حتى يمسي"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "قُلْ هُوَ اللَّهُ أَحَدٌ، اللَّهُ الصَّمَدُ، لَمْ يَلِدْ وَلَمْ يُولَدْ، وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ.",
                reference = "سورة الإخلاص", targetCount = 3,
                benefit = "تكفيك من كل شيء مع المعوذتين حين تصبح"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ، مِنْ شَرِّ مَا خَلَقَ، وَمِنْ شَرِّ غَاسِقٍ إِذَا وَقَبَ، وَمِنْ شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ، وَمِنْ شَرِّ حَاسِدٍ إِذَا حَسَدَ.",
                reference = "سورة الفلق", targetCount = 3,
                benefit = "تحصين من شرور الخلق والحسد والسحر"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "قُلْ أَعُوذُ بِرَبِّ النَّاسِ، مَلِكِ النَّاسِ، إِلَهِ النَّاسِ، مِنْ شَرِّ الْوَسْوَاسِ الْخَنَّاسِ، الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ، مِنَ الْجِنَّةِ وَالنَّاسِ.",
                reference = "سورة الناس", targetCount = 3,
                benefit = "حفظ من الوساوس ومكائد الشيطان"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "استهلال اليوم بالتوحيد والحمد وسؤال خير اليوم"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
                reference = "الترمذي", targetCount = 1,
                benefit = "تجديد التوكل على الله في أول النهار"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.",
                reference = "سيد الاستغفار • البخاري", targetCount = 1,
                benefit = "من قالها موقناً بها حين يصبح ومات من يومه دخل الجنة"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ مَا أَصْبَحَ بِي مِنْ نِعْمَةٍ أَوْ بِأَحَدٍ مِنْ خَلْقِكَ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ.",
                reference = "أبو داود", targetCount = 1,
                benefit = "من قالها حين يصبح فقد أدى شكر يومه"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي، لَا إِلَهَ إِلَّا أَنْتَ، اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْكُفْرِ وَالْفَقْرِ، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ، لَا إِلَهَ إِلَّا أَنْتَ.",
                reference = "أبو داود وأحمد", targetCount = 3,
                benefit = "سؤال العافية في الجسد والسمع والبصر والدين"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
                reference = "أبو داود والترمذي", targetCount = 3,
                benefit = "حفظ بإذن الله من كل ضرر ومفاجأة سوء"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.",
                reference = "أبو داود وأحمد", targetCount = 3,
                benefit = "حق على الله أن يرضيه يوم القيامة"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي.",
                reference = "أبو داود وابن ماجه", targetCount = 1,
                benefit = "من أجمع الأدعية للستر والأمان والعافية"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ إِنِّي أَصْبَحْتُ أُشْهِدُكَ وَأُشْهِدُ حَمَلَةَ عَرْشِكَ وَمَلَائِكَتَكَ وَجَمِيعَ خَلْقِكَ أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ.",
                reference = "أبو داود", targetCount = 4,
                benefit = "من قالها أربعاً حين يصبح أعتقه الله من النار"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا، وَرِزْقًا طَيِّبًا، وَعَمَلًا مُتَقَبَّلًا.",
                reference = "ابن ماجه", targetCount = 1,
                benefit = "يُقال بعد السلام من صلاة الفجر وفي الصباح"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "أَصْبَحْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ ﷺ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ.",
                reference = "أحمد والنسائي", targetCount = 1,
                benefit = "الثبات على الفطرة والتوحيد الخالص"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
                reference = "صحيح مسلم", targetCount = 3,
                benefit = "ذكر ثقيل في الميزان يعدل ساعات من التسبيح"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
                reference = "متفق عليه", targetCount = 100,
                benefit = "حُطَّت خطاياه وإن كانت مثل زبد البحر"
            ),
            AdhkarItemEntity(
                categoryKey = "morning", categoryLabel = "الصباح",
                text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
                reference = "متفق عليه", targetCount = 10,
                benefit = "كانت له حرزاً من الشيطان ورفعت له درجات"
            ),

            // =====================================================
            // أذكار المساء (Evening) — 15 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "حفظ وسكينة واستعانة بالله عند دخول المساء"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
                reference = "الترمذي", targetCount = 1,
                benefit = "تجديد التوكل على الله في كل حين"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ مَا أَمْسَى بِي مِنْ نِعْمَةٍ أَوْ بِأَحَدٍ مِنْ خَلْقِكَ فَمِنْكَ وَحْدَكَ لَا شَرِيكَ لَكَ، فَلَكَ الْحَمْدُ وَلَكَ الشُّكْرُ.",
                reference = "أبو داود", targetCount = 1,
                benefit = "من قالها حين يمسي فقد أدى شكر ليلته"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ إِنِّي أَمْسَيْتُ أُشْهِدُكَ وَأُشْهِدُ حَمَلَةَ عَرْشِكَ وَمَلَائِكَتَكَ وَجَمِيعَ خَلْقِكَ أَنَّكَ أَنْتَ اللَّهُ لَا إِلَهَ إِلَّا أَنْتَ وَحْدَكَ لَا شَرِيكَ لَكَ وَأَنَّ مُحَمَّدًا عَبْدُكَ وَرَسُولُكَ.",
                reference = "أبو داود", targetCount = 4,
                benefit = "إقرار بالعبودية والتوحيد أعتقه الله بها من النار"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "أَمْسَيْنَا عَلَى فِطْرَةِ الْإِسْلَامِ، وَعَلَى كَلِمَةِ الْإِخْلَاصِ، وَعَلَى دِينِ نَبِيِّنَا مُحَمَّدٍ ﷺ، وَعَلَى مِلَّةِ أَبِينَا إِبْرَاهِيمَ حَنِيفًا مُسْلِمًا وَمَا كَانَ مِنَ الْمُشْرِكِينَ.",
                reference = "أحمد والنسائي", targetCount = 1,
                benefit = "تجديد العهد على الإسلام والإخلاص مساءً"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
                reference = "صحيح مسلم", targetCount = 3,
                benefit = "وقاية وحفظ بإذن الله من لدغة الهوام وشر الليل"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.",
                reference = "سورة التوبة ١٢٩", targetCount = 7,
                benefit = "كفاية الله للعبد مما أهمه من أمر الدنيا والآخرة"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ عَالِمَ الْغَيْبِ وَالشَّهَادَةِ، فَاطِرَ السَّمَاوَاتِ وَالْأَرْضِ، رَبَّ كُلِّ شَيْءٍ وَمَلِيكَهُ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَعُوذُ بِكَ مِنْ شَرِّ نَفْسِي، وَمِنْ شَرِّ الشَّيْطَانِ وَشِرْكِهِ.",
                reference = "أبو داود والترمذي", targetCount = 1,
                benefit = "تحصين عظيم من وساوس النفس والشيطان"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي، وَعَنْ يَمِينِي وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي.",
                reference = "أبو داود والنسائي", targetCount = 1,
                benefit = "حفظ شامل من جميع الجهات"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ.",
                reference = "النسائي والحاكم", targetCount = 1,
                benefit = "استغاثة برحمة الله لصلاح الحال كله"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ.",
                reference = "الطبراني", targetCount = 10,
                benefit = "من صلى عليَّ حين يصبح عشراً وحين يمسي عشراً أدركته شفاعتي"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ.",
                reference = "صحيح البخاري ومسلم", targetCount = 100,
                benefit = "تفريج الهموم وتكفير الذنوب وسعة الرزق"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "آمَنَ الرَّسُولُ بِمَا أُنْزِلَ إِلَيْهِ مِنْ رَبِّهِ وَالْمُؤْمِنُونَ، كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ، لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِنْ رُسُلِهِ.",
                reference = "خواتيم سورة البقرة ٢٨٥-٢٨٦", targetCount = 1,
                benefit = "من قرأ الآيتين من آخر سورة البقرة في ليلة كفتاه"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "رَبِّ أَعُوذُ بِكَ مِنْ هَمَزَاتِ الشَّيَاطِينِ، وَأَعُوذُ بِكَ رَبِّ أَنْ يَحْضُرُونِ.",
                reference = "سورة المؤمنون ٩٧-٩٨", targetCount = 1,
                benefit = "الاستعاذة بالله من نزغات الشياطين"
            ),
            AdhkarItemEntity(
                categoryKey = "evening", categoryLabel = "المساء",
                text = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ.",
                reference = "صحيح مسلم", targetCount = 33,
                benefit = "أحب الكلام إلى الله وأثقله في الميزان"
            ),

            // =====================================================
            // أذكار بعد الصلاة (After Prayer) — 9 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، أَسْتَغْفِرُ اللَّهَ، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "أول ما يُقال عقب السلام من كل صلاة مفروضة"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
                reference = "متفق عليه", targetCount = 1,
                benefit = "تقرير التوحيد والرضا بقضاء الله دبر كل صلاة"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، لَا إِلَهَ إِلَّا اللَّهُ، وَلَا نَعْبُدُ إِلَّا إِيَّاهُ، لَهُ النِّعْمَةُ وَلَهُ الْفَضْلُ وَلَهُ الثَّنَاءُ الْحَسَنُ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "كنز من كنوز الجنة وذكر ثابت بعد الصلوات"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "سُبْحَانَ اللَّهِ.",
                reference = "صحيح مسلم", targetCount = 33,
                benefit = "تنزيه الله ثلاثاً وثلاثين مرة عقب كل صلاة"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "الْحَمْدُ لِلَّهِ.",
                reference = "صحيح مسلم", targetCount = 33,
                benefit = "حمد الله ثلاثاً وثلاثين مرة تملأ الميزان"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "اللَّهُ أَكْبَرُ.",
                reference = "صحيح مسلم", targetCount = 33,
                benefit = "تكبير الله ثلاثاً وثلاثين مرة تمام التسبيح"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
                reference = "تمام المائة • مسلم", targetCount = 1,
                benefit = "غُفرت خطاياه وإن كانت مثل زبد البحر"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ.",
                reference = "أبو داود والنسائي", targetCount = 1,
                benefit = "وصية النبي ﷺ لمعاذ بن جبل رضي الله عنه"
            ),
            AdhkarItemEntity(
                categoryKey = "prayer", categoryLabel = "بعد الصلاة",
                text = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْجُبْنِ، وَأَعُوذُ بِكَ أَنْ أُرَدَّ إِلَى أَرْذَلِ الْعُمُرِ، وَأَعُوذُ بِكَ مِنْ فِتْنَةِ الدُّنْيَا، وَأَعُوذُ بِكَ مِنْ عَذَابِ الْقَبْرِ.",
                reference = "صحيح البخاري", targetCount = 1,
                benefit = "من الأدعية المأثورة في دبر الصلاة"
            ),

            // =====================================================
            // أذكار النوم (Sleep) — 9 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "بِاسْمِكَ رَبِّي وَضَعْتُ جَنْبِي، وَبِكَ أَرْفَعُهُ، فَإِنْ أَمْسَكْتَ نَفْسِي فَارْحَمْهَا، وَإِنْ أَرْسَلْتَهَا فَاحْفَظْهَا بِمَا تَحْفَظُ بِهِ عِبَادَكَ الصَّالِحِينَ.",
                reference = "متفق عليه", targetCount = 1,
                benefit = "تفويض النفس لله عند الاضطجاع للنوم"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.",
                reference = "صحيح البخاري", targetCount = 1,
                benefit = "دعاء النوم المأثور القصير"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.",
                reference = "أبو داود والترمذي", targetCount = 3,
                benefit = "يُقال عند وضع اليد اليمنى تحت الخد الأيمن"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "اللَّهُمَّ إِنَّكَ خَلَقْتَ نَفْسِي وَأَنْتَ تَوَفَّاهَا، لَكَ مَمَاتُهَا وَمَحْيَاهَا، إِنْ أَحْيَيْتَهَا فَاحْفَظْهَا، وَإِنْ أَمَتَّهَا فَاغْفِرْ لَهَا، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "دعاء جامع قبل المنام"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا، وَكَفَانَا وَآوَانَا، فَكَمْ مِمَّنْ لَا كَافِيَ لَهُ وَلَا مُؤْوِيَ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "شكر الله على نعم الطعام والسكن والأمان قبل النوم"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "اللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ.",
                reference = "متفق عليه", targetCount = 1,
                benefit = "من مات من ليلته مات على الفطرة"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "اللَّهُمَّ رَبَّ السَّمَاوَاتِ وَرَبَّ الْأَرْضِ وَرَبَّ الْعَرْشِ الْعَظِيمِ، اقْضِ عَنَّا الدَّيْنَ وَأَغْنِنَا مِنَ الْفَقْرِ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "سؤال قضاء الدين والغنى والعافية"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "تَسْبِيحُ فَاطِمَةَ: سُبْحَانَ اللَّهِ (٣٣) وَالْحَمْدُ لِلَّهِ (٣٣) وَاللَّهُ أَكْبَرُ (٣٤).",
                reference = "متفق عليه", targetCount = 1,
                benefit = "خير من خادم ويعين على بركة القوة والنشاط"
            ),
            AdhkarItemEntity(
                categoryKey = "sleep", categoryLabel = "النوم",
                text = "لَا إِلَهَ إِلَّا اللَّهُ، وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ.",
                reference = "صحيح ابن حبان", targetCount = 1,
                benefit = "من قالها حين يأوي إلى فراشه غُفرت ذنوبه"
            ),

            // =====================================================
            // أذكار الاستيقاظ (Wakeup) — 5 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
                text = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.",
                reference = "صحيح البخاري", targetCount = 1,
                benefit = "أول ما يُقال عند الاستيقاظ من النوم"
            ),
            AdhkarItemEntity(
                categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
                text = "الْحَمْدُ لِلَّهِ الَّذِي عَافَانِي فِي جَسَدِي، وَرَدَّ عَلَيَّ رُوحِي، وَأَذِنَ لِي بِذِكْرِهِ.",
                reference = "الترمذي", targetCount = 1,
                benefit = "شكر الله على العافية ورد الروح والتوفيق للذكر"
            ),
            AdhkarItemEntity(
                categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
                text = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلَهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ، اللَّهُمَّ اغْفِرْ لِي.",
                reference = "صحيح البخاري", targetCount = 1,
                benefit = "من تعارّ من الليل فقالها ثم دعا استُجيب له"
            ),
            AdhkarItemEntity(
                categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
                text = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ، اللَّهُمَّ أَسْتَغْفِرُكَ لِذَنْبِي وَأَسْأَلُكَ رَحْمَتَكَ، اللَّهُمَّ زِدْنِي عِلْمًا وَلَا تُزِغْ قَلْبِي بَعْدَ إِذْ هَدَيْتَنِي.",
                reference = "أبو داود", targetCount = 1,
                benefit = "دعاء الهداية والثبات عند التقلب ليلاً"
            ),
            AdhkarItemEntity(
                categoryKey = "wakeup", categoryLabel = "الاستيقاظ",
                text = "اللَّهُمَّ لَكَ الْحَمْدُ أَنْتَ قَيِّمُ السَّمَاوَاتِ وَالْأَرْضِ وَمَنْ فِيهِنَّ، وَلَكَ الْحَمْدُ أَنْتَ نُورُ السَّمَاوَاتِ وَالْأَرْضِ.",
                reference = "متفق عليه", targetCount = 1,
                benefit = "استفتاح النبي ﷺ عند قيامه من الليل للصلاة"
            ),

            // =====================================================
            // أذكار المسجد والوضوء (Mosque & Wudu) — 6 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "بِسْمِ اللَّهِ (قبل الوضوء).",
                reference = "أبو داود وابن ماجه", targetCount = 1,
                benefit = "التسمية في بداية الوضوء"
            ),
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ.",
                reference = "صحيح مسلم والترمذي", targetCount = 1,
                benefit = "فُتحت له أبواب الجنة الثمانية يدخل من أيها شاء"
            ),
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "اللَّهُمَّ اجْعَلْ فِي قَلْبِي نُورًا، وَفِي لِسَانِي نُورًا، وَفِي سَمْعِي نُورًا، وَفِي بَصَرِي نُورًا، وَمِنْ فَوْقِي نُورًا، وَمِنْ تَحْتِي نُورًا.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "دعاء الذهاب إلى المسجد لصلاة الفجر وغيرها"
            ),
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "أَعُوذُ بِاللَّهِ الْعَظِيمِ، وَبِوَجْهِهِ الْكَرِيمِ، وَسُلْطَانِهِ الْقَدِيمِ، مِنَ الشَّيْطَانِ الرَّجِيمِ، اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ.",
                reference = "دخول المسجد • مسلم وأبو داود", targetCount = 1,
                benefit = "يُقال بالقدم اليمنى عند دخول بيت الله"
            ),
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "بِسْمِ اللَّهِ وَالصَّلَاةُ وَالسَّلَامُ عَلَى رَسُولِ اللَّهِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ، اللَّهُمَّ اعْصِمْنِي مِنَ الشَّيْطَانِ الرَّجِيمِ.",
                reference = "الخروج من المسجد • مسلم وابن ماجه", targetCount = 1,
                benefit = "يُقال بالقدم اليسرى عند الخروج من المسجد"
            ),
            AdhkarItemEntity(
                categoryKey = "mosque", categoryLabel = "المسجد والوضوء",
                text = "اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ.",
                reference = "بعد الأذان • البخاري", targetCount = 1,
                benefit = "حلت له شفاعة النبي ﷺ يوم القيامة"
            ),

            // =====================================================
            // أذكار الطعام والشراب (Food) — 4 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "food", categoryLabel = "الطعام والشراب",
                text = "بِسْمِ اللَّهِ، فَإِنْ نَسِيَ فِي أَوَّلِهِ فَلْيَقُلْ: بِسْمِ اللَّهِ فِي أَوَّلِهِ وَآخِرِهِ.",
                reference = "أبو داود والترمذي", targetCount = 1,
                benefit = "بركة الطعام وإبعاد الشيطان عن المشاركة فيه"
            ),
            AdhkarItemEntity(
                categoryKey = "food", categoryLabel = "الطعام والشراب",
                text = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ.",
                reference = "أبو داود والترمذي", targetCount = 1,
                benefit = "غُفر له ما تقدم من ذنبه بعد الفراغ من الطعام"
            ),
            AdhkarItemEntity(
                categoryKey = "food", categoryLabel = "الطعام والشراب",
                text = "الْحَمْدُ لِلَّهِ كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ، غَيْرَ مَكْفِيٍّ وَلَا مُوَدَّعٍ وَلَا مُسْتَغْنًى عَنْهُ رَبَّنَا.",
                reference = "صحيح البخاري", targetCount = 1,
                benefit = "من أدعية النبي ﷺ إذا رفع مائدته"
            ),
            AdhkarItemEntity(
                categoryKey = "food", categoryLabel = "الطعام والشراب",
                text = "أَفْطَرَ عِنْدَكُمُ الصَّائِمُونَ، وَأَكَلَ طَعَامَكُمُ الْأَبْرَارُ، وَصَلَّتْ عَلَيْكُمُ الْمَلَائِكَةُ.",
                reference = "أبو داود", targetCount = 1,
                benefit = "الدعاء للمضيف وأهل الطعام"
            ),

            // =====================================================
            // أذكار السفر والركوب (Travel) — 4 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "travel", categoryLabel = "السفر والركوب",
                text = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ، وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ.",
                reference = "سورة الزخرف ١٣-١٤", targetCount = 1,
                benefit = "دعاء الركوب في السيارة أو الطائرة أو أي وسيلة"
            ),
            AdhkarItemEntity(
                categoryKey = "travel", categoryLabel = "السفر والركوب",
                text = "اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "دعاء السفر المأثور لطلب التيسير والصحبة الصالحة"
            ),
            AdhkarItemEntity(
                categoryKey = "travel", categoryLabel = "السفر والركوب",
                text = "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ.",
                reference = "الرجوع من السفر • متفق عليه", targetCount = 1,
                benefit = "سنة عند العودة من السفر ودخول البلد"
            ),
            AdhkarItemEntity(
                categoryKey = "travel", categoryLabel = "السفر والركوب",
                text = "أَسْتَوْدِعُ اللَّهَ دِينَكَ وَأَمَانَتَكَ وَخَوَاتِيمَ عَمَلِكَ.",
                reference = "توديع المسافر • الترمذي", targetCount = 1,
                benefit = "دعاء المسافر والمقيم بعضهما لبعض"
            ),

            // =====================================================
            // أذكار المنزل والكرب والأدعية الجامعة (Home, Distress & Comprehensive) — 11 unique authentic items
            // =====================================================
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.",
                reference = "الخروج من المنزل • أبو داود", targetCount = 1,
                benefit = "يُقال له: هُديت وكُفيت ووُقيت وتنحى عنه الشيطان"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا.",
                reference = "دخول المنزل • أبو داود", targetCount = 1,
                benefit = "ثم يُسلّم على أهله ليحلّ الخير والبركة بالبيت"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَالْعَجْزِ وَالْكَسَلِ، وَالْبُخْلِ وَالْجُبْنِ، وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ.",
                reference = "تفريج الهم • البخاري", targetCount = 1,
                benefit = "من أكثر أدعية النبي ﷺ لدفع الهم والضيق والكسل"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ.",
                reference = "دعاء ذي النون • الترمذي", targetCount = 3,
                benefit = "لم يدعُ بها مسلم في شيء إلا استجاب الله له"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا، وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا.",
                reference = "تيسير الأمور • ابن حبان", targetCount = 1,
                benefit = "لتيسير الصعب والاختبارات والأمور المتعسرة"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ.",
                reference = "سورة البقرة ٢٠١", targetCount = 1,
                benefit = "من أكثر وأجمع أدعية النبي ﷺ"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ.",
                reference = "الثبات على الدين • الترمذي", targetCount = 3,
                benefit = "أكثر دعاء كان يُكثر منه رسول الله ﷺ"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى.",
                reference = "صحيح مسلم", targetCount = 1,
                benefit = "أربع خصال جامعة لخير الدنيا والآخرة"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ، وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ.",
                reference = "سعة الرزق • الترمذي", targetCount = 1,
                benefit = "دعاء عظيم لقضاء الدين والبركة في الرزق"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ.",
                reference = "كفارة المجلس • أبو داود والترمذي", targetCount = 1,
                benefit = "كفارة لما يكون في المجلس من لغو أو سهو"
            ),
            AdhkarItemEntity(
                categoryKey = "general", categoryLabel = "المنزل والكرب والأدعية",
                text = "اللَّهُمَّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ وَالْمُسْلِمِينَ وَالْمُسْلِمَاتِ الْأَحْيَاءِ مِنْهُمْ وَالْأَمْوَاتِ.",
                reference = "دعاء للمؤمنين • الطبراني", targetCount = 1,
                benefit = "لك بكل مؤمن ومؤمنة حسنة بإذن الله"
            )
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
