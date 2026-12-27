package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.*
import com.example.data.model.PrayerStatus
import com.example.data.model.PrayerType
import com.example.data.model.computeLevel
import com.example.ui.SohbaViewModel
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.HeartRose
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import com.example.ui.theme.TajawalFontFamily
import com.example.util.ShareHelper

@Composable
fun SohbaScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier
) {
    val prefs by vm.prefs.collectAsState()
    val circles by vm.circles.collectAsState()
    val members by vm.members.collectAsState()
    val nudges by vm.nudges.collectAsState()
    val todayPrayers by vm.todayPrayers.collectAsState()
    val khatmahJuz by vm.khatmahJuz.collectAsState()
    val quizzes by vm.quizzes.collectAsState()
    val attempts by vm.quizAttempts.collectAsState()
    val requestedSection by vm.requestedSohbaSection.collectAsState()

    var section by remember { mutableIntStateOf(0) }
    var nudgeTarget by remember { mutableStateOf<SohbaMemberEntity?>(null) }
    var showCreateCircle by remember { mutableStateOf(false) }
    var weeklyLeaderboard by remember { mutableStateOf(true) }

    LaunchedEffect(requestedSection) {
        requestedSection?.let {
            section = it
            vm.consumeRequestedSohbaSection()
        }
    }

    val sectionLabels = listOf("الصحبة", "الختمة", "الترتيب", "المسابقات")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        // Header + Local Mode transparency badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "الصحبة الصالحة",
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            PillTag(
                text = "وضع محلي على الجهاز",
                icon = Icons.Rounded.Smartphone,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))

        // Segmented Sub-tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sectionLabels.size) { idx ->
                val active = section == idx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { section = idx }
                        .testTag("sohba_tab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(sectionLabels[idx], style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (section) {
            0 -> CirclesTabContent(
                circles = circles,
                members = members,
                nudges = nudges,
                onCreateCircle = { showCreateCircle = true },
                onNudge = { nudgeTarget = it },
                onCheer = { vm.cheerMember(it) }
            )
            1 -> GroupKhatmahTabContent(
                juzList = khatmahJuz,
                onTapJuz = { vm.cycleJuzStatus(it) },
                onReset = { vm.resetKhatmahJuz() }
            )
            2 -> LeaderboardTabContent(
                prefs = prefs,
                members = members,
                todayPrayersCount = todayPrayers.count {
                    it.statusKey == PrayerStatus.ON_TIME.key || it.statusKey == PrayerStatus.IN_MOSQUE.key
                },
                weekly = weeklyLeaderboard,
                onTogglePeriod = { weeklyLeaderboard = it }
            )
            3 -> CompetitionsTabContent(
                quizzes = quizzes,
                attempts = attempts,
                onStartQuiz = { vm.startQuiz(it) }
            )
        }
    }

    // Nudge Dialog
    nudgeTarget?.let { member ->
        var msg by remember { mutableStateOf("يلا قوم نصلي يا ${member.name.substringBefore(" ")}، الصلاة خير! 🤍") }
        AlertDialog(
            onDismissRequest = { nudgeTarget = null },
            title = { Text("نكزة صحبة إلى ${member.name}") },
            text = {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    label = { Text("رسالة التشجيع") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.sendNudge(member, msg)
                    nudgeTarget = null
                }) { Text("إرسال التذكير") }
            },
            dismissButton = { TextButton(onClick = { nudgeTarget = null }) { Text("إلغاء") } }
        )
    }

    if (showCreateCircle) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCircle = false },
            title = { Text("إنشاء مجموعة صحبة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم المجموعة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("هدف المجموعة (اختياري)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.createCircle(name, desc)
                        showCreateCircle = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreateCircle = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun CirclesTabContent(
    circles: List<SohbaCircleEntity>,
    members: List<SohbaMemberEntity>,
    nudges: List<NudgeEntity>,
    onCreateCircle: () -> Unit,
    onNudge: (SohbaMemberEntity) -> Unit,
    onCheer: (SohbaMemberEntity) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SohbaMiniBanner(
                imageRes = R.drawable.img_prayer_hero,
                title = "حلقات التذكير والنكزة",
                subtitle = "شجّع أصحابك على الصلاة في جماعة وشارك كود الدعوة"
            )
        }
        // Active Circle Card(s)
        items(circles, key = { "circle_${it.id}" }) { circle ->
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(circle.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(circle.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                        }
                        IconButton(onClick = {
                            ShareHelper.shareText(
                                context,
                                "دعوة لمجموعة الصحبة",
                                "انضم لمجموعتنا «${circle.name}» في تطبيق الصحبة الصالحة!\nكود الدعوة: ${circle.inviteCode}"
                            )
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = "مشاركة كود الدعوة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PillTag(
                        text = "كود الدعوة: ${circle.inviteCode}",
                        icon = Icons.Rounded.Key,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "حالة صلاة الأصدقاء اليوم",
                actionLabel = "+ مجموعة",
                onAction = onCreateCircle
            )
        }

        items(members, key = { "member_${it.id}" }) { m ->
            val prayerFlags = listOf(m.fajrDone, m.dhuhrDone, m.asrDone, m.maghribDone, m.ishaDone)
            val prayerNames = listOf("ف", "ظ", "ع", "م", "ش")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AvatarBadge(index = m.avatarIndex, name = m.name)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (!m.isActive) {
                                    PillTag("موقوف", containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f), contentColor = MaterialTheme.colorScheme.error)
                                }
                            }
                            Text(
                                "${computeLevel(m.xp).titleAr} • سلسلة ${m.streakDays} يوم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onCheer(m) }) {
                            Icon(Icons.Rounded.Favorite, contentDescription = "تشجيع", tint = HeartRose)
                        }
                        FilledTonalButton(
                            onClick = { onNudge(m) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.heightIn(min = 40.dp).testTag("nudge_button_${m.id}")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("نكزة", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        prayerFlags.forEachIndexed { idx, done ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (done) MosqueEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        prayerNames[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (done) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (done) {
                                        Spacer(Modifier.width(2.dp))
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(12.dp), tint = MosqueEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (nudges.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "سجل التذكيرات والتشجيع")
            }
            items(nudges.take(6), key = { "nudge_${it.id}" }) { n ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("من ${n.senderName} إلى ${n.receiverName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupKhatmahTabContent(
    juzList: List<KhatmahJuzEntity>,
    onTapJuz: (KhatmahJuzEntity) -> Unit,
    onReset: () -> Unit
) {
    val completed = juzList.count { it.status == "completed" }
    val reserved = juzList.count { it.status == "reserved" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                SohbaDrawableImage(resId = R.drawable.img_quran_banner, contentDescription = "", modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Color(0xD4063328)))
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("الختمة الجماعية", fontFamily = ArefRuqaaFontFamily, fontSize = 23.sp, color = Color(0xFFFCE6B5), fontWeight = FontWeight.Bold)
                        Text("مكتمل: $completed • محجوز: $reserved • متاح: ${30 - completed - reserved}", fontFamily = TajawalFontFamily, fontSize = 12.sp, color = Color.White)
                    }
                    TextButton(onClick = onReset, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFCE6B5)), modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("ختمة جديدة")
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("الختمة الجماعية للمجموعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("مكتمل: $completed • محجوز: $reserved • متاح: ${30 - completed - reserved}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = onReset, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("ختمة جديدة")
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (completed / 30f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "اضغط على أي جزء: حجز ← إتمام (+٤٠ نقطة) ← إتاحة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 98.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(juzList, key = { it.juzNumber }) { juz ->
                val (bg, border, label) = when (juz.status) {
                    "completed" -> Triple(MosqueEmerald.copy(alpha = 0.16f), MosqueEmerald, "مكتمل ✓")
                    "reserved" -> Triple(StreakGold.copy(alpha = 0.18f), StreakGold, "محجوز")
                    else -> Triple(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.colorScheme.outlineVariant, "متاح")
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    modifier = Modifier
                        .heightIn(min = 78.dp)
                        .border(1.dp, border, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTapJuz(juz) }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("جزء ${juz.juzNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(label, style = MaterialTheme.typography.labelSmall, color = border)
                        if (juz.assignedTo.isNotBlank()) {
                            Text(
                                juz.assignedTo.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardTabContent(
    prefs: UserPrefsState,
    members: List<SohbaMemberEntity>,
    todayPrayersCount: Int,
    weekly: Boolean,
    onTogglePeriod: (Boolean) -> Unit
) {
    data class RankRow(val name: String, val xp: Int, val streak: Int, val avatarIndex: Int, val isMe: Boolean)
    val ranked = remember(prefs, members, weekly, todayPrayersCount) {
        val list = members.map {
            RankRow(it.name, if (weekly) it.weeklyXp else it.xp, it.streakDays, it.avatarIndex, false)
        }.toMutableList()
        if (!prefs.hideFromLeaderboard) {
            list.add(RankRow("${prefs.userName} (أنت)", if (weekly) prefs.weeklyXp else prefs.totalXp, prefs.streakDays, prefs.avatarIndex, true))
        }
        list.sortedByDescending { it.xp }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SohbaMiniBanner(
                imageRes = R.drawable.img_daily_card_bg,
                title = "لوحة الشرف والتنافس",
                subtitle = "«وفي ذلك فليتنافس المتنافسون» • ترتيب الصحبة"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = weekly,
                    onClick = { onTogglePeriod(true) },
                    label = { Text("الترتيب الأسبوعي") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = !weekly,
                    onClick = { onTogglePeriod(false) },
                    label = { Text("الترتيب العام") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            if (prefs.hideFromLeaderboard) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "اسمك مخفي حالياً من لوحة الترتيب (وضع الخصوصية مفعل من الإعدادات).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        items(ranked.size) { index ->
            val r = ranked[index]
            val medalColor = when (index) {
                0 -> StreakGold
                1 -> Color(0xFF9EA7AD)
                2 -> Color(0xFFCD7F32)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (r.isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = if (r.isMe) 2.dp else 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(medalColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", fontWeight = FontWeight.Bold, color = medalColor)
                    }
                    Spacer(Modifier.width(12.dp))
                    AvatarBadge(index = r.avatarIndex, name = r.name, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${computeLevel(r.xp).titleAr} • سلسلة ${r.streak} ي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${r.xp}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("نقطة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompetitionsTabContent(
    quizzes: List<QuizEntity>,
    attempts: List<QuizAttemptEntity>,
    onStartQuiz: (QuizEntity) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SohbaMiniBanner(
                imageRes = R.drawable.img_adhkar_tasbih,
                title = "المسابقات الدينية اليومية",
                subtitle = "مؤقت لكل سؤال • اختبر معلوماتك واكسب نقاطاً وأوسمة"
            )
        }
        item {
            SectionHeader(
                title = "المسابقات الدينية النشطة",
                subtitle = "مؤقت لكل سؤال ومنع تغيير الإجابة بعد الإرسال"
            )
        }
        items(quizzes, key = { "quiz_${it.id}" }) { quiz ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillTag(text = quiz.categoryLabel)
                        PillTag(
                            text = "+${quiz.rewardXp} نقطة",
                            icon = Icons.Rounded.EmojiEvents,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(quiz.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${quiz.durationSecondsPerQuestion} ثانية/سؤال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { onStartQuiz(quiz) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("start_quiz_${quiz.id}")
                        ) {
                            Text("ابدأ المسابقة")
                        }
                    }
                }
            }
        }

        if (attempts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(title = "نتائجك السابقة")
            }
            items(attempts, key = { "attempt_${it.id}" }) { a ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(a.quizTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("النتيجة: ${a.score} / ${a.total}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PillTag(
                            text = "+${a.earnedXp} نقطة",
                            containerColor = MosqueEmerald.copy(alpha = 0.16f),
                            contentColor = MosqueEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SohbaMiniBanner(
    imageRes: Int,
    title: String,
    subtitle: String
) {
    Card(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(98.dp)) {
            SohbaDrawableImage(resId = imageRes, contentDescription = "", modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(listOf(Color(0xDD052E23), Color(0x9E0A4435)))
                )
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(title, fontFamily = ArefRuqaaFontFamily, fontSize = 24.sp, color = Color(0xFFFCE6B5), fontWeight = FontWeight.Bold)
                Text(subtitle, fontFamily = TajawalFontFamily, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.92f))
            }
        }
    }
}
