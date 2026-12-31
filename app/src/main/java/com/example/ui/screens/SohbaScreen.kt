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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.*
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizEntity
import com.example.data.model.computeLevel
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import com.example.ui.theme.TajawalFontFamily

@Composable
fun SohbaScreen(
    vm: SohbaViewModel,
    cloudVm: CloudSyncViewModel?,
    modifier: Modifier = Modifier
) {
    val prefs by vm.prefs.collectAsState()
    val requestedSection by vm.requestedSohbaSection.collectAsState()

    val cloudMembers by (cloudVm?.sohbaDirectory?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val incomingReminders by (cloudVm?.incomingReminders?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val sentReminders by (cloudVm?.sentReminders?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val incomingWakeupPings by (cloudVm?.incomingWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val sentWakeupPings by (cloudVm?.sentWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val fajrWakeups by (cloudVm?.fajrWakeups?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val khatmahMeta by (cloudVm?.khatmahMeta?.collectAsState() ?: remember { mutableStateOf(CloudKhatmahMeta()) })
    val khatmahJuzMap by (cloudVm?.khatmahJuzMap?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    val cooldownMap by (cloudVm?.reminderCooldownMap?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    val schedule by vm.schedule.collectAsState()
    val tick by vm.tick.collectAsState()
    val todayDate by vm.todayDateKey.collectAsState()
    val nowMin = remember(tick) { com.example.notifications.FajrWakeHelper.currentMinutesOfDay() }
    val isFajrOpen = remember(schedule, nowMin) { com.example.notifications.FajrWakeHelper.isFajrWakeWindowActive(schedule, nowMin) }
    val fajrWindowText = remember(schedule, nowMin) { com.example.notifications.FajrWakeHelper.windowStatusLabel(schedule, nowMin) }
    val myUid = cloudVm?.uid.orEmpty()

    var section by remember { mutableIntStateOf(0) }
    var reminderTarget by remember { mutableStateOf<CloudSohbaMember?>(null) }
    var pendingJuzChoice by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(requestedSection) {
        requestedSection?.let {
            section = it.coerceIn(0, 2)
            vm.consumeRequestedSohbaSection()
        }
    }

    val sectionLabels = listOf("الصحبة العالمية", "الختمة الجماعية", "الترتيب")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 12.dp)
    ) {
        // Header + Live Global Sync badge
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
                text = if (cloudVm != null) "مباشر حول العالم" else "وضع محلي",
                icon = if (cloudVm != null) Icons.Rounded.Public else Icons.Rounded.Smartphone,
                containerColor = if (cloudVm != null) MosqueEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (cloudVm != null) MosqueEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))

        // Segmented Sub-tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sectionLabels.size, key = { "sohba_sec_$it" }) { idx ->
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
            0 -> WorldwideSohbaDirectoryTab(
                members = cloudMembers,
                myUid = myUid,
                incomingReminders = incomingReminders,
                sentReminders = sentReminders,
                incomingWakeupPings = incomingWakeupPings,
                sentWakeupPings = sentWakeupPings,
                fajrWakeups = fajrWakeups,
                today = todayDate,
                isFajrOpen = isFajrOpen,
                fajrWindowText = fajrWindowText,
                cooldownMap = cooldownMap,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onRemindMember = { reminderTarget = it },
                onSendWakeupPing = { member ->
                    cloudVm?.sendWakeupPing(member, isFajrWindowOpen = isFajrOpen)
                },
                onFajrClosedHint = { vm.showToast("زر «أنت صاحي؟» يُفتح قبل أذان الفجر بنص ساعة • $fajrWindowText") },
                onReplyWakeupPing = { ping, status ->
                    cloudVm?.replyWakeupPing(ping, status) {
                        vm.logPrayerByKey("fajr")
                    }
                },
                onAcknowledgePrayed = { rem ->
                    cloudVm?.acknowledgePrayerReminder(rem) { prayerKey ->
                        vm.logPrayerByKey(prayerKey)
                    }
                }
            )
            1 -> SharedKhatmahTabContent(
                meta = khatmahMeta,
                juzMap = khatmahJuzMap,
                myUid = myUid,
                onTapJuz = { juzNumber ->
                    if (cloudVm != null) {
                        val existing = khatmahJuzMap[juzNumber]
                        when {
                            existing == null || existing.status == "available" -> {
                                pendingJuzChoice = juzNumber
                            }
                            existing.status == "reserved" && existing.ownerUid == myUid -> {
                                val range = CloudConstants.JUZ_PAGE_RANGES[juzNumber] ?: (1 to 21)
                                vm.openKhatmahJuzReader(khatmahMeta.roundNumber, juzNumber, range.first, range.second)
                            }
                            existing.status == "reserved" -> {
                                vm.showToast("الجزء $juzNumber محجوز لـ ${existing.ownerName} ولا يمكن لأحد التعديل عليه")
                            }
                            else -> {
                                vm.showToast("الجزء $juzNumber مكتمل ومغلق نهائياً ✓")
                            }
                        }
                    } else {
                        vm.showToast("سجّل دخولك أولاً للمشاركة في الختمة العالمية")
                    }
                },
                onCompleteMyJuz = { roundNum, juzNumber ->
                    cloudVm?.completeActiveKhatmahJuz(
                        roundNumber = roundNum,
                        juzNumber = juzNumber,
                        onXpAwarded = { xp -> vm.awardBonusXp(xp) }
                    )
                }
            )
            2 -> GlobalLeaderboardTabContent(
                members = cloudMembers,
                myUid = myUid,
                hideSelf = prefs.hideFromLeaderboard
            )
        }
    }

    // Reserve vs Read Now Dialog for Shared Khatmah Juz
    pendingJuzChoice?.let { juzNum ->
        val range = CloudConstants.JUZ_PAGE_RANGES[juzNum] ?: (1 to 21)
        AlertDialog(
            onDismissRequest = { pendingJuzChoice = null },
            icon = {
                Icon(
                    Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MosqueEmerald
                )
            },
            title = {
                Text(
                    "الجزء $juzNum (صفحة ${range.first} – ${range.second})",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "تحب تحجز الجزء وتقرأه بعدين ولا تقرأه دلوقتي على طول؟",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MosqueEmerald.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "⏰ لو حجزته، هيفضل محجوز باسمك وهنفكّرك كل ساعة بإشعار إن عليك ورد لازم تقرأه لحد ما تنهيه.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MosqueEmerald,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Button(
                        onClick = {
                            pendingJuzChoice = null
                            cloudVm?.onTapKhatmahJuz(juzNum) { round, j, s, e ->
                                vm.openKhatmahJuzReader(round, j, s, e)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MosqueEmerald,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("khatmah_read_now_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اقرأ الجزء كامل الآن", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = {
                            pendingJuzChoice = null
                            cloudVm?.reserveKhatmahJuzOnly(juzNum)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("khatmah_reserve_only_btn")
                    ) {
                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حجز للقراءة لاحقاً (تذكير كل ساعة)", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { pendingJuzChoice = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Prayer Reminder Picker Dialog (ONLY prayers whose Adhan time has arrived today!)
    reminderTarget?.let { member ->
        val arrivedFlags = remember(schedule, nowMin) {
            CloudConstants.FIVE_PRAYERS.map { opt ->
                val pType = com.example.data.model.PrayerType.entries.firstOrNull { it.key == opt.key }
                val adhanMin = pType?.let { schedule.timesMinutes[it] } ?: Int.MAX_VALUE
                adhanMin <= nowMin
            }
        }
        val latestArrivedIdx = arrivedFlags.indexOfLast { it }
        var selectedPrayerIdx by remember(member.userId, latestArrivedIdx) {
            mutableIntStateOf(if (latestArrivedIdx >= 0) latestArrivedIdx else 0)
        }
        val selectedPrayer = CloudConstants.FIVE_PRAYERS[selectedPrayerIdx]
        val selectedHasArrived = arrivedFlags.getOrElse(selectedPrayerIdx) { false }
        val selectedAlreadyPrayed = member.hasPrayedToday(selectedPrayer.key, todayDate)
        var msg by remember(selectedPrayerIdx) { mutableStateOf(selectedPrayer.defaultMsg) }

        AlertDialog(
            onDismissRequest = { reminderTarget = null },
            title = {
                Column {
                    Text("تذكير بالصلاة", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "${member.publicDisplayLabel()} • ${member.maskedPhoneDisplay()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("اختر الصلاة للتذكير بها (الصلوات التي أذّنت فقط):", style = MaterialTheme.typography.labelLarge)
                    if (latestArrivedIdx < 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "لم يدخل وقت صلاة الفجر بعد اليوم — يُفتح التذكير تلقائياً بعد الأذان.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CloudConstants.FIVE_PRAYERS.size, key = { "pray_opt_$it" }) { idx ->
                            val p = CloudConstants.FIVE_PRAYERS[idx]
                            val arrived = arrivedFlags.getOrElse(idx) { false }
                            val alreadyPrayed = member.hasPrayedToday(p.key, todayDate)
                            FilterChip(
                                selected = selectedPrayerIdx == idx && arrived,
                                enabled = arrived,
                                onClick = {
                                    if (arrived) selectedPrayerIdx = idx
                                    else vm.showToast("صلاة ${p.labelAr} لسه مأذنتش")
                                },
                                leadingIcon = if (!arrived) {
                                    { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = {
                                    Text(
                                        when {
                                            !arrived -> "${p.labelAr} (لم يأذن)"
                                            alreadyPrayed -> "${p.labelAr} ✓"
                                            else -> p.labelAr
                                        }
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = msg,
                        onValueChange = { msg = it },
                        label = { Text("الرسالة التي ستصل إليه") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = selectedHasArrived && !selectedAlreadyPrayed,
                        modifier = Modifier.fillMaxWidth().testTag("reminder_message_input")
                    )
                    Text(
                        when {
                            !selectedHasArrived -> "لا يمكن إرسال تذكير لصلاة لم يحن وقتها بعد."
                            selectedAlreadyPrayed -> "ما شاء الله! ${member.publicDisplayLabel()} سجّل صلاة ${selectedPrayer.labelAr} بالفعل اليوم."
                            else -> "سيصل التذكير كإشعار فوري على هاتف العضو حتى لو كان التطبيق مغلقاً."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!selectedHasArrived || selectedAlreadyPrayed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedHasArrived && !selectedAlreadyPrayed,
                    onClick = {
                        cloudVm?.sendPrayerReminder(
                            receiver = member,
                            prayer = selectedPrayer,
                            customMessage = msg,
                            prayerHasArrived = selectedHasArrived,
                            onXpAwarded = { xp -> vm.awardBonusXp(xp) }
                        ) {
                            reminderTarget = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("send_prayer_reminder_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال التذكير")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { reminderTarget = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun WorldwideSohbaDirectoryTab(
    members: List<CloudSohbaMember>,
    myUid: String,
    incomingReminders: List<CloudPrayerReminder>,
    sentReminders: List<CloudPrayerReminder>,
    incomingWakeupPings: List<CloudWakeupPing>,
    sentWakeupPings: List<CloudWakeupPing>,
    fajrWakeups: List<CloudFajrWakeup>,
    today: String,
    isFajrOpen: Boolean,
    fajrWindowText: String,
    cooldownMap: Map<String, Long>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onRemindMember: (CloudSohbaMember) -> Unit,
    onSendWakeupPing: (CloudSohbaMember) -> Unit,
    onFajrClosedHint: () -> Unit,
    onReplyWakeupPing: (CloudWakeupPing, String) -> Unit,
    onAcknowledgePrayed: (CloudPrayerReminder) -> Unit
) {
    val pendingIncoming = remember(incomingReminders) {
        incomingReminders.filter { it.status == "pending" }
    }
    val pendingWakeups = remember(incomingWakeupPings) {
        incomingWakeupPings.filter { it.status == "pending" }
    }
    val filteredMembers = remember(members, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) members
        else members.filter {
            (it.gender != "female" && it.displayName.contains(q, ignoreCase = true)) ||
                it.phonePrefix4.contains(q) ||
                it.country.contains(q, ignoreCase = true) ||
                it.governorate.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "sohba_hero") {
            SohbaMiniBanner(
                imageRes = R.drawable.img_prayer_hero,
                title = "دليل الصحبة العالمية",
                subtitle = "كل حساب مسجل حول العالم (${members.size}) • يظهر أول ٤ أرقام فقط لحماية الخصوصية"
            )
        }

        // Pending "مين صاحي؟" (Are you awake?) incoming pings
        if (pendingWakeups.isNotEmpty()) {
            item(key = "pending_wakeups_header") {
                SectionHeader(title = "نداء «مين صاحي؟» بانتظار ردّك (${pendingWakeups.size})")
            }
            items(pendingWakeups, key = { "in_wake_${it.id}" }) { ping ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.WbTwilight, contentDescription = "نداء مين صاحي", tint = MaterialTheme.colorScheme.tertiary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "سؤال من ${ping.senderName}: أنت صاحي؟",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(ping.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onReplyWakeupPing(ping, "awake") },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wake_awake_${ping.id}")
                            ) {
                                Text("صاحي ☀️", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Button(
                                onClick = { onReplyWakeupPing(ping, "prayed") },
                                colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wake_prayed_${ping.id}")
                            ) {
                                Text("صلّيت ✓", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onReplyWakeupPing(ping, "sleeping") },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wake_sleep_${ping.id}")
                            ) {
                                Text("نايم 😴", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Pending Incoming Reminders right at top
        if (pendingIncoming.isNotEmpty()) {
            item(key = "pending_in_header") {
                SectionHeader(title = "تذكيرات صلاة بانتظار ردّك (${pendingIncoming.size})")
            }
            items(pendingIncoming, key = { "in_rem_${it.id}" }) { rem ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "تذكير بصلاة ${rem.prayerLabel} من ${rem.senderName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(rem.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(
                            onClick = { onAcknowledgePrayed(rem) },
                            colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("i_prayed_button_${rem.id}")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("أنا صليت ✓", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Search input
        item(key = "sohba_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث بالاسم أو أول ٤ أرقام أو المحافظة") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("sohba_search_input")
            )
        }

        // Directory Table Header
        item(key = "sohba_table_hdr") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("العضو / البلد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                    Text("أول ٤ أرقام", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                    Text("الحالة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (filteredMembers.isEmpty()) {
            item(key = "sohba_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                        Text("لا توجد نتائج مطابقة حالياً", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("كل حساب يُنشأ على أي هاتف في العالم سيظهر هنا تلقائياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        items(filteredMembers, key = { "cloud_member_${it.userId}" }) { m ->
            val isMe = m.userId == myUid
            val onCooldown = cooldownMap.containsKey(m.userId)
            val prayerKeys = listOf("fajr" to "ف", "dhuhr" to "ظ", "asr" to "ع", "maghrib" to "م", "isha" to "ش")

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val safeLabel = m.publicDisplayLabel()
                        AvatarBadge(index = m.avatarIndex, name = safeLabel, size = 38.dp)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1.25f)) {
                            Text(
                                text = if (isMe) "$safeLabel (أنت)" else safeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOf(m.governorate, m.country).filter { it.isNotBlank() }.joinToString("، "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = m.maskedPhoneDisplay(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        if (isMe) {
                            PillTag(
                                text = "حسابك",
                                containerColor = MosqueEmerald.copy(alpha = 0.14f),
                                contentColor = MosqueEmerald
                            )
                        } else if (!m.activeAccount) {
                            PillTag(
                                text = "موقوف",
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        } else {
                            PillTag(
                                text = "نشط",
                                containerColor = MosqueEmerald.copy(alpha = 0.14f),
                                contentColor = MosqueEmerald
                            )
                        }
                    }

                    if (!isMe && m.activeAccount) {
                        val memberAwakeToday = m.hasPrayedToday("fajr", today) ||
                            fajrWakeups.any {
                                it.userId == m.userId && it.dateKey == today &&
                                    (it.status == "prayed" || it.message.contains("خلاص صحي"))
                            } ||
                            sentWakeupPings.any {
                                it.receiverUid == m.userId && it.dateKey == today &&
                                    it.status in listOf("awake", "prayed")
                            }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onRemindMember(m) },
                                enabled = !onCooldown,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("remind_member_${m.userId}")
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (onCooldown) "تم الإرسال" else "تذكير بصلاة", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            when {
                                memberAwakeToday -> OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wakeup_done_member_${m.userId}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = MosqueEmerald)
                                    Spacer(Modifier.width(4.dp))
                                    Text("خلاص صحي ✓", style = MaterialTheme.typography.labelMedium, color = MosqueEmerald, maxLines = 1)
                                }
                                !isFajrOpen -> OutlinedButton(
                                    onClick = onFajrClosedHint,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wakeup_locked_member_${m.userId}")
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("الفجر فقط", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                                else -> OutlinedButton(
                                    onClick = { onSendWakeupPing(m) },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wakeup_ping_member_${m.userId}")
                                ) {
                                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("أنت صاحي؟", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                }
                            }
                        }
                    }

                    // 5 Daily Prayers status row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        prayerKeys.forEach { (key, label) ->
                            val done = m.hasPrayedToday(key, today)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (done) MosqueEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        label,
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

        // Live "مين صاحي؟" Sent Pings & Replies
        if (sentWakeupPings.isNotEmpty()) {
            item(key = "sent_wake_hdr") {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "ردود «مين صاحي؟» المباشرة")
            }
            items(sentWakeupPings.take(10), key = { "sent_wake_${it.id}" }) { ping ->
                val (badgeLabel, badgeColor, icon) = when (ping.status) {
                    "awake" -> Triple("صاحي ☀️", MaterialTheme.colorScheme.primary, Icons.Rounded.WbSunny)
                    "prayed" -> Triple("صلّى ✓", MosqueEmerald, Icons.Rounded.CheckCircle)
                    "sleeping" -> Triple("نايم 😴", MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.Bedtime)
                    else -> Triple("بانتظار الرد", StreakGold, Icons.Rounded.Schedule)
                }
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
                        Icon(icon, contentDescription = badgeLabel, tint = badgeColor)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "إلى ${ping.receiverName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(ping.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        PillTag(
                            text = badgeLabel,
                            containerColor = badgeColor.copy(alpha = 0.16f),
                            contentColor = badgeColor
                        )
                    }
                }
            }
        }

        // Sent Reminders Log (Live Status!)
        if (sentReminders.isNotEmpty()) {
            item(key = "sent_rem_hdr") {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "التذكيرات التي أرسلتها")
            }
            items(sentReminders.take(8), key = { "sent_rem_${it.id}" }) { rem ->
                val prayed = rem.status == "prayed"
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
                        Icon(
                            if (prayed) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (prayed) MosqueEmerald else StreakGold
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "إلى ${rem.receiverName} • صلاة ${rem.prayerLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(rem.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PillTag(
                            text = if (prayed) "صلّى ✓" else "انتظار",
                            containerColor = if (prayed) MosqueEmerald.copy(alpha = 0.16f) else StreakGold.copy(alpha = 0.2f),
                            contentColor = if (prayed) MosqueEmerald else StreakGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedKhatmahTabContent(
    meta: CloudKhatmahMeta,
    juzMap: Map<Int, CloudKhatmahJuz>,
    myUid: String,
    onTapJuz: (Int) -> Unit,
    onCompleteMyJuz: (Int, Int) -> Unit
) {
    val completed = juzMap.values.count { it.status == "completed" }
    val reserved = juzMap.values.count { it.status == "reserved" }
    val available = (30 - completed - reserved).coerceAtLeast(0)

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
            Box(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                SohbaDrawableImage(resId = R.drawable.img_quran_banner, contentDescription = "الختمة الجماعية", modifier = Modifier.fillMaxSize())
                Box(modifier = Modifier.fillMaxSize().background(Color(0xD4063328)))
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "الختمة الجماعية رقم ${meta.roundNumber}",
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 24.sp,
                        color = Color(0xFFFCE6B5),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مكتمل: $completed • محجوز: $reserved • متاح: $available من ٣٠",
                        fontFamily = TajawalFontFamily,
                        fontSize = 12.5.sp,
                        color = Color.White
                    )
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { (completed / 30f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Text(
                    "اضغط على أي جزء متاح لحجزه وفتح المصحف مباشرة عند بدايته. الجزء المحجوز لا يُلمس إلا من صاحبه، والمكتمل مغلق نهائياً. وعند اكتمال ٣٠ جزءاً تُنشأ ختمة جديدة تلقائياً!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items((1..30).toList(), key = { "khatmah_juz_$it" }) { juzNumber ->
                val item = juzMap[juzNumber]
                val status = item?.status ?: "available"
                val isMine = item?.ownerUid == myUid && myUid.isNotBlank()

                val (bg, border, label) = when {
                    status == "completed" -> Triple(MosqueEmerald.copy(alpha = 0.18f), MosqueEmerald, "مكتمل ✓")
                    status == "reserved" && isMine -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary, "جزؤك • اقرأ")
                    status == "reserved" -> Triple(StreakGold.copy(alpha = 0.18f), StreakGold, "محجوز 🔒")
                    else -> Triple(MaterialTheme.colorScheme.surfaceContainerLowest, MaterialTheme.colorScheme.outlineVariant, "متاح")
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bg,
                    modifier = Modifier
                        .heightIn(min = 90.dp)
                        .border(if (isMine && status == "reserved") 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTapJuz(juzNumber) }
                        .testTag("juz_card_$juzNumber")
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("جزء $juzNumber", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(label, style = MaterialTheme.typography.labelSmall, color = border, fontWeight = FontWeight.SemiBold)
                        if (item != null && item.ownerName.isNotBlank()) {
                            Text(
                                item.ownerName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isMine && status == "reserved") {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "إنهاء ✓",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MosqueEmerald,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCompleteMyJuz(item.roundNumber, juzNumber) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalLeaderboardTabContent(
    members: List<CloudSohbaMember>,
    myUid: String,
    hideSelf: Boolean
) {
    val ranked = remember(members, myUid, hideSelf) {
        val list = if (hideSelf) members.filter { it.userId != myUid } else members
        list.sortedByDescending { it.xp }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "lb_banner") {
            SohbaMiniBanner(
                imageRes = R.drawable.img_daily_card_bg,
                title = "لوحة الشرف العالمية",
                subtitle = "تجمع نقاط كل أنشطتك تلقائياً: الصلاة • القرآن والختمة • المسابقات • الأسئلة • الأذكار والمهام"
            )
        }
        items(ranked.size, key = { "lb_${ranked[it].userId}" }) { index ->
            val r = ranked[index]
            val isMe = r.userId == myUid
            val medalColor = when (index) {
                0 -> StreakGold
                1 -> Color(0xFF9EA7AD)
                2 -> Color(0xFFCD7F32)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = if (isMe) 2.dp else 1.dp,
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
                    val safeRankLabel = r.publicDisplayLabel()
                    AvatarBadge(index = r.avatarIndex, name = safeRankLabel, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isMe) "$safeRankLabel (أنت)" else safeRankLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${computeLevel(r.xp).titleAr} • ${r.governorate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
fun CompetitionsTabContent(
    quizzes: List<QuizEntity>,
    attempts: List<QuizAttemptEntity>,
    onStartQuiz: (QuizEntity) -> Unit,
    completedQuizKeys: Set<String> = emptySet(),
    quizKeyFor: (QuizEntity) -> String = { "local_${it.id}" },
    completedResultFor: (QuizEntity) -> Triple<Int, Int, Int>? = { null }
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "comp_banner") {
            SohbaMiniBanner(
                imageRes = R.drawable.img_adhkar_tasbih,
                title = "المسابقات الدينية اليومية",
                subtitle = "محاولة واحدة لكل حساب • اختبر معلوماتك واكسب نقاطاً وأوسمة"
            )
        }
        if (quizzes.isEmpty()) {
            item(key = "comp_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "لا توجد مسابقات منشورة حالياً — اسحب للتحديث.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }
        items(quizzes, key = { "quiz_${quizKeyFor(it)}" }) { quiz ->
            val qKey = quizKeyFor(quiz)
            val isCompleted = qKey in completedQuizKeys
            val savedRes = if (isCompleted) completedResultFor(quiz) else null
            val isGlobal = quiz.id < 0
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCompleted) {
                        MosqueEmerald.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 0.dp else 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isGlobal) {
                                PillTag(
                                    text = "عالمي ✓",
                                    containerColor = MosqueEmerald,
                                    contentColor = Color.White
                                )
                            }
                            PillTag(text = quiz.categoryLabel)
                        }
                        PillTag(
                            text = if (isCompleted) "تمت المحاولة ✓" else "+${quiz.rewardXp} نقطة",
                            icon = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                            containerColor = if (isCompleted) MosqueEmerald else MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = if (isCompleted) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(quiz.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (quiz.description.isNotBlank()) {
                        Text(quiz.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (savedRes != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "نتيجتك: ${savedRes.first} / ${savedRes.second} • +${savedRes.third} نقطة (محاولة واحدة لكل حساب)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MosqueEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                            enabled = !isCompleted,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("start_quiz_${quiz.id}")
                        ) {
                            Text(if (isCompleted) "مكتملة ✓" else "ابدأ المسابقة")
                        }
                    }
                }
            }
        }
        if (attempts.isNotEmpty()) {
            item(key = "attempts_hdr") {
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
            SohbaDrawableImage(resId = imageRes, contentDescription = title, modifier = Modifier.fillMaxSize())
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
