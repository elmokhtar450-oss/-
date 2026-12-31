package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.QuranCatalog
import com.example.data.local.QuranOfflineStore
import com.example.data.local.SeedData
import com.example.data.model.AyahItem
import com.example.data.model.SurahMeta
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.AnimatedFeatureImageCard
import com.example.ui.components.PillTag
import com.example.ui.components.ProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.util.AudioHelper
import com.example.util.AudioPlaybackState
import com.example.util.ShareHelper

@Composable
fun QuranScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier,
    cloudVm: CloudSyncViewModel? = null
) {
    val prefs by vm.prefs.collectAsState()
    val bookmark by vm.bookmark.collectAsState()
    val memorized by vm.memorizedVerses.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val requestedTarget by vm.requestedQuranTarget.collectAsState()
    val activeKhatmahReading by (cloudVm?.activeKhatmahReading?.collectAsState() ?: remember { mutableStateOf(null) })
    val activeCustomWird by vm.activeCustomWirdMode.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var openedSurah by remember { mutableStateOf<SurahMeta?>(null) }
    var initialAyahNumber by remember { mutableIntStateOf(1) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showKhatmahDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = openedSurah != null) {
        initialAyahNumber = 1
        vm.clearActiveCustomWirdMode()
        openedSurah = null
    }

    LaunchedEffect(requestedTarget) {
        requestedTarget?.let { (surahNum, ayahNum) ->
            val target = QuranCatalog.allSurahs.firstOrNull { it.number == surahNum }
            if (target != null) {
                initialAyahNumber = ayahNum
                openedSurah = target
            }
            vm.consumeRequestedQuranTarget()
        }
    }

    val selectedReciter = remember(prefs.selectedReciterId) {
        SeedData.reciters.firstOrNull { it.id == prefs.selectedReciterId } ?: SeedData.reciters.first()
    }
    val memorizedSet = remember(memorized) {
        memorized.map { it.surahNumber to it.ayahNumber }.toSet()
    }
    val filteredSurahs = remember(searchQuery) {
        QuranCatalog.allSurahs.filter { s ->
            searchQuery.isBlank() ||
                s.nameAr.contains(searchQuery.trim()) ||
                s.number.toString() == searchQuery.trim()
        }
    }

    val khatmahPct = (prefs.khatmahPagesRead / 604f).coerceIn(0f, 1f)
    val dailyPagesGoal = (604f / prefs.khatmahTargetDays.coerceAtLeast(1)).toInt().coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Ornamental Quran Header Banner with Offline Full Mushaf Badge
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                ) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_quran_banner,
                        contentDescription = "زخرفة القرآن الكريم",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE0042820), Color(0xAC06392E), Color(0xD204241D))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PillTag(
                                text = "المصحف الكامل ١١٤ سورة • بدون إنترنت",
                                icon = Icons.Rounded.CloudDone,
                                containerColor = Color(0xCC135C47),
                                contentColor = Color(0xFFFCE6B5)
                            )
                            Text(
                                "القرآن الكريم",
                                fontFamily = ArefRuqaaFontFamily,
                                fontSize = 32.sp,
                                color = Color(0xFFFCE6B5),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "الختمة: ${prefs.khatmahPagesRead} من ٦٠٤ صفحة • يومياً $dailyPagesGoal صفحة",
                                fontFamily = TajawalFontFamily,
                                fontSize = 13.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.addKhatmahPages(2) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE7BE6A),
                                        contentColor = Color(0xFF2B1C00)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp).testTag("add_wird_button")
                                ) {
                                    Text("+ صفحتان", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = { showKhatmahDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Text("تعديل الخطة", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        ProgressRing(
                            progress = khatmahPct,
                            size = 86.dp,
                            strokeWidth = 8.dp,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            indicatorColor = Color(0xFFE7BE6A)
                        ) {
                            Text(
                                "${(khatmahPct * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Illustrated Animated Quick Tabs for Quran Features
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnimatedFeatureImageCard(
                        title = "آخر موضع قراءة",
                        subtitle = "سورة ${bookmark?.surahName ?: "الفاتحة"} • آية ${bookmark?.ayahNumber ?: 1}",
                        imageRes = R.drawable.img_daily_card_bg,
                        icon = Icons.Rounded.Bookmark,
                        accentColor = Color(0xFF7D5915),
                        onClick = {
                            val target = QuranCatalog.allSurahs.firstOrNull { it.number == (bookmark?.surahNumber ?: 1) }
                                ?: QuranCatalog.allSurahs.first()
                            initialAyahNumber = (bookmark?.ayahNumber ?: 1).coerceAtLeast(1)
                            openedSurah = target
                        },
                        modifier = Modifier.weight(1f).testTag("quran_bookmark_card")
                    )
                    AnimatedFeatureImageCard(
                        title = "القارئ المختار",
                        subtitle = selectedReciter.nameAr,
                        imageRes = R.drawable.img_prayer_hero,
                        icon = Icons.Rounded.RecordVoiceOver,
                        accentColor = Color(0xFF0A4E3E),
                        onClick = { showReciterDialog = true },
                        modifier = Modifier.weight(1f).testTag("select_reciter_button")
                    )
                }
            }
        }

        // Illustrated Surahs Index Banner
        item(key = "quran_index_banner") {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_prayer_times_card,
                        contentDescription = "فهرس سور القرآن الكريم",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xDC052E24), Color(0x9E0B4B3B))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "فهرس السور الكامل",
                                fontFamily = ArefRuqaaFontFamily,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFCE6B5)
                            )
                            Text(
                                "١١٤ سورة • قراءة بدون إنترنت واستماع وتفسير",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        PillTag(
                            text = "${filteredSurahs.size} سورة",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            containerColor = Color(0xFFE7BE6A),
                            contentColor = Color(0xFF2B1C00)
                        )
                    }
                }
            }
        }

        // Search & Filter
        item(key = "quran_search_header") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث بالاسم أو الرقم") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("quran_search_input")
            )
        }

        // Surahs List — ALL 114 Surahs readable offline & streamable!
        items(filteredSurahs, key = { it.number }) { surah ->
            val playingKey = "quran_${selectedReciter.id}_${surah.number.toString().padStart(3, '0')}"
            val isThisPlaying = audioState.activeKey == playingKey && (audioState.isPlaying || audioState.isPreparing)
            val hasCuratedTafsir = QuranCatalog.surahTexts.containsKey(surah.number)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { openedSurah = surah }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${surah.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "سورة ${surah.nameAr}",
                                fontFamily = AmiriFontFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PillTag(
                                text = if (hasCuratedTafsir) "قراءة + تفسير" else "بدون نت",
                                containerColor = if (hasCuratedTafsir) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                contentColor = if (hasCuratedTafsir) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            "${surah.revelationType} • ${surah.ayahCount} آية • الجزء ${surah.juzStart}",
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { vm.toggleRecitation(selectedReciter, surah) },
                        modifier = Modifier.testTag("play_surah_${surah.number}")
                    ) {
                        Icon(
                            when {
                                isThisPlaying && audioState.isPreparing -> Icons.Rounded.HourglassTop
                                isThisPlaying -> Icons.Rounded.PauseCircle
                                else -> Icons.Rounded.PlayCircle
                            },
                            contentDescription = "استماع للسورة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }
    }

    // Complete Offline Surah Reader Dialog (ALL 114 Surahs / 6,236 Ayahs)
    openedSurah?.let { surah ->
        SurahReaderDialog(
            surah = surah,
            initialAyah = initialAyahNumber,
            activeKhatmah = activeKhatmahReading,
            customWirdPages = if (activeCustomWird) prefs.wirdPagesCount else null,
            onCompleteCustomWird = {
                vm.completeTodayCustomWird()
                openedSurah = null
            },
            onCompleteKhatmahJuz = { round, juz ->
                cloudVm?.completeActiveKhatmahJuz(
                    roundNumber = round,
                    juzNumber = juz,
                    onXpAwarded = { xp -> vm.awardBonusXp(xp) },
                    onDone = { openedSurah = null }
                )
            },
            reciterName = selectedReciter.nameAr,
            audioState = audioState,
            playingKey = "quran_${selectedReciter.id}_${surah.number.toString().padStart(3, '0')}",
            memorizedSet = memorizedSet,
            onToggleMemorized = { ayahNum, isMem -> vm.toggleMemorizedVerse(surah.number, ayahNum, isMem) },
            onBookmark = { ayahNum -> vm.saveBookmark(surah.number, surah.nameAr, ayahNum) },
            onPlayAudio = { vm.toggleRecitation(selectedReciter, surah) },
            onSeekAudio = { ms -> vm.audio.seekTo(ms) },
            onDismiss = {
                initialAyahNumber = 1
                vm.clearActiveCustomWirdMode()
                openedSurah = null
            }
        )
    }

    if (showReciterDialog) {
        AlertDialog(
            onDismissRequest = { showReciterDialog = false },
            title = {
                Text(
                    "اختيار القارئ (${SeedData.reciters.size} قارئاً)",
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SeedData.reciters, key = { "reciter_${it.id}" }) { r ->
                        val selected = r.id == prefs.selectedReciterId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    vm.setReciter(r.id)
                                    showReciterDialog = false
                                }
                                .testTag("reciter_item_${r.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (selected) "محدد" else "غير محدد",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        r.nameAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        r.styleAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showReciterDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showKhatmahDialog) {
        var target by remember { mutableIntStateOf(prefs.khatmahTargetDays) }
        AlertDialog(
            onDismissRequest = { showKhatmahDialog = false },
            title = { Text("مدة الختمة المستهدفة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("اختر عدد الأيام لإتمام قراءة القرآن الكريم كاملاً (٦٠٤ صفحة):")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 90).forEach { days ->
                            FilterChip(
                                selected = target == days,
                                onClick = { target = days },
                                label = { Text("$days ي") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(
                        "الورد اليومي: ${(604f / target).toInt()} صفحة تقريباً",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.setKhatmahTargetDays(target)
                    showKhatmahDialog = false
                }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showKhatmahDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahReaderDialog(
    surah: SurahMeta,
    initialAyah: Int = 1,
    activeKhatmah: Pair<Int, Int>? = null,
    customWirdPages: Int? = null,
    onCompleteCustomWird: () -> Unit = {},
    onCompleteKhatmahJuz: (round: Int, juz: Int) -> Unit = { _, _ -> },
    reciterName: String,
    audioState: AudioPlaybackState,
    playingKey: String,
    memorizedSet: Set<Pair<Int, Int>>,
    onToggleMemorized: (Int, Boolean) -> Unit,
    onBookmark: (Int) -> Unit,
    onPlayAudio: () -> Unit,
    onSeekAudio: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showTafsir by remember { mutableStateOf(true) }
    var ayahSearch by remember { mutableStateOf("") }
    var ayahs by remember(surah.number) { mutableStateOf<List<AyahItem>>(emptyList()) }
    var tafsirMap by remember(surah.number) { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var loadingTafsir by remember(surah.number) { mutableStateOf(false) }
    var loading by remember(surah.number) { mutableStateOf(true) }
    val readerListState = rememberLazyListState()

    LaunchedEffect(surah.number) {
        loading = true
        val loaded = QuranOfflineStore.loadSurahAyahs(context, surah.number)
        ayahs = loaded
        loading = false
        if (initialAyah > 1) {
            val targetIdx = loaded.indexOfFirst { it.numberInSurah == initialAyah }
            if (targetIdx >= 0) {
                readerListState.scrollToItem((targetIdx + 1).coerceAtLeast(0))
            }
        }
        // Load & permanently cache authentic full-Quran Tafsir (التفسير الميسر)
        loadingTafsir = true
        tafsirMap = QuranOfflineStore.loadSurahTafsir(context, surah.number)
        loadingTafsir = false
    }

    val filteredAyahs = remember(ayahs, ayahSearch) {
        val q = ayahSearch.trim()
        if (q.isEmpty()) ayahs
        else ayahs.filter { it.numberInSurah.toString() == q || it.text.contains(q) }
    }
    val isThisPlaying = audioState.activeKey == playingKey && audioState.isPlaying
    val isThisPreparing = audioState.activeKey == playingKey && audioState.isPreparing

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                "سورة ${surah.nameAr}",
                                fontFamily = ArefRuqaaFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${surah.revelationType} • ${surah.ayahCount} آية • بدون إنترنت",
                                fontFamily = TajawalFontFamily,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                        }
                    },
                    actions = {
                        IconButton(onClick = { showTafsir = !showTafsir }) {
                            Icon(
                                if (showTafsir) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "إظهار أو إخفاء التفسير"
                            )
                        }
                        IconButton(onClick = onPlayAudio) {
                            Icon(
                                when {
                                    isThisPreparing -> Icons.Rounded.HourglassTop
                                    isThisPlaying -> Icons.Rounded.PauseCircle
                                    else -> Icons.Rounded.PlayCircle
                                },
                                contentDescription = "تشغيل التلاوة بصوت $reciterName",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            if (loading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator()
                        Text("جارٍ فتح سورة ${surah.nameAr} من المصحف المحلي...", fontFamily = TajawalFontFamily)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    val isAudioActiveHere = audioState.activeKey == playingKey &&
                        (audioState.isPlaying || audioState.isPaused || audioState.isPreparing)
                    if (isAudioActiveHere) {
                        var isDragging by remember(playingKey) { mutableStateOf(false) }
                        var dragFrac by remember(playingKey) { mutableFloatStateOf(0f) }
                        val liveFrac = if (audioState.durationMs > 0) {
                            (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        val showFrac = if (isDragging) dragFrac else liveFrac
                        val showMs = if (isDragging) (dragFrac * audioState.durationMs).toInt() else audioState.positionMs
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                                if (audioState.isPreparing) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                                } else if (audioState.durationMs > 0) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                AudioHelper.formatTimeMs(showMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Slider(
                                                value = showFrac,
                                                onValueChange = { f ->
                                                    isDragging = true
                                                    dragFrac = f.coerceIn(0f, 1f)
                                                },
                                                onValueChangeFinished = {
                                                    onSeekAudio((dragFrac * audioState.durationMs).toInt())
                                                    isDragging = false
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("surah_reader_seek_slider")
                                            )
                                            Text(
                                                AudioHelper.formatTimeMs(audioState.durationMs),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (isDragging) {
                                        "جارٍ التنقل إلى ${AudioHelper.formatTimeMs(showMs)}"
                                    } else {
                                        "بصوت $reciterName • اسحب الشريط لأي جزء في السورة"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (activeKhatmah != null) {
                        val (roundNum, juzNum) = activeKhatmah
                        Surface(
                            color = MosqueEmerald,
                            contentColor = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "ختمة رقم $roundNum • الجزء $juzNum",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFCE6B5)
                                    )
                                    Text(
                                        "اضغط عند الانتهاء من قراءة الجزء لإتمامه نهائياً",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Button(
                                    onClick = { onCompleteKhatmahJuz(roundNum, juzNum) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE7BE6A),
                                        contentColor = Color(0xFF2B1C00)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("complete_khatmah_juz_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("خلّصت الجزء", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    } else if (customWirdPages != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "وردك اليومي • سورة ${surah.nameAr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFCE6B5)
                                    )
                                    Text(
                                        "المطلوب اليوم: $customWirdPages صفحة — اضغط عند الانتهاء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                                Button(
                                    onClick = onCompleteCustomWird,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE7BE6A),
                                        contentColor = Color(0xFF2B1C00)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("complete_custom_wird_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("أتممت وردي", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    if (showTafsir && loadingTafsir) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp))
                    }
                    LazyColumn(
                        state = readerListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    // Decorative Header Card with Basmalah
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
                                SohbaDrawableImage(
                                    resId = R.drawable.img_quran_banner,
                                    contentDescription = "",
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xD6052D23))
                                )
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(14.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (surah.number != 9) {
                                        Text(
                                            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 26.sp,
                                            color = Color(0xFFFCE6B5),
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Text(
                                            "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 22.sp,
                                            color = Color(0xFFFCE6B5),
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "استماع بصوت الشيخ $reciterName • محفوظة كاملة أوفلاين",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    // Search inside Surah (especially helpful for long Surahs)
                    if (ayahs.size > 15) {
                        item {
                            OutlinedTextField(
                                value = ayahSearch,
                                onValueChange = { ayahSearch = it },
                                placeholder = { Text("ابحث برقم الآية أو كلمة داخل السورة") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (ayahSearch.isNotEmpty()) {
                                        IconButton(onClick = { ayahSearch = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    items(filteredAyahs, key = { it.numberInSurah }) { ayah ->
                        val isMem = (surah.number to ayah.numberInSurah) in memorizedSet
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isMem) MosqueEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isMem) Modifier.border(1.5.dp, MosqueEmerald.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                    else Modifier
                                )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                if (ayah.juz > 0 || ayah.page > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PillTag(
                                            text = "آية ${ayah.numberInSurah}",
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "جزء ${ayah.juz} • ص ${ayah.page}",
                                            fontFamily = TajawalFontFamily,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    text = "${ayah.text} ﴿${ayah.numberInSurah}﴾",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 25.sp,
                                    lineHeight = 48.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val mergedTafsir = ayah.tafsir.ifBlank { tafsirMap[ayah.numberInSurah].orEmpty() }
                                AnimatedVisibility(visible = showTafsir && (mergedTafsir.isNotBlank() || ayah.reflection.isNotBlank())) {
                                    Column {
                                        Spacer(Modifier.height(10.dp))
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Spacer(Modifier.height(8.dp))
                                        if (mergedTafsir.isNotBlank()) {
                                            Text(
                                                "التفسير الميسر: $mergedTafsir",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 22.sp
                                            )
                                        }
                                        if (ayah.reflection.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "تأمل: ${ayah.reflection}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onToggleMemorized(ayah.numberInSurah, isMem) }) {
                                        Icon(
                                            if (isMem) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = "تحديد كآية محفوظة",
                                            tint = if (isMem) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onBookmark(ayah.numberInSurah) }) {
                                        Icon(
                                            Icons.Rounded.BookmarkAdd,
                                            contentDescription = "حفظ العلامة المرجعية",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(onClick = {
                                        ShareHelper.shareText(
                                            context,
                                            "سورة ${surah.nameAr}",
                                            "﴿${ayah.text}﴾\n(سورة ${surah.nameAr} - آية ${ayah.numberInSurah})" +
                                                if (ayah.reflection.isNotBlank()) "\n${ayah.reflection}" else ""
                                        )
                                    }) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "مشاركة الآية",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
