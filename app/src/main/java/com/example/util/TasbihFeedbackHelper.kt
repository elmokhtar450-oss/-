package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Reliable vibration & click sound helper for the Electronic Tasbih.
 * Uses Vibrator/VibratorManager directly (not just View soft-haptic feedback)
 * so vibration works clearly even when system touch-feedback is disabled,
 * and uses ToneGenerator for crisp, zero-latency bead clicks and milestone tones.
 */
class TasbihFeedbackHelper(context: Context) {
    private val appContext = context.applicationContext
    private var toneGenerator: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    }.getOrNull()

    private fun getVibrator(): Vibrator? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
        }.getOrNull()
    }

    fun vibrate(isMilestone: Boolean) {
        val vib = getVibrator() ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isMilestone) {
                    VibrationEffect.createWaveform(longArrayOf(0, 75, 55, 120), -1)
                } else {
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    vib.vibrate(
                        effect,
                        android.os.VibrationAttributes.createForUsage(
                            android.os.VibrationAttributes.USAGE_TOUCH
                        )
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                if (isMilestone) vib.vibrate(longArrayOf(0, 75, 55, 120), -1)
                else vib.vibrate(45L)
            }
        }
    }

    fun playClickSound(isMilestone: Boolean) {
        runCatching {
            if (toneGenerator == null) {
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
            }
            if (isMilestone) {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 150)
            } else {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
            }
        }
    }

    fun release() {
        runCatching { toneGenerator?.release() }
        toneGenerator = null
    }
}
