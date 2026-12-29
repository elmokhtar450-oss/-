package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AdhkarItemEntity
import com.example.data.local.SeedData
import com.example.data.local.TasbihFormulaEntity
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.PillTag
import com.example.ui.components.ProgressRing
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.TajawalFontFamily
import com.example.util.ShareHelper

@Composable
fun AdhkarScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier,
    cloudVm: CloudSyncViewModel? = null
) {
    val adhkar by vm.adhkar.collectAsState()
    val formulas by vm.tasbihFormulas.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val requestedMode by vm.requestedAdhkarMode.collectAsState()

    var mode by remember { mutableIntStateOf(0) } // 0 = DailyProgram (15), 1 = Adhkar, 2 = Tasbih
    var selectedCategory by remember { mutableStateOf("morning") }

    LaunchedEffect(requestedMode) {
        requestedMode?.let {
            mode = it.coerceIn(0, 2)
            vm.consumeRequestedAdhkarMode()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        // Segmented Mode Toggle (3 modes)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("البرنامج (١٥)" to 0, "الأذكار" to 1, "السبحة" to 2).forEach { (label, idx) ->
                val active = mode == idx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { mode = idx }
                        .testTag("adhkar_mode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (mode) {
            0 -> DailyProgramScreen(
                vm = vm,
                onJumpToAdhkar = { mode = 1 },
                modifier = Modifier.weight(1f),
                cloudVm = cloudVm
            )
            1 -> AdhkarListSection(
                items = adhkar.filter { it.categoryKey == selectedCategory },
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                onTapDhikr = { vm.incrementDhikr(it) },
                onSpeak = { vm.speakDhikr(it) },
                onResetCategory = { vm.resetAdhkarCategory(selectedCategory) }
            )
            else -> TasbihSection(
                formulas = formulas,
                lifetimeCount = prefs.tasbihLifetimeCount,
                hapticsEnabled = prefs.tasbihHapticsEnabled,
                soundEnabled = prefs.tasbihSoundEnabled,
                onRecordTap = { f, count, target -> vm.recordTasbihTap(f, count, target) },
                onAddFormula = { text, target -> vm.addTasbihFormula(text, target) },
                onToggleFeedback = { sound, haptics -> vm.setTasbihFeedback(sound, haptics) }
            )
        }
    }
}

@Composable
private fun AdhkarListSection(
    items: List<AdhkarItemEntity>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onTapDhikr: (AdhkarItemEntity) -> Unit,
    onSpeak: (String) -> Unit,
    onResetCategory: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val completed = items.count { it.currentCount >= it.targetCount }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_adhkar_tasbih,
                        contentDescription = "أذكار اليوم والليلة",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(listOf(Color(0xDA07382B), Color(0x9907382B)))
                        )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "حصن المسلم اليومي",
                            fontFamily = ArefRuqaaFontFamily,
                            fontSize = 27.sp,
                            color = Color(0xFFFCE6B5),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "أتممت $completed من ${items.size} ذكر في هذا القسم • اضغط على الذكر للعدّ",
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SeedData.adhkarCategories) { (key, label) ->
                    FilterChip(
                        selected = selectedCategory == key,
                        onClick = { onSelectCategory(key) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PillTag(
                    text = "مكتمل: $completed من ${items.size}",
                    icon = Icons.Rounded.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
                TextButton(onClick = onResetCategory, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة القسم")
                }
            }
        }

        items(items, key = { it.id }) { dhikr ->
            val done = dhikr.currentCount >= dhikr.targetCount
            val progress = (dhikr.currentCount.toFloat() / dhikr.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (done) MosqueEmerald.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = if (done) 0.dp else 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(enabled = !done) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTapDhikr(dhikr)
                    }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = dhikr.text,
                        fontFamily = AmiriFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 38.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (dhikr.benefit.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = dhikr.benefit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (done) MosqueEmerald else MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ) {
                                Text(
                                    text = if (done) "تم ✓" else "${dhikr.currentCount} / ${dhikr.targetCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = dhikr.reference,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onSpeak(dhikr.text) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = "الاستماع للذكر", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                ShareHelper.shareText(context, "أذكار ${dhikr.categoryLabel}", "${dhikr.text}\n(${dhikr.reference})")
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "مشاركة الذكر", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasbihSection(
    formulas: List<TasbihFormulaEntity>,
    lifetimeCount: Int,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    onRecordTap: (TasbihFormulaEntity, Int, Int) -> Unit,
    onAddFormula: (String, Int) -> Unit,
    onToggleFeedback: (Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val feedback = remember(context) { com.example.util.TasbihFeedbackHelper(context) }
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }
    var selectedFormulaId by remember(formulas) { mutableIntStateOf(formulas.firstOrNull()?.id ?: 0) }
    val activeFormula = formulas.firstOrNull { it.id == selectedFormulaId } ?: formulas.firstOrNull()
    var sessionCount by remember(selectedFormulaId) { mutableIntStateOf(0) }
    var target by remember(selectedFormulaId) { mutableIntStateOf(activeFormula?.defaultTarget ?: 33) }
    var pulse by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pulse) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 450f),
        finishedListener = { pulse = false },
        label = "tasbih_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 92.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Illustrated Tasbih Header Banner
        Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(76.dp)) {
                SohbaDrawableImage(
                    resId = R.drawable.img_quran_banner,
                    contentDescription = "",
                    modifier = Modifier.fillMaxSize()
                )
                Box(modifier = Modifier.fillMaxSize().background(Color(0xCF052D23)))
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "السبحة الإلكترونية",
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 24.sp,
                        color = Color(0xFFFCE6B5),
                        fontWeight = FontWeight.Bold
                    )
                    PillTag(
                        text = "الإجمالي: $lifetimeCount",
                        icon = Icons.Rounded.AutoAwesome,
                        containerColor = Color(0xFFDFB864),
                        contentColor = Color(0xFF2B1C00)
                    )
                }
            }
        }

        // Formulas Horizontal Picker
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(formulas, key = { it.id }) { f ->
                    FilterChip(
                        selected = f.id == activeFormula?.id,
                        onClick = { selectedFormulaId = f.id },
                        label = { Text(f.text) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                item {
                    AssistChip(
                        onClick = { showAddDialog = true },
                        label = { Text("ذكر مخصص") },
                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(33, 100, 1000).forEach { t ->
                        FilterChip(
                            selected = target == t,
                            onClick = { target = t },
                            label = { Text("$t") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                PillTag(text = "الإجمالي: $lifetimeCount", icon = Icons.Rounded.AutoAwesome)
            }
        }

        // Giant Interactive Tasbih Counter Button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = activeFormula?.text ?: "سبحان الله",
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .scale(scale)
                    .size(238.dp)
                    .testTag("tasbih_tap_button"),
                contentAlignment = Alignment.Center
            ) {
                ProgressRing(
                    progress = (sessionCount.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f),
                    size = 238.dp,
                    strokeWidth = 14.dp,
                    indicatorColor = if (sessionCount >= target) MosqueEmerald else MaterialTheme.colorScheme.secondary
                ) {
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .clickable {
                                pulse = true
                                val next = sessionCount + 1
                                sessionCount = next
                                val isMilestone = next % 33 == 0 || next == target
                                if (hapticsEnabled) {
                                    feedback.vibrate(isMilestone)
                                }
                                if (soundEnabled) {
                                    feedback.playClickSound(isMilestone)
                                }
                                activeFormula?.let { onRecordTap(it, next, target) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$sessionCount",
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "من $target",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "اضغط للتسبيح",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCE6B5)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { sessionCount = 0 },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("تصفير")
            }
            FilterChip(
                selected = hapticsEnabled,
                onClick = {
                    val newVal = !hapticsEnabled
                    onToggleFeedback(soundEnabled, newVal)
                    if (newVal) feedback.vibrate(false)
                },
                label = { Text("اهتزاز") },
                leadingIcon = { Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = soundEnabled,
                onClick = {
                    val newVal = !soundEnabled
                    onToggleFeedback(newVal, hapticsEnabled)
                    if (newVal) feedback.playClickSound(false)
                },
                label = { Text("صوت") },
                leadingIcon = { Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    if (showAddDialog) {
        var newText by remember { mutableStateOf("") }
        var newTarget by remember { mutableIntStateOf(33) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة ذكر مخصص للسبحة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        label = { Text("صيغة الذكر") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 100, 500).forEach { t ->
                            FilterChip(
                                selected = newTarget == t,
                                onClick = { newTarget = t },
                                label = { Text("$t") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFormula(newText, newTarget)
                        showAddDialog = false
                    },
                    enabled = newText.isNotBlank()
                ) { Text("إضافة") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
