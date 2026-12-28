package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.*
import com.example.data.model.*
import com.example.ui.MainTab
import com.example.ui.SohbaViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.PrayerTimesCalculator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayersScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val schedule by vm.schedule.collectAsState()
    val todayLogs by vm.todayPrayers.collectAsState()
    val history by vm.prayerHistory.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val dailyTasks by vm.dailyTasks.collectAsState()
    val challengeDays by vm.challengeDays.collectAsState()
    val configMap by vm.configMap.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()
    val refreshTick by vm.refreshTick.collectAsState()
    val todayDateKey by vm.todayDateKey.collectAsState()
    val tick by vm.tick.collectAsState()
    val isAdhanCached by vm.isAdhanCached.collectAsState()
    val isCachingAdhan by vm.isCachingAdhan.collectAsState()

    val appTitle = configMap["app_title"] ?: "الصحبة الصالحة"
    val tasksTitle = configMap["tasks_title"] ?: "مهام الصحبة اليومية"
    val dailyAyahText = configMap["daily_ayah_text"] ?: SeedData.dailyInspirations.first().text
    val dailyAyahSource = configMap["daily_ayah_source"] ?: SeedData.dailyInspirations.first().source

    val hijri = remember(todayDateKey, refreshTick) { PrayerTimesCalculator.getHijriDate() }
    val dailyBundle = remember(todayDateKey, refreshTick) {
        DailyContentBank.todayBundle(Calendar.getInstance(), offset = 0)
    }
    val nowMin = remember(tick) {
        val c = Calendar.getInstance()
        c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }
    val todayInspiration = remember(dailyAyahText, dailyAyahSource, dailyBundle, configMap) {
        if (configMap["daily_ayah_text"].isNullOrBlank()) {
            DailyInspiration(1, "آية اليوم", dailyBundle.verse.textAr, dailyBundle.verse.sourceAr)
        } else {
            DailyInspiration(1, "آية اليوم", dailyAyahText, dailyAyahSource)
        }
    }
    var showDailyCard by remember { mutableStateOf(false) }
    var showCertificate by remember { mutableStateOf(false) }
    var showMuadhinSheet by remember { mutableStateOf(false) }
    var selectedPrayerForStatus by remember { mutableStateOf<PrayerType?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.scheduleNextPrayerNotification()
        else vm.showToast("يمكنك تفعيل الإشعارات لاحقاً من إعدادات الهاتف")
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) vm.detectLastKnownLocation(context)
        else vm.showToast("يمكنك اختيار مدينتك يدوياً من الإعدادات")
    }

    val statusMap = remember(todayLogs) {
        todayLogs.associate { it.prayerKey to PrayerStatus.fromKey(it.statusKey) }
    }
    val completedToday = remember(statusMap) {
        PrayerType.entries.filter { it.isTrackable }.count {
            val s = statusMap[it.key]
            s == PrayerStatus.ON_TIME || s == PrayerStatus.IN_MOSQUE
        }
    }
    val challengeDoneCount = challengeDays.count { it.completed }
    val level = computeLevel(prefs.totalXp)
    val muadhin = SeedData.muadhins.firstOrNull { it.id == prefs.selectedMuadhinId } ?: SeedData.muadhins.first()

    val listState = rememberLazyListState()
    val pullUpToRefreshConnection = remember(isRefreshing) {
        var bottomOverscroll = 0f
        var triggered = false
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && !listState.canScrollForward && available.y < 0f && !isRefreshing) {
                    bottomOverscroll += -available.y
                    if (bottomOverscroll >= 140f && !triggered) {
                        triggered = true
                        bottomOverscroll = 0f
                        vm.refreshAppData()
                    }
                } else if (available.y >= 0f) {
                    bottomOverscroll = 0f
                    triggered = false
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                bottomOverscroll = 0f
                triggered = false
                return Velocity.Zero
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { vm.refreshAppData() },
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(pullUpToRefreshConnection),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // Greeting & Location Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "السلام عليكم، ${prefs.userName}",
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "${hijri.formattedAr} • $appTitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = { vm.refreshAppData() },
                    modifier = Modifier.testTag("home_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "تحديث التطبيق والمحتوى")
                }
                Spacer(Modifier.width(4.dp))
                FilledTonalIconButton(
                    onClick = {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) vm.detectLastKnownLocation(context)
                        else locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    },
                    modifier = Modifier.testTag("gps_location_button")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "تحديد الموقع تلقائياً")
                }
                Spacer(Modifier.width(4.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp), tint = StreakGold)
                        Text("${prefs.streakDays}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Hero Banner: Next Prayer & Live Countdown
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(216.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_prayer_hero,
                        contentDescription = "مشهد الفجر فوق المآذن",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xBB06362B), Color(0x88062E25), Color(0xDD04241C))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(
                                text = vm.currentLocationLabel(),
                                icon = Icons.Rounded.LocationOn,
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            )
                            PillTag(
                                text = "${level.titleAr} • ${prefs.totalXp} نقطة",
                                icon = Icons.Rounded.Stars,
                                containerColor = Color(0xCC563C0A),
                                contentColor = Color(0xFFFCE6B5)
                            )
                        }
                        Column {
                            Text("الصلاة القادمة", style = MaterialTheme.typography.labelLarge, color = Color(0xFFF6E6C3))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = schedule.nextPrayer.labelAr,
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 42.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = PrayerTimesCalculator.formatMinutes12h(schedule.timesMinutes.getValue(schedule.nextPrayer)),
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 20.sp,
                                        color = Color(0xFFFCE6B5),
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "متبقي ${PrayerTimesCalculator.formatCountdown(schedule.secondsUntilNext)}",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("أتممت $completedToday من ٥ صلوات اليوم", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                            if (hijri.fastingBadge != null) {
                                PillTag(
                                    text = hijri.fastingBadge,
                                    icon = Icons.Rounded.NightsStay,
                                    containerColor = Color(0xFFD99B26),
                                    contentColor = Color(0xFF2B1C00)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Illustrated Feature Tabs Grid (صور + حركة عند الضغط)
        item {
            SectionHeader(title = "أقسام الصحبة الصالحة", subtitle = "اختر القسم للانتقال السريع")
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnimatedFeatureImageCard(
                        title = "القرآن الكريم",
                        subtitle = "مصحف • تفسير • صوت",
                        imageRes = R.drawable.img_quran_banner,
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        accentColor = Color(0xFF0B5D4B),
                        onClick = { vm.selectTab(MainTab.QURAN) },
                        modifier = Modifier.weight(1f).testTag("feature_card_quran")
                    )
                    AnimatedFeatureImageCard(
                        title = "الأذكار والسبحة",
                        subtitle = "عداد • صوت • اهتزاز",
                        imageRes = R.drawable.img_adhkar_tasbih,
                        icon = Icons.Rounded.Spa,
                        accentColor = Color(0xFF8A6218),
                        onClick = { vm.openAdhkarWithMode(1) },
                        modifier = Modifier.weight(1f).testTag("feature_card_adhkar")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AnimatedFeatureImageCard(
                        title = "السبحة الذكية",
                        subtitle = "الإجمالي: ${prefs.tasbihLifetimeCount}",
                        imageRes = R.drawable.img_daily_card_bg,
                        icon = Icons.Rounded.TouchApp,
                        accentColor = Color(0xFF1A656E),
                        onClick = { vm.openAdhkarWithMode(2) },
                        modifier = Modifier.weight(1f).testTag("feature_card_tasbih")
                    )
                    AnimatedFeatureImageCard(
                        title = "المسابقات والتحدي",
                        subtitle = "أسئلة وجوائز يومية",
                        imageRes = R.drawable.img_prayer_hero,
                        icon = Icons.Rounded.EmojiEvents,
                        accentColor = Color(0xFF5D3A08),
                        onClick = { vm.openSohbaSection(3) },
                        modifier = Modifier.weight(1f).testTag("feature_card_quizzes")
                    )
                }
            }
        }

        // Illustrated 15-Item Daily Program Horizontal Tabs Strip
        item(key = "home_daily_15_strip") {
            SectionHeader(
                title = "البرنامج اليومي (١٥ تبويب مصوّر)",
                subtitle = "اضغط على أي صورة لفتح التبويب مباشرة",
                actionLabel = "عرض الكل",
                onAction = { vm.openDailyProgramTab(0) }
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(dailyProgramTabs, key = { "hdt_${it.index}" }) { tab ->
                    IllustratedTabCard(
                        item = tab,
                        selected = false,
                        onClick = { vm.openDailyProgramTab(tab.index) }
                    )
                }
            }
        }

        // Quick Tools Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "اتجاه القبلة",
                    subtitle = "بوصلة دقيقة",
                    icon = Icons.Outlined.Explore,
                    onClick = { vm.openQibla() },
                    modifier = Modifier.weight(1f).testTag("open_qibla_button")
                )
                QuickActionTile(
                    title = "تذكير الأذان",
                    subtitle = "قبل ${prefs.preAdhanMinutes} د",
                    icon = Icons.Outlined.NotificationsActive,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            vm.scheduleNextPrayerNotification()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("schedule_adhan_button")
                )
                QuickActionTile(
                    title = "المؤذن",
                    subtitle = muadhin.nameAr.removePrefix("أذان "),
                    icon = Icons.Rounded.VolumeUp,
                    onClick = { showMuadhinSheet = true },
                    modifier = Modifier.weight(1f).testTag("muadhin_selector_button")
                )
            }
        }

        // Adhan Full-Screen Test & Permissions Control Card
        item(key = "adhan_diagnostics_card") {
            val canExactAlarm = remember(context) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
                } else true
            }
            val ignoringBattery = remember(context) {
                context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Mosque, contentDescription = null, tint = MosqueEmerald)
                            Column {
                                Text("الأذان التلقائي بملء الشاشة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text("يظهر فوق القفل وأي تطبيق عند دخول الوقت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAdhanCached) MosqueEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isCachingAdhan -> "جارٍ حفظ صوت المؤذن على الجهاز..."
                                    isAdhanCached -> "✓ صوت المؤذن محفوظ على الجهاز (تشغيل فوري بدون تأخير)"
                                    else -> "الصوت غير محفوظ بعد — اضغط تحميل لضمان تشغيل فوري"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isAdhanCached) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isAdhanCached && !isCachingAdhan) {
                                TextButton(
                                    onClick = { vm.downloadSelectedMuadhinNow() },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("تحميل الآن") }
                            } else if (isCachingAdhan) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { vm.testFullScreenAdhan() },
                            colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("test_fullscreen_adhan_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("اختبر شاشة الأذان", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        if (!canExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("إذن المنبه", maxLines = 1) }
                        }
                    }
                    if (!ignoringBattery) {
                        FilledTonalButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استثناء من موفّر البطارية لضمان الأذان", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "صلِّ على النبي وذكر كل ٣٠ دقيقة",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.halfHourDhikrEnabled,
                            onCheckedChange = { vm.setHalfHourDhikrEnabled(it) }
                        )
                    }
                }
            }
        }

        // Audio status banner when playing adhan preview
        item {
            AnimatedVisibility(visible = audioState.statusNote != null && (audioState.activeKey?.startsWith("adhan_") == true)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(audioState.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(audioState.statusNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        IconButton(onClick = { vm.audio.stop() }) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = "إيقاف الصوت", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Permanent WhatsApp Group Join Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A7F45)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.openWhatsAppGroup(context) }
                    .testTag("whatsapp_banner_home")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("انضم لجروب الصحبة على واتساب", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text("تذكير يومي، ختمة جماعية، وتواصل مع الأصدقاء", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح الرابط", tint = Color.White)
                }
            }
        }

        // Latest Announcement from Admin
        announcements.firstOrNull()?.let { ann ->
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ann.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }

        // Admin-Published Daily Tasks
        if (dailyTasks.isNotEmpty()) {
            item {
                val done = dailyTasks.count { it.completed }
                SectionHeader(
                    title = tasksTitle,
                    subtitle = "أتممت $done من ${dailyTasks.size} • مضافة من إدارة الصحبة"
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dailyTasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (task.completed) MosqueEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = if (task.completed) 0.dp else 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { vm.toggleDailyTask(task) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (task.completed) MosqueEmerald else MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else null
                                    )
                                    if (task.description.isNotBlank()) {
                                        Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                PillTag(
                                    text = "+${task.xpReward} ن",
                                    containerColor = if (task.completed) MosqueEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (task.completed) MosqueEmerald else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Prayer Times & Tracking
        item {
            SectionHeader(
                title = "مواقيت الصلاة وتتبع اليوم",
                subtitle = "متاح تسجيل الصلوات التي أذّن وقتها فقط (جماعة +٢٥ • وقتها +١٥)"
            )
            Spacer(Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    PrayerType.entries.forEachIndexed { idx, prayer ->
                        val isNext = prayer == schedule.nextPrayer
                        val status = statusMap[prayer.key] ?: PrayerStatus.PENDING
                        val prayerMin = schedule.timesMinutes.getValue(prayer)
                        val timeText = PrayerTimesCalculator.formatMinutes12h(prayerMin)
                        val isUnlocked = prayer.isTrackable && nowMin >= prayerMin
                        val isLockedFuture = prayer.isTrackable && !isUnlocked
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
                                .clickable(enabled = prayer.isTrackable) {
                                    if (isUnlocked) {
                                        selectedPrayerForStatus = prayer
                                    } else {
                                        vm.showToast("لا يمكن تسجيل صلاة ${prayer.labelAr} قبل دخول وقتها ($timeText)")
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("prayer_row_${prayer.key}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (prayer) {
                                    PrayerType.FAJR -> Icons.Rounded.WbTwilight
                                    PrayerType.SUNRISE -> Icons.Rounded.WbSunny
                                    PrayerType.DHUHR -> Icons.Rounded.LightMode
                                    PrayerType.ASR -> Icons.Rounded.BrightnessMedium
                                    PrayerType.MAGHRIB -> Icons.Rounded.NightsStay
                                    PrayerType.ISHA -> Icons.Rounded.Bedtime
                                },
                                contentDescription = prayer.labelAr,
                                tint = when {
                                    isNext -> MaterialTheme.colorScheme.primary
                                    isLockedFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    prayer.labelAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        isNext -> MaterialTheme.colorScheme.primary
                                        isLockedFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                                when {
                                    isNext -> Text("الصلاة القادمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    isLockedFuture -> Text("مغلقة حتى يؤذن", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                    prayer.isTrackable -> Text("أذّن وقتها — اضغط للتأكيد", style = MaterialTheme.typography.labelSmall, color = MosqueEmerald)
                                }
                            }
                            Text(
                                timeText,
                                fontFamily = TajawalFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isNext -> MaterialTheme.colorScheme.primary
                                    isLockedFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (prayer.isTrackable) {
                                Spacer(Modifier.width(10.dp))
                                if (isLockedFuture) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Lock, contentDescription = "لم يحن وقتها", modifier = Modifier.size(13.dp))
                                            Text("لم يحن وقتها", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                } else {
                                    StatusChipSmall(status)
                                }
                            }
                        }
                        if (idx < PrayerType.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        // Weekly Adherence Chart (Canvas)
        item {
            WeeklyPrayerChartCard(history = history)
        }

        // 7-Day Challenge Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_quran_banner,
                        contentDescription = "",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xD4063328)))
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تحدي الـ ٧ أيام", fontFamily = ArefRuqaaFontFamily, fontSize = 23.sp, color = Color(0xFFFCE6B5), fontWeight = FontWeight.Bold)
                            Text("صلاة الفجر والذكر • أتممت $challengeDoneCount من ٧", fontFamily = TajawalFontFamily, fontSize = 12.5.sp, color = Color.White)
                        }
                        ProgressRing(progress = challengeDoneCount / 7f, size = 56.dp, strokeWidth = 6.dp, trackColor = Color.White.copy(alpha = 0.25f), indicatorColor = Color(0xFFE7BE6A)) {
                            Text("$challengeDoneCount/7", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
                Column(modifier = Modifier.padding(16.dp)) {
                    challengeDays.take(4).forEach { day ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { vm.toggleChallengeDay(day) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (day.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (day.completed) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(day.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                    if (challengeDoneCount >= 2) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showCertificate = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("عرض ومشاركة شهادة الإنجاز")
                        }
                    }
                }
            }
        }

        // Daily Inspiration Shareable Card + 4-in-1 Rotating Bundle (آية • دعاء • حديث • اسم من أسماء الله الحسنى)
        item(key = "daily_4in1_card") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1) آية اليوم
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDailyCard = true }
                        .testTag("daily_card_preview")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SohbaDrawableImage(
                            resId = R.drawable.img_daily_card_bg,
                            contentDescription = "",
                            modifier = Modifier.matchParentSize()
                        )
                        Box(modifier = Modifier.matchParentSize().background(Color(0xB8F9F4E8)))
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PillTag(text = todayInspiration.typeLabel, icon = Icons.Rounded.AutoAwesome, containerColor = Color(0xFF0A4E3E), contentColor = Color(0xFFFCE6B5))
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة البطاقة", tint = Color(0xFF0A4E3E))
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = todayInspiration.text,
                                fontFamily = AmiriFontFamily,
                                fontSize = 24.sp,
                                lineHeight = 40.sp,
                                color = Color(0xFF103227),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${todayInspiration.source} • تتغير يومياً تلقائياً",
                                fontFamily = TajawalFontFamily,
                                fontSize = 12.5.sp,
                                color = Color(0xFF34564A)
                            )
                        }
                    }
                }

                // 2) دعاء اليوم
                DailySubContentCard(
                    badge = "دعاء اليوم",
                    icon = Icons.Rounded.VolunteerActivism,
                    text = dailyBundle.dua.textAr,
                    source = dailyBundle.dua.sourceAr,
                    accent = Color(0xFF0E6850),
                    onShare = { com.example.util.ShareHelper.shareText(context, "دعاء اليوم", dailyBundle.dua.textAr) }
                )

                // 3) حديث اليوم
                DailySubContentCard(
                    badge = "حديث اليوم",
                    icon = Icons.Rounded.RecordVoiceOver,
                    text = dailyBundle.hadith.textAr,
                    source = dailyBundle.hadith.sourceAr,
                    accent = Color(0xFF8A6218),
                    onShare = { com.example.util.ShareHelper.shareText(context, "حديث اليوم", "${dailyBundle.hadith.textAr}\n(${dailyBundle.hadith.sourceAr})") }
                )

                // 4) اسم من أسماء الله الحسنى وتفسيره
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(
                                text = "اسم اليوم من أسماء الله الحسنى",
                                icon = Icons.Rounded.Flare,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                            IconButton(onClick = {
                                com.example.util.ShareHelper.shareText(
                                    context,
                                    "اسم من أسماء الله الحسنى",
                                    "﴿${dailyBundle.allahName.nameAr}﴾\n${dailyBundle.allahName.meaningAr}"
                                )
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة اسم اليوم", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Text(
                            text = dailyBundle.allahName.nameAr,
                            fontFamily = ArefRuqaaFontFamily,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dailyBundle.allahName.meaningAr,
                            fontFamily = TajawalFontFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 24.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        }
    }

    selectedPrayerForStatus?.let { prayer ->
        val current = statusMap[prayer.key] ?: PrayerStatus.PENDING
        AlertDialog(
            onDismissRequest = { selectedPrayerForStatus = null },
            title = { Text("تسجيل صلاة ${prayer.labelAr}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PrayerStatus.IN_MOSQUE, PrayerStatus.ON_TIME, PrayerStatus.MISSED).forEach { opt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (current == opt) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.logPrayer(prayer, opt)
                                selectedPrayerForStatus = null
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(opt.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(if (opt.points > 0) "+${opt.points} نقطة" else "٠ نقطة", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedPrayerForStatus = null }) { Text("إغلاق") } }
        )
    }

    if (showMuadhinSheet) {
        AlertDialog(
            onDismissRequest = { showMuadhinSheet = false },
            title = { Text("اختيار صوت المؤذن") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SeedData.muadhins.forEach { m ->
                        val selected = m.id == prefs.selectedMuadhinId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().clickable { vm.setMuadhin(m.id) }
                        ) {
                            Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(m.originAr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { vm.previewAdhan(m) }) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "معاينة الأذان", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("تشغيل الأذان كاملاً", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = prefs.fullAdhan, onCheckedChange = { vm.setFullAdhan(it) })
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMuadhinSheet = false }) { Text("تم") } }
        )
    }

    if (showDailyCard) {
        DailyCardDialog(inspiration = todayInspiration, onDismiss = { showDailyCard = false })
    }

    if (showCertificate) {
        CertificateDialog(
            userName = prefs.userName,
            achievementTitle = "إنجاز $challengeDoneCount أيام في تحدي الصحبة الصالحة",
            subtitle = "بارك الله في ثباتك وزادك هدى وتوفيقاً • نقاطك: ${prefs.totalXp}",
            onDismiss = { showCertificate = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun StatusChipSmall(status: PrayerStatus) {
    val (bg, fg, icon) = when (status) {
        PrayerStatus.IN_MOSQUE -> Triple(MosqueEmerald.copy(alpha = 0.16f), MosqueEmerald, Icons.Rounded.Mosque)
        PrayerStatus.ON_TIME -> Triple(OnTimeTeal.copy(alpha = 0.16f), OnTimeTeal, Icons.Rounded.CheckCircle)
        PrayerStatus.MISSED -> Triple(MissedAmber.copy(alpha = 0.16f), MissedAmber, Icons.Rounded.Cancel)
        PrayerStatus.PENDING -> Triple(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.RadioButtonUnchecked)
    }
    Surface(shape = RoundedCornerShape(50), color = bg, contentColor = fg) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = status.labelAr, modifier = Modifier.size(14.dp))
            Text(status.labelAr, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun WeeklyPrayerChartCard(history: List<PrayerLogEntity>) {
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayNames = listOf("ح", "ن", "ث", "ر", "خ", "ج", "س")
    val stats = remember(history) {
        val grouped = history.groupBy { it.dateKey }
        (6 downTo 0).map { ago ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -ago)
            val key = fmt.format(cal.time)
            val count = grouped[key].orEmpty().count {
                it.statusKey == PrayerStatus.ON_TIME.key || it.statusKey == PrayerStatus.IN_MOSQUE.key
            }
            val label = dayNames[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            label to count
        }
    }
    val totalLogged = stats.sumOf { it.second }
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val gold = MaterialTheme.colorScheme.secondary

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("إحصائيات الأسبوع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$totalLogged من ٣٥ صلاة مسجّلة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val pct = ((totalLogged / 35f) * 100).toInt()
                PillTag(text = "$pct% التزام", containerColor = MaterialTheme.colorScheme.primaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                val barCount = stats.size
                val slotWidth = size.width / barCount
                val barWidth = (slotWidth * 0.42f).coerceAtMost(28.dp.toPx())
                stats.forEachIndexed { idx, (_, count) ->
                    val x = slotWidth * idx + (slotWidth - barWidth) / 2f
                    drawRoundRect(color = track, topLeft = Offset(x, 0f), size = Size(barWidth, size.height), cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f))
                    val ratio = (count / 5f).coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val h = size.height * ratio
                        drawRoundRect(color = if (count == 5) gold else primary, topLeft = Offset(x, size.height - h), size = Size(barWidth, h), cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                stats.forEach { (label, _) ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailySubContentCard(
    badge: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    source: String,
    accent: Color,
    onShare: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PillTag(
                    text = badge,
                    icon = icon,
                    containerColor = accent.copy(alpha = 0.14f),
                    contentColor = accent
                )
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة $badge", tint = accent)
                }
            }
            Text(
                text = text,
                fontFamily = AmiriFontFamily,
                fontSize = 20.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = source,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

