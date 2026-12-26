package com.example.data.local

import android.content.Context
import com.example.data.model.AyahItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Loads the complete offline Uthmani Mushaf (114 Surahs, 6,236 Ayahs)
 * bundled in app/src/main/assets/quran_uthmani.json with zero internet needed.
 * Merges curated Tafsir & reflections from QuranCatalog where available.
 */
object QuranOfflineStore {
    private val mutex = Mutex()
    @Volatile
    private var cachedSurahs: Map<Int, List<AyahItem>>? = null

    suspend fun loadSurahAyahs(context: Context, surahNumber: Int): List<AyahItem> {
        val map = ensureLoaded(context)
        return map[surahNumber].orEmpty()
    }

    private suspend fun ensureLoaded(context: Context): Map<Int, List<AyahItem>> {
        cachedSurahs?.let { return it }
        return mutex.withLock {
            cachedSurahs?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val result = mutableMapOf<Int, List<AyahItem>>()
                runCatching {
                    val jsonString = context.assets.open("quran_uthmani.json")
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                    val root = JSONObject(jsonString)
                    val surahsArr = root.getJSONObject("data").getJSONArray("surahs")
                    for (i in 0 until surahsArr.length()) {
                        val sObj = surahsArr.getJSONObject(i)
                        val sNum = sObj.getInt("number")
                        val ayahsArr = sObj.getJSONArray("ayahs")
                        val curatedMap = QuranCatalog.surahTexts[sNum]
                            ?.associateBy { it.numberInSurah }
                            .orEmpty()

                        val list = ArrayList<AyahItem>(ayahsArr.length())
                        for (j in 0 until ayahsArr.length()) {
                            val aObj = ayahsArr.getJSONObject(j)
                            val numInSurah = aObj.getInt("numberInSurah")
                            var rawText = aObj.getString("text").trim()
                            // Clean leading Basmalah from first ayah of surahs other than Al-Fatihah & At-Tawbah
                            // because SurahReaderDialog displays the ornate Basmalah header separately.
                            if (numInSurah == 1 && sNum != 1 && sNum != 9) {
                                val basmalahPrefix = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                                if (rawText.startsWith(basmalahPrefix)) {
                                    rawText = rawText.removePrefix(basmalahPrefix).trim()
                                }
                            }
                            val curated = curatedMap[numInSurah]
                            list.add(
                                AyahItem(
                                    numberInSurah = numInSurah,
                                    text = rawText,
                                    tafsir = curated?.tafsir.orEmpty(),
                                    reflection = curated?.reflection.orEmpty(),
                                    juz = aObj.optInt("juz", 0),
                                    page = aObj.optInt("page", 0)
                                )
                            )
                        }
                        result[sNum] = list
                    }
                }
                cachedSurahs = result
                result
            }
        }
    }
}
