package com.example.notifications

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.cloud.CloudRepository
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.MosqueEmerald
import com.example.ui.theme.SohbaTheme
import com.example.ui.theme.TajawalFontFamily
import kotlinx.coroutines.launch

/**
 * Gorgeous full-screen overlay Activity styled like AdhanOverlayActivity that pops up
 * even when the user is in another app or the phone is locked for:
 *  - "أنت صاحي ولا لأ؟" pings (with direct reply buttons)
 *  - Prayer reminder nudges ("قوم يلا صلِّ في الصحبة")
 *  - Global Fajr wake-up requests ("فلان عايز يصحى")
 */
class WakePromptActivity : ComponentActivity() {

    private var activeMode: String = MODE_WAKE_PING
    private var activeDocId: String = ""

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreen()

        val mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_WAKE_PING
        val docId = intent?.getStringExtra(EXTRA_DOC_ID).orEmpty()
        val senderName = intent?.getStringExtra(EXTRA_SENDER_NAME) ?: "عضو من الصحبة"
        val prayerLabel = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        val message = intent?.getStringExtra(EXTRA_MESSAGE) ?: "أنت صاحي ولا لأ؟"
        activeMode = mode
        activeDocId = docId

        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            IntentFilter(ACTION_CLOSE_OVERLAY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            val scope = rememberCoroutineScope()
            val cloudRepo = remember { CloudRepository.getInstance(applicationContext) }

            SohbaTheme {
                BackHandler(enabled = mode == MODE_URGENT_ALARM) {
                    // Use Volume Down or tap awake button to silence the alarm
                }
                WakePromptContent(
                    mode = mode,
                    senderName = senderName,
                    prayerLabel = prayerLabel,
                    message = message,
                    onReply = { status ->
                        // Stop the looping alarm sound, vibration, and TTS immediately
                        WakeAlarmService.stop(this@WakePromptActivity)
                        if (mode == MODE_URGENT_ALARM || mode == MODE_WAKE_PING) {
                            if (status == "awake" || status == "prayed") {
                                // One-time-only lock for today + mark request as "خلاص صحي ✓"
                                FajrWakeHelper.markAwakeAndSyncCloud(
                                    context = this@WakePromptActivity,
                                    pingDocId = docId,
                                    replyStatus = status
                                )
                                Toast.makeText(
                                    this@WakePromptActivity,
                                    if (status == "prayed") "تقبل الله صلاة الفجر ✓" else "تم إطفاء المنبه ✓",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                // "sleeping" — notify sender WITHOUT locking awake today
                                if (docId.isNotBlank()) {
                                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                        runCatching { cloudRepo.replyWakeupPing(docId, "sleeping") }
                                    }
                                }
                                Toast.makeText(
                                    this@WakePromptActivity,
                                    "تم إبلاغ الصحبة إنك لسه نايم شوية 😴",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            finish()
                        } else {
                            if (mode == MODE_PRAYER_REMINDER && docId.isNotBlank() && status == "prayed") {
                                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                    runCatching { cloudRepo.markReminderPrayed(docId) }
                                }
                            }
                            finish()
                        }
                    },
                    onDismiss = {
                        if (mode != MODE_URGENT_ALARM) {
                            WakeAlarmService.stop(this@WakePromptActivity)
                            finish()
                        }
                    }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
            (activeMode == MODE_URGENT_ALARM || activeMode == MODE_WAKE_PING)
        ) {
            WakeAlarmService.stop(this)
            FajrWakeHelper.markAwakeAndSyncCloud(this, activeDocId, "awake")
            Toast.makeText(this, "تم إطفاء المنبه وتسجيل إنك صحيت خلاص ✓", Toast.LENGTH_LONG).show()
            finish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(closeReceiver) }
        super.onDestroy()
    }

    private fun configureLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(KeyguardManager::class.java)
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        const val EXTRA_MODE = "prompt_mode"
        const val EXTRA_DOC_ID = "doc_id"
        const val EXTRA_SENDER_NAME = "sender_name"
        const val EXTRA_PRAYER_LABEL = "prayer_label"
        const val EXTRA_MESSAGE = "message"
        const val ACTION_CLOSE_OVERLAY = "com.example.notifications.CLOSE_WAKE_OVERLAY"

        const val MODE_WAKE_PING = "wake_ping"
        const val MODE_URGENT_ALARM = "urgent_alarm"
        const val MODE_PRAYER_REMINDER = "prayer_reminder"
        const val MODE_WAKEUP_BROADCAST = "wakeup_broadcast"

        fun createIntent(
            context: Context,
            mode: String,
            docId: String,
            senderName: String,
            prayerLabel: String = "",
            message: String
        ): Intent = Intent(context, WakePromptActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_MODE, mode)
            putExtra(EXTRA_DOC_ID, docId)
            putExtra(EXTRA_SENDER_NAME, senderName)
            putExtra(EXTRA_PRAYER_LABEL, prayerLabel)
            putExtra(EXTRA_MESSAGE, message)
        }
    }
}

