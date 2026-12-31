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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.SeedData
import com.example.data.model.PrayerStatus
import com.example.data.model.PrayerType
import com.example.data.model.computeLevel
import com.example.ui.SohbaViewModel
import com.example.ui.components.AnimatedFeatureImageCard
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.components.prayerAccentColor
import com.example.ui.components.prayerImageRes
import com.example.ui.components.prayerMoodSubtitleAr
import com.example.ui.theme.*
import com.example.util.PrayerTimesCalculator
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayersScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier,
    cloudVm: com.example.ui.CloudSyncViewModel? = null
) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val schedule by vm.schedule.collectAsState()
    val todayLogs by vm.todayPrayers.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val cloudAnnouncements by (cloudVm?.announcements?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudDailyTasks by (cloudVm?.dailyTasks?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudConfigMap by (cloudVm?.configMap?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    val configMap by vm.configMap.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val refreshTick by vm.refreshTick.collectAsState()
    val todayDateKey by vm.todayDateKey.collectAsState()
    val tick by vm.tick.collectAsState()

    val mergedConfig = remember(configMap, cloudConfigMap) { configMap + cloudConfigMap }
    val appTitle = mergedConfig["app_title"]?.takeIf { it.isNotBlank() } ?: "الصحبة الصالحة"
    var cloudTasksTick by remember { mutableIntStateOf(0) }
    val hijri = remember(todayDateKey, refreshTick) { PrayerTimesCalculator.getHijriDate() }
    val nowMin = remember(tick) {
        val c = Calendar.getInstance()
        c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    var showMuadhinSheet by remember { mutableStateOf(false) }
    var selectedPrayerForStatus by remember { mutableStateOf<PrayerType?>(null) }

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
    val enabledReminderCount = remember(prefs) {
        PrayerType.entries.filter { it.isTrackable }.count { prefs.isPrayerReminderEnabled(it.key) }
    }
    val fajrWakeMin = remember(schedule, prefs.autoFajrWakeMinutesBefore) {
        val fajrMin = schedule.timesMinutes[PrayerType.FAJR] ?: 300
        ((fajrMin - prefs.autoFajrWakeMinutesBefore) + 1440) % 1440
    }
    val level = computeLevel(prefs.totalXp)
    val muadhin = SeedData.muadhins.firstOrNull { it.id == prefs.selectedMuadhinId } ?: SeedData.muadhins.first()
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting & Location Bar
        item(key = "prayers_greeting") {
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
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "${hijri.formattedAr} • $appTitle",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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

        // 2. Hero Banner: Next Prayer & Live Countdown
        item(key = "prayers_hero_banner") {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(222.dp)) {
                    androidx.compose.animation.Crossfade(
                        targetState = schedule.nextPrayer,
                        label = "hero_prayer_bg"
                    ) { nextP ->
                        SohbaDrawableImage(
                            resId = prayerImageRes(nextP),
                            contentDescription = "مشهد صلاة ${nextP.labelAr}",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    val heroTint = prayerAccentColor(schedule.nextPrayer)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        heroTint.copy(alpha = 0.72f),
                                        heroTint.copy(alpha = 0.48f),
                                        heroTint.copy(alpha = 0.88f)
                                    )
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
                            Text(
                                "أتممت $completedToday من ٥ صلوات اليوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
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

        // 3. Illustrated Daily Prayer Times & Tracking (Right below Hero Banner)
        item(key = "prayers_times_illustrated") {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth().testTag("prayer_times_card")
            ) {
                Column {
                    // Illustrated header image for Prayer Times & Today's Tracking
                    Box(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                        SohbaDrawableImage(
                            resId = R.drawable.img_prayer_times_card,
                            contentDescription = "مواقيت الصلاة وتتبع اليوم",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE0042820), Color(0x9E083E32))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PillTag(
                                    text = "تتبع اليوم: $completedToday / ٥",
                                    icon = Icons.Rounded.TaskAlt,
                                    containerColor = Color(0xFFE7BE6A),
                                    contentColor = Color(0xFF2B1C00)
                                )
                                PillTag(
                                    text = "اضغط بعد الأذان",
                                    containerColor = Color.White.copy(alpha = 0.2f),
                                    contentColor = Color.White
                                )
                            }
                            Column {
                                Text(
                                    "مواقيت الصلاة وتتبع اليوم",
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "جماعة +٢٥ نقطة • في وقتها +١٥ نقطة",
                                    fontFamily = TajawalFontFamily,
                                    fontSize = 12.sp,
                                    color = Color(0xFFF6E6C3)
                                )
                            }
                        }
                    }

                    // Prayer rows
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
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    SohbaDrawableImage(
                                        resId = prayerImageRes(prayer),
                                        contentDescription = prayer.labelAr,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                when {
                                                    isNext -> prayerAccentColor(prayer).copy(alpha = 0.42f)
                                                    isLockedFuture -> Color(0x88101815)
                                                    else -> prayerAccentColor(prayer).copy(alpha = 0.28f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isLockedFuture) {
                                                Icons.Rounded.Lock
                                            } else when (prayer) {
                                                PrayerType.FAJR -> Icons.Rounded.WbTwilight
                                                PrayerType.SUNRISE -> Icons.Rounded.WbSunny
                                                PrayerType.DHUHR -> Icons.Rounded.LightMode
                                                PrayerType.ASR -> Icons.Rounded.BrightnessMedium
                                                PrayerType.MAGHRIB -> Icons.Rounded.NightsStay
                                                PrayerType.ISHA -> Icons.Rounded.Bedtime
                                            },
                                            contentDescription = prayer.labelAr,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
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
        }

        // 4. Illustrated Quick Tools: Qibla, Muadhin & Prayer Reminders Hub
        item(key = "prayers_tools_illustrated") {
            SectionHeader(
                title = "أدوات الصلاة والتذكير",
                subtitle = "القبلة، اختيار المؤذن، وإعدادات التذكيرات ومنبه الفجر"
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Full-width Illustrated Qibla Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { vm.openQibla() }
                        .testTag("open_qibla_button")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SohbaDrawableImage(
                            resId = R.drawable.img_qibla_compass,
                            contentDescription = "اتجاه القبلة",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xDC052E24), Color(0x88073B2E))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PillTag(
                                    text = "بوصلة مباشرة",
                                    icon = Icons.Rounded.Explore,
                                    containerColor = Color(0xFFE7BE6A),
                                    contentColor = Color(0xFF2B1C00)
                                )
                                Text(
                                    "اتجاه القبلة",
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "حدّد اتجاه الكعبة المشرفة بدقة حسب موقعك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // 2-Column Illustrated Row: Muadhin & Prayer Reminders
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedFeatureImageCard(
                        title = "تذكير الصلاة والمنبهات",
                        subtitle = if (prefs.autoFajrWakeEnabled) {
                            "$enabledReminderCount/٥ • الفجر ${PrayerTimesCalculator.formatMinutes12h(fajrWakeMin)}"
                        } else {
                            "مفعّل $enabledReminderCount من ٥"
                        },
                        imageRes = R.drawable.img_prayer_hero,
                        icon = Icons.Rounded.NotificationsActive,
                        accentColor = Color(0xFF0B5D4B),
                        onClick = { vm.openPrayerReminders() },
                        modifier = Modifier.weight(1f).testTag("open_prayer_reminders_button")
                    )
                    AnimatedFeatureImageCard(
                        title = "المؤذن وصوت الأذان",
                        subtitle = muadhin.nameAr.removePrefix("أذان "),
                        imageRes = R.drawable.img_adhkar_tasbih,
                        icon = Icons.Rounded.VolumeUp,
                        accentColor = Color(0xFF7D5915),
                        onClick = { showMuadhinSheet = true },
                        modifier = Modifier.weight(1f).testTag("muadhin_selector_button")
                    )
                }
            }
        }

        // 5. Audio status banner when playing adhan preview
        item(key = "prayers_audio_preview") {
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

        // 6. Global Daily Tasks from Admin Panel (visible to ALL users!)
        if (cloudDailyTasks.isNotEmpty()) {
            item(key = "prayers_global_tasks_hdr") {
                SectionHeader(
                    title = "مهام اليوم من الإدارة (${cloudDailyTasks.size})",
                    subtitle = "اضغط عند إتمام المهمة لتحصل على النقاط"
                )
            }
            items(cloudDailyTasks, key = { "global_task_${it.id}" }) { task ->
                val done = remember(task.id, todayDateKey, cloudTasksTick, prefs.activeUid) {
                    vm.isCloudTaskDoneToday(task.id)
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (done) MosqueEmerald.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = if (done) 0.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            if (!done && vm.markCloudTaskDoneToday(task.id, task.xpReward.coerceAtLeast(5))) {
                                cloudTasksTick++
                                vm.showToast("أحسنت! أتممت مهمة «${task.title}» (+${task.xpReward} نقطة) 🤍")
                            }
                        }
                        .testTag("global_task_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (done) "مكتملة" else "غير مكتملة",
                            tint = if (done) MosqueEmerald else MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (task.description.isNotBlank()) {
                                Text(task.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        PillTag(
                            text = if (done) "تم ✓" else "+${task.xpReward} ن",
                            containerColor = if (done) MosqueEmerald else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (done) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // 7. Latest Announcement from Admin (prefers live cloud broadcast!)
        val latestCloudAnn = cloudAnnouncements.firstOrNull { it.activeAnnouncement && !it.title.contains("تحدي صلاة الفجر") }
        val latestLocalAnn = announcements.firstOrNull { !it.title.contains("تحدي صلاة الفجر") }
        val annTitle = latestCloudAnn?.title ?: latestLocalAnn?.title
        val annBody = latestCloudAnn?.body ?: latestLocalAnn?.body
        if (!annTitle.isNullOrBlank() && !annBody.isNullOrBlank()) {
            item(key = "prayers_latest_announcement") {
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
                            Text(annTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(annBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }

    selectedPrayerForStatus?.let { prayer ->
        val current = statusMap[prayer.key] ?: PrayerStatus.PENDING
        val prayerMin = schedule.timesMinutes.getValue(prayer)
        val timeText = PrayerTimesCalculator.formatMinutes12h(prayerMin)
        val accent = prayerAccentColor(prayer)
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { selectedPrayerForStatus = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 6.dp,
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 440.dp)
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(136.dp)) {
                        SohbaDrawableImage(
                            resId = prayerImageRes(prayer),
                            contentDescription = "مشهد صلاة ${prayer.labelAr}",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.9f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PillTag(
                                    text = "أذان $timeText",
                                    icon = Icons.Rounded.Schedule,
                                    containerColor = Color(0xFFE7BE6A),
                                    contentColor = Color(0xFF2B1C00)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedPrayerForStatus = null }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "إغلاق",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column {
                                Text(
                                    text = "تسجيل صلاة ${prayer.labelAr}",
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = prayerMoodSubtitleAr(prayer),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(
                            Triple(PrayerStatus.IN_MOSQUE, Icons.Rounded.Mosque, MosqueEmerald),
                            Triple(PrayerStatus.ON_TIME, Icons.Rounded.CheckCircle, OnTimeTeal),
                            Triple(PrayerStatus.MISSED, Icons.Rounded.Cancel, MissedAmber)
                        ).forEach { (opt, icon, tint) ->
                            val selected = current == opt
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        vm.logPrayer(prayer, opt)
                                        selectedPrayerForStatus = null
                                    }
                                    .testTag("log_status_${prayer.key}_${opt.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = tint.copy(alpha = 0.18f),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            opt.labelAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            when (opt) {
                                                PrayerStatus.IN_MOSQUE -> "أعلى أجر ونقاط في الصحبة"
                                                PrayerStatus.ON_TIME -> "بارك الله في محافظتك على الوقت"
                                                PrayerStatus.MISSED -> "بادر بقضائها الآن ولا تؤخرها"
                                                PrayerStatus.PENDING -> ""
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    PillTag(
                                        text = if (opt.points > 0) "+${opt.points} ن" else "٠ ن",
                                        containerColor = if (opt.points > 0) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = if (opt.points > 0) tint else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMuadhinSheet) {
        val liveAudioState by vm.audioState.collectAsState()
        fun readCanExactAlarm(): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
            } else true
        fun readIgnoringBattery(): Boolean =
            context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
        fun readCanFullScreen(): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                context.getSystemService(android.app.NotificationManager::class.java)?.canUseFullScreenIntent() == true
            } else true
        var canExactAlarm by remember(context) { mutableStateOf(readCanExactAlarm()) }
        var ignoringBattery by remember(context) { mutableStateOf(readIgnoringBattery()) }
        var canFullScreen by remember(context) { mutableStateOf(readCanFullScreen()) }
        androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
            canExactAlarm = readCanExactAlarm()
            ignoringBattery = readIgnoringBattery()
            canFullScreen = readCanFullScreen()
        }
        AlertDialog(
            onDismissRequest = { showMuadhinSheet = false },
            title = {
                Text(
                    "المؤذن وصوت الأذان (${SeedData.muadhins.size} مؤذن)",
                    fontFamily = TajawalFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MosqueEmerald.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MosqueEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "جميع المؤذنين الـ ${SeedData.muadhins.size} مدمجين بالجهاز (تشغيل فوري بدون إنترنت أو تأخير)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MosqueEmerald
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SeedData.muadhins, key = { "muadhin_${it.id}" }) { m ->
                            val selected = m.id == prefs.selectedMuadhinId
                            val isPlayingThis = liveAudioState.activeKey == "adhan_${m.id}" &&
                                (liveAudioState.isPlaying || liveAudioState.isPreparing)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.setMuadhin(m.id) }
                                    .testTag("muadhin_option_${m.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            m.nameAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${m.originAr} • جاهز بدون إنترنت",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.previewAdhan(m) },
                                        modifier = Modifier.testTag("muadhin_preview_${m.id}")
                                    ) {
                                        Icon(
                                            if (isPlayingThis) Icons.Rounded.StopCircle else Icons.Rounded.PlayCircle,
                                            contentDescription = if (isPlayingThis) "إيقاف المعاينة" else "معاينة الأذان",
                                            tint = if (isPlayingThis) MosqueEmerald else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Button(
                        onClick = { vm.testFullScreenAdhan() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MosqueEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("test_fullscreen_adhan_btn")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("اختبر شاشة وصوت الأذان الآن", fontWeight = FontWeight.Bold)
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
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("السماح بإذن المنبه الدقيق", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            Text("استثناء من موفّر البطارية لضمان الأذان", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (!canFullScreen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("allow_full_screen_intent_btn")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("السماح بظهور الأذان ومنبه الفجر فوق القفل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showMuadhinSheet = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("تم", fontWeight = FontWeight.Bold)
                }
            }
        )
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
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = status.labelAr, modifier = Modifier.size(14.dp))
            Text(status.labelAr, style = MaterialTheme.typography.labelSmall)
        }
    }
}
