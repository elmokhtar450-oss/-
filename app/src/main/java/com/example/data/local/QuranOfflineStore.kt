package com.example.data.local

import android.content.Context
import com.example.data.model.AyahItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads the complete offline Uthmani Mushaf (114 Surahs, 6,236 Ayahs)
 * bundled in app/src/main/assets/quran_uthmani.json with zero internet needed.
 * Merges curated Tafsir & reflections from QuranCatalog where available,
 * AND fetches & permanently caches complete authentic Arabic Tafsir (التفسير الميسر)
 * for ALL 114 Surahs / 6,236 Ayahs from api.alquran.cloud/v1/surah/{n}/ar.muyassar!
 */
data class WirdPageAyah(
    val surahNumber: Int,
    val surahNameAr: String,
    val ayah: AyahItem,
    val page: Int
)

object QuranOfflineStore {
    private val mutex = Mutex()
    @Volatile
    private var cachedSurahs: Map<Int, List<AyahItem>>? = null

    suspend fun loadSurahAyahs(context: Context, surahNumber: Int): List<AyahItem> {
        val map = ensureLoaded(context)
        return map[surahNumber].orEmpty()
    }

    suspend fun firstPageOfSurah(context: Context, surahNumber: Int): Int {
        val map = ensureLoaded(context)
        val first = map[surahNumber]?.firstOrNull()?.page ?: 1
        return first.coerceIn(1, 604)
    }

    suspend fun loadWirdRangeAyahs(
        context: Context,
        startPage: Int,
        endPage: Int
    ): List<WirdPageAyah> {
        val safeStart = startPage.coerceIn(1, 604)
        val safeEnd = endPage.coerceIn(safeStart, 604)
        val map = ensureLoaded(context)
        val surahNameMap = QuranCatalog.allSurahs.associate { it.number to it.nameAr }
        val collected = ArrayList<WirdPageAyah>()
        for (sNum in 1..114) {
            val list = map[sNum].orEmpty()
            val sName = surahNameMap[sNum] ?: "$sNum"
            for (a in list) {
                if (a.page in safeStart..safeEnd) {
                    collected.add(WirdPageAyah(sNum, sName, a, a.page))
                }
            }
        }
        collected.sortWith(compareBy({ it.page }, { it.surahNumber }, { it.ayah.numberInSurah }))
        return collected
    }

    /**
     * Fetches authentic Arabic Tafsir (التفسير الميسر) for any of the 114 Surahs.
     * Caches each Surah permanently under filesDir/tafsir so it works offline after first load.
     */
    suspend fun loadSurahTafsir(context: Context, surahNumber: Int): Map<Int, String> {
        return withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "tafsir").apply { mkdirs() }
            val cacheFile = File(dir, "muyassar_$surahNumber.json")

            // 1) Try local permanent cache first (instant & offline!)
            if (cacheFile.exists()) {
                val parsed = parseTafsirJson(runCatching { cacheFile.readText(Charsets.UTF_8) }.getOrNull())
                if (parsed.isNotEmpty()) return@withContext parsed
            }

            // 2) Download authentic التفسير الميسر for this Surah
            val remoteJson = runCatching {
                val url = URL("https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 12000
                    requestMethod = "GET"
                }
                if (conn.responseCode == 200) {
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else null
            }.getOrNull()

            if (!remoteJson.isNullOrBlank()) {
                val parsed = parseTafsirJson(remoteJson)
                if (parsed.isNotEmpty()) {
                    runCatching { cacheFile.writeText(remoteJson, Charsets.UTF_8) }
                    return@withContext parsed
                }
            }
            emptyMap()
        }
    }

    private fun parseTafsirJson(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val arr = root.getJSONObject("data").getJSONArray("ayahs")
            val map = HashMap<Int, String>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val num = obj.getInt("numberInSurah")
                val text = obj.getString("text").trim()
                if (text.isNotEmpty()) {
                    map[num] = text
                }
            }
            map
        }.getOrDefault(emptyMap())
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
