package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.SohbaDatabase
import com.example.ui.MainTab
import com.example.ui.SohbaViewModel
import com.example.ui.SubScreen
import com.example.ui.screens.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.theme.SohbaTheme
import com.example.util.AudioHelper
import com.example.util.AudioPlaybackState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SohbaViewModel = viewModel()
            val prefs by vm.prefs.collectAsState()
            val prefsLoaded by vm.prefsLoaded.collectAsState()
            val configMap by vm.configMap.collectAsState()
            val context = LocalContext.current

            val subScreen by vm.subScreen.collectAsState()
            var notifGranted by remember {
                mutableStateOf(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    } else true
                )
            }
            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                notifGranted = granted
                if (granted) {
                    vm.scheduleAllPrePrayerReminders()
                    vm.scheduleThreeTimesDhikrReminders()
                    vm.showToast("تم تفعيل الإشعارات والتذكيرات بنجاح 🤍")
                } else {
                    vm.dismissNotifPrompt()
                    vm.showToast("يمكنك تفعيل الإشعارات لاحقاً من إعدادات الهاتف لتصلك التذكيرات")
                }
            }

            SohbaTheme(
                themeMode = prefs.themeMode,
                fontScale = prefs.fontScale,
                highContrast = prefs.highContrast
            ) {
                when {
                    !prefsLoaded -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    subScreen == SubScreen.Admin && !prefs.isLoggedIn -> {
                        AdminScreen(vm = vm, onBack = { vm.closeSubScreen() })
                    }
                    !prefs.isLoggedIn -> {
                        LoginScreen(
                            appTitle = configMap["app_title"] ?: "الصحبة الصالحة",
                            initialName = prefs.userName,
                            initialContact = prefs.userPhoneOrEmail,
                            initialCityId = prefs.cityId,
                            onLoginSuccess = { name, contact, cityId, avatar ->
                                vm.completeLogin(name, contact, cityId, avatar)
                            },
                            onAdminVerify = { adminName, password ->
                                vm.verifyAndOpenAdmin(adminName, password)
                            }
                        )
                    }
                    else -> {
                        SohbaRootApp(vm)
                        // First-entry Notification Permission Gate (Android 13+)
                        if (!notifGranted && !prefs.notifPromptDismissed && subScreen == SubScreen.None) {
                            NotificationGateDialog(
                                onAllow = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notifGranted = true
                                        vm.dismissNotifPrompt()
                                    }
                                },
                                onLater = { vm.dismissNotifPrompt() }
                            )
                        } else if (prefs.showWelcomeAfterLogin && (notifGranted || prefs.notifPromptDismissed)) {
                            WelcomeGroupDialog(
                                userName = prefs.userName,
                                welcomeTitle = configMap["welcome_title"] ?: "أهلاً بك في الصحبة الصالحة 🤍",
                                welcomeMessage = configMap["welcome_message"]
                                    ?: "نورت عائلة الصحبة الصالحة! انضم الآن إلى جروب واتساب الرسمي لتذكير بعضنا بالصلاة والورد اليومي.",
                                whatsappUrl = configMap["whatsapp_url"] ?: SohbaDatabase.DEFAULT_WHATSAPP_URL,
                                onJoinWhatsApp = {
                                    vm.openWhatsAppGroup(context)
                                    vm.dismissWelcome()
                                },
                                onCopyLink = { vm.showToast("تم نسخ رابط جروب الواتساب بنجاح") },
                                onDismiss = { vm.dismissWelcome() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationGateDialog(
    onAllow: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                "اسمح بالإشعارات لتجربة التذكيرات",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "عشان يوصلك كل تذكيرات الصحبة الصالحة في وقتها، يرجى السماح بإرسال الإشعارات:",
                    style = MaterialTheme.typography.bodyMedium
                )
                listOf(
                    "• تذكير قبل كل صلاة (الخمس صلوات)",
                    "• نداء الفجر: مين صاحي ومنبه الاستيقاظ",
                    "• تذكير صيام يوم الإثنين والخميس",
                    "• الصلاة على النبي ﷺ يوم الجمعة",
                    "• أذكار ٣ مرات يومياً (صباح، ظهر، مساء)"
                ).forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                modifier = Modifier.heightIn(min = 48.dp).testTag("allow_notifications_gate_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("السماح بالإشعارات")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("لاحقاً")
            }
        }
    )
}

private data class NavDest(
    val tab: MainTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navDestinations = listOf(
    NavDest(MainTab.PRAYERS, Icons.Rounded.Mosque, Icons.Outlined.Mosque),
    NavDest(MainTab.QURAN, Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    NavDest(MainTab.ADHKAR, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavDest(MainTab.SOHBA, Icons.Rounded.Groups, Icons.Outlined.Groups),
    NavDest(MainTab.PROFILE, Icons.Rounded.Person, Icons.Outlined.Person)
)

@Composable
private fun SohbaRootApp(vm: SohbaViewModel) {
    val currentTab by vm.currentTab.collectAsState()
    val subScreen by vm.subScreen.collectAsState()
    val toast by vm.toastMessage.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeToast()
        }
    }

    when (val sub = subScreen) {
        SubScreen.Qibla -> QiblaScreen(vm = vm, onBack = { vm.closeSubScreen() })
        SubScreen.Admin -> AdminScreen(vm = vm, onBack = { vm.closeSubScreen() })
        is SubScreen.QuizPlay -> QuizPlayScreen(
            vm = vm,
            quiz = sub.quiz,
            questions = sub.questions,
            onExit = { vm.closeSubScreen() }
        )
        SubScreen.None -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            AnimatedVisibility(
                                visible = audioState.activeKey != null || (audioState.isError && audioState.statusNote != null),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                MiniAudioPlayerBar(
                                    state = audioState,
                                    onPlayPause = {
                                        if (audioState.isPlaying) vm.audio.pause()
                                        else if (audioState.isPaused) vm.audio.resume()
                                        else vm.audio.stop()
                                    },
                                    onStop = { vm.audio.stop() }
                                )
                            }
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    tonalElevation = 6.dp
                                ) {
                                    navDestinations.forEach { dest ->
                                        val selected = currentTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { vm.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.tab.labelAr
                                                )
                                            },
                                            label = { Text(dest.tab.labelAr) },
                                            modifier = Modifier.testTag("nav_${dest.tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                Spacer(Modifier.height(16.dp))
                                navDestinations.forEach { dest ->
                                    val selected = currentTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { vm.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.tab.labelAr
                                            )
                                        },
                                        label = { Text(dest.tab.labelAr) }
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentMod = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    (fadeIn() + slideInHorizontally { it / 12 }) togetherWith
                                        (fadeOut() + slideOutHorizontally { -it / 12 })
                                },
                                label = "tab_transition"
                            ) { tab ->
                                when (tab) {
                                    MainTab.PRAYERS -> PrayersScreen(vm, contentMod)
                                    MainTab.QURAN -> QuranScreen(vm, contentMod)
                                    MainTab.ADHKAR -> AdhkarScreen(vm, contentMod)
                                    MainTab.SOHBA -> SohbaScreen(vm, contentMod)
                                    MainTab.PROFILE -> ProfileScreen(vm, contentMod)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAudioPlayerBar(
    state: AudioPlaybackState,
    onPlayPause: () -> Unit,
    onStop: () -> Unit
) {
    val container = if (state.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f

    Surface(
        color = container,
        contentColor = content,
        tonalElevation = 6.dp,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
    ) {
        Column {
            if (state.isPreparing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
            } else if (state.durationMs > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (state.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "مشغل الصوت" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val timeLabel = if (state.durationMs > 0) {
                        "${AudioHelper.formatTimeMs(state.positionMs)} / ${AudioHelper.formatTimeMs(state.durationMs)}"
                    } else {
                        state.statusNote.orEmpty()
                    }
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!state.isError && state.activeKey != null) {
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                            contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "استئناف",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                IconButton(onClick = onStop) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل")
                }
            }
        }
    }
}

