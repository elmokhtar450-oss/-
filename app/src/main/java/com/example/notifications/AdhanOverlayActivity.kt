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
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.core.content.ContextCompat
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.SohbaTheme
import com.example.ui.theme.TajawalFontFamily

/**
 * Full-screen overlay Activity that wakes the screen and appears over the lockscreen
 * or any other app when an Adhan prayer time arrives.
 */
class AdhanOverlayActivity : ComponentActivity() {

    private val closeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            finish()
        }
    }

    private val prayerLabelState = mutableStateOf("الصلاة")
    private val prayerTimeTextState = mutableStateOf("")
    private val muadhinNameState = mutableStateOf("أذان الحرم المكي")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenDisplay()

        updateFromIntent(intent)

        ContextCompat.registerReceiver(
            this,
            closeReceiver,
            IntentFilter(ACTION_CLOSE_OVERLAY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        setContent {
            SohbaTheme {
                val prayerLabel by prayerLabelState
                val prayerTimeText by prayerTimeTextState
                val muadhinName by muadhinNameState
                AdhanOverlayContent(
                    prayerLabel = prayerLabel,
                    prayerTimeText = prayerTimeText,
                    muadhinName = muadhinName,
                    onStop = {
                        AdhanPlayerService.stop(this)
                        finish()
                    },
                    onSnooze = {
                        AdhanPlayerService.stop(this)
                        ReminderNotifier.schedulePrayerReminder(
                            this,
                            9205,
                            System.currentTimeMillis() + 5 * 60_000L,
                            "تذكير بصلاة $prayerLabel",
                            "مرت ٥ دقائق — يلا قوم صلِّ $prayerLabel 🤍"
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateFromIntent(intent)
    }

    private fun updateFromIntent(intent: Intent?) {
        prayerLabelState.value = intent?.getStringExtra(EXTRA_PRAYER_LABEL) ?: "الصلاة"
        prayerTimeTextState.value = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        muadhinNameState.value = intent?.getStringExtra(EXTRA_MUADHIN_NAME) ?: "أذان الحرم المكي"
    }

    private fun configureLockScreenDisplay() {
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

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            AdhanPlayerService.stop(this)
            Toast.makeText(this, "تم إيقاف الأذان ✓", Toast.LENGTH_SHORT).show()
            finish()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(closeReceiver) }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PRAYER_LABEL = "prayer_label"
        const val EXTRA_PRAYER_TIME = "prayer_time"
        const val EXTRA_MUADHIN_NAME = "muadhin_name"
        const val ACTION_CLOSE_OVERLAY = "com.example.notifications.CLOSE_ADHAN_OVERLAY"

        fun createIntent(
            context: Context,
            prayerLabel: String,
            prayerTimeText: String = "",
            muadhinName: String = ""
        ): Intent = Intent(context, AdhanOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_PRAYER_LABEL, prayerLabel)
            putExtra(EXTRA_PRAYER_TIME, prayerTimeText)
            putExtra(EXTRA_MUADHIN_NAME, muadhinName)
        }
    }
}

@Composable
private fun AdhanOverlayContent(
    prayerLabel: String,
    prayerTimeText: String,
    muadhinName: String,
    onStop: () -> Unit,
    onSnooze: () -> Unit
) {
    val pulse by rememberInfiniteTransition(label = "adhan_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF031F18),
                        Color(0xFF073A2E),
                        Color(0xFF0C4F3E),
                        Color(0xFF04221A)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top subtle badge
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
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFFFCE6B5),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "الصُّحْبَة الصَّالِحَة • أذان مباشر",
                        fontFamily = TajawalFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFCE6B5)
                    )
                }
            }

            // Center glowing Mosque emblem + Main headline
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0x55F2C96B), Color(0x220E5E4A), Color.Transparent)
                            )
                        )
                        .border(2.dp, Color(0x99F2C96B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Mosque,
                        contentDescription = "الأذان",
                        tint = Color(0xFFFCE6B5),
                        modifier = Modifier.size(72.dp)
                    )
                }

                Text(
                    text = "اللَّهُ أَكْبَرُ • اللَّهُ أَكْبَرُ",
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    color = Color(0xFFFCE6B5),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "حان الآن موعد أذان $prayerLabel",
                    fontFamily = ArefRuqaaFontFamily,
                    fontSize = 38.sp,
                    lineHeight = 52.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (prayerTimeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "الساعة $prayerTimeText",
                            fontFamily = TajawalFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFCE6B5),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }

                Text(
                    text = "حَيَّ عَلَى الصَّلَاةِ • حَيَّ عَلَى الْفَلَاحِ\n$muadhinName",
                    fontFamily = AmiriFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 32.sp,
                    color = Color(0xFFD5EDE4),
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE7BE6A),
                        contentColor = Color(0xFF281900)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .testTag("adhan_overlay_stop_btn")
                ) {
                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "إيقاف الأذان • قُمت للصلاة",
                        fontFamily = TajawalFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("adhan_overlay_snooze_btn")
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ذكّرني بعد ٥ دقائق",
                        fontFamily = TajawalFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
