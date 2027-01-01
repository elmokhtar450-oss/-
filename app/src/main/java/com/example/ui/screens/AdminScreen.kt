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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.cloud.CloudAppConfig
import com.example.data.cloud.CloudConstants
import com.example.data.cloud.CloudQuizAttempt
import com.example.data.cloud.CloudUserProfile
import com.example.data.local.*
import com.example.data.model.AdminRole
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.GlobalRefreshContainer
import com.example.ui.components.GlobalRefreshIconButton
import com.example.ui.components.PillTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.StreakGold
import com.example.util.AdminAccessLevel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    vm: SohbaViewModel,
    onBack: () -> Unit,
    cloudVm: CloudSyncViewModel? = null
) {
    BackHandler(onBack = onBack)

    val prefs by vm.prefs.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()
    val adhkar by vm.adhkar.collectAsState()
    val quizzes by vm.quizzes.collectAsState()
    val members by vm.members.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val auditLogs by vm.auditLogs.collectAsState()
    val history by vm.prayerHistory.collectAsState()
    val dailyTasks by vm.dailyTasks.collectAsState()
    val appConfigs by vm.appConfigs.collectAsState()
    val dailyPosts by vm.dailyPosts.collectAsState()
    val fajrWakeups by vm.fajrWakeups.collectAsState()

    val cloudUsers by (cloudVm?.adminUsers?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudUsersError by (cloudVm?.adminUsersError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val cloudUsersLoading by (cloudVm?.adminUsersLoading?.collectAsState() ?: remember { mutableStateOf(false) })
    val cloudDir by (cloudVm?.sohbaDirectory?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudGlobalQuizzes by (cloudVm?.globalQuizzes?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudGlobalAdhkar by (cloudVm?.globalAdhkar?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudDailyTasks by (cloudVm?.dailyTasks?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudDailyPosts by (cloudVm?.dailyProgramPosts?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudQuizAttempts by (cloudVm?.adminQuizAttempts?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudQuizAttemptsError by (cloudVm?.adminQuizAttemptsError?.collectAsState() ?: remember { mutableStateOf<String?>(null) })
    val cloudQuizAttemptsLoading by (cloudVm?.adminQuizAttemptsLoading?.collectAsState() ?: remember { mutableStateOf(false) })
    val cloudWakeups by (cloudVm?.fajrWakeups?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudSentWakeupPings by (cloudVm?.sentWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val cloudAdminAllWakeupPings by (cloudVm?.adminAllWakeupPings?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val allAdminWakeupPings = remember(cloudSentWakeupPings, cloudAdminAllWakeupPings) {
        (cloudAdminAllWakeupPings + cloudSentWakeupPings)
            .distinctBy { it.id.ifBlank { "${it.receiverUid}_${it.createdAt?.seconds}" } }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val todayDateKey by vm.todayDateKey.collectAsState()
    val myAdminUid = cloudVm?.uid.orEmpty()
    val attemptsByUser = remember(cloudQuizAttempts) { cloudQuizAttempts.groupBy { it.userId } }
    val uniqueAdhkarCount = remember(adhkar, cloudGlobalAdhkar) {
        SeedData.AdhkarNormalizer.deduplicate(cloudGlobalAdhkar.map { it.entity } + adhkar).size
    }
    val isLiveCloudAdmin by (cloudVm?.isCloudAdminState?.collectAsState() ?: remember { mutableStateOf(false) })
    val isPrimaryCloudAdmin = cloudVm?.isPrimaryCloudAdmin == true
    val adminUids by (cloudVm?.adminUids?.collectAsState() ?: remember { mutableStateOf(emptySet()) })
    val currentGoogleEmail = cloudVm?.userEmail.orEmpty()

    val allQuestions by vm.allQuestions.collectAsState()
    val accessLevel by vm.adminAccessLevel.collectAsState()
    val isFullAdmin = accessLevel == AdminAccessLevel.SUPER_ADMIN ||
        (accessLevel == AdminAccessLevel.NONE && isLiveCloudAdmin)
    val selectedRole = if (isFullAdmin) AdminRole.SUPER_ADMIN else AdminRole.CONTENT_ADMIN

    val visibleTabs = remember(isFullAdmin) {
        if (isFullAdmin) {
            listOf(
                0 to "التحليلات",
                3 to "نداء الفجر",
                5 to "الحسابات",
                10 to "التحديثات",
                8 to "الإرسال",
                1 to "المهام",
                2 to "البرنامج اليومي",
                6 to "الأذكار",
                7 to "المسابقات",
                4 to "نصوص التطبيق",
                9 to "السجل"
            )
        } else {
            listOf(
                3 to "نداء الفجر",
                2 to "البرنامج اليومي",
                6 to "الأذكار",
                7 to "المسابقات"
            )
        }
    }
    var activeTabId by remember(visibleTabs) { mutableIntStateOf(visibleTabs.first().first) }

    var editingConfig by remember { mutableStateOf<AppConfigEntity?>(null) }
    var editingMember by remember { mutableStateOf<SohbaMemberEntity?>(null) }
    var showAddMember by remember { mutableStateOf(false) }
    var managingQuiz by remember { mutableStateOf<QuizEntity?>(null) }
    var editingQuiz by remember { mutableStateOf<QuizEntity?>(null) }
    var editingCloudQuiz by remember { mutableStateOf<com.example.data.cloud.CloudGlobalQuizItem?>(null) }
    var editingDailyPost by remember { mutableStateOf<DailyProgramPostEntity?>(null) }
    var editingCloudDailyPost by remember { mutableStateOf<com.example.data.cloud.CloudDailyProgramPost?>(null) }
    var pendingBanUser by remember { mutableStateOf<CloudUserProfile?>(null) }
    var viewingQuizHistoryUser by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showPurgeAllDialog by remember { mutableStateOf(false) }
    var previewUpdatePolicy by remember { mutableStateOf<com.example.data.cloud.AppUpdatePolicy?>(null) }
    val adminSnackbarHostState = remember { SnackbarHostState() }
    val adminToast by vm.toastMessage.collectAsState()
    LaunchedEffect(adminToast) {
        adminToast?.let {
            adminSnackbarHostState.showSnackbar(it)
            vm.consumeToast()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(adminSnackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Illustrated Emerald & Gold Admin Control Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp)
            ) {
                SohbaDrawableImage(
                    resId = R.drawable.img_prayer_night,
                    contentDescription = "لوحة التحكم",
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xD9052B22), Color(0xF0031C16))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("admin_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = Color.White
                                )
                            }
                            Column {
                                Text(
                                    "لوحة التحكم والإشراف",
                                    fontFamily = ArefRuqaaFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFCE6B5)
                                )
                                Text(
                                    prefs.activeAdminName.ifBlank { if (isFullAdmin) "الإدارة العامة" else "مشرف المحتوى والإيقاظ" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                            }
                        }
                        GlobalRefreshIconButton(
                            isRefreshing = isRefreshing,
                            onRefresh = {
                                vm.refreshAppData {
                                    if (isLiveCloudAdmin) cloudVm?.reloadAdminUsers()
                                    cloudVm?.refreshAppConfigNow(showToast = activeTabId == 10)
                                }
                            },
                            testTag = "admin_refresh_button"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillTag(
                            text = if (isFullAdmin) "مشرف عام" else "مشرف محتوى",
                            icon = Icons.Rounded.AdminPanelSettings,
                            containerColor = Color(0xFFE7BE6A),
                            contentColor = Color(0xFF2B1C00)
                        )
                        PillTag(
                            text = if (isLiveCloudAdmin) "مزامنة عالمية ✓" else "وضع محلي",
                            icon = if (isLiveCloudAdmin) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            containerColor = if (isLiveCloudAdmin) Color(0xFF0E6E58) else Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White
                        )
                    }
                }
            }

            // Icon-tagged Tab Bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleTabs, key = { "admin_tab_${it.first}" }) { (tabId, label) ->
                    val active = activeTabId == tabId
                    val tabIcon = adminTabIcon(tabId)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        shadowElevation = if (active) 2.dp else 0.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { activeTabId = tabId }
                            .testTag("admin_tab_$tabId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = tabIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            GlobalRefreshContainer(
                isRefreshing = isRefreshing,
                onRefresh = {
                    vm.refreshAppData {
                        if (isLiveCloudAdmin) cloudVm?.reloadAdminUsers()
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
            when (activeTabId) {
                // Analytics
                0 -> {
                    val loggedCount = history.count { it.statusKey == "on_time" || it.statusKey == "in_mosque" }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item(key = "cloud_admin_status") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isLiveCloudAdmin) MosqueEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        if (isLiveCloudAdmin) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = if (isLiveCloudAdmin) MosqueEmerald else MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        if (isLiveCloudAdmin) "مزامنة عالمية مفعّلة ✓ كل تعديل هنا يظهر فوراً في كل هاتف حول العالم"
                                        else "وضع محلي حالياً — يقدر المشرف الأساسي يفعّل حسابك مرة واحدة من تبويب «الحسابات» لتشتغل المزامنة العالمية لكل الهواتف",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        item(key = "stat_row_1") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("حسابات العالم", "${if (cloudUsers.isNotEmpty()) cloudUsers.size else cloudDir.size}", Icons.Rounded.Public, Modifier.weight(1f))
                                StatCard("المهام اليومية", "${dailyTasks.size + cloudDailyTasks.size}", Icons.Rounded.Checklist, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("الأذكار (غير مكررة)", "$uniqueAdhkarCount", Icons.Rounded.MenuBook, Modifier.weight(1f))
                                StatCard("المسابقات", "${quizzes.size + cloudGlobalQuizzes.size}", Icons.Rounded.EmojiEvents, Modifier.weight(1f))
                            }
                        }
                        item(key = "stat_row_3") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("بنود البرنامج اليومي", "${dailyPosts.size}", Icons.Rounded.AutoAwesome, Modifier.weight(1f))
                                StatCard("قائمة إيقاظ الفجر", "${fajrWakeups.size}", Icons.Rounded.AlarmOn, Modifier.weight(1f))
                            }
                        }
                        item(key = "stat_row_4") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("نصوص قابلة للتعديل", "${appConfigs.size}", Icons.Rounded.EditNote, Modifier.weight(1f))
                                StatCard("صلوات مسجلة", "$loggedCount", Icons.Rounded.Mosque, Modifier.weight(1f))
                            }
                        }
                        item(key = "stat_row_5") {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                StatCard("محاولات المسابقات", "${cloudQuizAttempts.size}", Icons.Rounded.HistoryEdu, Modifier.weight(1f))
                                StatCard("مشاركون بالمسابقات", "${attemptsByUser.size}", Icons.Rounded.Groups, Modifier.weight(1f))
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
                                            val xp = xpStr.toIntOrNull() ?: 20
                                            vm.adminAddTask(title, desc, category, xp, selectedRole)
                                            if (isLiveCloudAdmin) {
                                                cloudVm?.adminSaveTask(title, desc, category, xp)
                                            }
                                            title = ""; desc = ""; xpStr = "25"
                                        },
                                        enabled = title.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text(if (isLiveCloudAdmin) "نشر المهمة لكل الهواتف فوراً" else "نشر المهمة فوراً") }
                                }
                            }
                        }
                        if (cloudDailyTasks.isNotEmpty()) {
                            item(key = "cloud_tasks_hdr") {
                                SectionHeader(title = "مهام عالمية ظاهرة للجميع (${cloudDailyTasks.size})")
                            }
                            items(cloudDailyTasks, key = { "ctask_${it.id}" }) { ct ->
                                Surface(shape = RoundedCornerShape(16.dp), color = MosqueEmerald.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            PillTag("عالمي ✓ • ${ct.category}", containerColor = MosqueEmerald, contentColor = androidx.compose.ui.graphics.Color.White)
                                            Spacer(Modifier.height(4.dp))
                                            Text(ct.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            if (ct.description.isNotBlank()) {
                                                Text(ct.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text("+${ct.xpReward} نقطة", style = MaterialTheme.typography.labelSmall, color = MosqueEmerald)
                                        }
                                        if (isLiveCloudAdmin) {
                                            IconButton(onClick = { cloudVm?.adminDeleteTask(ct.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف المهمة عالمياً", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(dailyTasks, key = { "task_${it.id}" }) { t ->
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

                // Daily 15-Item Program Manager (أضف أي شيء للبرنامج اليومي!)
                2 -> {
                    val types = listOf(
                        "hadith" to "حديث اليوم",
                        "allah_name" to "اسم من أسماء الله",
                        "quiz_religion" to "سؤال ديني",
                        "quiz_general" to "سؤال معلومات عامة",
                        "wird" to "ورد يومي",
                        "dhikr_3x" to "ذكر ٣ مرات"
                    )
                    var selectedTypeIdx by remember { mutableIntStateOf(0) }
                    val selectedType = types[selectedTypeIdx]
                    val isQuestion = selectedType.first == "quiz_religion" || selectedType.first == "quiz_general"
                    val isDhikr3x = selectedType.first == "dhikr_3x"

                    var title by remember { mutableStateOf("") }
                    var content by remember { mutableStateOf("") }
                    var secondary by remember { mutableStateOf("") }
                    var optA by remember { mutableStateOf("") }
                    var optB by remember { mutableStateOf("") }
                    var optC by remember { mutableStateOf("") }
                    var optD by remember { mutableStateOf("") }
                    var correctIdx by remember { mutableIntStateOf(0) }
                    var targetStr by remember { mutableStateOf("33") }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "daily_add_form") {
                            Card(shape = RoundedCornerShape(22.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إضافة بند جديد للبرنامج اليومي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(types.size, key = { "ptype_$it" }) { i ->
                                            FilterChip(
                                                selected = selectedTypeIdx == i,
                                                onClick = { selectedTypeIdx = i },
                                                label = { Text(types[i].second) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = title,
                                        onValueChange = { title = it },
                                        label = { Text(if (selectedType.first == "allah_name") "اسم الله (مثال: الرَّحِيمُ)" else "العنوان") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = content,
                                        onValueChange = { content = it },
                                        label = { Text(if (isQuestion) "نص السؤال" else "المحتوى الرئيسي / الحديث / الذكر") },
                                        minLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = secondary,
                                        onValueChange = { secondary = it },
                                        label = { Text(if (isQuestion) "شرح الإجابة" else "المصدر / الدعاء / الفضل") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (isQuestion) {
                                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("الخيار ١") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("الخيار ٢") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("الخيار ٣") }, modifier = Modifier.fillMaxWidth())
                                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("الخيار ٤") }, modifier = Modifier.fillMaxWidth())
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            (0..3).forEach { i ->
                                                FilterChip(
                                                    selected = correctIdx == i,
                                                    onClick = { correctIdx = i },
                                                    label = { Text("صحيح: ${i + 1}") },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (isDhikr3x) {
                                        OutlinedTextField(
                                            value = targetStr,
                                            onValueChange = { targetStr = it.filter { c -> c.isDigit() } },
                                            label = { Text("العدد المطلوب") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val optsList = if (isQuestion) listOf(optA, optB, optC, optD).filter { it.isNotBlank() } else emptyList()
                                            val opts = optsList.joinToString("|")
                                            vm.adminAddDailyPost(
                                                typeKey = selectedType.first,
                                                title = title,
                                                content = content,
                                                secondaryText = secondary,
                                                optionsPipe = opts,
                                                correctIndex = correctIdx,
                                                targetCount = targetStr.toIntOrNull() ?: 33,
                                                role = selectedRole
                                            )
                                            if (isLiveCloudAdmin) {
                                                cloudVm?.adminSaveDailyProgramPost(
                                                    sectionKey = selectedType.first,
                                                    title = title,
                                                    body = content,
                                                    subtitle = secondary,
                                                    optionsJson = if (isQuestion) com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(optsList) else "",
                                                    correctIndex = if (isQuestion) correctIdx else -1,
                                                    answerText = secondary
                                                )
                                            }
                                            title = ""; content = ""; secondary = ""; optA = ""; optB = ""; optC = ""; optD = ""
                                        },
                                        enabled = title.isNotBlank() && content.isNotBlank() && (!isQuestion || (optA.isNotBlank() && optB.isNotBlank())),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text(if (isLiveCloudAdmin) "نشر لكل الحسابات فوراً ✓" else "نشر في التطبيق فوراً") }
                                }
                            }
                        }
                        val cloudOnlyPosts = cloudDailyPosts.filter {
                            it.sectionKey != com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ &&
                                it.sectionKey != com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q &&
                                it.sectionKey != com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_DHIKR
                        }
                        if (cloudOnlyPosts.isNotEmpty()) {
                            item(key = "cloud_dposts_hdr") {
                                SectionHeader(title = "منشورات عالمية لكل الحسابات (${cloudOnlyPosts.size})")
                            }
                            items(cloudOnlyPosts, key = { "cdpost_${it.id}" }) { cp ->
                                val typeLabel = types.firstOrNull { it.first == cp.sectionKey }?.second ?: cp.sectionKey
                                Surface(shape = RoundedCornerShape(16.dp), color = MosqueEmerald.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            PillTag("عالمي • $typeLabel", containerColor = MosqueEmerald, contentColor = androidx.compose.ui.graphics.Color.White)
                                            Spacer(Modifier.height(4.dp))
                                            Text(cp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(cp.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (isLiveCloudAdmin) {
                                            IconButton(
                                                onClick = { editingCloudDailyPost = cp },
                                                modifier = Modifier.testTag("edit_cloud_post_${cp.id}")
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل عالمياً", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { cloudVm?.adminDeleteDailyProgramPost(cp.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف عالمياً", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(dailyPosts, key = { "dpost_${it.id}" }) { post ->
                            val typeLabel = types.firstOrNull { it.first == post.typeKey }?.second ?: post.typeKey
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PillTag(typeLabel)
                                        Spacer(Modifier.height(4.dp))
                                        Text(post.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(post.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { editingDailyPost = post },
                                        modifier = Modifier.testTag("edit_local_post_${post.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل البند", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { vm.adminDeleteDailyPost(post.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف البند", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin-Only Fajr Wake-Up Control Center (available in BOTH Admin Panels)
                3 -> {
                    var wakeSearch by remember { mutableStateOf("") }
                    val adminMembers = remember(cloudUsers, cloudDir, wakeSearch, myAdminUid) {
                        val merged = linkedMapOf<String, Triple<String, String, Boolean>>() // uid -> (name, subtitle, isAwakeOrPrayedFajr)
                        cloudDir.forEach { m ->
                            if (m.userId.isNotBlank() && m.userId != myAdminUid && m.activeAccount) {
                                val sub = listOfNotNull(
                                    m.maskedPhoneDisplay().takeIf { it.isNotBlank() },
                                    m.governorate.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                merged[m.userId] = Triple(
                                    m.displayName.ifBlank { m.publicDisplayLabel() },
                                    sub,
                                    m.hasPrayedToday("fajr", todayDateKey)
                                )
                            }
                        }
                        cloudUsers.forEach { u ->
                            val tUid = u.userId.ifBlank { u.id }
                            if (tUid.isNotBlank() && tUid != myAdminUid && u.activeAccount) {
                                val sub = listOfNotNull(
                                    u.governorate.takeIf { it.isNotBlank() },
                                    u.country.takeIf { it.isNotBlank() }
                                ).joinToString("، ")
                                val prev = merged[tUid]
                                merged[tUid] = Triple(
                                    u.displayName.ifBlank { prev?.first ?: "عضو الصحبة" },
                                    sub.ifBlank { prev?.second.orEmpty() },
                                    prev?.third ?: false
                                )
                            }
                        }
                        val q = wakeSearch.trim().lowercase()
                        merged.entries.filter { (_, triple) ->
                            q.isEmpty() || triple.first.lowercase().contains(q) || triple.second.lowercase().contains(q)
                        }
                    }
                    val awakeUidsToday = remember(cloudDir, allAdminWakeupPings, cloudWakeups, todayDateKey) {
                        buildSet {
                            cloudDir.forEach { if (it.hasPrayedToday("fajr", todayDateKey)) add(it.userId) }
                            allAdminWakeupPings.forEach {
                                if (it.dateKey == todayDateKey && it.status in listOf("awake", "prayed")) add(it.receiverUid)
                            }
                            cloudWakeups.forEach {
                                if (it.dateKey == todayDateKey && (it.status == "prayed" || it.message.contains("خلاص صحي"))) {
                                    add(it.userId)
                                }
                            }
                        }
                    }
                    val waitingWakeRequests = remember(cloudWakeups, awakeUidsToday) {
                        cloudWakeups.filter { entry ->
                            entry.status == "waiting" &&
                                !entry.message.contains("خلاص صحي") &&
                                entry.userId !in awakeUidsToday
                        }
                    }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isLiveCloudAdmin) {
                            item(key = "wake_admin_cloud_warn") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                        Text(
                                            "تنبيه: لتشغيل المنبه الفوري على هواتف المستخدمين وإرسال نداء «أنت صاحي؟» يجب أن يكون حسابك مفعّلاً كمشرف عالمي من حساب المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL}) في تبويب «الحسابات».",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "fajr_broadcast_card") {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("مركز إيقاظ الفجر (للمشرفين فقط)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            PillTag(
                                                text = "${waitingWakeRequests.size} منتظر",
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                            PillTag(
                                                text = "${awakeUidsToday.size} صحي ✓",
                                                containerColor = MosqueEmerald.copy(alpha = 0.16f),
                                                contentColor = MosqueEmerald
                                            )
                                        }
                                    }
                                    Text(
                                        "بمجرد ما العضو يدوس «صاحي» أو «صلّيت» أو يوطّي الصوت، طلبه بيتمسح تلقائياً من قائمة الانتظار، وبيظهر هنا «خلاص صحي ✓» والتصحية بتتقفل له.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            vm.adminSendWakeupBroadcast(selectedRole)
                                            if (isLiveCloudAdmin) {
                                                cloudVm?.adminSaveAnnouncement(
                                                    title = "نداء إيقاظ لصلاة الفجر ⏰",
                                                    body = "الصلاة خير من النوم 🤍 قوم يلا صلِّ الفجر!",
                                                    priority = "urgent"
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("admin_fajr_broadcast_btn")
                                    ) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isLiveCloudAdmin) "إرسال نداء إيقاظ الفجر للجميع عالمياً" else "إرسال نداء إيقاظ الفجر محلياً", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Section 1: Cloud "مين عايز يصحى للفجر" waiting requests (awake users are automatically removed!)
                        item(key = "cloud_wake_req_hdr") {
                            SectionHeader(
                                title = "طلبات «مين عايز يصحى للفجر» (${waitingWakeRequests.size})",
                                subtitle = "يظهر فقط من لم يصحَ بعد — وأول ما يدوس «صحيت» طلبه يتمسح تلقائياً"
                            )
                        }
                        if (waitingWakeRequests.isEmpty()) {
                            item(key = "cloud_wake_req_empty") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "لا توجد طلبات انتظار حالياً — كل من صحى تم مسح طلبه وإغلاق التصحيّة له ✓",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(waitingWakeRequests, key = { "admin_cfw_${it.id}" }) { entry ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(
                                                Icons.Rounded.Alarm,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.displayName.ifBlank { "عضو الصحبة" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                                if (entry.governorate.isNotBlank()) {
                                                    Text(entry.governorate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            IconButton(onClick = { cloudVm?.deleteFajrWakeup(entry.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف الطلب", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        if (entry.message.isNotBlank()) {
                                            Text(entry.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (entry.userId != myAdminUid && entry.userId.isNotBlank()) {
                                            Button(
                                                onClick = {
                                                    cloudVm?.sendUrgentWakeupAlarm(
                                                        receiverUid = entry.userId,
                                                        receiverName = entry.displayName.ifBlank { "عضو الصحبة" },
                                                        customMessage = "يلا اصحى لصلاة الفجر! الإدارة بتصحّيك ⏰"
                                                    )
                                                },
                                                enabled = isLiveCloudAdmin,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_wake_req_${entry.id}")
                                            ) {
                                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("صحّيه الآن 🔔", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 2: All Members — "أنت صاحي؟"
                        item(key = "admin_all_members_wake_hdr") {
                            Spacer(Modifier.height(6.dp))
                            SectionHeader(
                                title = "كل الأعضاء — «أنت صاحي؟» (${adminMembers.size})",
                                subtitle = "أرسل منبه إيقاظ فوري لأي عضو نشط في التطبيق"
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = wakeSearch,
                                onValueChange = { wakeSearch = it },
                                label = { Text("ابحث بالاسم أو المحافظة") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wake_search_input")
                            )
                        }
                        if (adminMembers.isEmpty()) {
                            item(key = "admin_all_members_wake_empty") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "لا يوجد أعضاء مطابقون حالياً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(adminMembers, key = { "admin_wm_${it.key}" }) { (targetUid, info) ->
                                val (memberName, memberSub, prayedFajr) = info
                                val isAwakeLocked = targetUid in awakeUidsToday
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isAwakeLocked) MosqueEmerald.copy(alpha = 0.08f)
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (memberSub.isNotBlank()) {
                                                Text(memberSub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            if (isAwakeLocked) {
                                                Text(
                                                    if (prayedFajr) "صلّى الفجر اليوم ✓ — التصحية مقفولة"
                                                    else "خلاص صحي اليوم ✓ — التصحية مقفولة",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MosqueEmerald,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                        if (isAwakeLocked) {
                                            OutlinedButton(
                                                onClick = {},
                                                enabled = false,
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_awake_locked_$targetUid")
                                            ) {
                                                Icon(Icons.Rounded.Lock, contentDescription = "التصحية مقفولة", tint = MosqueEmerald, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("خلاص صحي ✓", style = MaterialTheme.typography.labelMedium, color = MosqueEmerald, fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    cloudVm?.sendUrgentWakeupAlarm(
                                                        receiverUid = targetUid,
                                                        receiverName = memberName,
                                                        customMessage = "أنت صاحي ولا لأ؟ يلا اصحى لصلاة الفجر ⏰"
                                                    )
                                                },
                                                enabled = isLiveCloudAdmin,
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_ping_member_$targetUid")
                                            ) {
                                                Icon(Icons.Rounded.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("أنت صاحي؟", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 3: All Admin Sent Wake-Up Pings & Live Replies
                        if (allAdminWakeupPings.isNotEmpty()) {
                            item(key = "admin_sent_wake_hdr") {
                                Spacer(Modifier.height(6.dp))
                                SectionHeader(title = "سجل نداءات «أنت صاحي» والردود (${allAdminWakeupPings.size})")
                            }
                            items(allAdminWakeupPings.take(25), key = { "admin_sw_${it.id}" }) { ping ->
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
                                            Text("إلى ${ping.receiverName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                    }
                }

                // Live Editable App Copy (كل كلمة وكل حرف!)
                4 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "cfg_header") {
                            SectionHeader(
                                title = "تعديل نصوص وروابط التطبيق مباشرة",
                                subtitle = "اضغط على أي بند لتعديل نصه أو رابطه فوراً"
                            )
                        }
                        items(appConfigs, key = { "cfg_${it.key}" }) { entry ->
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

                // Full Global Accounts Control (NO useless local dummy accounts!)
                5 -> {
                    var searchQuery by remember { mutableStateOf("") }
                    LaunchedEffect(cloudVm, isLiveCloudAdmin) {
                        if (isLiveCloudAdmin && cloudUsers.isEmpty()) {
                            cloudVm?.reloadAdminUsers()
                        }
                    }
                    val filteredUsers = remember(cloudUsers, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        if (q.isEmpty()) cloudUsers
                        else cloudUsers.filter { u ->
                            val genderAr = if (u.gender == "female") "أنثى بنت" else "ذكر ولد"
                            u.displayName.lowercase().contains(q) ||
                                u.email.lowercase().contains(q) ||
                                u.fullPhone.lowercase().contains(q) ||
                                u.governorate.lowercase().contains(q) ||
                                u.country.lowercase().contains(q) ||
                                genderAr.contains(q)
                        }
                    }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "global_accounts_toolbar") {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "الحسابات العالمية المسجلة (${cloudUsers.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            val bannedCount = cloudUsers.count { !it.activeAccount }
                                            Text(
                                                "المحظورون حالياً: $bannedCount • البيانات الكاملة خاصة بالإدارة فقط",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        FilledTonalIconButton(
                                            onClick = { cloudVm?.reloadAdminUsers() },
                                            modifier = Modifier.testTag("admin_reload_users_btn")
                                        ) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "تحديث الحسابات العالمية")
                                        }
                                    }
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text("ابحث بالاسم، الإيميل، الرقم، المحافظة، أو أنثى/ذكر") },
                                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_users_search")
                                    )
                                    if (isPrimaryCloudAdmin) {
                                        Button(
                                            onClick = { showPurgeAllDialog = true },
                                            enabled = !cloudUsersLoading,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error,
                                                contentColor = MaterialTheme.colorScheme.onError
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_purge_non_admin_btn")
                                        ) {
                                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("حذف جميع الحسابات ما عدا المشرف (el mokhtar)", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        if (!isLiveCloudAdmin) {
                            item(key = "cloud_admin_auth_notice") {
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                            Text("الحساب ده لسه مش مفعّل كمشرف عالمي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
                                        }
                                        Text(
                                            "الحساب الحالي على الجهاز: ${currentGoogleEmail.ifBlank { "غير مسجل بحساب Google" }}\nعشان المزامنة العالمية تشتغل على الحساب ده بأمان من غير ما تشارك إيميلك، افتح التطبيق بحساب المشرف الأساسي:\nelmokhtar450@gmail.com\nوادخل تبويب «الحسابات» واضغط «تفعيل مشرف عالمي» جنب الحساب ده مرة واحدة فقط.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }

                        if (cloudUsersLoading) {
                            item(key = "cloud_users_loading") {
                                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator()
                                        Text("جارٍ تحميل الحسابات العالمية...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        if (!cloudUsersError.isNullOrBlank() && isLiveCloudAdmin) {
                            item(key = "cloud_users_error") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(cloudUsersError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { cloudVm?.reloadAdminUsers() }) { Text("إعادة المحاولة") }
                                    }
                                }
                            }
                        }

                        if (filteredUsers.isNotEmpty()) {
                            items(filteredUsers, key = { "world_u_${it.userId.ifBlank { it.id }}" }) { u ->
                                val targetUid = u.userId.ifBlank { u.id }
                                val isFemale = u.gender == "female"
                                val isPrimaryOwnerAccount = u.email.equals(com.example.data.cloud.CloudConstants.ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
                                val isPromotedGlobalAdmin = targetUid in adminUids
                                val isAdminAccount = isPrimaryOwnerAccount || isPromotedGlobalAdmin || targetUid == cloudVm?.uid
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (u.activeAccount) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = u.displayName.ifBlank { "عضو جديد" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (isPrimaryOwnerAccount || isPromotedGlobalAdmin) {
                                                    PillTag(
                                                        text = if (isPrimaryOwnerAccount) "المشرف الأساسي" else "مشرف عالمي ✓",
                                                        containerColor = StreakGold.copy(alpha = 0.25f),
                                                        contentColor = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                PillTag(
                                                    text = if (isFemale) "أنثى" else "ذكر",
                                                    containerColor = if (isFemale) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (isFemale) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                PillTag(
                                                    text = if (u.activeAccount) "نشط" else "محظور",
                                                    containerColor = if (u.activeAccount) MosqueEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.errorContainer,
                                                    contentColor = if (u.activeAccount) MosqueEmerald else MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Text(
                                            "البريد (جوجل): ${u.email.ifBlank { "غير متوفر" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "الهاتف الكامل: ${u.fullPhone.ifBlank { "غير مسجل" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        val userAttempts = attemptsByUser[targetUid].orEmpty()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "الموقع: ${u.governorate.ifBlank { "—" }}، ${u.country.ifBlank { "—" }} • ${u.xp} نقطة • سلسلة ${u.streakDays} يوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            PillTag(
                                                text = "${userAttempts.size} مسابقة",
                                                containerColor = StreakGold.copy(alpha = 0.16f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        OutlinedButton(
                                            onClick = {
                                                viewingQuizHistoryUser = targetUid to u.displayName.ifBlank { "عضو جديد" }
                                                if (isLiveCloudAdmin) cloudVm?.reloadAdminQuizAttempts()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_quiz_history_$targetUid")
                                        ) {
                                            Icon(Icons.Rounded.HistoryEdu, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (userAttempts.isEmpty()) "سجل المسابقات والدرجات (لا توجد)"
                                                else "سجل المسابقات والدرجات (${userAttempts.size})",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TextButton(
                                                onClick = { cloudVm?.adminUpdateMemberXp(targetUid, u.xp + 50) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("+50 نقطة") }
                                            TextButton(
                                                onClick = { cloudVm?.adminUpdateMemberXp(targetUid, (u.xp - 20).coerceAtLeast(0)) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("-20 نقطة") }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { pendingBanUser = u },
                                                enabled = u.activeAccount && !isAdminAccount,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_ban_$targetUid")
                                            ) {
                                                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("حظر وحذف", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                            Button(
                                                onClick = { cloudVm?.adminRestoreAccount(u) },
                                                enabled = !u.activeAccount,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MosqueEmerald,
                                                    contentColor = androidx.compose.ui.graphics.Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_unban_$targetUid")
                                            ) {
                                                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("فك الحظر", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                        if (isPrimaryCloudAdmin && !isPrimaryOwnerAccount && targetUid != cloudVm?.uid) {
                                            OutlinedButton(
                                                onClick = {
                                                    val label = u.displayName.ifBlank { u.email.ifBlank { "العضو" } }
                                                    if (isPromotedGlobalAdmin) {
                                                        cloudVm?.adminRevokeGlobalAdmin(targetUid, label)
                                                    } else {
                                                        cloudVm?.adminGrantGlobalAdmin(targetUid, u.email, label)
                                                    }
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    contentColor = if (isPromotedGlobalAdmin) MaterialTheme.colorScheme.error else MosqueEmerald
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_toggle_global_admin_$targetUid")
                                            ) {
                                                Icon(
                                                    imageVector = if (isPromotedGlobalAdmin) Icons.Rounded.RemoveModerator else Icons.Rounded.VerifiedUser,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = if (isPromotedGlobalAdmin) "إلغاء الإشراف العالمي" else "تفعيل كمشرف عالمي (مزامنة كاملة)",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!cloudUsersLoading && cloudDir.isNotEmpty()) {
                            item(key = "world_dir_hdr") {
                                SectionHeader(
                                    title = "أعضاء الصحبة حول العالم (${cloudDir.size})",
                                    subtitle = if (isLiveCloudAdmin) "جارٍ انتظار البيانات الكاملة — يمكنك الحظر من هنا مباشرة" else "معروض كدليل عام فقط لعدم تسجيل دخولك بحساب المطور"
                                )
                            }
                            items(cloudDir, key = { "world_d_${it.userId}" }) { m ->
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val dirUserAttempts = attemptsByUser[m.userId].orEmpty()
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(m.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("${m.maskedPhoneDisplay()} • ${m.governorate}، ${m.country}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            PillTag(
                                                text = "${dirUserAttempts.size} مسابقة",
                                                containerColor = StreakGold.copy(alpha = 0.16f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                            PillTag("${m.xp} نقطة")
                                        }
                                        if (isLiveCloudAdmin) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewingQuizHistoryUser = m.userId to m.displayName.ifBlank { "عضو الصحبة" }
                                                    if (isLiveCloudAdmin) cloudVm?.reloadAdminQuizAttempts()
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("admin_quiz_history_${m.userId}")
                                            ) {
                                                Icon(Icons.Rounded.HistoryEdu, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (dirUserAttempts.isEmpty()) "سجل المسابقات والدرجات (لا توجد)"
                                                    else "سجل المسابقات والدرجات (${dirUserAttempts.size})",
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = {
                                                        pendingBanUser = CloudUserProfile(
                                                            id = m.userId,
                                                            userId = m.userId,
                                                            displayName = m.displayName,
                                                            fullPhone = m.phonePrefix4,
                                                            country = m.country,
                                                            governorate = m.governorate,
                                                            xp = m.xp,
                                                            streakDays = m.streakDays,
                                                            activeAccount = m.activeAccount,
                                                            gender = m.gender
                                                        )
                                                    },
                                                    enabled = m.activeAccount,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = MaterialTheme.colorScheme.onError
                                                    ),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("حظر وحذف", maxLines = 1)
                                                }
                                                Button(
                                                    onClick = {
                                                        cloudVm?.adminRestoreAccount(
                                                            CloudUserProfile(
                                                                id = m.userId,
                                                                userId = m.userId,
                                                                displayName = m.displayName,
                                                                fullPhone = m.phonePrefix4,
                                                                country = m.country,
                                                                governorate = m.governorate,
                                                                xp = m.xp,
                                                                streakDays = m.streakDays,
                                                                activeAccount = m.activeAccount,
                                                                gender = m.gender
                                                            )
                                                        )
                                                    },
                                                    enabled = !m.activeAccount,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MosqueEmerald,
                                                        contentColor = androidx.compose.ui.graphics.Color.White
                                                    ),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("فك الحظر", maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (!cloudUsersLoading && isLiveCloudAdmin) {
                            item(key = "no_cloud_users") {
                                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "لا يوجد مستخدم مطابق لبحثك." else "لا توجد حسابات عالمية مسجلة حتى الآن.",
                                        modifier = Modifier.padding(20.dp),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Adhkar Content CRUD
                6 -> {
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
                                            val count = countStr.toIntOrNull() ?: 1
                                            if (isLiveCloudAdmin) {
                                                val existsDup = (cloudGlobalAdhkar.map { it.entity } + adhkar).any {
                                                    SeedData.AdhkarNormalizer.dedupeKey(it.categoryKey, it.text) ==
                                                        SeedData.AdhkarNormalizer.dedupeKey(cat.first, text)
                                                }
                                                if (existsDup) {
                                                    vm.showToast("هذا الذكر موجود بالفعل في نفس القسم بدون تكرار ✓")
                                                } else {
                                                    cloudVm?.adminAddGlobalDhikr(
                                                        categoryKey = cat.first,
                                                        categoryLabel = cat.second,
                                                        text = text,
                                                        reference = ref,
                                                        targetCount = count
                                                    )
                                                    text = ""; ref = ""; countStr = "3"
                                                }
                                            } else {
                                                vm.adminAddDhikr(cat.first, cat.second, text, ref, count, "", selectedRole)
                                                text = ""; ref = ""; countStr = "3"
                                            }
                                        },
                                        enabled = text.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text(if (isLiveCloudAdmin) "نشر الذكر لكل المستخدمين فوراً ✓" else "حفظ وإضافة") }
                                }
                            }
                        }
                        if (cloudGlobalAdhkar.isNotEmpty()) {
                            item(key = "cloud_adhkar_hdr") {
                                SectionHeader(title = "أذكار عالمية ظاهرة للجميع (${cloudGlobalAdhkar.size})")
                            }
                            items(cloudGlobalAdhkar, key = { "cdhikr_${it.cloudId}" }) { item ->
                                Surface(shape = RoundedCornerShape(16.dp), color = MosqueEmerald.copy(alpha = 0.08f), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            PillTag("عالمي ✓ • ${item.entity.categoryLabel}", containerColor = MosqueEmerald, contentColor = androidx.compose.ui.graphics.Color.White)
                                            Spacer(Modifier.height(4.dp))
                                            Text(item.entity.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                        }
                                        if (isLiveCloudAdmin) {
                                            IconButton(onClick = { cloudVm?.adminDeleteGlobalDhikr(item.cloudId) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف الذكر عالمياً", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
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

                // Quizzes Multi-Question Builder & Management
                7 -> {
                    var title by remember { mutableStateOf("") }
                    var category by remember { mutableStateOf("مسابقة دينية") }
                    var rewardStr by remember { mutableStateOf("100") }
                    var secondsStr by remember { mutableStateOf("20") }

                    var qText by remember { mutableStateOf("") }
                    var optA by remember { mutableStateOf("") }
                    var optB by remember { mutableStateOf("") }
                    var optC by remember { mutableStateOf("") }
                    var optD by remember { mutableStateOf("") }
                    var explanation by remember { mutableStateOf("") }
                    var correct by remember { mutableIntStateOf(0) }
                    val draftQuestions = remember { mutableStateListOf<QuizQuestionEntity>() }
                    var editingDraftIndex by remember { mutableStateOf<Int?>(null) }

                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item(key = "quiz_global_status") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isLiveCloudAdmin) {
                                    MosqueEmerald.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        if (isLiveCloudAdmin) Icons.Rounded.Public else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = if (isLiveCloudAdmin) MosqueEmerald else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        if (isLiveCloudAdmin) {
                                            "النشر العالمي للمسابقات مفعّل ✓ كل مسابقة تنشرها تظهر فوراً لكل الحسابات (محاولة واحدة لكل حساب)"
                                        } else {
                                            "تنبيه: أنت غير مسجّل بحساب المطور على جوجل — المسابقات المنشورة الآن ستكون محلية على جهازك فقط ولن تظهر للمستخدمين"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isLiveCloudAdmin) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        item(key = "quiz_builder_card") {
                            Card(shape = RoundedCornerShape(22.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("إنشاء مسابقة متعددة الأسئلة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان المسابقة") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("التصنيف") }, modifier = Modifier.weight(1f))
                                        OutlinedTextField(value = rewardStr, onValueChange = { rewardStr = it.filter { c -> c.isDigit() } }, label = { Text("النقاط") }, modifier = Modifier.width(86.dp))
                                        OutlinedTextField(value = secondsStr, onValueChange = { secondsStr = it.filter { c -> c.isDigit() } }, label = { Text("ث/سؤال") }, modifier = Modifier.width(86.dp))
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        if (editingDraftIndex != null) {
                                            "تعديل السؤال رقم ${(editingDraftIndex ?: 0) + 1}:"
                                        } else {
                                            "أضف سؤالاً إلى هذه المسابقة (المضاف حالياً: ${draftQuestions.size}):"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OutlinedTextField(value = qText, onValueChange = { qText = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("الخيار ١") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("الخيار ٢") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("الخيار ٣ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("الخيار ٤ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("الشرح بعد الإجابة (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        (0..3).forEach { i ->
                                            FilterChip(selected = correct == i, onClick = { correct = i }, label = { Text("صحيح: ${i + 1}") }, modifier = Modifier.heightIn(min = 48.dp))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                val updated = QuizQuestionEntity(
                                                    quizId = 0,
                                                    questionText = qText.trim(),
                                                    optionA = optA.trim(),
                                                    optionB = optB.trim(),
                                                    optionC = optC.trim(),
                                                    optionD = optD.trim(),
                                                    correctIndex = correct,
                                                    explanation = explanation.trim()
                                                )
                                                val editIdx = editingDraftIndex
                                                if (editIdx != null && editIdx in draftQuestions.indices) {
                                                    draftQuestions[editIdx] = updated
                                                    editingDraftIndex = null
                                                    vm.showToast("تم حفظ تعديل السؤال في القائمة ✓")
                                                } else {
                                                    draftQuestions.add(updated)
                                                }
                                                qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correct = 0
                                            },
                                            enabled = qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank(),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quiz_draft_save_btn")
                                        ) {
                                            Icon(
                                                if (editingDraftIndex != null) Icons.Rounded.Check else Icons.Rounded.AddCircleOutline,
                                                contentDescription = null
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                if (editingDraftIndex != null) "حفظ تعديل السؤال"
                                                else "أضف هذا السؤال للقائمة (${draftQuestions.size})"
                                            )
                                        }
                                        if (editingDraftIndex != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    editingDraftIndex = null
                                                    qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correct = 0
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) { Text("إلغاء") }
                                        }
                                    }

                                    if (draftQuestions.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        draftQuestions.forEachIndexed { idx, dq ->
                                            val isBeingEdited = editingDraftIndex == idx
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isBeingEdited) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("${idx + 1}. ${dq.questionText}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                                        Text("الإجابة الصحيحة: خيار ${dq.correctIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MosqueEmerald)
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            editingDraftIndex = idx
                                                            qText = dq.questionText
                                                            optA = dq.optionA
                                                            optB = dq.optionB
                                                            optC = dq.optionC
                                                            optD = dq.optionD
                                                            explanation = dq.explanation
                                                            correct = dq.correctIndex.coerceIn(0, 3)
                                                        },
                                                        modifier = Modifier.testTag("draft_q_edit_$idx")
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل السؤال", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                    IconButton(onClick = {
                                                        draftQuestions.removeAt(idx)
                                                        if (editingDraftIndex == idx) {
                                                            editingDraftIndex = null
                                                            qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correct = 0
                                                        } else if ((editingDraftIndex ?: -1) > idx) {
                                                            editingDraftIndex = editingDraftIndex!! - 1
                                                        }
                                                    }) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "إزالة السؤال", tint = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            val finalQuestions = draftQuestions.toMutableList()
                                            val pendingEditIdx = editingDraftIndex
                                            if (qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) {
                                                val typed = QuizQuestionEntity(
                                                    quizId = 0,
                                                    questionText = qText.trim(),
                                                    optionA = optA.trim(),
                                                    optionB = optB.trim(),
                                                    optionC = optC.trim(),
                                                    optionD = optD.trim(),
                                                    correctIndex = correct,
                                                    explanation = explanation.trim()
                                                )
                                                if (pendingEditIdx != null && pendingEditIdx in finalQuestions.indices) {
                                                    finalQuestions[pendingEditIdx] = typed
                                                } else {
                                                    finalQuestions.add(typed)
                                                }
                                            }
                                            if (isLiveCloudAdmin && cloudVm != null) {
                                                cloudVm.adminPublishGlobalQuiz(
                                                    title = title,
                                                    category = category,
                                                    rewardXp = rewardStr.toIntOrNull() ?: 100,
                                                    seconds = secondsStr.toIntOrNull() ?: 20,
                                                    questions = finalQuestions
                                                )
                                            } else {
                                                vm.adminCreateQuizWithQuestions(
                                                    title = title,
                                                    category = category,
                                                    rewardXp = rewardStr.toIntOrNull() ?: 100,
                                                    seconds = secondsStr.toIntOrNull() ?: 20,
                                                    questions = finalQuestions,
                                                    role = selectedRole
                                                )
                                            }
                                            title = ""; qText = ""; optA = ""; optB = ""; optC = ""; optD = ""; explanation = ""; correct = 0
                                            editingDraftIndex = null
                                            draftQuestions.clear()
                                        },
                                        enabled = title.isNotBlank() && (draftQuestions.isNotEmpty() || (qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank())),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                                    ) {
                                        val countPreview = draftQuestions.size + if (qText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank()) 1 else 0
                                        Text(
                                            if (isLiveCloudAdmin) "نشر المسابقة لكل الحسابات ($countPreview أسئلة) ✓"
                                            else "نشر المسابقة بالكامل ($countPreview أسئلة)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        if (cloudGlobalQuizzes.isNotEmpty()) {
                            item(key = "cloud_quizzes_hdr") {
                                SectionHeader(title = "مسابقات عالمية لكل الحسابات (${cloudGlobalQuizzes.size})")
                            }
                            items(cloudGlobalQuizzes, key = { "cquiz_${it.cloudId}" }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MosqueEmerald.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { managingQuiz = item.quiz }
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            PillTag("عالمي ✓", containerColor = MosqueEmerald, contentColor = androidx.compose.ui.graphics.Color.White)
                                            Spacer(Modifier.height(4.dp))
                                            Text(item.quiz.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${item.quiz.categoryLabel} • ${item.questions.size} أسئلة • +${item.quiz.rewardXp} نقطة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        FilledTonalButton(
                                            onClick = { managingQuiz = item.quiz },
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("الأسئلة (${item.questions.size})")
                                        }
                                        if (isLiveCloudAdmin) {
                                            IconButton(
                                                onClick = { editingCloudQuiz = item },
                                                modifier = Modifier.testTag("edit_cloud_quiz_${item.cloudId}")
                                            ) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل المسابقة عالمياً", tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { cloudVm?.adminDeleteGlobalQuiz(item.cloudId) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "حذف المسابقة عالمياً", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(quizzes, key = { "adm_quiz_${it.id}" }) { q ->
                            val qCount = allQuestions.count { it.quizId == q.id }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { managingQuiz = q }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        PillTag(
                                            "محلي فقط",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(q.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${q.categoryLabel} • $qCount أسئلة • +${q.rewardXp} نقطة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    FilledTonalButton(
                                        onClick = { managingQuiz = q },
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("الأسئلة ($qCount)")
                                    }
                                    IconButton(
                                        onClick = { editingQuiz = q },
                                        modifier = Modifier.testTag("edit_local_quiz_${q.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل المسابقة", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { vm.adminDeleteQuiz(q.id, selectedRole) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "حذف المسابقة", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Broadcast tab ("الإرسال")
                8 -> {
                    var title by remember { mutableStateOf("") }
                    var body by remember { mutableStateOf("") }
                    val cloudAnnouncements by (cloudVm?.announcements?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isLiveCloudAdmin) {
                            item(key = "broadcast_admin_warn") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "لإرسال الرسالة كإشعار لكل المستخدمين حول العالم، فعّل الحساب كمشرف عالمي من حساب المشرف الأساسي (${CloudConstants.ADMIN_BOOTSTRAP_EMAIL}) في تبويب «الحسابات».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        item(key = "broadcast_form") {
                            Card(shape = RoundedCornerShape(22.dp)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("الإرسال لكل المستخدمين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text(
                                        "أول ما ترسل الرسالة ستصل كإشعار فوري لجميع المستخدمين وتظهر داخل التطبيق مباشرةً.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = title,
                                        onValueChange = { title = it },
                                        label = { Text("عنوان الرسالة") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_title_input")
                                    )
                                    OutlinedTextField(
                                        value = body,
                                        onValueChange = { body = it },
                                        label = { Text("مضمون الرسالة") },
                                        minLines = 3,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_broadcast_body_input")
                                    )
                                    Button(
                                        onClick = {
                                            val t = title.trim()
                                            val b = body.trim()
                                            vm.adminSendAnnouncement(t, b, "الجميع", selectedRole)
                                            if (isLiveCloudAdmin) {
                                                cloudVm?.adminSaveAnnouncement(t, b, "high")
                                            }
                                            title = ""; body = ""
                                        },
                                        enabled = title.isNotBlank() && body.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("admin_broadcast_send_button")
                                    ) {
                                        Icon(Icons.Rounded.Campaign, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isLiveCloudAdmin) "إرسال لكل المستخدمين الآن" else "إرسال محلياً (سجّل بحساب المطور للبث العالمي)", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (cloudAnnouncements.isNotEmpty()) {
                            item(key = "broadcast_cloud_hdr") {
                                Text(
                                    "الرسائل المرسلة لجميع المستخدمين (${cloudAnnouncements.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            items(cloudAnnouncements, key = { "cann_${it.id}" }) { ca ->
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ca.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(ca.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { cloudVm?.adminDeleteAnnouncement(ca.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الرسالة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(announcements, key = { "lann_${it.id}" }) { a ->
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
                }

                // Forced App Updates & Store Links Manager
                10 -> {
                    AdminUpdatePanel(
                        cloudVm = cloudVm,
                        isLiveCloudAdmin = isLiveCloudAdmin,
                        onPreview = { draft -> previewUpdatePolicy = draft }
                    )
                }

                // Audit Log + All Global Quiz Attempts Log
                else -> {
                    LaunchedEffect(isLiveCloudAdmin) {
                        if (isLiveCloudAdmin) {
                            cloudVm?.reloadAdminQuizAttempts()
                        }
                    }
                    val logDateFmt = remember { SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale("ar")) }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "all_quiz_attempts_hdr") {
                            SectionHeader(
                                title = "سجل المسابقات والدرجات للجميع (${cloudQuizAttempts.size})",
                                actionLabel = "تحديث",
                                onAction = { cloudVm?.reloadAdminQuizAttempts() }
                            )
                        }
                        if (cloudQuizAttemptsLoading && cloudQuizAttempts.isEmpty()) {
                            item(key = "all_quiz_attempts_loading") {
                                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else if (!cloudQuizAttemptsError.isNullOrBlank()) {
                            item(key = "all_quiz_attempts_error") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = cloudQuizAttemptsError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { cloudVm?.reloadAdminQuizAttempts() }) {
                                            Text("إعادة المحاولة")
                                        }
                                    }
                                }
                            }
                        } else if (cloudQuizAttempts.isEmpty()) {
                            item(key = "all_quiz_attempts_empty") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isLiveCloudAdmin) "لا توجد محاولات مسابقات مسجلة على السيرفر حتى الآن."
                                        else "سجّل دخولك بحساب المطور لعرض محاولات جميع الأعضاء.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(cloudQuizAttempts, key = { "log_attempt_${it.userId}_${it.quizKey}" }) { attempt: CloudQuizAttempt ->
                                val safeTotal = attempt.total.coerceAtLeast(1)
                                val pct = ((attempt.score * 100.0) / safeTotal).toInt().coerceIn(0, 100)
                                val dateStr = attempt.completedAt?.toDate()?.let { logDateFmt.format(it) } ?: "وقت غير محدد"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = attempt.userDisplayName.ifBlank { "عضو الصحبة" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            PillTag(
                                                text = if (attempt.isGlobalQuiz) "عالمية" else "محلية",
                                                containerColor = if (attempt.isGlobalQuiz) MosqueEmerald.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (attempt.isGlobalQuiz) MosqueEmerald
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text(
                                            text = attempt.quizTitle.ifBlank { "مسابقة" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "الدرجة: ${attempt.score} / $safeTotal ($pct%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (pct >= 60) MosqueEmerald else MaterialTheme.colorScheme.onSurface
                                            )
                                            PillTag(
                                                text = "+${attempt.earnedXp} نقطة",
                                                containerColor = StreakGold.copy(alpha = 0.18f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        item(key = "admin_ops_hdr") {
                            Spacer(Modifier.height(8.dp))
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
    }

    // Live preview of the Force Update screen inside Admin Panel
    previewUpdatePolicy?.let { draft ->
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { previewUpdatePolicy = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            com.example.ui.components.ForceUpdateGate(
                policy = draft,
                installedVersionName = com.example.BuildConfig.VERSION_NAME,
                installedVersionCode = com.example.BuildConfig.VERSION_CODE,
                isAdmin = true,
                onOpenUrlFailed = { vm.showToast("تأكد من كتابة رابط متجر صحيح يبدأ بـ https://") },
                onDismissOptional = { previewUpdatePolicy = null },
                onAdminBypass = { previewUpdatePolicy = null }
            )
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
                    if (isLiveCloudAdmin) {
                        cloudVm?.adminSaveConfig(entry.key, entry.labelAr, value, entry.section)
                    }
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

    // Manage Existing Quiz Questions Dialog (view / add / edit / delete) — supports BOTH cloud global quizzes and local quizzes
    managingQuiz?.let { quiz ->
        val matchedCloudQuiz = cloudGlobalQuizzes.firstOrNull { it.quiz.id == quiz.id }
        val activeQuizMeta = matchedCloudQuiz?.quiz ?: quizzes.firstOrNull { it.id == quiz.id } ?: quiz
        val quizQuestions = if (matchedCloudQuiz != null) {
            matchedCloudQuiz.questions.map { it.second }
        } else {
            allQuestions.filter { it.quizId == quiz.id }
        }
        var editingLocalQ by remember(quiz.id) { mutableStateOf<QuizQuestionEntity?>(null) }
        var editingCloudQId by remember(quiz.id) { mutableStateOf<String?>(null) }
        var newQ by remember(quiz.id) { mutableStateOf("") }
        var o1 by remember(quiz.id) { mutableStateOf("") }
        var o2 by remember(quiz.id) { mutableStateOf("") }
        var o3 by remember(quiz.id) { mutableStateOf("") }
        var o4 by remember(quiz.id) { mutableStateOf("") }
        var exp by remember(quiz.id) { mutableStateOf("") }
        var ans by remember(quiz.id) { mutableIntStateOf(0) }
        val isEditingExistingQ = editingLocalQ != null || editingCloudQId != null

        fun clearQuestionForm() {
            editingLocalQ = null
            editingCloudQId = null
            newQ = ""; o1 = ""; o2 = ""; o3 = ""; o4 = ""; exp = ""; ans = 0
        }

        AlertDialog(
            onDismissRequest = { managingQuiz = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "أسئلة مسابقة: ${activeQuizMeta.title} (${quizQuestions.size})",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (matchedCloudQuiz != null) {
                                editingCloudQuiz = matchedCloudQuiz
                            } else {
                                editingQuiz = activeQuizMeta
                            }
                        },
                        modifier = Modifier.testTag("mq_edit_quiz_meta_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "تعديل بيانات المسابقة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quizQuestions, key = { "mq_${it.id}" }) { qq ->
                        val qCloudId = matchedCloudQuiz?.questions?.firstOrNull { it.second.id == qq.id }?.first
                        val isRowEditing = (editingLocalQ?.id == qq.id) || (qCloudId != null && editingCloudQId == qCloudId)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isRowEditing) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(qq.questionText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("الصحيح: خيار ${qq.correctIndex + 1}", style = MaterialTheme.typography.labelSmall, color = MosqueEmerald)
                                }
                                IconButton(
                                    onClick = {
                                        if (matchedCloudQuiz != null) {
                                            editingCloudQId = qCloudId
                                            editingLocalQ = null
                                        } else {
                                            editingLocalQ = qq
                                            editingCloudQId = null
                                        }
                                        newQ = qq.questionText
                                        o1 = qq.optionA
                                        o2 = qq.optionB
                                        o3 = qq.optionC
                                        o4 = qq.optionD
                                        exp = qq.explanation
                                        ans = qq.correctIndex.coerceIn(0, 3)
                                    },
                                    modifier = Modifier.testTag("mq_edit_q_${qq.id}")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل السؤال", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = {
                                    if (matchedCloudQuiz != null) {
                                        if (qCloudId != null && isLiveCloudAdmin) {
                                            cloudVm?.adminDeleteGlobalQuizQuestion(qCloudId)
                                        }
                                    } else {
                                        vm.adminDeleteQuizQuestion(qq.id, selectedRole)
                                    }
                                    if (isRowEditing) clearQuestionForm()
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف السؤال", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    item(key = "mq_add_form") {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isEditingExistingQ) "تعديل السؤال المحدد:" else "إضافة سؤال جديد لهذه المسابقة:",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isEditingExistingQ) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(value = newQ, onValueChange = { newQ = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = o1, onValueChange = { o1 = it }, label = { Text("خيار ١") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = o2, onValueChange = { o2 = it }, label = { Text("خيار ٢") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = o3, onValueChange = { o3 = it }, label = { Text("خيار ٣ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = o4, onValueChange = { o4 = it }, label = { Text("خيار ٤ (اختياري)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("شرح الإجابة (اختياري)") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (0..3).forEach { i ->
                                    FilterChip(selected = ans == i, onClick = { ans = i }, label = { Text("${i + 1}") }, modifier = Modifier.heightIn(min = 48.dp))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val opts = listOf(o1, o2, o3, o4)
                                        if (matchedCloudQuiz != null) {
                                            if (!isLiveCloudAdmin) {
                                                vm.showToast("يجب تسجيل الدخول بحساب المطور لتعديل أسئلة المسابقة العالمية")
                                            } else {
                                                val editCId = editingCloudQId
                                                if (editCId != null) {
                                                    cloudVm?.adminUpdateGlobalQuizQuestion(
                                                        questionCloudId = editCId,
                                                        quizCloudId = matchedCloudQuiz.cloudId,
                                                        questionText = newQ,
                                                        options = opts,
                                                        correctIndex = ans,
                                                        explanation = exp
                                                    )
                                                } else {
                                                    cloudVm?.adminAddGlobalQuizQuestion(
                                                        quizCloudId = matchedCloudQuiz.cloudId,
                                                        questionText = newQ,
                                                        options = opts,
                                                        correctIndex = ans,
                                                        explanation = exp
                                                    )
                                                }
                                            }
                                        } else {
                                            val editLq = editingLocalQ
                                            if (editLq != null) {
                                                vm.adminUpdateQuizQuestion(editLq, newQ, opts, ans, exp, selectedRole)
                                            } else {
                                                vm.adminAddQuestionToQuiz(quiz.id, newQ, opts, ans, exp, selectedRole)
                                            }
                                        }
                                        clearQuestionForm()
                                    },
                                    enabled = newQ.isNotBlank() && o1.isNotBlank() && o2.isNotBlank(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mq_save_question_btn")
                                ) {
                                    Text(
                                        when {
                                            isEditingExistingQ && matchedCloudQuiz != null -> "حفظ التعديل للجميع"
                                            isEditingExistingQ -> "حفظ تعديل السؤال"
                                            matchedCloudQuiz != null -> "إضافة السؤال لكل الحسابات"
                                            else -> "إضافة السؤال الآن"
                                        }
                                    )
                                }
                                if (isEditingExistingQ) {
                                    OutlinedButton(
                                        onClick = { clearQuestionForm() },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("إلغاء") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { managingQuiz = null }) { Text("إغلاق") }
            }
        )
    }

    // Edit Whole Local Quiz Metadata Dialog
    editingQuiz?.let { q ->
        EditQuizMetadataDialog(
            dialogTitle = "تعديل المسابقة",
            initialTitle = q.title,
            initialCategory = q.categoryLabel,
            initialRewardXp = q.rewardXp,
            initialSecondsPerQuestion = q.durationSecondsPerQuestion,
            onDismiss = { editingQuiz = null },
            onSave = { newTitle, newCategory, newXp, newSeconds ->
                vm.adminUpdateQuiz(q, newTitle, newCategory, newXp, newSeconds, selectedRole)
                editingQuiz = null
            }
        )
    }

    // Edit Whole Cloud Global Quiz Metadata Dialog
    editingCloudQuiz?.let { item ->
        EditQuizMetadataDialog(
            dialogTitle = "تعديل المسابقة العالمية",
            initialTitle = item.quiz.title,
            initialCategory = item.quiz.categoryLabel,
            initialRewardXp = item.quiz.rewardXp,
            initialSecondsPerQuestion = item.quiz.durationSecondsPerQuestion,
            onDismiss = { editingCloudQuiz = null },
            onSave = { newTitle, newCategory, newXp, newSeconds ->
                if (isLiveCloudAdmin) {
                    cloudVm?.adminUpdateGlobalQuiz(item.cloudId, newTitle, newCategory, newXp, newSeconds)
                }
                editingCloudQuiz = null
            }
        )
    }

    // Edit Local Daily Program Post / Question Dialog
    editingDailyPost?.let { post ->
        EditDailyProgramPostDialog(
            dialogTitle = "تعديل بند البرنامج اليومي",
            typeKey = post.typeKey,
            initialTitle = post.title,
            initialContent = post.content,
            initialSecondary = post.secondaryText,
            initialOptions = post.optionsPipe.split("|").map { it.trim() },
            initialCorrectIndex = post.correctIndex,
            initialTargetCount = post.targetCount,
            showTargetCount = post.typeKey == "dhikr_3x",
            onDismiss = { editingDailyPost = null },
            onSave = { newTitle, newContent, newSecondary, newOpts, newCorrect, newTarget ->
                vm.adminUpdateDailyPost(
                    post = post,
                    typeKey = post.typeKey,
                    title = newTitle,
                    content = newContent,
                    secondaryText = newSecondary,
                    optionsPipe = newOpts.joinToString("|"),
                    correctIndex = if (newCorrect >= 0) newCorrect else 0,
                    targetCount = newTarget,
                    role = selectedRole
                )
                editingDailyPost = null
            }
        )
    }

    // Edit Cloud Global Daily Program Post / Question Dialog
    editingCloudDailyPost?.let { cp ->
        val decodedOpts = com.example.data.cloud.CloudQuizCodec.decodeOptions(cp.optionsJson)
        EditDailyProgramPostDialog(
            dialogTitle = "تعديل المنشور العالمي",
            typeKey = cp.sectionKey,
            initialTitle = cp.title,
            initialContent = cp.body,
            initialSecondary = cp.answerText.ifBlank { cp.subtitle },
            initialOptions = decodedOpts,
            initialCorrectIndex = cp.correctOptionIndex.coerceAtLeast(0),
            onDismiss = { editingCloudDailyPost = null },
            onSave = { newTitle, newContent, newSecondary, newOpts, newCorrect, _ ->
                if (isLiveCloudAdmin) {
                    val isQ = cp.sectionKey == "quiz_religion" || cp.sectionKey == "quiz_general"
                    cloudVm?.adminUpdateDailyProgramPost(
                        postId = cp.id,
                        sectionKey = cp.sectionKey,
                        title = newTitle,
                        body = newContent,
                        subtitle = newSecondary,
                        optionsJson = if (isQ) com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(newOpts) else "",
                        correctIndex = if (isQ) newCorrect else -1,
                        answerText = newSecondary,
                        sortOrder = cp.sortOrder
                    )
                }
                editingCloudDailyPost = null
            }
        )
    }

    // Confirm Permanent Ban & Remove from Sohba Directory
    pendingBanUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingBanUser = null },
            icon = { Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("حظر وحذف الحساب؟", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "سيتم حذف «${target.displayName}» من الصحبة ومنعه من دخول التطبيق نهائياً (وستظهر له رسالة: تم حظر حسابك من المطور عمر مختار لمخالفة شروط التطبيق) حتى تقوم باسترجاعه من لوحة التحكم."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cloudVm?.adminBanAccount(target.userId.ifBlank { target.id }, target.displayName)
                        pendingBanUser = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("تأكيد الحظر والحذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBanUser = null }) { Text("إلغاء") }
            }
        )
    }

    // Confirm Permanent Purge of ALL non-admin accounts
    if (showPurgeAllDialog) {
        val nonAdminCount = cloudUsers.count {
            val id = it.userId.ifBlank { it.id }
            !it.email.equals(com.example.data.cloud.CloudConstants.ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) &&
                id != cloudVm?.uid
        }
        AlertDialog(
            onDismissRequest = { showPurgeAllDialog = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("حذف جميع الحسابات ما عدا المشرف؟", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "سيتم حذف جميع الحسابات المسجلة نهائياً ($nonAdminCount حساب ظاهر حالياً) مع كامل بياناتها من الصحبة والإيقاظ والتذكيرات والختمة، والإبقاء فقط على حساب المشرف (el mokhtar / elmokhtar450@gmail.com). هذا الإجراء لا يمكن التراجع عنه."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPurgeAllDialog = false
                        cloudVm?.adminDeleteAllNonAdminUsers()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("نعم، احذف الكل ما عدا المشرف") }
            },
            dismissButton = {
                TextButton(onClick = { showPurgeAllDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Per-user Quiz History & Scores Dialog
    viewingQuizHistoryUser?.let { (targetUid, targetName) ->
        val userAttempts = attemptsByUser[targetUid].orEmpty()
        val totalScore = userAttempts.sumOf { it.score }
        val totalQuestions = userAttempts.sumOf { it.total.coerceAtLeast(1) }
        val avgPercent = if (userAttempts.isNotEmpty() && totalQuestions > 0) {
            ((totalScore * 100.0) / totalQuestions).toInt()
        } else 0
        val totalXpEarned = userAttempts.sumOf { it.earnedXp }
        val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy • hh:mm a", Locale("ar")) }

        AlertDialog(
            onDismissRequest = { viewingQuizHistoryUser = null },
            icon = { Icon(Icons.Rounded.HistoryEdu, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سجل المسابقات والدرجات", fontWeight = FontWeight.ExtraBold)
                    Text(targetName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!cloudQuizAttemptsError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cloudQuizAttemptsError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { cloudVm?.reloadAdminQuizAttempts() }) {
                                    Text("إعادة")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuizSummaryMiniCard("المسابقات", "${userAttempts.size}", Modifier.weight(1f))
                        QuizSummaryMiniCard("النسبة", if (userAttempts.isEmpty()) "—" else "$avgPercent%", Modifier.weight(1f))
                        QuizSummaryMiniCard("النقاط", "+$totalXpEarned", Modifier.weight(1f))
                    }

                    if (cloudQuizAttemptsLoading && userAttempts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Text("جارٍ تحميل سجل المسابقات...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else if (userAttempts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لم يشارك هذا الحساب في أي مسابقة بعد",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(userAttempts, key = { "attempt_${it.userId}_${it.quizKey}" }) { attempt: CloudQuizAttempt ->
                                val safeTotal = attempt.total.coerceAtLeast(1)
                                val pct = ((attempt.score * 100.0) / safeTotal).toInt().coerceIn(0, 100)
                                val formattedDate = attempt.completedAt?.toDate()?.let { dateFmt.format(it) } ?: "وقت غير محدد"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = attempt.quizTitle.ifBlank { "مسابقة" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            PillTag(
                                                text = if (attempt.isGlobalQuiz) "عالمية" else "محلية",
                                                containerColor = if (attempt.isGlobalQuiz) MosqueEmerald.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = if (attempt.isGlobalQuiz) MosqueEmerald
                                                else MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        if (attempt.categoryLabel.isNotBlank()) {
                                            Text(
                                                text = attempt.categoryLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "الدرجة: ${attempt.score} / $safeTotal ($pct%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (pct >= 60) MosqueEmerald else MaterialTheme.colorScheme.primary
                                            )
                                            PillTag(
                                                text = "+${attempt.earnedXp} نقطة",
                                                containerColor = StreakGold.copy(alpha = 0.18f),
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = formattedDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewingQuizHistoryUser = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إغلاق", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                if (isLiveCloudAdmin) {
                    TextButton(
                        onClick = { cloudVm?.reloadAdminQuizAttempts() },
                        enabled = !cloudQuizAttemptsLoading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("تحديث")
                    }
                }
            }
        )
    }
}

@Composable
private fun QuizSummaryMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun adminTabIcon(tabId: Int): ImageVector = when (tabId) {
    0 -> Icons.Rounded.Analytics
    1 -> Icons.Rounded.Checklist
    2 -> Icons.Rounded.AutoAwesome
    3 -> Icons.Rounded.WbTwilight
    4 -> Icons.Rounded.EditNote
    5 -> Icons.Rounded.Groups
    6 -> Icons.Rounded.MenuBook
    7 -> Icons.Rounded.EmojiEvents
    8 -> Icons.Rounded.Campaign
    9 -> Icons.Rounded.HistoryEdu
    10 -> Icons.Rounded.SystemUpdate
    else -> Icons.Rounded.Dashboard
}

@Composable
private fun StatCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

