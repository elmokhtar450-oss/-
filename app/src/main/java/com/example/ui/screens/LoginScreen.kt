package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.CityPresets
import com.example.ui.components.AvatarBadge
import com.example.ui.components.PillTag
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald

@Composable
fun LoginScreen(
    appTitle: String,
    initialName: String,
    initialContact: String,
    initialCityId: String,
    onLoginSuccess: (name: String, contact: String, cityId: String, avatarIndex: Int) -> Unit,
    onAdminVerify: (adminName: String, password: String) -> Boolean
) {
    var name by remember { mutableStateOf(if (initialName == "المستخدم الصالح") "" else initialName) }
    var contact by remember { mutableStateOf(initialContact) }
    var selectedCityId by remember { mutableStateOf(initialCityId) }
    var selectedAvatar by remember { mutableIntStateOf(0) }
    var nameError by remember { mutableStateOf(false) }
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
            // Hero Header Art
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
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
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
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
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = appTitle,
                        fontFamily = ArefRuqaaFontFamily,
                        fontSize = 38.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "﴿وَتَوَاصَوْا بِالْحَقِّ وَتَوَاصَوْا بِالصَّبْرِ﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = 19.sp,
                        color = Color(0xFFFCE6B5),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Form Card Overlapping Hero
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
                        .padding(horizontal = 22.dp, vertical = 26.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column {
                        Text(
                            "تسجيل الدخول إلى رحلتك الإيمانية",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "سجّل بياناتك محلياً على جهازك لحفظ نقاطك ووردك والانضمام لمجموعة الصحبة الصالحة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Avatar Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختر رمز حسابك", style = MaterialTheme.typography.labelLarge)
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
                    }

                    // Name Input
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError) nameError = false
                        },
                        label = { Text("الاسم الكامل أو اللقب") },
                        placeholder = { Text("مثال: محمد أحمد") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        isError = nameError,
                        supportingText = {
                            if (nameError) Text("يرجى إدخال اسمك للمتابعة")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_name_input")
                    )

                    // Optional Phone/Email
                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text("رقم الهاتف أو البريد الإلكتروني (اختياري)") },
                        placeholder = { Text("للتعرف عليك بين الصحبة") },
                        leadingIcon = { Icon(Icons.Rounded.ContactPhone, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_contact_input")
                    )

                    // City Selection Chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مدينتك (لحساب مواقيت الصلاة بدقة)", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CityPresets) { city ->
                                FilterChip(
                                    selected = selectedCityId == city.id,
                                    onClick = { selectedCityId = city.id },
                                    label = { Text(city.nameAr) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (name.trim().isBlank()) {
                                nameError = true
                            } else {
                                onLoginSuccess(name.trim(), contact.trim(), selectedCityId, selectedAvatar)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("login_submit_button")
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "دخول وبدء الرحلة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text(
                                "بياناتك محفوظة محلياً على هاتفك فقط. فور الدخول سيظهر لك رابط الانضمام لجروب الصحبة على واتساب.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Discreet small logo at the very bottom (no visible admin text)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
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
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), CircleShape)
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
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("دخول لوحة المشرفين", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "أدخل اسم المشرف وكلمة المرور الخاصة بالإدارة للدخول المباشر إلى لوحة التحكم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = adminName,
                        onValueChange = { adminName = it; errorMsg = null },
                        label = { Text("اسم المشرف") },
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
                            adminName.isBlank() -> errorMsg = "يرجى إدخال اسم المشرف"
                            onAdminVerify(adminName, password) -> showAdminDialog = false
                            else -> errorMsg = "كلمة المرور غير صحيحة"
                        }
                    },
                    modifier = Modifier.testTag("admin_login_submit_button")
                ) { Text("دخول اللوحة") }
            },
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false }) { Text("إلغاء") }
            }
        )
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
