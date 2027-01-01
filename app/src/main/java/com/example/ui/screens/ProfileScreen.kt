package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.*
import com.example.ui.CloudSyncViewModel
import com.example.ui.SohbaViewModel
import com.example.ui.components.*
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.StreakGold
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.theme.ThemeMode

@Composable
fun ProfileScreen(
    vm: SohbaViewModel,
    modifier: Modifier = Modifier,
    cloudVm: CloudSyncViewModel? = null
) {
    val context = LocalContext.current
    val prefs by vm.prefs.collectAsState()
    val history by vm.prayerHistory.collectAsState()
    val todayLogs by vm.todayPrayers.collectAsState()
    val level = computeLevel(prefs.totalXp)
    val levelProgress = ((prefs.totalXp - level.minXp).toFloat() / (level.nextXp - level.minXp).coerceAtLeast(1)).coerceIn(0f, 1f)

    var showEditDialog by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showMethodDialog by remember { mutableStateOf(false) }
    var showCertificate by remember { mutableStateOf(false) }
    var showAdminLoginDialog by remember { mutableStateOf(false) }

    val currentCity = CityPresets.firstOrNull { it.id == prefs.cityId } ?: CityPresets.first()
    val currentMethod = CalculationMethod.fromKey(prefs.calculationMethod)

    val badges = remember(prefs) {
        listOf(
            BadgeItem("b1", "بذرة الخير", "أول صلاة مسجلة", prefs.totalXp >= 15),
            BadgeItem("b2", "همة عالية", "تجاوز ٢٠٠ نقطة", prefs.totalXp >= 200),
            BadgeItem("b3", "حافظ السلسلة", "٥ أيام متتالية", prefs.streakDays >= 5),
            BadgeItem("b4", "مسبّح ذاكر", "٤٠٠ تسبيحة", prefs.tasbihLifetimeCount >= 400),
            BadgeItem("b5", "قارئ مثابر", "٢٠ صفحة ورد قرآني", prefs.khatmahPagesRead >= 20),
            BadgeItem("b6", "نجم الصحبة", "٢٥٠٠ نقطة", prefs.totalXp >= 2500)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_prayer_hero,
                        contentDescription = "",
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier.matchParentSize().background(
                            Brush.verticalGradient(listOf(Color(0xDD063227), Color(0xEC04231B)))
                        )
                    )
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvatarBadge(index = prefs.avatarIndex, name = prefs.userName, size = 62.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(prefs.userName, fontFamily = ArefRuqaaFontFamily, fontSize = 24.sp, color = Color(0xFFFCE6B5), fontWeight = FontWeight.Bold)
                                Text(prefs.userBio, fontFamily = TajawalFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f))
                                if (prefs.userPhoneOrEmail.isNotBlank()) {
                                    Text(prefs.userPhoneOrEmail, fontFamily = TajawalFontFamily, fontSize = 11.5.sp, color = Color(0xFFD2ECE3))
                                }
                                Spacer(Modifier.height(6.dp))
                                PillTag(
                                    text = "المستوى ${level.levelNumber}: ${level.titleAr}",
                                    icon = Icons.Rounded.Stars,
                                    containerColor = Color(0xFFD9B25E),
                                    contentColor = Color(0xFF2B1C00)
                                )
                            }
                            IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل الملف الشخصي", tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${prefs.totalXp} نقطة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFFFCE6B5))
                            Text("الهدف التالي: ${level.nextXp}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            color = Color(0xFFE7BE6A),
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showCertificate = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("شهادتي")
                        }
                    }
                }
            }
        }

        // WhatsApp Group Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A7F45)),
                modifier = Modifier.fillMaxWidth().clickable { vm.openWhatsAppGroup(context) }
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("جروب الصحبة الصالحة (واتساب)", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text("اضغط للانضمام والمشاركة اليومية", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f))
                    }
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح", tint = Color.White)
                }
            }
        }

        // Share App Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { vm.shareApp(context) }
                    .testTag("profile_share_app_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "مشاركة التطبيق",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "مشاركة التطبيق مع أصدقائك 🤍",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "الدال على الخير كفاعله — شارك الصحبة الصالحة الآن",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Stats & Weekly Prayer Adherence (moved from PrayersScreen)
        item(key = "profile_stats_section") {
            val completedToday = remember(todayLogs) {
                todayLogs.count {
                    val s = PrayerStatus.fromKey(it.statusKey)
                    s == PrayerStatus.ON_TIME || s == PrayerStatus.IN_MOSQUE
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "الإحصائيات والالتزام",
                    subtitle = "ملخص صلواتك اليوم والأسبوع الماضي"
                )
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "إنجاز اليوم",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "سلسلة الالتزام: ${prefs.streakDays} يوم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        PillTag(
                            text = "$completedToday من ٥ صلوات",
                            icon = Icons.Rounded.TaskAlt,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                WeeklyPrayerChartCard(history = history)
            }
        }

        // Badges Grid
        item {
            SectionHeader(title = "الأوسمة والإنجازات")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(3).forEach { rowBadges ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowBadges.forEach { b ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (b.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f).heightIn(min = 90.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        if (b.unlocked) Icons.Rounded.MilitaryTech else Icons.Rounded.Lock,
                                        contentDescription = b.titleAr,
                                        tint = if (b.unlocked) StreakGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(b.titleAr, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(b.descAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prayer Settings
        item {
            SectionHeader(title = "إعدادات الصلاة والموقع")
            Spacer(Modifier.height(8.dp))
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column {
                    SettingRow("المدينة / الموقع", vm.currentLocationLabel(), Icons.Rounded.LocationCity) { showCityDialog = true }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingRow("طريقة حساب المواقيت", currentMethod.labelAr, Icons.Rounded.Calculate) { showMethodDialog = true }
                }
            }
        }

        // Appearance, Accessibility & Privacy
        item {
            SectionHeader(title = "المظهر وإمكانية الوصول والخصوصية")
            Spacer(Modifier.height(8.dp))
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("المظهر (الوضع الليلي / النهاري)", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(ThemeMode.SYSTEM to "تلقائي", ThemeMode.LIGHT to "نهاري", ThemeMode.DARK to "ليلي").forEach { (m, label) ->
                                FilterChip(selected = prefs.themeMode == m, onClick = { vm.setThemeMode(m) }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("حجم الخط (إمكانية الوصول)", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1.0f to "عادي", 1.15f to "كبير", 1.3f to "كبير جداً").forEach { (s, label) ->
                                FilterChip(selected = prefs.fontScale == s, onClick = { vm.setFontScale(s) }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
                            }
                        }
                    }
                    SwitchRow("وضع التباين العالي", prefs.highContrast) { vm.setHighContrast(it) }
                    SwitchRow("إخفاء اسمي من لوحة الترتيب (خصوصية)", prefs.hideFromLeaderboard) { vm.setHideFromLeaderboard(it) }
                }
            }
        }

        // Logout / Switch Account
        item {
            OutlinedButton(
                onClick = { vm.logout() },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("logout_button")
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("تسجيل الخروج / تبديل الحساب")
            }
        }

        // Developer Credit
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("developer_credit_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Code,
                            contentDescription = "المطور",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "تصميم وتطوير المطور عمر مختار",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "تطبيق الصحبة الصالحة • صدقة جارية بإذن الله",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        // Discreet small logo at the very bottom (NO visible admin text)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { showAdminLoginDialog = true }
                        .testTag("profile_bottom_logo_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_app_icon_fg),
                        contentDescription = "الصحبة الصالحة",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                CircleShape
                            )
                    )
                }
            }
        }
    }

    // Discreet Access Dialog (no hint of multiple panels or roles)
    if (showAdminLoginDialog) {
        var adminName by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAdminLoginDialog = false },
            title = { Text("تسجيل الدخول", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = adminName,
                        onValueChange = { adminName = it; errorMsg = null },
                        label = { Text("الاسم (اختياري)") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_name_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("كلمة المرور") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "إظهار أو إخفاء كلمة المرور")
                            }
                        },
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        isError = errorMsg != null,
                        supportingText = { errorMsg?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            password.isBlank() -> errorMsg = "يرجى إدخال كلمة المرور"
                            vm.verifyAndOpenAdmin(adminName, password) -> showAdminLoginDialog = false
                            else -> errorMsg = "كلمة المرور غير صحيحة"
                        }
                    },
                    modifier = Modifier.testTag("admin_login_submit")
                ) { Text("دخول") }
            },
            dismissButton = {
                TextButton(onClick = { showAdminLoginDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(prefs.userName) }
        var bio by remember { mutableStateOf(prefs.userBio) }
        var avatar by remember { mutableIntStateOf(prefs.avatarIndex) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("نبذة قصيرة") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (0..4).forEach { idx ->
                            Box(modifier = Modifier.clip(RoundedCornerShape(50)).clickable { avatar = idx }) {
                                AvatarBadge(index = idx, name = name, size = if (avatar == idx) 48.dp else 38.dp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.isNotEmpty()) {
                            vm.updateProfile(cleanName, bio.trim(), avatar)
                            cloudVm?.updateDisplayNameAndAvatar(cleanName, avatar)
                            showEditDialog = false
                        }
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.testTag("save_profile_edit_button")
                ) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("اختر مدينتك") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CityPresets.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (c.id == currentCity.id && !prefs.useGps) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.setCity(c.id)
                                showCityDialog = false
                            }
                        ) {
                            Text("${c.nameAr} — ${c.countryAr}", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCityDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showMethodDialog) {
        AlertDialog(
            onDismissRequest = { showMethodDialog = false },
            title = { Text("طريقة حساب مواقيت الصلاة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalculationMethod.entries.forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (m == currentMethod) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().clickable {
                                vm.setCalculationMethod(m.key)
                                showMethodDialog = false
                            }
                        ) {
                            Text(m.labelAr, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMethodDialog = false }) { Text("إغلاق") } }
        )
    }

    if (showCertificate) {
        CertificateDialog(
            userName = prefs.userName,
            achievementTitle = "المستوى ${level.levelNumber}: ${level.titleAr}",
            subtitle = "${level.badgeTitle} • إجمالي النقاط: ${prefs.totalXp} • سلسلة: ${prefs.streakDays} أيام",
            onDismiss = { showCertificate = false }
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
