package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.AdminRole
import com.example.ui.SohbaViewModel
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MosqueEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    vm: SohbaViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val prefs by vm.prefs.collectAsState()
    val adhkar by vm.adhkar.collectAsState()
    val quizzes by vm.quizzes.collectAsState()
    val members by vm.members.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val auditLogs by vm.auditLogs.collectAsState()
    val history by vm.prayerHistory.collectAsState()
    val dailyTasks by vm.dailyTasks.collectAsState()
    val appConfigs by vm.appConfigs.collectAsState()

    var selectedRole by remember { mutableStateOf(AdminRole.SUPER_ADMIN) }
    var section by remember { mutableIntStateOf(0) }
    val tabs = listOf("التحليلات", "المهام", "نصوص التطبيق", "الحسابات", "الأذكار", "المسابقات", "الإشعارات", "السجل")

    var editingConfig by remember { mutableStateOf<AppConfigEntity?>(null) }
    var editingMember by remember { mutableStateOf<SohbaMemberEntity?>(null) }
    var showAddMember by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("لوحة تحكم المشرفين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "المشرف الحالي: ${prefs.activeAdminName.ifBlank { selectedRole.labelAr }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Role Picker
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminRole.entries) { role ->
                    FilterChip(
                        selected = selectedRole == role,
                        onClick = { selectedRole = role },
                        label = { Text(role.labelAr) },
                        leadingIcon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.size) { idx ->
                    val active = section == idx
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { section = idx }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                            Text(tabs[idx], style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when (section) {
                // Analytics
                0 -> {
                    val loggedCount = history.count { it.statusKey == "on_time" || it.statusKey == "in_mosque" }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("الأعضاء النشطون", "${members.count { it.isActive }}", Icons.Rounded.Group, Modifier.weight(1f))
                                StatCard("المهام اليومية", "${dailyTasks.size}", Icons.Rounded.Checklist, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("عدد الأذكار", "${adhkar.size}", Icons.Rounded.MenuBook, Modifier.weight(1f))
                                StatCard("المسابقات", "${quizzes.size}", Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("نصوص قابلة للتعديل", "${appConfigs.size}", Icons.Rounded.EditNote, Modifier.weight(1f))
                                StatCard("صلوات مسجلة", "$loggedCount", Icons.Rounded.Mosque, Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    "تحكم كامل ومباشر: كل تعديل في «المهام» أو «نصوص التطبيق» أو «الحسابات» أو «الأذكار» أو «المسابقات» ينعكس فوراً في التطبيق ويُسجل في سجل العمليات باسم المشرف.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }

                // Tasks Manager (المهام اليومية)
                1 -> {
                    var title by remember { mutableStateOf("") }
                    var desc by remember { mutableStateOf("") }
                    var category by remember { mutableStateOf("الصلاة") }
                    var xpStr by remember { mutableStateOf("25") }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(22.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إضافة مهمة يومية جديدة للصحبة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المهمة") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("تفاصيل أو فضل المهمة") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = xpStr, onValueChange = { xpStr = it.filter { c -> c.isDigit() } }, label = { Text("النقاط") }, modifier = Modifier.width(100.dp))
                                    }
                                    Button(
                                        onClick = {
                                            vm.adminAddTask(title, desc, category, xpStr.toIntOrNull() ?: 20, selectedRole)
                                            title = ""; desc = ""; xpStr = "25"
                                        },
                                        enabled = title.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("نشر المهمة فوراً") }
                                }
                            }
                        }
                        items(dailyTasks, key = { it.id }) { t ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${t.category} • +${t.xpReward} نقطة • أضافها: ${t.createdBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { vm.adminDeleteTask(t.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المهمة", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Editable App Copy (كل كلمة وكل حرف!)
                2 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            SectionHeader(
                                title = "تعديل نصوص وروابط التطبيق مباشرة",
                                subtitle = "اضغط على أي بند لتعديل نصه أو رابطه فوراً"
                            )
                        }
                        items(appConfigs, key = { it.key }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { editingConfig = entry }
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PillTag(entry.section)
                                        Spacer(Modifier.height(4.dp))
                                        Text(entry.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(entry.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Full Accounts Control
                3 -> {
                    var currentXpEdit by remember(prefs.totalXp) { mutableStateOf(prefs.totalXp.toString()) }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("الحساب النشط على الجهاز: ${prefs.userName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = currentXpEdit,
                                            onValueChange = { currentXpEdit = it.filter { c -> c.isDigit() } },
                                            label = { Text("تعديل النقاط") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(onClick = { vm.adminSetCurrentUserXp(currentXpEdit.toIntOrNull() ?: prefs.totalXp) }, modifier = Modifier.heightIn(min = 52.dp)) {
                                            Text("تحديث")
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SectionHeader(
                                title = "إدارة حسابات الأعضاء",
                                actionLabel = "+ حساب جديد",
                                onAction = { showAddMember = true }
                            )
                        }
                        items(members, key = { it.id }) { m ->
                            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${m.xp} نقطة • سلسلة ${m.streakDays} ي • ${if (m.isActive) "نشط" else "موقوف"}", style = MaterialTheme.typography.bodySmall, color = if (m.isActive) MosqueEmerald else MaterialTheme.colorScheme.error)
                                        }
                                        IconButton(onClick = { editingMember = m }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل الحساب", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(onClick = { vm.adminDeleteMember(m, selectedRole) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الحساب", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(onClick = { vm.adminAdjustMemberXp(m, 50, selectedRole) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+50 نقطة") }
                                        TextButton(onClick = { vm.adminAdjustMemberXp(m, -20, selectedRole) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("-20 نقطة") }
                                        Spacer(Modifier.weight(1f))
                                        Text(if (m.isActive) "مفعّل" else "معطّل", style = MaterialTheme.typography.labelSmall)
                                        Switch(checked = m.isActive, onCheckedChange = { vm.adminToggleMember(m, selectedRole) })
                                    }
                                }
                            }
                        }
                    }
                }

                // Adhkar Content CRUD
                4 -> {
                    var text by remember { mutableStateOf("") }
                    var ref by remember { mutableStateOf("") }
                    var countStr by remember { mutableStateOf("3") }
                    var catIdx by remember { mutableIntStateOf(0) }
                    val cat = SeedData.adhkarCategories[catIdx]

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إضافة ذكر جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(SeedData.adhkarCategories.size) { i ->
                                            FilterChip(selected = catIdx == i, onClick = { catIdx = i }, label = { Text(SeedData.adhkarCategories[i].second) }, modifier = Modifier.heightIn(min = 48.dp))
                                        }
                                    }
                                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("نص الذكر") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("المصدر") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = countStr, onValueChange = { countStr = it.filter { c -> c.isDigit() } }, label = { Text("العدد") }, modifier = Modifier.width(90.dp))
                                    }
                                    Button(
                                        onClick = {
                                            vm.adminAddDhikr(cat.first, cat.second, text, ref, countStr.toIntOrNull() ?: 1, "", selectedRole)
                                            text = ""; ref = ""; countStr = "3"
                                        },
                                        enabled = text.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("حفظ وإضافة") }
                                }
                            }
                        }
                        items(adhkar, key = { it.id }) { item ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PillTag(item.categoryLabel)
                                        Spacer(Modifier.height(4.dp))
                                        Text(item.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                    }
                                    IconButton(onClick = { vm.adminDeleteDhikr(item.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف الذكر", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Quizzes CRUD
                5 -> {
                    var title by remember { mutableStateOf("") }
                    var qText by remember { mutableStateOf("") }
                    var optA by remember { mutableStateOf("") }
                    var optB by remember { mutableStateOf("") }
                    var optC by remember { mutableStateOf("") }
                    var optD by remember { mutableStateOf("") }
                    var correct by remember { mutableIntStateOf(0) }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إنشاء مسابقة جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المسابقة") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("السؤال الأول") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("الخيار ١") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("الخيار ٢") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("الخيار ٣") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("الخيار ٤") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (0..3).forEach { i ->
                                            FilterChip(selected = correct == i, onClick = { correct = i }, label = { Text("صحيح: ${i + 1}") }, modifier = Modifier.heightIn(min = 48.dp))
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            vm.adminCreateQuiz(
                                                title = title, category = "مسابقة مشرف", rewardXp = 100, seconds = 20,
                                                questionText = qText, options = listOf(optA, optB, optC, optD),
                                                correctIndex = correct, explanation = "تمت إضافته من لوحة المشرفين", role = selectedRole
                                            )
                                            title = ""; qText = ""; optA = ""; optB = ""; optC = ""; optD = ""
                                        },
                                        enabled = title.isNotBlank() && qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("نشر المسابقة") }
                                }
                            }
                        }
                        items(quizzes, key = { it.id }) { q ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(q.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${q.categoryLabel} • +${q.rewardXp} نقطة", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { vm.adminDeleteQuiz(q.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المسابقة", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Announcements
                6 -> {
                    var title by remember { mutableStateOf("") }
                    var body by remember { mutableStateOf("") }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(shape = RoundedCornerShape(20.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إرسال إشعار عام للجميع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الإشعار") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("نص الرسالة") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            vm.adminSendAnnouncement(title, body, "الجميع", selectedRole)
                                            title = ""; body = ""
                                        },
                                        enabled = title.isNotBlank() && body.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("إرسال الآن") }
                                }
                            }
                        }
                        items(announcements, key = { it.id }) { a ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(a.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(a.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { vm.adminDeleteAnnouncement(a.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف الإشعار", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Audit Log
                else -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            SectionHeader(
                                title = "سجل عمليات المشرفين",
                                actionLabel = if (auditLogs.isNotEmpty()) "مسح السجل" else null,
                                onAction = { vm.adminClearLogs() }
                            )
                        }
                        items(auditLogs, key = { it.id }) { log ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(log.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        PillTag(log.roleLabel)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit App Config Text Dialog
    editingConfig?.let { entry ->
        var value by remember { mutableStateOf(entry.value) }
        AlertDialog(
            onDismissRequest = { editingConfig = null },
            title = { Text("تعديل: ${entry.labelAr}") },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminUpdateConfig(entry, value, selectedRole)
                    editingConfig = null
                }, enabled = value.isNotBlank()) { Text("حفظ وتطبيق فوراً") }
            },
            dismissButton = { TextButton(onClick = { editingConfig = null }) { Text("إلغاء") } }
        )
    }

    // Add Member Dialog
    if (showAddMember) {
        var name by remember { mutableStateOf("") }
        var xp by remember { mutableStateOf("100") }
        var streak by remember { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text("إضافة حساب عضو جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = xp, onValueChange = { xp = it.filter { c -> c.isDigit() } }, label = { Text("النقاط المبدئية") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = streak, onValueChange = { streak = it.filter { c -> c.isDigit() } }, label = { Text("أيام السلسلة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminAddMember(name, xp.toIntOrNull() ?: 0, streak.toIntOrNull() ?: 0, selectedRole)
                    showAddMember = false
                }, enabled = name.isNotBlank()) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text("إلغاء") } }
        )
    }

    // Edit Member Dialog
    editingMember?.let { m ->
        var name by remember { mutableStateOf(m.name) }
        var xp by remember { mutableStateOf(m.xp.toString()) }
        var streak by remember { mutableStateOf(m.streakDays.toString()) }
        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text("تعديل بيانات العضو") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = xp, onValueChange = { xp = it.filter { c -> c.isDigit() } }, label = { Text("إجمالي النقاط") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = streak, onValueChange = { streak = it.filter { c -> c.isDigit() } }, label = { Text("أيام السلسلة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminUpdateMember(m, name, xp.toIntOrNull() ?: m.xp, streak.toIntOrNull() ?: m.streakDays, selectedRole)
                    editingMember = null
                }, enabled = name.isNotBlank()) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingMember = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
