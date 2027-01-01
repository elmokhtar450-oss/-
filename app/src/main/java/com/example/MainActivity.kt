package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.CloudAuthHelper
import com.example.data.cloud.CloudConstants
import com.example.data.cloud.CloudPrayerReminder
import com.example.data.cloud.CloudRepository
import com.example.data.cloud.CloudWakeupPing
import com.example.data.local.SohbaDatabase
import com.example.data.model.PrayerStatus
import com.example.data.model.PrayerType
import com.example.notifications.FajrWakeHelper
import com.example.notifications.ReminderNotifier
import com.example.notifications.SohbaAlertService
import com.example.notifications.WakeAlarmService
import com.example.notifications.WakePromptActivity
import com.example.ui.CloudSyncViewModel
import com.example.ui.MainTab
import com.example.ui.SohbaViewModel
import com.example.ui.SubScreen
import com.example.ui.components.GlobalRefreshContainer
import com.example.ui.components.GlobalRefreshIconButton
import com.example.ui.components.PillTag
import com.example.ui.components.SohbaDrawableImage
import com.example.ui.components.prayerAccentColor
import com.example.ui.components.prayerImageRes
import com.example.ui.components.prayerMoodSubtitleAr
import com.example.ui.screens.*
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MissedAmber
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.SohbaTheme
import com.example.util.AudioHelper
import com.example.util.AudioPlaybackState
import com.example.util.PrayerTimesCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SohbaViewModel = viewModel()
            val prefs by vm.prefs.collectAsState()
            val prefsLoaded by vm.prefsLoaded.collectAsState()
            val localConfigMap by vm.configMap.collectAsState()
            val context = LocalContext.current
            val scope = rememberCoroutineScope()

            // Observe Firebase Auth state live
            var currentUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
            var authCheckDone by remember { mutableStateOf(currentUid != null) }
            var isGoogleLoading by remember { mutableStateOf(false) }
            var authError by remember { mutableStateOf<String?>(null) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUid = auth.currentUser?.uid
                    if (auth.currentUser == null) {
                        SohbaAlertService.stop(context)
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            LaunchedEffect(Unit) {
                if (Firebase.auth.currentUser == null) {
                    CloudAuthHelper.attemptSilentAutoSignIn(context)
                    currentUid = Firebase.auth.currentUser?.uid
                }
                authCheckDone = true
            }

            val subScreen by vm.subScreen.collectAsState()
            fun checkNotifGranted(): Boolean {
                val runtimeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else true
                return runtimeOk && NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
            var notifGranted by remember { mutableStateOf(checkNotifGranted()) }
            var notifDenialCount by remember { mutableIntStateOf(0) }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                val grantedNow = checkNotifGranted()
                if (grantedNow && !notifGranted) {
                    vm.scheduleAllExactAdhanAlarms()
                }
                notifGranted = grantedNow
            }

            val notifPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                val enabledNow = granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
                notifGranted = enabledNow
                if (enabledNow) {
                    vm.scheduleAllExactAdhanAlarms()
                    vm.showToast("تم تفعيل الأذان والإشعارات والتذكيرات بنجاح 🤍")
                } else {
                    notifDenialCount += 1
                    vm.showToast("لا يمكن استخدام التطبيق قبل تفعيل الإشعارات ليصلك الأذان والتذكيرات")
                }
            }

            SohbaTheme(
                themeMode = prefs.themeMode,
                fontScale = prefs.fontScale,
                highContrast = prefs.highContrast
            ) {
                val uid = currentUid
                when {
                    !prefsLoaded || !authCheckDone -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    subScreen == SubScreen.Admin && uid == null -> {
                        AdminScreen(vm = vm, onBack = { vm.closeSubScreen() }, cloudVm = null)
                    }
                    uid == null -> {
                        LoginScreen(
                            appTitle = localConfigMap["app_title"] ?: "الصحبة الصالحة",
                            isGoogleLoading = isGoogleLoading,
                            authError = authError,
                            onGoogleSignInClick = {
                                scope.launch {
                                    isGoogleLoading = true
                                    authError = null
                                    val res = CloudAuthHelper.signInWithGoogle(context)
                                    isGoogleLoading = false
                                    res.onFailure { authError = it.message }
                                }
                            },
                            onAdminVerify = { adminName, password ->
                                vm.verifyAndOpenAdmin(adminName, password)
                            }
                        )
                    }
                    else -> {
                        key(uid) {
                            val cloudVm: CloudSyncViewModel = viewModel(
                                key = "cloud_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        CloudSyncViewModel(
                                            repo = CloudRepository.getInstance(context),
                                            uid = uid,
                                            appContext = context.applicationContext
                                        )
                                    }
                                }
                            )
                            val profileLoaded by cloudVm.profileLoaded.collectAsState()
                            val userProfile by cloudVm.userProfile.collectAsState()
                            val cloudConfigMap by cloudVm.configMap.collectAsState()
                            val cloudFeedback by cloudVm.feedbackMessage.collectAsState()
                            val isSavingProfile by cloudVm.isSaving.collectAsState()
                            val pendingReminders by cloudVm.pendingIncomingReminders.collectAsState()
                            val pendingWakeupPings by cloudVm.pendingWakeupPings.collectAsState()
                            val todayPrayers by vm.todayPrayers.collectAsState()
                            val todayPrayersLoaded by vm.todayPrayersLoaded.collectAsState()
                            val schedule by vm.schedule.collectAsState()
                            val tick by vm.tick.collectAsState()
                            val todayDateKey by vm.todayDateKey.collectAsState()
                            val nowMin = remember(tick) { FajrWakeHelper.currentMinutesOfDay() }
                            val isFajrWindowOpen = remember(schedule, nowMin) {
                                FajrWakeHelper.isFajrWakeWindowActive(schedule, nowMin)
                            }

                            // Strictly isolate local cached account identity & prayer logs per Firebase UID
                            val syncedLocalUid by vm.syncedLocalUid.collectAsState()
                            LaunchedEffect(uid) {
                                vm.prepareLocalAccountForUid(uid, CloudRepository.getInstance(context))
                            }
                            LaunchedEffect(uid, userProfile, syncedLocalUid) {
                                val p = userProfile
                                if (syncedLocalUid == uid && p != null && p.profileCompleted) {
                                    // Don't overwrite freshly saved display name with a stale snapshot
                                    if (cloudVm.hasRecentProfileSync(5000L)) return@LaunchedEffect
                                    // Pull admin remote XP updates only when no local XP push is in flight
                                    val syncedVal = cloudVm.lastKnownSyncedXp()
                                    val adminChangedXp = syncedVal != null &&
                                        p.xp != syncedVal &&
                                        p.xp != prefs.totalXp &&
                                        !cloudVm.hasRecentXpSync(5000L)
                                    vm.syncCloudAccountProfile(uid, p, allowXpOverwrite = adminChangedXp)
                                    if (syncedVal == null || adminChangedXp) {
                                        cloudVm.markXpHydrated(p.xp, p.streakDays)
                                    }
                                }
                            }

                            // Keep cached Fajr/Sunrise minutes synced for background SohbaAlertService
                            LaunchedEffect(schedule, todayDateKey) {
                                FajrWakeHelper.cacheFajrWindow(context, schedule)
                            }

                            val mergedConfig = remember(localConfigMap, cloudConfigMap) {
                                localConfigMap + cloudConfigMap
                            }

                            // Hydrate server-side immutable quiz attempts so reinstalls / other devices stay locked
                            val myCloudQuizAttempts by cloudVm.myQuizAttempts.collectAsState()
                            val myQuizAttemptsLoaded by cloudVm.myQuizAttemptsLoaded.collectAsState()
                            val allGlobalQuizzesForSync by cloudVm.globalQuizzes.collectAsState()
                            val localQuizzesForSync by vm.quizzes.collectAsState()
                            val localAttemptsForSync by vm.quizAttempts.collectAsState()
                            val quizAttemptsTickForSync by vm.quizAttemptsTick.collectAsState()
                            LaunchedEffect(uid, myCloudQuizAttempts) {
                                vm.hydrateCompletedQuizzesFromCloud(uid, myCloudQuizAttempts)
                            }
                            LaunchedEffect(
                                uid,
                                myQuizAttemptsLoaded,
                                myCloudQuizAttempts,
                                allGlobalQuizzesForSync,
                                localQuizzesForSync,
                                localAttemptsForSync,
                                quizAttemptsTickForSync
                            ) {
                                if (!myQuizAttemptsLoaded || uid.isBlank()) return@LaunchedEffect
                                val existingKeys = myCloudQuizAttempts.map { it.quizKey }.toSet()
                                val missing = vm.getLocalCompletedQuizzesForBackfill(
                                    uid = uid,
                                    cloudQuizzes = allGlobalQuizzesForSync,
                                    alreadyInCloudKeys = existingKeys
                                )
                                missing.forEach { item ->
                                    cloudVm.submitCloudQuizAttempt(
                                        quizKey = item.quizKey,
                                        quizTitle = item.quizTitle,
                                        categoryLabel = item.categoryLabel,
                                        score = item.score,
                                        total = item.total,
                                        earnedXp = item.earnedXp,
                                        isGlobalQuiz = item.isGlobalQuiz,
                                        showFailureToast = false
                                    )
                                }
                            }

                            // Mirror cloud feedback into app snackbar
                            LaunchedEffect(cloudFeedback) {
                                cloudFeedback?.let {
                                    vm.showToast(it)
                                    cloudVm.consumeFeedback()
                                }
                            }

                            // Start / stop background alert listener service based on account status
                            LaunchedEffect(uid, userProfile?.activeAccount, notifGranted) {
                                if (userProfile?.activeAccount == true && notifGranted) {
                                    SohbaAlertService.start(context)
                                } else if (userProfile?.activeAccount == false) {
                                    SohbaAlertService.stop(context)
                                }
                            }

                            val alertPrefs = remember(context) {
                                context.getSharedPreferences("sohba_notified_alerts", Context.MODE_PRIVATE)
                            }

                            // Cross-device prayer reminders — NOTIFICATION ONLY (no full-screen overlay!)
                            LaunchedEffect(pendingReminders, userProfile?.activeAccount) {
                                if (userProfile?.activeAccount == false) return@LaunchedEffect
                                val cutoffMs = System.currentTimeMillis() - 60L * 60_000L
                                pendingReminders.forEach { rem ->
                                    val key = "rem_${rem.id}"
                                    val createdMs = rem.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                    if (rem.id.isNotBlank() && createdMs >= cutoffMs && !alertPrefs.getBoolean(key, false)) {
                                        alertPrefs.edit().putBoolean(key, true).apply()
                                        ReminderNotifier.showNotification(
                                            context = context,
                                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                                            notificationId = 4100 + (rem.id.hashCode() and 0x7FFF),
                                            title = "تذكير بصلاة ${rem.prayerLabel} • ${rem.senderName}",
                                            body = rem.message.ifBlank { "قوم يلا صلِّ ${rem.prayerLabel} في الصحبة 🤍" }
                                        )
                                    }
                                }
                            }

                            // Fire NON-STOP full-screen wake alarm IMMEDIATELY for fresh admin wakeup pings — unless already awake today!
                            LaunchedEffect(pendingWakeupPings, userProfile?.activeAccount) {
                                if (userProfile?.activeAccount == false) return@LaunchedEffect
                                if (FajrWakeHelper.isAwakeTodayForUid(context, uid)) return@LaunchedEffect
                                val cutoffMs = System.currentTimeMillis() - 120L * 60_000L
                                pendingWakeupPings.forEach { ping ->
                                    val key = "wake_${ping.id}"
                                    val createdMs = ping.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                    if (ping.id.isNotBlank() && createdMs >= cutoffMs && !alertPrefs.getBoolean(key, false)) {
                                        alertPrefs.edit().putBoolean(key, true).apply()
                                        WakeAlarmService.start(
                                            context = context,
                                            docId = ping.id,
                                            senderName = ping.senderName,
                                            message = ping.message.ifBlank { "يلا قوم اصحى لصلاة الفجر! ⏰" }
                                        )
                                    }
                                }
                            }

                            // Global broadcast notification when another member posts a Fajr wake-up request (deduped with SohbaAlertService)
                            val globalWakeups by cloudVm.fajrWakeups.collectAsState()
                            LaunchedEffect(globalWakeups, userProfile?.activeAccount) {
                                if (userProfile?.activeAccount == false) return@LaunchedEffect
                                val cutoffMs = System.currentTimeMillis() - 15L * 60_000L
                                globalWakeups.forEach { entry ->
                                    val key = "fw_${entry.id}"
                                    val rawMs = entry.createdAt?.toDate()?.time
                                    val isFresh = if (rawMs != null) {
                                        rawMs >= cutoffMs
                                    } else {
                                        entry.dateKey == todayDateKey
                                    }
                                    if (
                                        entry.id.isNotBlank() &&
                                        !alertPrefs.getBoolean(key, false) &&
                                        entry.userId != uid &&
                                        entry.status == "waiting" &&
                                        isFresh
                                    ) {
                                        alertPrefs.edit().putBoolean(key, true).apply()
                                        ReminderNotifier.showNotification(
                                            context = context,
                                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                                            notificationId = 6600 + (entry.id.hashCode() and 0x7FFF),
                                            title = "${entry.displayName} عايز يصحى للفجر ⏰",
                                            body = entry.message.ifBlank { "ادخل التطبيق واضغط «صحّيه» وقت الفجر لتنبيهه 🤍" }
                                        )
                                    }
                                }
                            }

                            // Mirror fresh global admin broadcasts as notifications (deduped with SohbaAlertService)
                            val globalAnnouncements by cloudVm.announcements.collectAsState()
                            LaunchedEffect(globalAnnouncements, userProfile?.activeAccount) {
                                if (userProfile?.activeAccount == false) return@LaunchedEffect
                                val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60_000L
                                globalAnnouncements.forEach { ann ->
                                    val key = "ann_${ann.id}"
                                    val createdMs = ann.createdAt?.toDate()?.time ?: 0L
                                    if (
                                        ann.id.isNotBlank() &&
                                        ann.activeAnnouncement &&
                                        createdMs >= cutoffMs &&
                                        !alertPrefs.getBoolean(key, false)
                                    ) {
                                        alertPrefs.edit().putBoolean(key, true).apply()
                                        ReminderNotifier.showNotification(
                                            context = context,
                                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                                            notificationId = 7700 + (ann.id.hashCode() and 0x7FFF),
                                            title = ann.title.ifBlank { "رسالة من إدارة الصحبة الصالحة" },
                                            body = ann.body
                                        )
                                    }
                                }
                            }

                            // Unified live sync: EVERY activity's XP (prayers, quizzes, questions, adhkar, tasbih, quran, khatmah, tasks, reminders)
                            // updates the user's global Sohba leaderboard score automatically!
                            LaunchedEffect(uid, userProfile?.profileCompleted, prefs.totalXp, prefs.streakDays, syncedLocalUid) {
                                if (syncedLocalUid == uid && userProfile?.profileCompleted == true) {
                                    kotlinx.coroutines.delay(400L)
                                    cloudVm.syncTotalXp(
                                        xp = prefs.totalXp,
                                        streakDays = prefs.streakDays
                                    )
                                }
                            }

                            // Sync today's prayer checkmarks live to worldwide Sohba directory (only AFTER local logs are isolated to this uid!)
                            LaunchedEffect(todayPrayers, prefs.totalXp, userProfile?.profileCompleted, todayDateKey, syncedLocalUid) {
                                if (syncedLocalUid == uid && userProfile?.profileCompleted == true) {
                                    val safeXp = maxOf(prefs.totalXp, userProfile?.xp ?: 0)
                                    todayPrayers.forEach { log ->
                                        val prayed = log.statusKey == PrayerStatus.ON_TIME.key ||
                                            log.statusKey == PrayerStatus.IN_MOSQUE.key
                                        if (prayed) {
                                            cloudVm.syncPrayerCheck(
                                                prayerKey = log.prayerKey,
                                                prayed = true,
                                                xp = safeXp,
                                                streakDays = prefs.streakDays
                                            )
                                        }
                                    }
                                }
                            }

                            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                                cloudVm.refreshAppConfigNow(showToast = false)
                                if (userProfile?.activeAccount == true && notifGranted) {
                                    SohbaAlertService.start(context)
                                }
                            }

                            val updatePolicy by cloudVm.appUpdatePolicy.collectAsState()
                            val updateRequired = remember(updatePolicy) {
                                updatePolicy.isUpdateRequired(
                                    installedVersionCode = BuildConfig.VERSION_CODE,
                                    installedVersionName = BuildConfig.VERSION_NAME
                                )
                            }
                            val policyKey = remember(updatePolicy) {
                                "${updatePolicy.latestVersionCode}:${updatePolicy.latestVersionName}:${updatePolicy.forceUpdate}"
                            }
                            var dismissedOptionalUpdateKey by remember { mutableStateOf<String?>(null) }
                            var adminBypassedUpdateKey by remember { mutableStateOf<String?>(null) }
                            val isLiveCloudAdmin by cloudVm.isCloudAdminState.collectAsState()
                            val isAdminEditing = isLiveCloudAdmin && subScreen == SubScreen.Admin
                            val shouldShowUpdateGate = updateRequired &&
                                !isAdminEditing &&
                                adminBypassedUpdateKey != policyKey &&
                                (updatePolicy.forceUpdate || dismissedOptionalUpdateKey != policyKey)

                            when {
                                !profileLoaded -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                }
                                userProfile?.activeAccount == false -> {
                                    BannedAccountScreen(
                                        onRefreshStatus = {
                                            cloudVm.refreshProfileStatus()
                                        },
                                        onSignOut = {
                                            SohbaAlertService.stop(context)
                                            vm.logout()
                                        }
                                    )
                                }
                                shouldShowUpdateGate -> {
                                    com.example.ui.components.ForceUpdateGate(
                                        policy = updatePolicy,
                                        installedVersionName = BuildConfig.VERSION_NAME,
                                        installedVersionCode = BuildConfig.VERSION_CODE,
                                        isAdmin = isLiveCloudAdmin,
                                        onOpenUrlFailed = {
                                            vm.showToast("تعذر فتح رابط المتجر — تأكد من تثبيت المتجر أو تجربة رابط آخر")
                                        },
                                        onDismissOptional = {
                                            dismissedOptionalUpdateKey = policyKey
                                        },
                                        onAdminBypass = {
                                            adminBypassedUpdateKey = policyKey
                                        }
                                    )
                                }
                                userProfile == null || userProfile?.profileCompleted != true -> {
                                    CompleteProfileScreen(
                                        appTitle = mergedConfig["app_title"] ?: "الصحبة الصالحة",
                                        initialName = cloudVm.userDisplayFallback,
                                        isSaving = isSavingProfile,
                                        onDetectGps = { ctx, onDetected ->
                                            cloudVm.detectCountryAndGovernorate(ctx, onDetected)
                                        },
                                        onSaveProfile = { name, phone, country, gov, useGps, avatar, gender ->
                                            cloudVm.saveCompletedProfile(
                                                displayName = name,
                                                fullPhone = phone,
                                                country = country,
                                                governorate = gov,
                                                useGps = useGps,
                                                xp = prefs.totalXp,
                                                streakDays = prefs.streakDays,
                                                avatarIndex = avatar,
                                                gender = gender
                                            ) {
                                                vm.setGender(gender)
                                                vm.completeLogin(name, CloudConstants.extractFirstFourDigits(phone), prefs.cityId, avatar)
                                            }
                                        },
                                        onSignOut = {
                                            SohbaAlertService.stop(context)
                                            vm.logout()
                                        }
                                    )
                                }
                                else -> {
                                    SohbaRootApp(
                                        vm = vm,
                                        cloudVm = cloudVm,
                                        pendingReminders = pendingReminders,
                                        pendingWakeupPings = pendingWakeupPings
                                    )
                                    val pastUnloggedPrayers = remember(schedule, todayPrayers, nowMin) {
                                        PrayerType.entries.filter { p ->
                                            p.isTrackable &&
                                                (schedule.timesMinutes[p] ?: Int.MAX_VALUE) <= nowMin &&
                                                todayPrayers.firstOrNull { it.prayerKey == p.key }?.let {
                                                    PrayerStatus.fromKey(it.statusKey) == PrayerStatus.PENDING
                                                } != false
                                        }
                                    }
                                    var missedCheckReady by remember(uid, todayDateKey) { mutableStateOf(false) }
                                    LaunchedEffect(uid, todayDateKey, todayPrayersLoaded, syncedLocalUid, prefs.showWelcomeAfterLogin) {
                                        if (todayPrayersLoaded && syncedLocalUid == uid && !prefs.showWelcomeAfterLogin) {
                                            kotlinx.coroutines.delay(350L)
                                            missedCheckReady = true
                                        } else {
                                            missedCheckReady = false
                                        }
                                    }
                                    val missedBatchKey = remember(todayDateKey, pastUnloggedPrayers) {
                                        "$todayDateKey:" + pastUnloggedPrayers.joinToString(",") { it.key }
                                    }
                                    var dismissedMissedBatchKey by remember { mutableStateOf<String?>(null) }

                                    if (!notifGranted && subScreen == SubScreen.None) {
                                        NotificationGateDialog(
                                            showOpenSettings = notifDenialCount >= 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                                !NotificationManagerCompat.from(context).areNotificationsEnabled(),
                                            onAllow = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && notifDenialCount <= 1) {
                                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    runCatching {
                                                        val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                        context.startActivity(settingsIntent)
                                                    }
                                                }
                                            },
                                            onOpenSettings = {
                                                runCatching {
                                                    val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(settingsIntent)
                                                }
                                            }
                                        )
                                    } else if (prefs.showWelcomeAfterLogin && notifGranted) {
                                        WelcomeGroupDialog(
                                            userName = if (userProfile?.gender == "female") "أختنا الكريمة" else (userProfile?.displayName?.ifBlank { prefs.userName } ?: prefs.userName),
                                            welcomeTitle = mergedConfig["welcome_title"] ?: "أهلاً بك في الصحبة الصالحة 🤍",
                                            welcomeMessage = mergedConfig["welcome_message"]
                                                ?: "نورت عائلة الصحبة الصالحة! انضم الآن إلى جروب واتساب الرسمي لتذكير بعضنا بالصلاة والورد اليومي.",
                                            whatsappUrl = mergedConfig["whatsapp_url"] ?: SohbaDatabase.DEFAULT_WHATSAPP_URL,
                                            onJoinWhatsApp = {
                                                vm.openWhatsAppGroup(context)
                                                vm.dismissWelcome()
                                            },
                                            onCopyLink = { vm.showToast("تم نسخ رابط جروب الواتساب بنجاح") },
                                            onDismiss = { vm.dismissWelcome() }
                                        )
                                    } else if (
                                        missedCheckReady &&
                                        todayPrayersLoaded &&
                                        syncedLocalUid == uid &&
                                        notifGranted &&
                                        !prefs.showWelcomeAfterLogin &&
                                        subScreen == SubScreen.None &&
                                        pastUnloggedPrayers.isNotEmpty() &&
                                        dismissedMissedBatchKey != missedBatchKey
                                    ) {
                                        MissedPrayersLogDialog(
                                            prayers = pastUnloggedPrayers,
                                            timeLabelFor = { p ->
                                                PrayerTimesCalculator.formatMinutes12h(schedule.timesMinutes[p] ?: 0)
                                            },
                                            onLogPrayer = { p, status ->
                                                vm.logPrayer(p, status)
                                            },
                                            onDismiss = {
                                                dismissedMissedBatchKey = missedBatchKey
                                            }
                                        )
                                    }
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
private fun BannedAccountScreen(
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(128.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_prayer_night,
                        contentDescription = "خلفية هادئة",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x993E110E), Color(0xE62E0B09))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Block,
                                    contentDescription = "حساب محظور",
                                    tint = Color(0xFFFFB4A3),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "الحساب محظور",
                            fontFamily = ArefRuqaaFontFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "تم حظر حسابك من المطور عمر مختار لمخالفة شروط التطبيق",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 28.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "لن تتمكن من الدخول إلى التطبيق إلا بعد فك الحظر من إدارة التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onRefreshStatus,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("banned_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تحديث حالة الحساب", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("banned_signout_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تسجيل الخروج")
                    }
                }
            }
        }
    }
}

