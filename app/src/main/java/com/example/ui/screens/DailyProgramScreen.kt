package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DailyContentBank
import com.example.data.local.DailyQuestionEntry
import com.example.data.local.QuranCatalog
import com.example.notifications.FajrWakeHelper
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.util.ShareHelper
import java.util.Calendar

private val BAQARAH_LAST_TWO = """
أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ
﴿آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝٢٨٥
لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ ۝٢٨٦﴾
""".trimIndent()

val dailyProgramTabs = listOf(
    DailyProgramTabItem(
        0, "١", "الورد اليومي", "الورد اليومي الشامل",
        "وردك، آيتا البقرة، سؤال ديني، الصلاة على النبي، اسم اليوم، دعاء وحديث",
        R.drawable.img_quran_banner, Color(0xFF0A5C48), Icons.AutoMirrored.Rounded.MenuBook
    ),
    DailyProgramTabItem(
        1, "٢", "معلومات عامة", "معلومات عامة",
        "معلومة وسؤال ثقافي متجدد يومياً تلقائياً",
        R.drawable.img_prayer_hero, Color(0xFF1E5063), Icons.Rounded.Lightbulb
    ),
    DailyProgramTabItem(
        2, "٣", "بنصحيهم ومين عايز يصحى", "بنصحيهم ومين عايز يصحى",
        "قائمة إيقاظ الفجر المباشرة لجميع الصحبة مع خصوصية كاملة للبنات",
        R.drawable.img_daily_card_bg, Color(0xFF5C3A0E), Icons.Rounded.AlarmOn
    ),
    DailyProgramTabItem(
        3, "٤", "المسابقات", "المسابقات الدينية",
        "مؤقت لكل سؤال • اختبر معلوماتك واكسب نقاطاً وأوسمة",
        R.drawable.img_adhkar_tasbih, Color(0xFF6B3F12), Icons.Rounded.EmojiEvents
    )
)

