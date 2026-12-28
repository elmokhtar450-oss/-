package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.cloud.CloudConstants
import com.example.data.cloud.GoogleSignInButton
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PillTag
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald

@Composable
fun LoginScreen(
    appTitle: String,
    isGoogleLoading: Boolean,
    authError: String?,
    onGoogleSignInClick: () -> Unit,
    onAdminVerify: (adminName: String, password: String) -> Boolean
) {
    var showAdminDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            LoginHeroHeader(appTitle = appTitle)

            Card(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-28).dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 28.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "أهلاً بك في الصحبة العالمية",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "سجّل دخولك للانضمام لقائمة الصحبة حول العالم، وتبادل تذكيرات الصلاة، والمشاركة في الختمة الجماعية، وتلقي التحديثات المباشرة من الإدارة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Feature highlights
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LoginFeatureRow(Icons.Rounded.Public, "مزامنة فورية لكل التعديلات والمهام في جميع الأجهزة")
                        LoginFeatureRow(Icons.Rounded.NotificationsActive, "تذكيرات صلاة متبادلة بين الصحبة حتى تضغط «أنا صليت»")
                        LoginFeatureRow(Icons.Rounded.MenuBook, "ختمة جماعية من ٣٠ جزءاً تُحجز باسمك وتُجدد تلقائياً")
                        LoginFeatureRow(Icons.Rounded.Shield, "خصوصيتك محفوظة: يظهر فقط أول ٤ أرقام من هاتفك في الصحبة")
                    }

                    if (!authError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    GoogleSignInButton(
                        isLoading = isGoogleLoading,
                        onClick = onGoogleSignInClick,
                        label = "الدخول بحساب Google"
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "بعد الدخول ستُكمل بياناتك (الاسم، رقم الهاتف، البلد والمحافظة أو GPS) ليظهر حسابك في الصحبة فوراً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "تصميم وتطوير المطور عمر مختار",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_developer_credit")
                    )

                    Spacer(Modifier.height(6.dp))

                    // Discreet small logo at the very bottom (NO visible admin text)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { showAdminDialog = true }
                                .testTag("login_admin_logo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_app_icon_fg),
                                contentDescription = appTitle,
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
        }
    }

    if (showAdminDialog) {
        var adminName by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showAdminDialog = false },
            title = { Text("تسجيل الدخول", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = adminName,
                        onValueChange = { adminName = it; errorMsg = null },
                        label = { Text("الاسم (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_login_name_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = errorMsg != null,
                        supportingText = { errorMsg?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("admin_login_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            password.isBlank() -> errorMsg = "يرجى إدخال كلمة المرور"
                            onAdminVerify(adminName, password) -> showAdminDialog = false
                            else -> errorMsg = "كلمة المرور غير صحيحة"
                        }
                    },
                    modifier = Modifier.testTag("admin_login_submit_button")
                ) { Text("دخول") }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun CompleteProfileScreen(
    appTitle: String,
    initialName: String,
    isSaving: Boolean,
    onDetectGps: (Context, (String, String) -> Unit) -> Unit,
    onSaveProfile: (name: String, phone: String, country: String, governorate: String, useGps: Boolean, avatarIndex: Int, gender: String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initialName.takeIf { it != "المستخدم الصالح" }.orEmpty()) }
    var phone by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") } // Mandatory: must choose "male" or "female"
    var selectedCountry by remember { mutableStateOf("مصر") }
    var selectedGov by remember { mutableStateOf("القاهرة") }
    var useGps by remember { mutableStateOf(false) }
    var selectedAvatar by remember { mutableIntStateOf(0) }
    var nameError by remember { mutableStateOf(false) }
    var phoneError by remember { mutableStateOf(false) }
    var genderError by remember { mutableStateOf(false) }

    val governorates = remember(selectedCountry) {
        CloudConstants.COUNTRIES_AND_GOVERNORATES[selectedCountry] ?: listOf("المدينة الرئيسية")
    }
    LaunchedEffect(selectedCountry) {
        if (selectedGov !in governorates) {
            selectedGov = governorates.firstOrNull() ?: "القاهرة"
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onDetectGps(context) { c, g ->
                selectedCountry = c
                selectedGov = g
                useGps = true
            }
        }
    }

    val maskedPreview = remember(phone) {
        val prefix = CloudConstants.extractFirstFourDigits(phone)
        if (prefix.isEmpty()) "•••••••" else "$prefix•••••••"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            LoginHeroHeader(appTitle = appTitle)

            Card(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-28).dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "إكمال بيانات حسابك",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "ليظهر حسابك في قائمة الصحبة ولوحة الإدارة حول العالم",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onSignOut) {
                            Text("تبديل الحساب")
                        }
                    }

                    // Avatar picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        (0..4).forEach { idx ->
                            val selected = selectedAvatar == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                        else Modifier
                                    )
                                    .padding(if (selected) 3.dp else 0.dp)
                                    .clickable { selectedAvatar = idx }
                            ) {
                                AvatarBadge(index = idx, name = name.ifBlank { "ص" }, size = if (selected) 48.dp else 42.dp)
                            }
                        }
                    }

                    // Mandatory Gender Selection
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "هل أنت ذكر أم أنثى؟ (إلزامي)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val maleSelected = gender == "male"
                            val femaleSelected = gender == "female"
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (maleSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (maleSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (maleSelected) 2.dp else 1.dp,
                                    color = if (genderError && gender.isBlank()) MaterialTheme.colorScheme.error
                                    else if (maleSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { gender = "male"; genderError = false }
                                    .testTag("gender_male_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Male, contentDescription = "ذكر", modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ذكر", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (femaleSelected) MosqueEmerald else MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = if (femaleSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (femaleSelected) 2.dp else 1.dp,
                                    color = if (genderError && gender.isBlank()) MaterialTheme.colorScheme.error
                                    else if (femaleSelected) MosqueEmerald
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { gender = "female"; genderError = false }
                                    .testTag("gender_female_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Female, contentDescription = "أنثى", modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("أنثى", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                        if (genderError) {
                            Text(
                                "يرجى اختيار ذكر أو أنثى للمتابعة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (gender == "female") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MosqueEmerald.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MosqueEmerald.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        contentDescription = "خصوصية محمية",
                                        tint = MosqueEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        "خصوصيتك محمية بالكامل: لن يظهر اسمك نهائياً في الصحبة أو الترتيب أو الإشعارات أو الختمة أو نداء الفجر — سيظهر فقط أول ٤ أرقام من رقمك ($maskedPreview).",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; nameError = false },
                        label = { Text(if (gender == "female") "الاسم (سري ولا يظهر في الصحبة أبداً)" else "الاسم الكامل أو اللقب") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        isError = nameError,
                        supportingText = {
                            if (nameError) Text("يرجى إدخال اسمك")
                            else if (gender == "female") Text("يُحفظ بخصوصية تامة ولا يظهر لأي عضو في الصحبة")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { c -> c.isDigit() || c == '+' }
                            phoneError = false
                        },
                        label = { Text("رقم الهاتف") },
                        placeholder = { Text("01012345678") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = phoneError,
                        supportingText = {
                            Text(
                                if (phoneError) "يرجى إدخال رقم هاتف صحيح (٤ أرقام على الأقل)"
                                else if (gender == "female") "سيظهر في الصحبة أول ٤ أرقام فقط بدون الاسم: ${CloudConstants.extractFirstFourDigits(phone).ifEmpty { "••••" }}"
                                else "سيظهر للصحبة أول ٤ أرقام فقط: $maskedPreview"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                    )

                    // Country & Governorate OR GPS detection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("البلد والمحافظة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FilledTonalButton(
                            onClick = {
                                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                if (fine || coarse) {
                                    onDetectGps(context) { c, g ->
                                        selectedCountry = c
                                        selectedGov = g
                                        useGps = true
                                    }
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تحديد بالموقع GPS")
                        }
                    }

                    if (useGps) {
                        PillTag(
                            text = "الموقع المحدد: $selectedGov، $selectedCountry",
                            icon = Icons.Rounded.LocationOn,
                            containerColor = MosqueEmerald.copy(alpha = 0.14f),
                            contentColor = MosqueEmerald
                        )
                    }

                    Text("اختر البلد", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CloudConstants.COUNTRIES_AND_GOVERNORATES.keys.toList(), key = { "country_$it" }) { c ->
                            FilterChip(
                                selected = selectedCountry == c,
                                onClick = { selectedCountry = c; useGps = false },
                                label = { Text(c) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Text("اختر المحافظة / المدينة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(governorates, key = { "gov_${selectedCountry}_$it" }) { g ->
                            FilterChip(
                                selected = selectedGov == g,
                                onClick = { selectedGov = g; useGps = false },
                                label = { Text(g) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Button(
                        onClick = {
                            val digitsCount = phone.count { it.isDigit() }
                            genderError = gender != "male" && gender != "female"
                            nameError = name.trim().isBlank()
                            phoneError = digitsCount < 4
                            if (!genderError && !nameError && !phoneError) {
                                onSaveProfile(
                                    name.trim(),
                                    phone.trim(),
                                    selectedCountry,
                                    selectedGov,
                                    useGps,
                                    selectedAvatar,
                                    gender
                                )
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("complete_profile_submit_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "حفظ ودخول التطبيق",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "تصميم وتطوير المطور عمر مختار",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginHeroHeader(appTitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(248.dp)
    ) {
        SohbaDrawableImage(
            resId = R.drawable.img_prayer_hero,
            contentDescription = "خلفية الصحبة الصالحة",
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x99042C22), Color(0xCC06372B), Color(0xFF073A2E))
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF075C45))
                    .border(2.5.dp, Color(0xFFE7BE6A), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_app_icon_fg),
                    contentDescription = "شعار الصحبة الصالحة",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = appTitle,
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 36.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "﴿وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ﴾",
                fontFamily = AmiriFontFamily,
                fontSize = 18.sp,
                color = Color(0xFFFCE6B5),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoginFeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

@Composable
fun WelcomeGroupDialog(
    userName: String,
    welcomeTitle: String,
    welcomeMessage: String,
    whatsappUrl: String,
    onJoinWhatsApp: () -> Unit,
    onCopyLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn(initialScale = 0.88f)) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    ) {
                        SohbaDrawableImage(
                            resId = R.drawable.img_quran_banner,
                            contentDescription = "ترحيب بالصحبة الصالحة",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xBB053429))
                        )
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            PillTag(
                                text = "أهلاً بك يا $userName",
                                icon = Icons.Rounded.AutoAwesome,
                                containerColor = Color(0xFFE7BE6A),
                                contentColor = Color(0xFF2B1C00)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = welcomeTitle,
                                fontFamily = ArefRuqaaFontFamily,
                                fontSize = 26.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = welcomeMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MosqueEmerald.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = MosqueEmerald, modifier = Modifier.size(18.dp))
                                Text(
                                    text = whatsappUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MosqueEmerald,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("WhatsApp Group", whatsappUrl))
                                        onCopyLink()
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الرابط", tint = MosqueEmerald)
                                }
                            }
                        }

                        Button(
                            onClick = onJoinWhatsApp,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F8E4E), contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("join_whatsapp_welcome_button")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("انضم لجروب الصحبة على واتساب", fontWeight = FontWeight.ExtraBold)
                        }

                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text("دخول التطبيق الآن")
                        }
                    }
                }
            }
        }
    }
}