@Composable
private fun MissedPrayersLogDialog(
    prayers: List<PrayerType>,
    timeLabelFor: (PrayerType) -> String,
    onLogPrayer: (PrayerType, PrayerStatus) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 480.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Full-bleed Dawn Mosque Archway Banner Header
                Box(modifier = Modifier.fillMaxWidth().height(162.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_missed_prayers_banner,
                        contentDescription = "مشهد الفجر في ساحة المسجد",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x6604241C),
                                        Color(0xAA062E25),
                                        Color(0xEE04221B)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(
                                text = "متبقي ${prayers.size} ${if (prayers.size == 1) "صلاة" else "صلوات"} اليوم",
                                icon = Icons.Rounded.Mosque,
                                containerColor = Color(0xFFE7BE6A),
                                contentColor = Color(0xFF2B1C00)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismiss)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "إغلاق",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "صلوات أذّنت اليوم ولم تُسجّل",
                                fontFamily = ArefRuqaaFontFamily,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "بضغطة واحدة سجّل صلاتك واجمع نقاط التزامك في الصحبة 🤍",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF6E6C3)
                            )
                        }
                    }
                }

                // Illustrated Prayer Cards List
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    prayers.forEach { prayer ->
                        val accent = prayerAccentColor(prayer)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 2.dp,
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                // Dedicated prayer-time artwork strip
                                Box(modifier = Modifier.fillMaxWidth().height(86.dp)) {
                                    SohbaDrawableImage(
                                        resId = prayerImageRes(prayer),
                                        contentDescription = "مشهد صلاة ${prayer.labelAr}",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        accent.copy(alpha = 0.88f),
                                                        accent.copy(alpha = 0.55f),
                                                        accent.copy(alpha = 0.35f)
                                                    )
                                                )
                                            )
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.White.copy(alpha = 0.22f),
                                                modifier = Modifier.size(42.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = when (prayer) {
                                                            PrayerType.FAJR -> Icons.Rounded.WbTwilight
                                                            PrayerType.SUNRISE -> Icons.Rounded.WbSunny
                                                            PrayerType.DHUHR -> Icons.Rounded.LightMode
                                                            PrayerType.ASR -> Icons.Rounded.BrightnessMedium
                                                            PrayerType.MAGHRIB -> Icons.Rounded.NightsStay
                                                            PrayerType.ISHA -> Icons.Rounded.Bedtime
                                                        },
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = "صلاة ${prayer.labelAr}",
                                                    fontFamily = ArefRuqaaFontFamily,
                                                    fontSize = 23.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = prayerMoodSubtitleAr(prayer),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        PillTag(
                                            text = "أذّنت ${timeLabelFor(prayer)}",
                                            icon = Icons.Rounded.Schedule,
                                            containerColor = Color(0xE6FFFFFF),
                                            contentColor = Color(0xFF142721)
                                        )
                                    }
                                }

                                // Crisp 3-choice action bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onLogPrayer(prayer, PrayerStatus.IN_MOSQUE) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MosqueEmerald,
                                            contentColor = Color.White
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1.05f)
                                            .heightIn(min = 48.dp)
                                            .testTag("catchup_mosque_${prayer.key}")
                                    ) {
                                        Icon(Icons.Rounded.Mosque, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("جماعة", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1)
                                            Text("+٢٥", fontSize = 10.sp, color = Color(0xFFFCE6B5), maxLines = 1)
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onLogPrayer(prayer, PrayerStatus.ON_TIME) },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("catchup_ontime_${prayer.key}")
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("صلّيتها", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, maxLines = 1)
                                            Text("+١٥", fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onLogPrayer(prayer, PrayerStatus.MISSED) },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .heightIn(min = 48.dp)
                                            .testTag("catchup_missed_${prayer.key}")
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(15.dp), tint = MissedAmber)
                                        Spacer(Modifier.width(4.dp))
                                        Text("فاتتني", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, color = MissedAmber)
                                    }
                                }
                            }
                        }
                    }
                }

                // Subtle Footer Action
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "يمكنك التعديل لاحقاً من شاشة الصلاة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("catchup_later_btn")
                    ) {
                        Text("لاحقاً", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationGateDialog(
    showOpenSettings: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Dialog(
        onDismissRequest = { /* Mandatory — cannot dismiss without granting notifications */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(148.dp)) {
                    SohbaDrawableImage(
                        resId = R.drawable.img_prayer_night,
                        contentDescription = "مسجد مضاء بالفوانيس ليلاً",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x660B1D33), Color(0xCC062820), Color(0xEE04201A))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE7BE6A).copy(alpha = 0.25f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color(0xFFFCE6B5),
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "تفعيل الإشعارات مطلوب للدخول",
                            fontFamily = ArefRuqaaFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "اسمح بالإشعارات لتصلك كل التنبيهات في وقتها بدقة:",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(
                        Icons.Rounded.Mosque to "شاشة وصوت الأذان تلقائياً عند كل صلاة",
                        Icons.Rounded.AutoAwesome to "الصلاة على النبي ﷺ والذكر كل ٣٠ دقيقة",
                        Icons.Rounded.MenuBook to "أذكار الصباح بعد الفجر وأذكار بعد كل صلاة",
                        Icons.Rounded.AlarmOn to "نداء الفجر (مين صاحي؟) وتذكيرات الصحبة",
                        Icons.Rounded.EmojiEvents to "تنبيهات الصيام والمسابقات اليومية"
                    ).forEach { (icon, line) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onAllow,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("allow_notifications_gate_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تفعيل الإشعارات الآن", fontWeight = FontWeight.Bold)
                    }
                    if (showOpenSettings) {
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_notif_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح إعدادات الإشعارات")
                        }
                    }
                }
            }
        }
    }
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
private fun SohbaRootApp(
    vm: SohbaViewModel,
    cloudVm: CloudSyncViewModel,
    pendingReminders: List<CloudPrayerReminder>,
    pendingWakeupPings: List<CloudWakeupPing>
) {
    val currentTab by vm.currentTab.collectAsState()
    val canNavigateBackTab by vm.canNavigateBackTab.collectAsState()
    val subScreen by vm.subScreen.collectAsState()
    val prefs by vm.prefs.collectAsState()
    val toast by vm.toastMessage.collectAsState()
    val audioState by vm.audioState.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val doGlobalRefresh: () -> Unit = {
        vm.refreshAppData {
            if (cloudVm.isCloudAdmin) cloudVm.reloadAdminUsers()
        }
    }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeToast()
        }
    }

    when (val sub = subScreen) {
        SubScreen.Qibla -> QiblaScreen(vm = vm, onBack = { vm.closeSubScreen() })
        SubScreen.PrayerReminders -> PrayerRemindersScreen(vm = vm, onBack = { vm.closeSubScreen() })
        SubScreen.Admin -> AdminScreen(vm = vm, onBack = { vm.closeSubScreen() }, cloudVm = cloudVm)
        is SubScreen.QuizPlay -> QuizPlayScreen(
            vm = vm,
            quiz = sub.quiz,
            questions = sub.questions,
            quizKey = sub.quizKey,
            cloudVm = cloudVm,
            onExit = { vm.closeSubScreen() }
        )
        is SubScreen.WirdReader -> WirdReaderOverlay(
            startPage = sub.startPage,
            endPage = sub.endPage,
            fontScale = prefs.fontScale,
            khatmahJuz = sub.khatmahJuz,
            onDismiss = { vm.closeSubScreen() },
            onSaveAyah = { item ->
                vm.saveBookmark(item.surahNumber, item.surahNameAr, item.ayah.numberInSurah)
                vm.showToast("تم حفظ علامة الوقف: ${item.surahNameAr} آية ${item.ayah.numberInSurah} ✓")
            },
            onCompleteWird = { saved ->
                if (sub.khatmahRound != null && sub.khatmahJuz != null) {
                    cloudVm.completeActiveKhatmahJuz(
                        roundNumber = sub.khatmahRound,
                        juzNumber = sub.khatmahJuz,
                        onXpAwarded = { xp -> vm.awardBonusXp(xp) }
                    )
                } else {
                    val count = (sub.endPage - sub.startPage + 1).coerceAtLeast(1)
                    vm.completeWirdWithSavedAyah(saved, count)
                }
                vm.closeSubScreen()
            }
        )
        SubScreen.None -> {
            BackHandler(enabled = canNavigateBackTab || currentTab != MainTab.PRAYERS) {
                vm.navigateBack()
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        val cloudAnnouncements by cloudVm.announcements.collectAsState()
                        var dismissedAnnId by remember { mutableStateOf<String?>(null) }
                        val latestAnn = cloudAnnouncements.firstOrNull { it.activeAnnouncement && it.id != dismissedAnnId }
                        val barTitle = when (currentTab) {
                            MainTab.PRAYERS -> "الصُحْبَة الصَّالِحَة"
                            MainTab.QURAN -> "القرآن الكريم"
                            MainTab.ADHKAR -> "اليوميات والبرنامج"
                            MainTab.SOHBA -> "الصحبة الصالحة"
                            MainTab.PROFILE -> "حسابي"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = barTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { vm.shareApp(context) },
                                        modifier = Modifier.testTag("global_share_app_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "مشاركة التطبيق",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    GlobalRefreshIconButton(
                                        isRefreshing = isRefreshing,
                                        onRefresh = doGlobalRefresh,
                                        testTag = "global_refresh_button"
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                            AnimatedVisibility(
                                visible = latestAnn != null && pendingReminders.isEmpty() && pendingWakeupPings.isEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                latestAnn?.let { ann ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ann.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(ann.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { dismissedAnnId = ann.id }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "إخفاء الرسالة")
                                            }
                                        }
                                    }
                                }
                            }
                            // Persistent Active Cross-Device Prayer Reminder Banner until recipient taps "أنا صليت"
                            AnimatedVisibility(
                                visible = pendingReminders.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val topRem = pendingReminders.firstOrNull()
                                if (topRem != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "تذكير بصلاة ${topRem.prayerLabel} • ${topRem.senderName}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    topRem.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    cloudVm.acknowledgePrayerReminder(topRem) { prayerKey ->
                                                        vm.logPrayerByKey(prayerKey)
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MosqueEmerald,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp),
                                                modifier = Modifier.heightIn(min = 48.dp).testTag("banner_i_prayed_button")
                                            ) {
                                                Text("أنا صليت ✓", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            // Live "مين صاحي؟" (Are you awake?) Reply Banner
                            AnimatedVisibility(
                                visible = pendingWakeupPings.isNotEmpty(),
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val topPing = pendingWakeupPings.firstOrNull()
                                if (topPing != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        shadowElevation = 4.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.WbTwilight,
                                                    contentDescription = "نداء مين صاحي",
                                                    tint = MaterialTheme.colorScheme.tertiary
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "مين صاحي؟ • ${topPing.senderName}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        topPing.message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        WakeAlarmService.stop(context)
                                                        FajrWakeHelper.markAwakeToday(context)
                                                        cloudVm.replyWakeupPing(topPing, "awake")
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("banner_wakeup_awake_btn")
                                                ) {
                                                    Text("صاحي ☀️", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                Button(
                                                    onClick = {
                                                        WakeAlarmService.stop(context)
                                                        FajrWakeHelper.markAwakeToday(context)
                                                        cloudVm.replyWakeupPing(topPing, "prayed") {
                                                            vm.logPrayerByKey("fajr")
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MosqueEmerald,
                                                        contentColor = Color.White
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("banner_wakeup_prayed_btn")
                                                ) {
                                                    Text("صلّيت ✓", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        WakeAlarmService.stop(context)
                                                        cloudVm.replyWakeupPing(topPing, "sleeping")
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("banner_wakeup_sleep_btn")
                                                ) {
                                                    Text("نايم 😴", fontWeight = FontWeight.Bold, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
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
                                        else if (audioState.isError) vm.audio.retryLastStream()
                                        else vm.audio.stop()
                                    },
                                    onPrev = { vm.audio.skipQuranSurah(-1) },
                                    onNext = { vm.audio.skipQuranSurah(+1) },
                                    onSeek = { ms -> vm.audio.seekTo(ms) },
                                    onRetry = { vm.audio.retryLastStream() },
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
                        GlobalRefreshContainer(
                            isRefreshing = isRefreshing,
                            onRefresh = doGlobalRefresh,
                            modifier = Modifier.fillMaxSize()
                        ) {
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
                                        MainTab.PRAYERS -> PrayersScreen(vm = vm, modifier = contentMod, cloudVm = cloudVm)
                                        MainTab.QURAN -> QuranScreen(vm = vm, modifier = contentMod, cloudVm = cloudVm)
                                        MainTab.ADHKAR -> AdhkarScreen(vm = vm, modifier = contentMod, cloudVm = cloudVm)
                                        MainTab.SOHBA -> SohbaScreen(vm = vm, cloudVm = cloudVm, modifier = contentMod)
                                        MainTab.PROFILE -> ProfileScreen(vm = vm, modifier = contentMod, cloudVm = cloudVm)
                                    }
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
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Int) -> Unit,
    onRetry: () -> Unit,
    onStop: () -> Unit
) {
    val container = if (state.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val content = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val isQuran = state.activeKey?.startsWith("quran_") == true

    var isDragging by remember(state.activeKey) { mutableStateOf(false) }
    var dragFraction by remember(state.activeKey) { mutableFloatStateOf(0f) }
    val liveFraction = if (state.durationMs > 0) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val displayFraction = if (isDragging) dragFraction else liveFraction
    val displayedPosMs = if (isDragging) {
        (dragFraction * state.durationMs).toInt().coerceIn(0, state.durationMs.coerceAtLeast(0))
    } else {
        state.positionMs
    }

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
        Column(modifier = Modifier.padding(bottom = 2.dp)) {
            if (state.isPreparing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (state.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "مشغل الصوت" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleLabel = when {
                        isDragging && state.durationMs > 0 ->
                            "التنقل إلى ${AudioHelper.formatTimeMs(displayedPosMs)} من ${AudioHelper.formatTimeMs(state.durationMs)}"
                        isQuran && state.isPlaying ->
                            "يعمل في الخلفية والستارة • اسحب الشريط للتقديم أو التأخير"
                        isQuran && state.isPaused ->
                            "متوقف مؤقتاً • اسحب الشريط للتنقل"
                        else -> state.statusNote.orEmpty()
                    }
                    Text(
                        text = subtitleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (state.isError) {
                    IconButton(onClick = onRetry, modifier = Modifier.testTag("mini_audio_retry_btn")) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "إعادة محاولة تشغيل الصوت",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else if (state.activeKey != null) {
                    if (isQuran) {
                        IconButton(onClick = onPrev, modifier = Modifier.testTag("mini_audio_prev_btn")) {
                            Icon(
                                Icons.Rounded.SkipNext,
                                contentDescription = "السورة السابقة",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    IconButton(onClick = onPlayPause, modifier = Modifier.testTag("mini_audio_play_pause_btn")) {
                        Icon(
                            if (state.isPlaying) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                            contentDescription = if (state.isPlaying) "إيقاف مؤقت" else "استئناف",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    if (isQuran) {
                        IconButton(onClick = onNext, modifier = Modifier.testTag("mini_audio_next_btn")) {
                            Icon(
                                Icons.Rounded.SkipPrevious,
                                contentDescription = "السورة التالية",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = onStop, modifier = Modifier.testTag("mini_audio_stop_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل")
                }
            }
            if (state.durationMs > 0 && !state.isError && state.activeKey != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = AudioHelper.formatTimeMs(displayedPosMs),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = content.copy(alpha = 0.85f)
                        )
                        Slider(
                            value = displayFraction,
                            onValueChange = { frac ->
                                isDragging = true
                                dragFraction = frac.coerceIn(0f, 1f)
                            },
                            onValueChangeFinished = {
                                val target = (dragFraction * state.durationMs).toInt()
                                onSeek(target)
                                isDragging = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 32.dp)
                                .testTag("mini_audio_seek_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = content,
                                activeTrackColor = content,
                                inactiveTrackColor = content.copy(alpha = 0.28f)
                            )
                        )
                        Text(
                            text = AudioHelper.formatTimeMs(state.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = content.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}