@Composable
fun DailyProgramScreen(
    vm: SohbaViewModel,
    onJumpToAdhkar: () -> Unit,
    modifier: Modifier = Modifier,
    cloudVm: CloudSyncViewModel? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val prefs by vm.prefs.collectAsState()
    val schedule by vm.schedule.collectAsState()
    val dailyPosts by vm.dailyPosts.collectAsState()
    val quizzes by vm.quizzes.collectAsState()
    val attempts by vm.quizAttempts.collectAsState()
    val requestedTab by vm.requestedDailyTab.collectAsState()
    val todayDateKey by vm.todayDateKey.collectAsState()
    val refreshTick by vm.refreshTick.collectAsState()
    val tick by vm.tick.collectAsState()
    val localWakeups by vm.fajrWakeups.collectAsState()

    val cloudWakeups by (cloudVm?.fajrWakeups?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val sentWakeupPings by (cloudVm?.sentWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudDailyPosts by (cloudVm?.dailyProgramPosts?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudGlobalQuizzes by (cloudVm?.globalQuizzes?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val myCloudUid = cloudVm?.uid.orEmpty()

    var openedItemIndex by remember { mutableStateOf<Int?>(null) }
    var dailyRelQuestionIdx by remember(todayDateKey) { mutableIntStateOf(-1) }
    var dailyGenQuestionIdx by remember(todayDateKey) { mutableIntStateOf(-1) }
    val cloudPostAnswers = remember(prefs.activeUid) { mutableStateMapOf<String, Int>() }

    BackHandler(enabled = openedItemIndex != null) {
        openedItemIndex = null
    }

    LaunchedEffect(requestedTab) {
        requestedTab?.let { idx ->
            openedItemIndex = idx.coerceIn(0, dailyProgramTabs.lastIndex)
            vm.consumeRequestedDailyTab()
        }
    }

    val dailyBundle = remember(todayDateKey, refreshTick) {
        DailyContentBank.todayBundle(Calendar.getInstance(), offset = 0)
    }
    val todayKey = remember(todayDateKey) { todayDateKey }
    val baqarahDoneToday = prefs.baqarahLastTwoReadDate == todayKey
    val generalQs = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "quiz_general" } }
    val cloudReligionQs = remember(cloudDailyPosts) { cloudDailyPosts.filter { it.sectionKey == "quiz_religion" } }
    val cloudGeneralQs = remember(cloudDailyPosts) { cloudDailyPosts.filter { it.sectionKey == "quiz_general" } }
    val cloudExtraPosts = remember(cloudDailyPosts) {
        cloudDailyPosts.filter {
            it.sectionKey in setOf("hadith", "allah_name", "wird", "dhikr_3x")
        }
    }
    val mergedQuizzes = remember(cloudGlobalQuizzes, quizzes) {
        cloudGlobalQuizzes.map { it.quiz } + quizzes
    }
    val nowMin = remember(tick) { FajrWakeHelper.currentMinutesOfDay() }
    val isFajrWindowOpen = remember(schedule, nowMin) {
        FajrWakeHelper.isFajrWakeWindowActive(schedule, nowMin)
    }
    val fajrWindowStatus = remember(schedule, nowMin) {
        FajrWakeHelper.windowStatusLabel(schedule, nowMin)
    }

    val activeItem = openedItemIndex?.let { dailyProgramTabs.getOrNull(it.coerceIn(0, dailyProgramTabs.lastIndex)) }

    if (activeItem == null) {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "program_overview_header") {
                Column(modifier = Modifier.padding(bottom = 2.dp)) {
                    Text(
                        "البرنامج اليومي",
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "٤ أقسام متكاملة ومتجددة يومياً • اضغط على أي بند لفتحه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(dailyProgramTabs, key = { "prog_item_${it.index}" }) { item ->
                val activeWakeCount = cloudWakeups.count { it.dateKey == todayKey } +
                    if (cloudWakeups.isEmpty()) localWakeups.size else 0
                val statusBadge = when (item.index) {
                    0 -> if (prefs.wirdCompletedDate == todayKey) "أتممت اليوم ✓" else "ص ${prefs.wirdStartPage.coerceIn(1, 604)}"
                    1 -> "متجدد يومياً"
                    2 -> if (isFajrWindowOpen) "مفتوح الآن • $activeWakeCount" else "$activeWakeCount طلب"
                    3 -> "${mergedQuizzes.size} مسابقة"
                    else -> null
                }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            openedItemIndex = item.index
                        }
                        .testTag("daily_tab_${item.index}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SohbaDrawableImage(
                            resId = item.imageRes,
                            contentDescription = item.fullTitle,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            item.overlayColor.copy(alpha = 0.9f),
                                            Color(0xAA04221A)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE7BE6A).copy(alpha = 0.94f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = Color(0xFF2B1C00),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.shortTitle,
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFFF6E6C3),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (!statusBadge.isNullOrBlank()) {
                                    PillTag(
                                        text = statusBadge,
                                        containerColor = Color.White.copy(alpha = 0.22f),
                                        contentColor = Color.White
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "فتح ${item.shortTitle}",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Detail View for Selected Program Item
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { openedItemIndex = null },
                modifier = Modifier.testTag("daily_program_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع للبرنامج اليومي",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = activeItem.shortTitle,
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (activeItem.index == 3) {
            val quizAttemptsTick by vm.quizAttemptsTick.collectAsState()
            val cloudIdByQuizId = remember(cloudGlobalQuizzes) {
                cloudGlobalQuizzes.associate { it.quiz.id to it.cloudId }
            }
            val completedQuizKeys = remember(mergedQuizzes, cloudIdByQuizId, quizAttemptsTick, prefs.activeUid) {
                mergedQuizzes.mapNotNull { q ->
                    val key = vm.quizKeyFor(q, cloudIdByQuizId[q.id])
                    if (vm.hasCompletedQuiz(key)) key else null
                }.toSet()
            }
            CompetitionsTabContent(
                quizzes = mergedQuizzes,
                attempts = attempts,
                completedQuizKeys = completedQuizKeys,
                quizKeyFor = { q -> vm.quizKeyFor(q, cloudIdByQuizId[q.id]) },
                completedResultFor = { q -> vm.getCompletedQuizResult(vm.quizKeyFor(q, cloudIdByQuizId[q.id])) },
                onStartQuiz = { selected ->
                    val cloudMatch = cloudGlobalQuizzes.firstOrNull { it.quiz.id == selected.id }
                    if (cloudMatch != null) {
                        vm.startCloudQuiz(
                            quiz = cloudMatch.quiz,
                            questions = cloudMatch.questions.map { it.second },
                            cloudId = cloudMatch.cloudId
                        )
                    } else {
                        vm.startQuiz(selected)
                    }
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hero_${activeItem.index}") {
                    val badge = when (activeItem.index) {
                        0 -> if (prefs.wirdCompletedDate == todayKey) "أتممت الورد ✓" else "يتجدد يومياً"
                        1 -> "يتجدد يومياً"
                        2 -> if (isFajrWindowOpen) "مفتوح الآن" else "مغلق خارج الفجر"
                        else -> "يتجدد يومياً"
                    }
                    DailyHeroHeader(item = activeItem, badgeText = badge)
                }

                when (activeItem.index) {
                    // 0: الورد اليومي الشامل (merged: wird + Baqarah + religious Q + Salawat + Allah Name + Dua + Hadith)
                    0 -> {
                        // 1) نظام الورد اليومي
                        item(key = "merged_wird_section") {
                            val dailyPages = (604f / prefs.khatmahTargetDays.coerceAtLeast(1)).toInt().coerceAtLeast(2)
                            val startPg = prefs.wirdStartPage.coerceIn(1, 604)
                            val safePages = prefs.wirdPagesCount.coerceIn(1, 40)
                            val endPg = (startPg + safePages - 1).coerceAtMost(604)
                            val selectedWirdSurah = QuranCatalog.allSurahs.firstOrNull { it.number == prefs.wirdStartSurah }
                                ?: QuranCatalog.allSurahs.first()
                            var showSurahPicker by remember { mutableStateOf(false) }
                            val wirdDoneToday = prefs.wirdCompletedDate == todayKey

                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("تقدمك في الختمة الحالية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        PillTag("${prefs.khatmahPagesRead} / ٦٠٤ صفحة")
                                    }
                                    LinearProgressIndicator(
                                        progress = { (prefs.khatmahPagesRead / 604f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                                    )
                                    Text(
                                        "المقترح اليومي: حوالي $dailyPages صفحات يومياً",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    HorizontalDivider()
                                    Text(
                                        "حدّد وردك اليومي بنفسك",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "وردك اليوم: صفحة $startPg إلى $endPg ($safePages ${if (safePages == 1) "صفحة" else "صفحات"})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (wirdDoneToday) {
                                                Spacer(Modifier.width(6.dp))
                                                PillTag("أتممت اليوم ✓", containerColor = MosqueEmerald, contentColor = Color.White)
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { showSurahPicker = true },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("من سورة ${selectedWirdSurah.nameAr}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (startPg > 1) {
                                            TextButton(
                                                onClick = { vm.resetWirdToFatihah() },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("من الفاتحة")
                                            }
                                        }
                                    }
                                    Text("اختر عدد الصفحات:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(1, 2, 4, 5, 10, 20), key = { "wpg_$it" }) { pgs ->
                                            FilterChip(
                                                selected = prefs.wirdPagesCount == pgs,
                                                onClick = { vm.setWirdPagesCount(pgs) },
                                                label = { Text(if (pgs == 20) "جزء (٢٠ ص)" else "$pgs ص") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { vm.openWirdReader(startPg, endPg) },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("start_custom_wird_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("ابدأ وردي الآن (صفحة $startPg – $endPg)", fontWeight = FontWeight.ExtraBold)
                                    }

                                    if (showSurahPicker) {
                                        var sQuery by remember { mutableStateOf("") }
                                        val matches = remember(sQuery) {
                                            QuranCatalog.allSurahs.filter {
                                                sQuery.isBlank() || it.nameAr.contains(sQuery.trim()) || it.number.toString() == sQuery.trim()
                                            }
                                        }
                                        AlertDialog(
                                            onDismissRequest = { showSurahPicker = false },
                                            title = { Text("اختر السورة لبداية وردك") },
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedTextField(
                                                        value = sQuery,
                                                        onValueChange = { sQuery = it },
                                                        label = { Text("ابحث بالاسم أو الرقم") },
                                                        singleLine = true,
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                    LazyColumn(modifier = Modifier.height(260.dp)) {
                                                        items(matches, key = { "wpick_${it.number}" }) { s ->
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clickable {
                                                                        vm.setCustomWird(s.number, prefs.wirdPagesCount)
                                                                        showSurahPicker = false
                                                                    }
                                                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text("${s.number}. سورة ${s.nameAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                                Text("جزء ${s.juzStart}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            confirmButton = {
                                                TextButton(onClick = { showSurahPicker = false }) { Text("إغلاق") }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 2) آيتا البقرة
                        item(key = "merged_baqarah_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "آيتا البقرة (آخر آيتين)",
                                    subtitle = "من قرأهما في ليلة كفتاه"
                                )
                                SacredTextCard(
                                    badge = "سورة البقرة • الآيتان ٢٨٥ - ٢٨٦",
                                    arabicText = BAQARAH_LAST_TWO,
                                    footnote = "قال رسول الله ﷺ: «مَنْ قَرَأَ بِالْآيَتَيْنِ مِنْ آخِرِ سُورَةِ الْبَقَرَةِ فِي لَيْلَةٍ كَفَتَاهُ» (متفق عليه)"
                                )
                                ShareAndCopyRow(
                                    shareTitle = "آخر آيتين من سورة البقرة",
                                    shareBody = "$BAQARAH_LAST_TWO\n\n— الصحبة الصالحة",
                                    onCopied = { vm.showToast("تم نسخ آخر آيتين من سورة البقرة") },
                                    primaryLabel = if (baqarahDoneToday) "قرأتها اليوم ✓" else "أتممت القراءة (+15 ن)",
                                    primaryIcon = if (baqarahDoneToday) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
                                    onPrimary = { vm.markBaqarahLastTwoRead() }
                                )
                                FilledTonalButton(
                                    onClick = { vm.playBaqarahAudio() },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("الاستماع إلى سورة البقرة بصوت القارئ")
                                }
                            }
                        }

                        // 3) سؤال ديني اليوم
                        item(key = "merged_rel_question_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "سؤال ديني اليوم",
                                    subtitle = "يتغير يومياً تلقائياً"
                                )
                                RotatingQuestionCard(
                                    badgeText = "سؤال ديني • يتجدد يومياً",
                                    shareTitle = "سؤال ديني اليوم",
                                    question = dailyBundle.religiousQuestion,
                                    selectedIndex = dailyRelQuestionIdx,
                                    onSelect = { idx ->
                                        dailyRelQuestionIdx = idx
                                        vm.recordQuestionAnswerXp(
                                            key = "daily_rel_$todayKey",
                                            selectedIndex = idx,
                                            correctIndex = dailyBundle.religiousQuestion.correctIndex,
                                            xpReward = 15,
                                            correctToast = "أحسنت! إجابة صحيحة (+١٥ نقطة في ترتيب الصحبة) 🤍"
                                        )
                                    },
                                    onShare = {
                                        ShareHelper.shareText(
                                            context,
                                            "سؤال ديني اليوم",
                                            "${dailyBundle.religiousQuestion.questionAr}\n\nاختبر معلوماتك في تطبيق الصحبة الصالحة!"
                                        )
                                    }
                                )
                            }
                        }
                        if (cloudReligionQs.isNotEmpty()) {
                            items(cloudReligionQs, key = { "cloud_relq_${it.id}" }) { cq ->
                                val mapped = com.example.data.cloud.CloudQuizCodec.toDailyPostEntity(
                                    cq,
                                    answeredIndex = cloudPostAnswers[cq.id] ?: vm.getSavedCloudPostAnswer("cloud_post_${cq.id}")
                                )
                                DailyQuestionCard(
                                    post = mapped,
                                    onSelectOption = { idx ->
                                        cloudPostAnswers[cq.id] = idx
                                        vm.saveCloudPostAnswer("cloud_post_${cq.id}", idx)
                                        vm.recordQuestionAnswerXp(
                                            key = "cloud_post_${cq.id}",
                                            selectedIndex = idx,
                                            correctIndex = mapped.correctIndex,
                                            xpReward = 15,
                                            correctToast = "أحسنت! إجابة صحيحة (+١٥ نقطة في ترتيب الصحبة) 🤍"
                                        )
                                    },
                                    onShare = {
                                        ShareHelper.shareText(context, cq.title, "${cq.body}\n\nاختبر معلوماتك في تطبيق الصحبة الصالحة!")
                                    }
                                )
                            }
                        }

                        // 4) الصلاة على النبي ﷺ
                        item(key = "merged_salawat_section") {
                            val salawat = dailyBundle.salawatReminder
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "الصلاة على النبي ﷺ",
                                    subtitle = "صيغة اليوم متجددة يومياً مع العدّاد والتذكير"
                                )
                                Card(
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        PillTag(
                                            text = "صيغة اليوم • تتغير يومياً",
                                            icon = Icons.Rounded.AutoAwesome,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = salawat.formulaAr,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 23.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = salawat.virtueAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(152.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    vm.incrementFridaySalawat()
                                                }
                                                .testTag("friday_salawat_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text("${prefs.fridaySalawatCount}", fontSize = 42.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                                Text("اضغط للصلاة عليه ﷺ", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCE6B5))
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(onClick = { vm.resetFridaySalawat() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تصفير") }
                                            Button(onClick = { vm.scheduleFridaySalawatReminder() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("تفعيل التذكير")
                                            }
                                        }
                                    }
                                }
                                ShareAndCopyRow(
                                    shareTitle = "الصلاة على النبي ﷺ",
                                    shareBody = "${salawat.formulaAr}\n${salawat.virtueAr}\n— الصحبة الصالحة",
                                    onCopied = { vm.showToast("تم نسخ صيغة الصلاة على النبي ﷺ") }
                                )
                            }
                        }

                        // 5) اسم اليوم (من أسماء الله الحسنى)
                        item(key = "merged_allah_name_section") {
                            val n = dailyBundle.allahName
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "اسم اليوم (من أسماء الله الحسنى)",
                                    subtitle = "تأمّل الاسم ومعناه وادعُ الله به"
                                )
                                Card(
                                    shape = RoundedCornerShape(24.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        PillTag("اسم اليوم • يتغير يومياً", icon = Icons.Rounded.Flare)
                                        Text(
                                            text = n.nameAr,
                                            fontFamily = ArefRuqaaFontFamily,
                                            fontSize = 42.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = n.meaningAr,
                                            style = MaterialTheme.typography.bodyLarge,
                                            lineHeight = 28.sp,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        ShareAndCopyRow(
                                            shareTitle = "اسم الله: ${n.nameAr}",
                                            shareBody = "من أسماء الله الحسنى اليوم: ﴿${n.nameAr}﴾\n${n.meaningAr}\n— الصحبة الصالحة",
                                            onCopied = { vm.showToast("تم نسخ اسم اليوم ومعناه") },
                                            onListen = { vm.speakDhikr("من أسماء الله الحسنى: ${n.nameAr}. ${n.meaningAr}") }
                                        )
                                    }
                                }
                            }
                        }

                        // 6) دعاء اليوم
                        item(key = "merged_dua_section") {
                            val dua = dailyBundle.dua
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "دعاء اليوم",
                                    subtitle = "يتجدد يومياً تلقائياً"
                                )
                                SacredTextCard(
                                    badge = "دعاء اليوم • يتجدد يومياً",
                                    arabicText = dua.textAr,
                                    footnote = dua.sourceAr
                                )
                                ShareAndCopyRow(
                                    shareTitle = "دعاء اليوم",
                                    shareBody = "${dua.textAr}\n(${dua.sourceAr})\n— الصحبة الصالحة",
                                    onCopied = { vm.showToast("تم نسخ دعاء اليوم") },
                                    onListen = { vm.speakDhikr(dua.textAr) }
                                )
                            }
                        }

                        // 7) حديث اليوم
                        item(key = "merged_hadith_section") {
                            val hadith = dailyBundle.hadith
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader(
                                    title = "حديث اليوم",
                                    subtitle = "حديث صحيح يتغير يومياً تلقائياً"
                                )
                                SacredTextCard(
                                    badge = "حديث اليوم • يتجدد يومياً",
                                    arabicText = hadith.textAr,
                                    footnote = hadith.sourceAr
                                )
                                ShareAndCopyRow(
                                    shareTitle = "حديث اليوم",
                                    shareBody = "${hadith.textAr}\n(${hadith.sourceAr})\n— الصحبة الصالحة",
                                    onCopied = { vm.showToast("تم نسخ حديث اليوم") },
                                    onListen = { vm.speakDhikr("${hadith.textAr} ، ${hadith.sourceAr}") }
                                )
                            }
                        }
                        // 8) إضافات الإدارة العالمية للبرنامج اليومي (أحاديث، أسماء الله، أوراد، أذكار)
                        if (cloudExtraPosts.isNotEmpty()) {
                            item(key = "cloud_extra_posts_hdr") {
                                SectionHeader(
                                    title = "إضافات الإدارة اليومية (${cloudExtraPosts.size})",
                                    subtitle = "محدّثة مباشرة لجميع مستخدمي التطبيق"
                                )
                            }
                            items(cloudExtraPosts, key = { "cloud_extra_${it.id}" }) { post ->
                                val badge = when (post.sectionKey) {
                                    "hadith" -> "حديث من الإدارة"
                                    "allah_name" -> "من أسماء الله الحسنى"
                                    "wird" -> "ورد يومي من الإدارة"
                                    "dhikr_3x" -> "ذكر من الإدارة"
                                    else -> "إضافة عالمية"
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SacredTextCard(
                                        badge = "$badge • ${post.title}",
                                        arabicText = post.body,
                                        footnote = post.answerText.ifBlank { post.subtitle }
                                    )
                                    ShareAndCopyRow(
                                        shareTitle = post.title,
                                        shareBody = "${post.body}\n${post.answerText.ifBlank { post.subtitle }}\n— الصحبة الصالحة",
                                        onCopied = { vm.showToast("تم النسخ ✓") },
                                        onListen = { vm.speakDhikr(post.body) }
                                    )
                                }
                            }
                        }
                    }

                    // 1: معلومات عامة
                    1 -> {
                        item(key = "general_rotating_question") {
                            RotatingQuestionCard(
                                badgeText = "معلومة عامة • تتجدد يومياً",
                                shareTitle = "معلومات عامة اليوم",
                                question = dailyBundle.generalQuestion,
                                selectedIndex = dailyGenQuestionIdx,
                                onSelect = { idx ->
                                    dailyGenQuestionIdx = idx
                                    vm.recordQuestionAnswerXp(
                                        key = "daily_gen_$todayKey",
                                        selectedIndex = idx,
                                        correctIndex = dailyBundle.generalQuestion.correctIndex,
                                        xpReward = 15,
                                        correctToast = "أحسنت! معلومة صحيحة (+١٥ نقطة في ترتيب الصحبة) 🤍"
                                    )
                                },
                                onShare = {
                                    ShareHelper.shareText(
                                        context,
                                        "معلومة عامة اليوم",
                                        "${dailyBundle.generalQuestion.questionAr}\n${dailyBundle.generalQuestion.explanationAr}\n— تطبيق الصحبة الصالحة"
                                    )
                                }
                            )
                        }
                        if (cloudGeneralQs.isNotEmpty()) {
                            items(cloudGeneralQs, key = { "cloud_genq_${it.id}" }) { cq ->
                                val mapped = com.example.data.cloud.CloudQuizCodec.toDailyPostEntity(
                                    cq,
                                    answeredIndex = cloudPostAnswers[cq.id] ?: vm.getSavedCloudPostAnswer("cloud_post_${cq.id}")
                                )
                                DailyQuestionCard(
                                    post = mapped,
                                    onSelectOption = { idx ->
                                        cloudPostAnswers[cq.id] = idx
                                        vm.saveCloudPostAnswer("cloud_post_${cq.id}", idx)
                                        vm.recordQuestionAnswerXp(
                                            key = "cloud_post_${cq.id}",
                                            selectedIndex = idx,
                                            correctIndex = mapped.correctIndex,
                                            xpReward = 15,
                                            correctToast = "أحسنت! معلومة صحيحة (+١٥ نقطة في ترتيب الصحبة) 🤍"
                                        )
                                    },
                                    onShare = {
                                        ShareHelper.shareText(context, cq.title, "${cq.body}\n\nاختبر معلوماتك في تطبيق الصحبة الصالحة!")
                                    }
                                )
                            }
                        }
                        if (generalQs.isNotEmpty()) {
                            items(generalQs, key = { "genq_${it.id}" }) { q ->
                                DailyQuestionCard(
                                    post = q,
                                    onSelectOption = { idx -> vm.answerDailyPost(q, idx) },
                                    onShare = {
                                        ShareHelper.shareText(context, q.title, "${q.content}\n\nاختبر معلوماتك في تطبيق الصحبة الصالحة!")
                                    }
                                )
                            }
                        }
                    }

                    // 2: بنصحيهم ومين عايز يصحى
                    2 -> {
                        item(key = "fajr_window_banner") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isFajrWindowOpen) MosqueEmerald.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        if (isFajrWindowOpen) Icons.Rounded.AlarmOn else Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = if (isFajrWindowOpen) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "نافذة «أنت صاحي / صحّيه» للفجر فقط",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isFajrWindowOpen) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            fajrWindowStatus,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "fajr_signup_form") {
                            val isFemale = prefs.gender == "female"
                            var personName by remember(prefs.userName) { mutableStateOf(prefs.userName) }
                            var customNote by remember { mutableStateOf("") }
                            var selectedMinBefore by remember { mutableIntStateOf(prefs.autoFajrWakeMinutesBefore.coerceIn(5, 30)) }

                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        "سجّل نفسك: عايز حد يصحّيك للفجر",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (isFemale) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MosqueEmerald.copy(alpha = 0.1f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MosqueEmerald)
                                                Text(
                                                    "سيُرسل الطلب لجميع الصحبة بأول ٤ أرقام من رقمك فقط دون إظهار اسمك نهائياً 🤍",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MosqueEmerald
                                                )
                                            }
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = personName,
                                            onValueChange = { personName = it },
                                            label = { Text("الاسم الذي سيظهر للصحبة") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    OutlinedTextField(
                                        value = customNote,
                                        onValueChange = { customNote = it },
                                        label = { Text("رسالة أو دعوة قصيرة (اختياري)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "وقت التذكير قبل أذان الفجر:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(listOf(5, 10, 15, 20, 30), key = { "wake_min_$it" }) { m ->
                                            FilterChip(
                                                selected = selectedMinBefore == m,
                                                onClick = { selectedMinBefore = m },
                                                label = { Text("قبل $m د") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "ملاحظة: بمجرد الضغط على زر توطية الصوت في الهاتف أو زر «أنا صحيت» يُسجَّل إنك صحيت خلاص ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            val finalMsg = customNote.trim().ifBlank {
                                                "صحّوني قبل أذان الفجر بـ $selectedMinBefore دقيقة 🤍"
                                            }
                                            vm.addFajrWakeupRequest(if (isFemale) "" else personName, selectedMinBefore)
                                            cloudVm?.postFajrWakeupGlobal(message = finalMsg, status = "waiting")
                                            customNote = ""
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MosqueEmerald,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("fajr_wakeup_submit_btn")
                                    ) {
                                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("أضفني لقائمة إيقاظ الفجر", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        // Global Cloud Wakeup List
                        if (cloudWakeups.isNotEmpty()) {
                            item(key = "cloud_wakeup_header") {
                                SectionHeader(
                                    title = "مين عايزنا نصحيه اليوم (${cloudWakeups.size})",
                                    subtitle = "اضغط «صحّيه الآن» لإرسال منبه فوري وقت الفجر"
                                )
                            }
                            items(cloudWakeups, key = { "cloud_fw_${it.id}" }) { entry ->
                                val isMine = entry.userId == myCloudUid && myCloudUid.isNotBlank()
                                val alreadyAwake = entry.status == "prayed" ||
                                    entry.message.contains("خلاص صحي") ||
                                    sentWakeupPings.any {
                                        it.receiverUid == entry.userId && it.dateKey == todayKey &&
                                            it.status in listOf("awake", "prayed")
                                    }
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (alreadyAwake) MosqueEmerald.copy(alpha = 0.08f)
                                        else MaterialTheme.colorScheme.surfaceContainerLowest
                                    ),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (alreadyAwake) MosqueEmerald else MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            if (alreadyAwake) Icons.Rounded.CheckCircle else Icons.Rounded.Alarm,
                                                            contentDescription = null,
                                                            tint = if (alreadyAwake) Color.White else MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                                Column {
                                                    Text(
                                                        entry.displayName.ifBlank { "عضو الصحبة" },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (entry.governorate.isNotBlank()) {
                                                        Text(
                                                            entry.governorate,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            if (alreadyAwake) {
                                                PillTag("خلاص صحي ✓", containerColor = MosqueEmerald, contentColor = Color.White)
                                            } else if (isMine) {
                                                IconButton(
                                                    onClick = { cloudVm?.deleteFajrWakeup(entry.id) },
                                                    modifier = Modifier.testTag("delete_wakeup_${entry.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "حذف طلبي",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                        if (entry.message.isNotBlank()) {
                                            Text(
                                                entry.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (!isMine && !alreadyAwake && cloudVm != null) {
                                            Button(
                                                onClick = {
                                                    cloudVm.sendUrgentWakeupAlarm(
                                                        receiverUid = entry.userId,
                                                        receiverName = entry.displayName,
                                                        customMessage = "يلا اصحى لصلاة الفجر 🤍",
                                                        isFajrWindowOpen = isFajrWindowOpen
                                                    )
                                                },
                                                enabled = isFajrWindowOpen,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("wake_member_btn_${entry.id}")
                                            ) {
                                                Icon(
                                                    if (isFajrWindowOpen) Icons.Rounded.NotificationsActive else Icons.Rounded.Lock,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (isFajrWindowOpen) "صحّيه الآن" else "متاح وقت الفجر فقط",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Local Fallback List (if no cloud entries yet)
                        if (cloudWakeups.isEmpty() && localWakeups.isNotEmpty()) {
                            item(key = "local_wakeup_header") {
                                SectionHeader(
                                    title = "قائمة إيقاظ الفجر المحلية (${localWakeups.size})",
                                    subtitle = "أرسل تذكيراً أو حدّث الحالة"
                                )
                            }
                            items(localWakeups, key = { "local_fw_${it.id}" }) { entry ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            if (entry.isAwakeNow) Icons.Rounded.CheckCircle else Icons.Rounded.Alarm,
                                            contentDescription = null,
                                            tint = if (entry.isAwakeNow) MosqueEmerald else MaterialTheme.colorScheme.primary
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entry.personName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (entry.isAwakeNow) "خلاص صحي ✓"
                                                else "قبل الفجر بـ ${entry.minutesBefore} د",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (entry.isAwakeNow) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { vm.sendFajrWakeupNudge(entry) }) {
                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = "إرسال تنبيه")
                                        }
                                        IconButton(onClick = { vm.deleteFajrEntry(entry) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        // Shareable Fajr Wake-Up Message
                        item(key = "fajr_share_card") {
                            OutlinedButton(
                                onClick = {
                                    ShareHelper.shareText(
                                        context,
                                        "رسالة إيقاظ لصلاة الفجر",
                                        "الصلاة خير من النوم 🤍\nيلا قوم صلِّ الفجر في وقته وابدأ يومك في ذمة الله!\n— تطبيق الصحبة الصالحة"
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("مشاركة رسالة إيقاظ الفجر مع الصحبة")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RotatingQuestionCard(
    badgeText: String,
    shareTitle: String,
    question: DailyQuestionEntry,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onShare: () -> Unit
) {
    val answered = selectedIndex != -1
    val isCorrect = selectedIndex == question.correctIndex
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTag(
                    text = badgeText,
                    icon = Icons.Rounded.Quiz,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة $shareTitle")
                }
            }
            Text(
                text = question.questionAr,
                fontFamily = TajawalFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 27.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            question.options.forEachIndexed { idx, optText ->
                val bg = when {
                    !answered -> MaterialTheme.colorScheme.surfaceContainerLow
                    idx == question.correctIndex -> MosqueEmerald.copy(alpha = 0.16f)
                    idx == selectedIndex && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
                }
                val fg = when {
                    answered && idx == question.correctIndex -> MosqueEmerald
                    answered && idx == selectedIndex && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(idx) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = fg,
                            modifier = Modifier.weight(1f)
                        )
                        if (answered && idx == question.correctIndex) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "إجابة صحيحة", tint = MosqueEmerald)
                        } else if (answered && idx == selectedIndex && !isCorrect) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "إجابة خاطئة", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            if (answered) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isCorrect) "✓ أحسنت! ${question.explanationAr}" else "الإجابة الصحيحة: ${question.explanationAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