@Composable
private fun WakePromptContent(
    mode: String,
    senderName: String,
    prayerLabel: String,
    message: String,
    onReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "wake_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wake_scale"
    )

    val (badgeText, headline, icon) = when (mode) {
        WakePromptActivity.MODE_URGENT_ALARM -> Triple(
            "منبه إيقاظ عاجل • لا يتوقف إلا بعد الرد",
            "يلا قوم اصحى!",
            Icons.Rounded.AlarmOn
        )
        WakePromptActivity.MODE_PRAYER_REMINDER -> Triple(
            "تذكير صلاة من الصحبة",
            "قوم يلا صلِّ $prayerLabel 🤍",
            Icons.Rounded.Mosque
        )
        WakePromptActivity.MODE_WAKEUP_BROADCAST -> Triple(
            "نداء إيقاظ الفجر",
            "$senderName عايز يصحى!",
            Icons.Rounded.AlarmOn
        )
        else -> Triple(
            "أنت صاحي؟ • نداء مباشر",
            "أنت صاحي ولا لأ؟",
            Icons.Rounded.WbTwilight
        )
    }

    val gradientColors = when (mode) {
        WakePromptActivity.MODE_URGENT_ALARM -> listOf(
            Color(0xFF3A0A0A), Color(0xFF6B1E0E), Color(0xFF9E5A10), Color(0xFF230606)
        )
        WakePromptActivity.MODE_PRAYER_REMINDER -> listOf(
            Color(0xFF06251D), Color(0xFF0A4939), Color(0xFF10624C), Color(0xFF041D16)
        )
        else -> listOf(
            Color(0xFF0C1E2B), Color(0xFF10344A), Color(0xFF0E4A45), Color(0xFF071A24)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x33F2C96B),
                modifier = Modifier.border(1.dp, Color(0x66F2C96B), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = Color(0xFFFCE6B5), modifier = Modifier.size(18.dp))
                    Text(
                        badgeText,
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCE6B5)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(Color(0x55F2C96B), Color(0x220E5E4A), Color.Transparent))
                        )
                        .border(2.dp, Color(0x99F2C96B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = badgeText, tint = Color(0xFFFCE6B5), modifier = Modifier.size(68.dp))
                }

                Text(
                    text = headline,
                    fontFamily = ArefRuqaaFontFamily,
                    fontSize = 36.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (mode == WakePromptActivity.MODE_WAKEUP_BROADCAST) {
                                "ساعده وابعث له تذكير «أنت صاحي؟»"
                            } else {
                                "من: $senderName"
                            },
                            fontFamily = TajawalFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFCE6B5),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = message,
                            fontFamily = AmiriFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 34.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (mode) {
                    WakePromptActivity.MODE_URGENT_ALARM -> {
                        Button(
                            onClick = { onReply("awake") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF2C96B),
                                contentColor = Color(0xFF281200)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("urgent_alarm_awake_btn")
                        ) {
                            Icon(Icons.Rounded.WbSunny, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("صحيت خلاص ☀️ (إيقاف المنبه)", fontFamily = TajawalFontFamily, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = { onReply("prayed") },
                            colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("urgent_alarm_prayed_btn")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("صلّيت الفجر ✓ (إيقاف المنبه)", fontFamily = TajawalFontFamily, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(
                            text = "اضغط زر خفض الصوت (من داخل أو خارج التطبيق) أو «صحيت خلاص» لإيقاف المنبه مرة واحدة اليوم ✓",
                            fontFamily = TajawalFontFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFFCE6B5).copy(alpha = 0.9f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        )
                    }
                    WakePromptActivity.MODE_WAKE_PING -> {
                        Button(
                            onClick = { onReply("awake") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE7BE6A),
                                contentColor = Color(0xFF281900)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("wake_overlay_awake_btn")
                        ) {
                            Text("صاحي الحمد لله ☀️", fontFamily = TajawalFontFamily, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Button(
                            onClick = { onReply("prayed") },
                            colors = ButtonDefaults.buttonColors(containerColor = MosqueEmerald, contentColor = Color.White),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("wake_overlay_prayed_btn")
                        ) {
                            Text("صلّيت بالفعل ✓", fontFamily = TajawalFontFamily, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = { onReply("sleeping") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wake_overlay_sleep_btn")
                        ) {
                            Text("لسه نايم شوية 😴", fontFamily = TajawalFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    WakePromptActivity.MODE_PRAYER_REMINDER -> {
                        Button(
                            onClick = { onReply("prayed") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE7BE6A),
                                contentColor = Color(0xFF281900)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).testTag("reminder_overlay_prayed_btn")
                        ) {
                            Text("أنا صليت ✓ • تقبّل الله", fontFamily = TajawalFontFamily, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            Text("قمت أتوضأ وأصلي 🤲", fontFamily = TajawalFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE7BE6A),
                                contentColor = Color(0xFF281900)
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) {
                            Text("حسناً • جزاكم الله خيراً", fontFamily = TajawalFontFamily, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
