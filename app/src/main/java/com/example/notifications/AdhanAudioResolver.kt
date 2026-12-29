package com.example.notifications

import android.content.Context
import androidx.annotation.RawRes
import com.example.R
import com.example.data.local.SeedData
import com.example.data.model.MuadhinInfo
import java.io.File

/**
 * Resolves each Muadhin ID strictly to its own unique bundled offline MP3
 * in res/raw/ so every Adhan plays instantaneously (0ms, zero buffering, zero hanging)
 * and switching Muadhin ALWAYS switches to the exact selected voice.
 */
object AdhanAudioResolver {

    @RawRes
    fun rawResFor(muadhinId: String?): Int = when (muadhinId) {
        "makkah" -> R.raw.adhan_makkah
        "madinah" -> R.raw.adhan_madinah
        "egypt" -> R.raw.adhan_egypt
        "alafasy" -> R.raw.adhan_alafasy
        "aqsa" -> R.raw.adhan_aqsa
        "abdulbasit" -> R.raw.adhan_abdulbasit
        "refaat" -> R.raw.adhan_refaat
        "minshawi" -> R.raw.adhan_minshawi
        "naqshbandi" -> R.raw.adhan_naqshbandi
        "dosari" -> R.raw.adhan_dosari
        "qatami" -> R.raw.adhan_qatami
        else -> R.raw.adhan_makkah
    }

    fun muadhinFor(muadhinId: String?): MuadhinInfo =
        SeedData.muadhins.firstOrNull { it.id == muadhinId } ?: SeedData.muadhins.first()

    /**
     * Deletes any legacy downloaded adhan_*.mp3 cache files that could previously
     * contain a mismatched fallback voice.
     */
    fun cleanupLegacyCache(context: Context) {
        runCatching {
            val dir = context.applicationContext.filesDir
            dir.listFiles { file ->
                file.isFile && file.name.startsWith("adhan_") &&
                    (file.name.endsWith(".mp3") || file.name.endsWith(".mp3.tmp"))
            }?.forEach { file: File ->
                runCatching { file.delete() }
            }
        }
    }
}
