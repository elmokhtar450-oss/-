package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.PrayerType
import com.example.ui.CloudSyncViewModel
import com.example.ui.MainTab
import com.example.ui.SohbaViewModel
import com.example.ui.components.PillTag
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.notifications.FajrWakeHelper
import com.example.util.PrayerTimesCalculator
import com.example.util.ShareHelper
import java.util.Calendar

private val BAQARAH_LAST_TWO = """
أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ
﴿آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ۝٢٨٥
لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ ۝٢٨٦﴾
""".trimIndent()

val dailyProgramTabs = listOf(
    DailyProgramTabItem(0, "١", "تذكير قبل الصلاة", "تذكير قبل كل صلاة", "جدولة إشعارات الصلوات الخمس قبل الأذان بدقائق", R.drawable.img_prayer_hero, Color(0xFF0A5C48), Icons.Rounded.NotificationsActive),
    DailyProgramTabItem(1, "٢", "أذكار اليوم والليلة", "أذكار الصباح والمساء والنوم", "أذكار الصباح والمساء والاستيقاظ والنوم المتجددة", R.drawable.img_adhkar_tasbih, Color(0xFF8A6218), Icons.Rounded.Spa),
    DailyProgramTabItem(2, "٣", "آيتا البقرة", "آخر آيتين من سورة البقرة", "من قرأهما في ليلة كفتاه • بالتشكيل الكامل والصوت", R.drawable.img_quran_banner, Color(0xFF0C5249), Icons.AutoMirrored.Rounded.MenuBook),
    DailyProgramTabItem(3, "٤", "الورد اليومي", "الورد اليومي من القرآن", "تابع وردك اليومي وسجّل إنجازك في الختمة", R.drawable.img_daily_card_bg, Color(0xFF1F6353), Icons.Rounded.BookmarkAdded),
    DailyProgramTabItem(4, "٥", "حديث اليوم", "حديث شريف يومي", "أحاديث صحيحة مختارة ومشاركة فورية للصحبة", R.drawable.img_quran_banner, Color(0xFF5D3A08), Icons.Rounded.RecordVoiceOver),
    DailyProgramTabItem(5, "٦", "صيام الإثنين والخميس", "تذكير صيام الإثنين والخميس", "موعد السنة القادمة وتذكير النية والسحور", R.drawable.img_prayer_hero, Color(0xFF194B6E), Icons.Rounded.NightsStay),
    DailyProgramTabItem(6, "٧", "الصلاة على النبي", "تذكير يوم الجمعة المبارك", "أكثروا من الصلاة على النبي ﷺ وسورة الكهف", R.drawable.img_adhkar_tasbih, Color(0xFF7A4B0E), Icons.Rounded.AutoAwesome),
    DailyProgramTabItem(7, "٨", "أسماء الله الحسنى", "اسم اليوم من أسماء الله الحسنى", "تأمّل الاسم ومعناه وادعُ الله به", R.drawable.img_daily_card_bg, Color(0xFF0D4E42), Icons.Rounded.Flare),
    DailyProgramTabItem(8, "٩", "سؤالين ديني", "سؤالين ديني يومياً", "اختبر معلوماتك الدينية واكسب نقاط التفاعل", R.drawable.img_prayer_hero, Color(0xFF285843), Icons.Rounded.Quiz),
    DailyProgramTabItem(9, "١٠", "معلومات عامة", "سؤال معلومات عامة اليوم", "ثقافة عامة نافعة تضاف يومياً من الإدارة", R.drawable.img_quran_banner, Color(0xFF1A5A6E), Icons.Rounded.Lightbulb),
    DailyProgramTabItem(10, "١١", "أذكار ٣ مرات", "تذكير الذكر ٣ مرات باليوم", "صباحاً وظهراً ومساءً • سبحان الله والحمد لله ﷺ", R.drawable.img_adhkar_tasbih, Color(0xFF0E6850), Icons.Rounded.Repeat),
    DailyProgramTabItem(11, "١٢", "بنصحيهم ومين عايز يصحى", "إيقاظ الفجر • بنصحيهم ومين عايز يصحى", "سجّل طلبك ليظهر للجميع، وصحّي صحبة الخير وقت الفجر مرة واحدة يومياً", R.drawable.img_daily_card_bg, Color(0xFF6B3F12), Icons.Rounded.AlarmOn)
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
    val tick by vm.tick.collectAsState()
    val dailyPosts by vm.dailyPosts.collectAsState()
    val fajrWakeups by vm.fajrWakeups.collectAsState()
    val globalWakeups by (cloudVm?.fajrWakeups?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val sentWakeupPings by (cloudVm?.sentWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val myUid = cloudVm?.uid.orEmpty()
    val nowMin = remember(tick) { FajrWakeHelper.currentMinutesOfDay() }
    val isFajrOpen = remember(schedule, nowMin) { FajrWakeHelper.isFajrWakeWindowActive(schedule, nowMin) }
    val fajrWindowText = remember(schedule, nowMin) { FajrWakeHelper.windowStatusLabel(schedule, nowMin) }
    val configMap by vm.configMap.collectAsState()
    val requestedTab by vm.requestedDailyTab.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabListState = rememberLazyListState()

    LaunchedEffect(requestedTab) {
        requestedTab?.let { idx ->
            val clamped = idx.coerceIn(0, dailyProgramTabs.lastIndex)
            selectedTab = clamped
            tabListState.animateScrollToItem(clamped)
            vm.consumeRequestedDailyTab()
        }
    }

    val notifGranted = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    val safeSelectedTab = selectedTab.coerceIn(0, dailyProgramTabs.lastIndex)
    val activeItem = dailyProgramTabs[safeSelectedTab]
    val todayKey = remember { vm.todayKey() }
    val baqarahDoneToday = prefs.baqarahLastTwoReadDate == todayKey

    val hadiths = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "hadith" } }
    val allahNames = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "allah_name" } }
    val religionQs = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "quiz_religion" } }
    val generalQs = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "quiz_general" } }
    val wirdItems = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "wird" } }
    val dhikr3xItems = remember(dailyPosts) { dailyPosts.filter { it.typeKey == "dhikr_3x" } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Horizontal Illustrated Image Tabs
        LazyRow(
            state = tabListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(dailyProgramTabs, key = { "dtab_${it.index}" }) { tab ->
                IllustratedTabCard(
                    item = tab,
                    selected = safeSelectedTab == tab.index,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedTab = tab.index
                    }
                )
            }
        }

        // Scrollable Body for Selected Tab
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hero_${activeItem.index}") {
                val waitingGlobalCount = globalWakeups.count { it.status == "waiting" }
                val badge = when (activeItem.index) {
                    2 -> if (baqarahDoneToday) "قرأتها اليوم ✓" else "لم تُقرأ بعد"
                    6 -> "${prefs.fridaySalawatCount} صلاة"
                    11 -> "$waitingGlobalCount ينتظر • ${globalWakeups.size} طلب"
                    else -> null
                }
                DailyHeroHeader(item = activeItem, badgeText = badge)
            }

            if (!notifGranted && activeItem.index in listOf(0, 5, 6, 10, 11)) {
                item(key = "notif_warn") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                "الإشعارات غير مفعلة حالياً — اسمح بها من إعدادات الهاتف لتصلك جميع التذكيرات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            when (safeSelectedTab) {
                // 1: Pre-prayer reminders
                0 -> {
                    item(key = "pre_prayer_card") {
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("اختر مدة التذكير قبل كل أذان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(5, 10, 15, 20, 30), key = { "pmin_$it" }) { min ->
                                        FilterChip(
                                            selected = prefs.preAdhanMinutes == min,
                                            onClick = { vm.setPreAdhanMinutes(min) },
                                            label = { Text("قبل $min د") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { vm.scheduleAllPrePrayerReminders() },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("activate_all_prayer_reminders")
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("تفعيل التذكير قبل الصلوات الخمس الآن")
                                }
                            }
                        }
                    }
                    items(PrayerType.entries.filter { it.isTrackable }, key = { "pp_${it.key}" }) { p ->
                        val tMin = schedule.timesMinutes[p] ?: 0
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Mosque, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("صلاة ${p.labelAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("الأذان ${PrayerTimesCalculator.formatMinutes12h(tMin)} • تذكير قبل ${prefs.preAdhanMinutes} د", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilledTonalIconButton(onClick = {
                                    ShareHelper.shareText(context, "تذكير صلاة ${p.labelAr}", "اقترب موعد صلاة ${p.labelAr} (${PrayerTimesCalculator.formatMinutes12h(tMin)}) — يلا نستعد يا صحبة الخير 🤍")
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة تذكير الصلاة")
                                }
                            }
                        }
                    }
                }

                // 2: Morning, Evening, Wakeup & Sleep Adhkar
                1 -> {
                    item(key = "adhkar_bridge") {
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("أذكار الصباح والمساء والاستيقاظ والنوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "تصفح الأذكار الجديدة واليومية بالعدّاد التفاعلي والنطق الصوتي ومشاركة الأجر مع الصحبة، ويمكن للمشرفين إضافة أذكار جديدة من لوحة التحكم.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onJumpToAdhkar,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                ) {
                                    Icon(Icons.Rounded.Spa, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("فتح قسم الأذكار الكامل بالعدّاد")
                                }
                            }
                        }
                    }
                }

                // 3: Last Two Verses of Surah Al-Baqarah
                2 -> {
                    item(key = "baqarah_card") {
                        SacredTextCard(
                            badge = "سورة البقرة • الآيتان ٢٨٥ - ٢٨٦",
                            arabicText = BAQARAH_LAST_TWO,
                            footnote = "قال رسول الله ﷺ: «مَنْ قَرَأَ بِالْآيَتَيْنِ مِنْ آخِرِ سُورَةِ الْبَقَرَةِ فِي لَيْلَةٍ كَفَتَاهُ» (متفق عليه)"
                        )
                    }
                    item(key = "baqarah_actions") {
                        ShareAndCopyRow(
                            shareTitle = "آخر آيتين من سورة البقرة",
                            shareBody = "$BAQARAH_LAST_TWO\n\n— الصحبة الصالحة",
                            onCopied = { vm.showToast("تم نسخ آخر آيتين من سورة البقرة") },
                            primaryLabel = if (baqarahDoneToday) "قرأتها اليوم ✓" else "أتممت القراءة (+15 ن)",
                            primaryIcon = if (baqarahDoneToday) Icons.Rounded.CheckCircle else Icons.Rounded.DoneAll,
                            onPrimary = { vm.markBaqarahLastTwoRead() }
                        )
                    }
                    item(key = "baqarah_audio") {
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

                // 4: Daily Wird
                3 -> {
                    item(key = "wird_progress") {
                        val dailyPages = (604f / prefs.khatmahTargetDays.coerceAtLeast(1)).toInt().coerceAtLeast(2)
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("تقدمك في الختمة الحالية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    PillTag("${prefs.khatmahPagesRead} / ٦٠٤ صفحة")
                                }
                                LinearProgressIndicator(
                                    progress = { (prefs.khatmahPagesRead / 604f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                                )
                                Text("المقترح اليومي: حوالي $dailyPages صفحات يومياً", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val startPg = prefs.wirdStartPage.coerceIn(1, 604)
                                val safePages = prefs.wirdPagesCount.coerceIn(1, 40)
                                val endPg = (startPg + safePages - 1).coerceAtMost(604)
                                val selectedWirdSurah = com.example.data.local.QuranCatalog.allSurahs.firstOrNull { it.number == prefs.wirdStartSurah }
                                    ?: com.example.data.local.QuranCatalog.allSurahs.first()
                                var showSurahPicker by remember { mutableStateOf(false) }
                                val wirdDoneToday = prefs.wirdCompletedDate == todayKey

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
                                        Text("من سورة ${selectedWirdSurah.nameAr}")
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
                                Text(
                                    "سيظهر لك نطاق الصفحات المحدد فقط، ومع آخر آية ستجد علامة «آخر آية في وردك اليومي» لتضغط حفظ الآية ثم تم انتهاء الورد.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                                        com.example.data.local.QuranCatalog.allSurahs.filter {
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
                                                    label = { Text("ابحث باسم السورة") },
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
                    items(wirdItems, key = { "wird_${it.id}" }) { post ->
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = if (post.isCompleted) MosqueEmerald.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(post.content, style = MaterialTheme.typography.bodyMedium)
                                if (post.secondaryText.isNotBlank()) {
                                    Text(post.secondaryText, fontFamily = AmiriFontFamily, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                ShareAndCopyRow(
                                    shareTitle = post.title,
                                    shareBody = "${post.title}\n${post.content}\n${post.secondaryText}",
                                    onCopied = { vm.showToast("تم نسخ الورد اليومي") },
                                    primaryLabel = if (post.isCompleted) "تم بحمد الله ✓" else "علّم كمقروء (+10 ن)",
                                    primaryIcon = Icons.Rounded.CheckCircle,
                                    onPrimary = { vm.toggleDailyPostCompleted(post) }
                                )
                            }
                        }
                    }
                }

                // 5: Daily Hadith
                4 -> {
                    if (hadiths.isEmpty()) {
                        item(key = "hadith_empty") { Text("لا توجد أحاديث مضافة بعد — يمكن للمشرفين إضافتها من لوحة التحكم.") }
                    }
                    items(hadiths, key = { "hadith_${it.id}" }) { post ->
                        SacredTextCard(
                            badge = post.title,
                            arabicText = post.content,
                            footnote = post.secondaryText
                        )
                        Spacer(Modifier.height(8.dp))
                        ShareAndCopyRow(
                            shareTitle = post.title,
                            shareBody = "${post.title}\n${post.content}\n(${post.secondaryText})\n— الصحبة الصالحة",
                            onCopied = { vm.showToast("تم نسخ الحديث الشريف") },
                            primaryLabel = if (post.isCompleted) "قرأت الحديث ✓" else "تمت القراءة (+10 ن)",
                            primaryIcon = Icons.Rounded.Check,
                            onPrimary = { vm.toggleDailyPostCompleted(post) },
                            onListen = { vm.speakDhikr("${post.content} ، ${post.secondaryText}") }
                        )
                    }
                }

                // 6: Monday & Thursday Fasting Reminder
                5 -> {
                    val cal = Calendar.getInstance()
                    val dow = cal.get(Calendar.DAY_OF_WEEK)
                    val isMonOrThu = dow == Calendar.MONDAY || dow == Calendar.THURSDAY
                    val daysToMon = ((Calendar.MONDAY - dow + 7) % 7).let { if (it == 0) 7 else it }
                    val daysToThu = ((Calendar.THURSDAY - dow + 7) % 7).let { if (it == 0) 7 else it }
                    val nextLabel = if (daysToMon < daysToThu) "الإثنين القادم (بعد $daysToMon يوم)" else "الخميس القادم (بعد $daysToThu يوم)"

                    item(key = "fasting_card") {
                        SacredTextCard(
                            badge = if (isMonOrThu) "اليوم يوم صيام سنة 🌙" else "الصيام القادم: $nextLabel",
                            arabicText = "«تُعْرَضُ الْأَعْمَالُ يَوْمَ الِاثْنَيْنِ وَالْخَمِيسِ، فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ»",
                            footnote = "رواه الترمذي • لا تنسَ تجديد النية وتناول السحور ولو بجرعة ماء."
                        )
                    }
                    item(key = "fasting_actions") {
                        ShareAndCopyRow(
                            shareTitle = "تذكير صيام الإثنين والخميس",
                            shareBody = "تذكير محبة في الله 🤍\nغداً صيام سنة ($nextLabel)، لا تنسَ النية والسحور وتذكير من تحب!",
                            onCopied = { vm.showToast("تم نسخ تذكير الصيام") },
                            primaryLabel = "تفعيل إشعار السحور والنية",
                            primaryIcon = Icons.Rounded.AlarmAdd,
                            onPrimary = { vm.scheduleMonThuFastingReminder() }
                        )
                    }
                }

                // 7: Friday Salawat Reminder + Counter
                6 -> {
                    item(key = "friday_salawat_card") {
                        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ", fontFamily = AmiriFontFamily, fontSize = 23.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary)
                                Box(
                                    modifier = Modifier
                                        .size(164.dp)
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
                                        Text("${prefs.fridaySalawatCount}", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                        Text("اضغط للصلاة على النبي", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFCE6B5))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { vm.resetFridaySalawat() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("تصفير") }
                                    Button(onClick = { vm.scheduleFridaySalawatReminder() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("تذكير الجمعة")
                                    }
                                }
                                Text("سنن الجمعة: قراءة سورة الكهف • الغسل والتطيب • التبكير للمسجد • الدعاء في آخر ساعة.", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // 8: Names of Allah
                7 -> {
                    items(allahNames, key = { "name_${it.id}" }) { post ->
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                            Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag("من أسماء الله الحسنى", icon = Icons.Rounded.Flare)
                                Text(post.title, fontFamily = ArefRuqaaFontFamily, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text(post.content, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                                if (post.secondaryText.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f), modifier = Modifier.fillMaxWidth()) {
                                        Text(post.secondaryText, fontFamily = AmiriFontFamily, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp))
                                    }
                                }
                                ShareAndCopyRow(
                                    shareTitle = "اسم الله: ${post.title}",
                                    shareBody = "من أسماء الله الحسنى: ${post.title}\n${post.content}\n${post.secondaryText}\n— الصحبة الصالحة",
                                    onCopied = { vm.showToast("تم نسخ الاسم والدعاء") }
                                )
                            }
                        }
                    }
                }

                // 9: 2 Daily Religious Questions
                8 -> {
                    if (religionQs.isEmpty()) {
                        item(key = "relq_empty") { Text("لا توجد أسئلة دينية حالياً — يضيفها المشرف من لوحة التحكم.") }
                    }
                    items(religionQs, key = { "relq_${it.id}" }) { q ->
                        DailyQuestionCard(
                            post = q,
                            onSelectOption = { idx -> vm.answerDailyPost(q, idx) },
                            onShare = {
                                ShareHelper.shareText(context, q.title, "${q.content}\n\nاختبر معلوماتك في تطبيق الصحبة الصالحة!")
                            }
                        )
                    }
                }

                // 10: General Knowledge Question
                9 -> {
                    if (generalQs.isEmpty()) {
                        item(key = "genq_empty") { Text("لا توجد أسئلة معلومات عامة حالياً.") }
                    }
                    items(generalQs, key = { "genq_${it.id}" }) { q ->
                        DailyQuestionCard(
                            post = q,
                            onSelectOption = { idx -> vm.answerDailyPost(q, idx) },
                            onShare = {
                                ShareHelper.shareText(context, q.title, "${q.content}\n\nتحدّ أصدقاءك في تطبيق الصحبة الصالحة!")
                            }
                        )
                    }
                }

                // 11: 3x Daily Adhkar Reminder
                10 -> {
                    item(key = "dhikr3x_sched") {
                        Button(
                            onClick = { vm.scheduleThreeTimesDhikrReminders() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("تفعيل تذكير الذكر ٣ مرات يومياً (صباح • ظهر • مساء)")
                        }
                    }
                    items(dhikr3xItems, key = { "d3x_${it.id}" }) { post ->
                        val done = post.tapCount >= post.targetCount
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = if (done) MosqueEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !done) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                vm.tapDhikr3x(post)
                            }
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    PillTag(post.title, icon = Icons.Rounded.Repeat)
                                    Text("${post.tapCount} / ${post.targetCount}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = if (done) MosqueEmerald else MaterialTheme.colorScheme.primary)
                                }
                                Text(post.content, fontFamily = AmiriFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                if (post.secondaryText.isNotBlank()) {
                                    Text(post.secondaryText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                LinearProgressIndicator(
                                    progress = { (post.tapCount.toFloat() / post.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                                )
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (done) "تقبل الله ✓" else "اضغط على البطاقة للعدّ", style = MaterialTheme.typography.labelSmall, color = if (done) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                                    TextButton(onClick = { vm.resetDhikr3x(post) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("إعادة") }
                                }
                            }
                        }
                    }
                }

                // 12: Unified "بنصحيهم ومين عايز يصحى" (Global live list + signup form — Fajr ONLY, one-time per day)
                11 -> {
                    val wakeMsg = configMap["fajr_wakeup_msg"] ?: "صباح الخير والنور يا صحبة الخير 🤍 يلا نتوضأ ونلحق صلاة الفجر!"
                    val todayDate = com.example.data.cloud.CloudConstants.todayDateKey()
                    item(key = "fajr_window_banner") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isFajrOpen) MosqueEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (isFajrOpen) Icons.Rounded.AlarmOn else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isFajrOpen) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isFajrOpen) "نداء الإيقاظ مفتوح الآن (وقت الفجر)" else "«صحّيه / أنت صاحي» متاح وقت الفجر فقط",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isFajrOpen) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        "$fajrWindowText • مرة واحدة لكل شخص في الفجر",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isFajrOpen) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                    item(key = "wakeup_signup_form") {
                        val isFemale = prefs.gender == "female"
                        var personName by remember {
                            mutableStateOf(
                                if (isFemale) ""
                                else if (prefs.userName == "المستخدم الصالح") ""
                                else prefs.userName
                            )
                        }
                        var mins by remember { mutableIntStateOf(30) }
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "عايزنا نصحّيك لصلاة الفجر؟",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "سجّل طلبك هنا ليظهر فوراً لكل مستخدمي التطبيق في القائمة بالأسفل مع إشعار فوري لهم 🤍",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isFemale) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MosqueEmerald.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "سيُرسل الطلب لجميع الصحبة بأول ٤ أرقام من رقمك فقط دون إظهار اسمك نهائياً 🤍",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MosqueEmerald,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = personName,
                                        onValueChange = { personName = it },
                                        label = { Text("اكتب اسمك") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("fajr_signup_name_input")
                                    )
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(10, 15, 20, 30, 45, 60), key = { "wmin_$it" }) { m ->
                                        FilterChip(
                                            selected = mins == m,
                                            onClick = { mins = m },
                                            label = { Text("قبل $m د") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        vm.addFajrWakeupRequest(personName, mins)
                                        cloudVm?.postFajrWakeupGlobal(
                                            message = "محتاج صحبة الخير تصحيني قبل أذان الفجر بـ $mins دقيقة 🤍",
                                            status = "waiting"
                                        )
                                        personName = ""
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("fajr_signup_submit_button")
                                ) {
                                    Icon(Icons.Rounded.AlarmAdd, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("سجّلني وأبلغ الجميع فوراً")
                                }
                            }
                        }
                    }
                    if (globalWakeups.isNotEmpty()) {
                        item(key = "global_wake_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "مين عايز يصحى وبنصحيهم (${globalWakeups.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                PillTag("مباشر للجميع", containerColor = MosqueEmerald, contentColor = Color.White)
                            }
                        }
                        items(globalWakeups, key = { "gwake_${it.id}" }) { entry ->
                            val isMine = entry.userId == myUid
                            val alreadyAwake = entry.status == "prayed" ||
                                entry.message.contains("خلاص صحي") ||
                                sentWakeupPings.any {
                                    it.receiverUid == entry.userId && it.dateKey == todayDate &&
                                        it.status in listOf("awake", "prayed")
                                }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = when {
                                    alreadyAwake -> MosqueEmerald.copy(alpha = 0.11f)
                                    isMine -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (alreadyAwake) MosqueEmerald.copy(alpha = 0.18f)
                                                else Color(0xFF8A4B0E).copy(alpha = 0.14f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (alreadyAwake) Icons.Rounded.CheckCircle else Icons.Rounded.AlarmOn,
                                            contentDescription = if (alreadyAwake) "خلاص صحي" else "ينتظر الإيقاظ",
                                            tint = if (alreadyAwake) MosqueEmerald else Color(0xFF8A4B0E)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                        if (entry.governorate.isNotBlank()) {
                                            Text(entry.governorate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text(
                                            if (alreadyAwake) "خلاص صحي ✓"
                                            else entry.message.ifBlank { "محتاج صحبة الخير تصحيني لصلاة الفجر 🤍" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (alreadyAwake) FontWeight.Bold else FontWeight.Normal,
                                            color = if (alreadyAwake) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    when {
                                        alreadyAwake && isMine -> Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            PillTag(
                                                text = "خلاص صحي ✓",
                                                containerColor = MosqueEmerald,
                                                contentColor = Color.White
                                            )
                                            IconButton(
                                                onClick = { cloudVm?.deleteFajrWakeup(entry.id) },
                                                modifier = Modifier.testTag("delete_wake_btn_${entry.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف طلبي",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        alreadyAwake -> PillTag(
                                            text = "خلاص صحي ✓",
                                            containerColor = MosqueEmerald,
                                            contentColor = Color.White
                                        )
                                        isMine -> Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            PillTag("طلبك أنت")
                                            IconButton(
                                                onClick = { cloudVm?.deleteFajrWakeup(entry.id) },
                                                modifier = Modifier.testTag("delete_wake_btn_${entry.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "حذف طلبي",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        !isFajrOpen -> OutlinedButton(
                                            onClick = { vm.showToast("يُفتح تلقائياً عند أذان الفجر • $fajrWindowText") },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("الفجر فقط")
                                        }
                                        else -> Button(
                                            onClick = {
                                                cloudVm?.sendUrgentWakeupAlarm(
                                                    receiverUid = entry.userId,
                                                    receiverName = entry.displayName,
                                                    customMessage = "يلا قوم اصحى لصلاة الفجر! ${entry.displayName} طلب نصحّيه ⏰",
                                                    isFajrWindowOpen = isFajrOpen
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A14), contentColor = Color.White),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("wake_member_btn_${entry.id}")
                                        ) {
                                            Icon(Icons.Rounded.AlarmOn, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("صحّيه الآن", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "global_wake_empty") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "لا يوجد طلبات إيقاظ حالياً — سجّل طلبك بالأعلى ليظهر عند جميع المستخدمين فوراً 🤍",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                    if (fajrWakeups.isNotEmpty() && globalWakeups.isEmpty()) {
                        items(fajrWakeups, key = { "nudge_local_${it.id}" }) { entry ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.personName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("محلي • قبل الفجر بـ ${entry.minutesBefore} د", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { vm.sendFajrWakeupNudge(entry) },
                                        enabled = isFajrOpen,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isFajrOpen) "صحّيه" else "الفجر فقط")
                                    }
                                }
                            }
                        }
                    }
                    item(key = "wakeup_share_card") {
                        SacredTextCard(
                            badge = "رسالة إيقاظ الفجر الجاهزة",
                            arabicText = wakeMsg,
                            footnote = "يُطفأ المنبه بزر خفض الصوت (من داخل أو خارج التطبيق) أو «صحيت خلاص»، وعندها يظهر بجانب اسمه ✓ خلاص صحي ولا يصله تنبيه آخر."
                        )
                    }
                    item(key = "wakeup_share_btns") {
                        ShareAndCopyRow(
                            shareTitle = "نداء إيقاظ الفجر",
                            shareBody = wakeMsg,
                            onCopied = { vm.showToast("تم نسخ رسالة إيقاظ الفجر") }
                        )
                    }
                }
            }
        }
    }
}
