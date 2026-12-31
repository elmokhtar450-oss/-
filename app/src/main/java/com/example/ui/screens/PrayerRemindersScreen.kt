package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.notifications.WakeAlarmService
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.PrayerType
import com.example.ui.SohbaViewModel
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.util.PrayerTimesCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerRemindersScreen(
    vm: SohbaViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val schedule by vm.schedule.collectAsState()

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.setAllPrayerRemindersEnabled(true)
        } else {
            vm.showToast("يمكنك تفعيل الإشعارات من إعدادات الهاتف")
        }
    }

    var isPreviewingTone by remember { mutableStateOf(false) }
    var isAlarmMuted by remember(context) {
        mutableStateOf(WakeAlarmService.isAlarmVolumeMuted(context))
    }
    LaunchedEffect(isPreviewingTone) {
        isAlarmMuted = WakeAlarmService.isAlarmVolumeMuted(context)
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        isAlarmMuted = WakeAlarmService.isAlarmVolumeMuted(context)
    }
    DisposableEffect(Unit) {
        onDispose { WakeAlarmService.stopTonePreview() }
    }

    val tonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            if (pickedUri != null) {
                val title = runCatching {
                    RingtoneManager.getRingtone(context, pickedUri)?.getTitle(context)
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "نغمة منبه مخصصة"
                WakeAlarmService.stopTonePreview()
                isPreviewingTone = false
                vm.setAutoFajrWakeTone(pickedUri.toString(), title)
            } else {
                vm.setAutoFajrWakeTone(WakeAlarmService.TONE_PRESET_ALARM, WakeAlarmService.DEFAULT_TONE_LABEL)
            }
        }
    }

    val trackablePrayers = remember { PrayerType.entries.filter { it.isTrackable } }
    val allEnabled = prefs.prayerNotificationsEnabled
    val fajrMin = schedule.timesMinutes[PrayerType.FAJR] ?: (4 * 60 + 45)
    val autoWakeMin = ((fajrMin - prefs.autoFajrWakeMinutesBefore) % 1440 + 1440) % 1440
    val autoWakeTimeText = remember(autoWakeMin) { PrayerTimesCalculator.formatMinutes12h(autoWakeMin) }
    val fajrTimeText = remember(fajrMin) { PrayerTimesCalculator.formatMinutes12h(fajrMin) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "تذكير الصلاة والمنبهات",
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("prayer_reminders_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Illustrated Header Banner
            item(key = "rem_hero") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        SohbaDrawableImage(
                            resId = R.drawable.img_prayer_times_card,
                            contentDescription = "تذكير الصلوات والمنبهات",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE0042820), Color(0xA6083E31))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            PillTag(
                                text = if (allEnabled) "تذكير الصلوات مفعّل ✓" else "تذكير الصلوات معطّل",
                                icon = if (allEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                containerColor = if (allEnabled) Color(0xFFE7BE6A) else Color.White.copy(alpha = 0.25f),
                                contentColor = if (allEnabled) Color(0xFF2B1C00) else Color.White
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "إدارة كل التذكيرات في مكان واحد",
                                fontFamily = TajawalFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                "تحكم في كل صلاة منفردة، منبه الفجر، الأذكار، وصيام السنة",
                                fontFamily = TajawalFontFamily,
                                fontSize = 12.5.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // 1) Master Toggle for ALL Prayers ("تفعيل" -> "أنت فعّلت ✓" + "تعطيل")
            item(key = "master_all_prayers") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (allEnabled) MosqueEmerald.copy(alpha = 0.1f)
                        else MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (allEnabled) MosqueEmerald else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (allEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    contentDescription = null,
                                    tint = if (allEnabled) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "تذكير كل الصلوات الخمس",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    if (allEnabled) "أنت فعّلت تذكير الصلوات ✓"
                                    else "اضغط لتفعيل الأذان والتذكير لجميع الصلوات",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (allEnabled) FontWeight.Bold else FontWeight.Normal,
                                    color = if (allEnabled) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (allEnabled) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MosqueEmerald.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = MosqueEmerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            "أنت فعّلت التذكير بالصلوات ✓",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MosqueEmerald
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { vm.setAllPrayerRemindersEnabled(false) },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("disable_all_prayers_btn")
                                    ) {
                                        Text("تعطيل", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        vm.setAllPrayerRemindersEnabled(true)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MosqueEmerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("enable_all_prayers_btn")
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("تفعيل تذكير كل الصلوات", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        // Pre-Adhan minutes picker
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            "التذكير قبل الأذان بـ ${prefs.preAdhanMinutes} دقيقة",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(5, 10, 15, 20, 30), key = { "pre_m_$it" }) { m ->
                                FilterChip(
                                    selected = prefs.preAdhanMinutes == m,
                                    onClick = { vm.setPreAdhanMinutes(m) },
                                    label = { Text("$m د") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2) Per-Prayer Individual Reminder Switches
            item(key = "per_prayer_section") {
                SectionHeader(
                    title = "تذكير كل صلاة على حدة",
                    subtitle = "اختر الصلوات التي تريد تذكيرك بها"
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        trackablePrayers.forEachIndexed { idx, prayer ->
                            val enabled = allEnabled && prefs.isPrayerReminderEnabled(prayer.key)
                            val pMin = schedule.timesMinutes[prayer] ?: 0
                            val icon = when (prayer) {
                                PrayerType.FAJR -> Icons.Rounded.WbTwilight
                                PrayerType.DHUHR -> Icons.Rounded.LightMode
                                PrayerType.ASR -> Icons.Rounded.BrightnessMedium
                                PrayerType.MAGHRIB -> Icons.Rounded.NightsStay
                                PrayerType.ISHA -> Icons.Rounded.Bedtime
                                else -> Icons.Rounded.Mosque
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (enabled) MosqueEmerald.copy(alpha = 0.14f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = prayer.labelAr,
                                        tint = if (enabled) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "صلاة ${prayer.labelAr}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "الأذان ${PrayerTimesCalculator.formatMinutes12h(pMin)} • ${if (enabled) "مفعّل" else "معطّل"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (enabled) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    enabled = allEnabled,
                                    onCheckedChange = { vm.setPrayerReminderEnabled(prayer.key, it) },
                                    modifier = Modifier.testTag("prayer_rem_switch_${prayer.key}")
                                )
                            }
                            if (idx < trackablePrayers.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }

            // 3) Auto Fajr Wake Alarm Settings («أنت صاحي / الفجر التلقائي»)
            item(key = "auto_fajr_wake_settings") {
                SectionHeader(
                    title = "منبه «أنت صاحي» التلقائي للفجر",
                    subtitle = "يوقظك بشاشة كاملة تلقائياً حتى لو الهاتف مغلق"
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Icon(
                                    Icons.Rounded.AlarmOn,
                                    contentDescription = null,
                                    tint = if (prefs.autoFajrWakeEnabled) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column {
                                    Text(
                                        "تفعيل منبه الفجر التلقائي",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        "اضغط «أنا صحيت» أو زر توطية الصوت لإيقافه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.autoFajrWakeEnabled,
                                onCheckedChange = { vm.setAutoFajrWakeSettings(it, prefs.autoFajrWakeMinutesBefore) },
                                modifier = Modifier.testTag("auto_fajr_wake_switch")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "وقت المنبه غداً",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        if (prefs.autoFajrWakeEnabled) autoWakeTimeText else "متوقف",
                                        fontFamily = TajawalFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        "أذان الفجر: $fajrTimeText",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "قبل الفجر بـ ${prefs.autoFajrWakeMinutesBefore} د",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        if (prefs.autoFajrWakeDurationMinutes == 0) "مستمر حتى توقفه"
                                        else "يرن لمدة ${prefs.autoFajrWakeDurationMinutes} د",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MosqueEmerald
                                    )
                                }
                            }
                        }

                        Text(
                            "اختيار المدة قبل أذان الفجر:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(5, 10, 15, 20, 30, 45, 60), key = { "fwake_m_$it" }) { m ->
                                FilterChip(
                                    selected = prefs.autoFajrWakeMinutesBefore == m,
                                    enabled = prefs.autoFajrWakeEnabled,
                                    onClick = { vm.setAutoFajrWakeSettings(true, m) },
                                    label = { Text("قبل $m د") },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("wake_before_chip_$m")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            "نغمة منبه الفجر (تون المنبه):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = "نغمة منبه الفجر",
                                    tint = MosqueEmerald
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        prefs.autoFajrWakeToneLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (isAlarmMuted) "تنبيه: صوت المنبه على هاتفك مكتوم حالياً!"
                                        else "سيعمل هذا الصوت عند رن منبه الفجر ونداء «أنت صاحي»",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAlarmMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        val tonePresets = remember {
                            listOf(
                                WakeAlarmService.TONE_PRESET_ALARM to "المنبه الافتراضي",
                                WakeAlarmService.TONE_PRESET_RINGTONE to "رنين عالي",
                                WakeAlarmService.TONE_PRESET_NOTIFICATION to "تنبيه واضح"
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tonePresets, key = { "tone_preset_${it.first}" }) { (spec, label) ->
                                FilterChip(
                                    selected = prefs.autoFajrWakeToneUri == spec,
                                    onClick = {
                                        WakeAlarmService.stopTonePreview()
                                        isPreviewingTone = false
                                        vm.setAutoFajrWakeTone(spec, label)
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val existingUri = WakeAlarmService.resolveAlarmSoundUri(context, prefs.autoFajrWakeToneUri)
                                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "اختر نغمة منبه الفجر")
                                        existingUri?.let { putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, it) }
                                    }
                                    runCatching { tonePickerLauncher.launch(intent) }
                                        .onFailure { vm.showToast("تعذر فتح منتقي النغمات على هذا الجهاز") }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pick_fajr_tone_btn")
                            ) {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("اختيار من الهاتف", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (isPreviewingTone) {
                                        WakeAlarmService.stopTonePreview()
                                        isPreviewingTone = false
                                    } else {
                                        val ok = WakeAlarmService.previewAlarmTone(context, prefs.autoFajrWakeToneUri)
                                        isPreviewingTone = ok
                                        if (!ok) vm.showToast("تعذر تشغيل معاينة النغمة")
                                    }
                                },
                                colors = if (isPreviewingTone) {
                                    ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                } else ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("preview_fajr_tone_btn")
                            ) {
                                Icon(
                                    if (isPreviewingTone) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPreviewingTone) "إيقاف المعاينة" else "تجربة النغمة",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isPreviewingTone) "إيقاف" else "تجربة")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            "مدة رن المنبه (يقعد يرن قد إيه):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val durationOptions = remember {
                            listOf(1 to "١ د", 2 to "٢ د", 3 to "٣ د", 5 to "٥ د", 10 to "١٠ د", 15 to "١٥ د", 0 to "مستمر")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(durationOptions, key = { "fwake_dur_${it.first}" }) { (dur, label) ->
                                FilterChip(
                                    selected = prefs.autoFajrWakeDurationMinutes == dur,
                                    enabled = prefs.autoFajrWakeEnabled,
                                    onClick = { vm.setAutoFajrWakeDuration(dur) },
                                    label = { Text(label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("wake_duration_chip_$dur")
                                )
                            }
                        }
                        Text(
                            if (prefs.autoFajrWakeDurationMinutes == 0)
                                "سيظل المنبه يرن باستمرار حتى تضغط «أنا صحيت» أو زر توطية الصوت."
                            else
                                "سيتوقف المنبه تلقائياً بعد ${prefs.autoFajrWakeDurationMinutes} دقيقة إذا لم توقفه يدوياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4) Additional Daily & Weekly Reminders (moved cleanly from Profile)
            item(key = "extra_reminders_card") {
                SectionHeader(
                    title = "تذكيرات الذكر والصيام",
                    subtitle = "الصلاة على النبي، الأذكار، وصيام الإثنين والخميس"
                )
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ReminderToggleRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "الصلاة على النبي ﷺ والذكر كل ٣٠ دقيقة",
                            subtitle = "تذكير هادئ بالصلاة على النبي والاستغفار والتسبيح",
                            checked = prefs.halfHourDhikrEnabled,
                            onChange = { vm.setHalfHourDhikrEnabled(it) },
                            testTag = "rem_half_hour_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ReminderToggleRow(
                            icon = Icons.Rounded.Spa,
                            title = "أذكار الصباح والمساء",
                            subtitle = "تذكير بعد الفجر وبعد كل صلاة و٣ مرات يومياً",
                            checked = prefs.adhkarRemindersEnabled,
                            onChange = { vm.setAdhkarRemindersEnabled(it) },
                            testTag = "rem_adhkar_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ReminderToggleRow(
                            icon = Icons.Rounded.NightsStay,
                            title = "صيام الإثنين والخميس",
                            subtitle = "إشعار تلقائي كل أحد بالليل (٨:٣٠ م) إن بكرة الإثنين صيام، وكل أربعاء بالليل (٨:٣٠ م) إن بكرة الخميس صيام 🌙",
                            checked = prefs.fastingRemindersEnabled,
                            onChange = { vm.setFastingRemindersEnabled(it) },
                            testTag = "rem_fasting_switch"
                        )
                    }
                }
            }

        }
    }
}

@Composable
private fun ReminderToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = title,
            tint = if (checked) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
