package com.example.data.cloud

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject

data class StoreLinkOption(
    val id: String,
    val labelAr: String,
    val url: String
)

/**
 * Live remote update policy stored inside Firestore's `app_config/app_update_policy` document
 * so the admin can enforce or announce updates immediately from the in-app Admin Panel across
 * Samsung Galaxy Store, Uptodown, Huawei AppGallery, Google Play, or direct APK downloads.
 */
data class AppUpdatePolicy(
    val enabled: Boolean = false,
    val forceUpdate: Boolean = true,
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val title: String = DEFAULT_TITLE,
    val message: String = DEFAULT_MESSAGE,
    val primaryStoreUrl: String = "",
    val galaxyStoreUrl: String = "",
    val uptodownUrl: String = "",
    val appGalleryUrl: String = "",
    val directApkUrl: String = ""
) {
    fun availableStoreLinks(): List<StoreLinkOption> = buildList {
        val primary = normalizeUrl(primaryStoreUrl)
        val galaxy = normalizeUrl(galaxyStoreUrl)
        val uptodown = normalizeUrl(uptodownUrl)
        val huawei = normalizeUrl(appGalleryUrl)
        val apk = normalizeUrl(directApkUrl)

        if (primary.isNotEmpty()) add(StoreLinkOption("primary", "تحديث الآن", primary))
        if (galaxy.isNotEmpty() && galaxy != primary) add(StoreLinkOption("galaxy", "متجر سامسونج Galaxy Store", galaxy))
        if (uptodown.isNotEmpty() && uptodown != primary) add(StoreLinkOption("uptodown", "متجر Uptodown", uptodown))
        if (huawei.isNotEmpty() && huawei != primary) add(StoreLinkOption("huawei", "متجر هواوي AppGallery", huawei))
        if (apk.isNotEmpty() && apk != primary) add(StoreLinkOption("apk", "تحميل ملف APK مباشر", apk))
    }

    fun isUpdateRequired(installedVersionCode: Int, installedVersionName: String): Boolean {
        if (!enabled) return false
        if (latestVersionCode > 0 && latestVersionCode > installedVersionCode) return true
        val normRemote = normalizeDigits(latestVersionName)
        if (normRemote.isNotBlank() && compareSemVer(normRemote, installedVersionName) > 0) {
            return true
        }
        return false
    }

    /**
     * Serializes compactly and guarantees the resulting JSON never exceeds Firestore's
     * 2000-character `app_config.value` limit (so it can never be silently truncated).
     */
    fun toJsonString(): String {
        fun build(maxTitle: Int, maxMsg: Int, maxUrl: Int): String = JSONObject().apply {
            put("enabled", enabled)
            put("forceUpdate", forceUpdate)
            put("latestVersionCode", latestVersionCode.coerceAtLeast(0))
            put("latestVersionName", normalizeDigits(latestVersionName).trim().take(24))
            put("title", title.trim().ifBlank { DEFAULT_TITLE }.take(maxTitle))
            put("message", message.trim().ifBlank { DEFAULT_MESSAGE }.take(maxMsg))
            put("primaryStoreUrl", normalizeUrl(primaryStoreUrl).take(maxUrl))
            put("galaxyStoreUrl", normalizeUrl(galaxyStoreUrl).take(maxUrl))
            put("uptodownUrl", normalizeUrl(uptodownUrl).take(maxUrl))
            put("appGalleryUrl", normalizeUrl(appGalleryUrl).take(maxUrl))
            put("directApkUrl", normalizeUrl(directApkUrl).take(maxUrl))
        }.toString()

        val standard = build(maxTitle = 80, maxMsg = 300, maxUrl = 240)
        if (standard.length <= MAX_JSON_LENGTH) return standard
        val compact = build(maxTitle = 60, maxMsg = 180, maxUrl = 200)
        return if (compact.length <= MAX_JSON_LENGTH) compact else build(maxTitle = 50, maxMsg = 120, maxUrl = 160)
    }

    companion object {
        const val CONFIG_KEY = "app_update_policy"
        const val CONFIG_CATEGORY = "update"
        const val CONFIG_TITLE = "سياسة التحديث الإجباري والمتاجر"
        const val DEFAULT_TITLE = "يوجد تحديث جديد للتطبيق"
        const val DEFAULT_MESSAGE = "يتوفر إصدار جديد من الصحبة الصالحة بمميزات وإصلاحات مهمة. يرجى التحديث الآن للمتابعة — سيتم التثبيت فوق النسخة الحالية بدون مسح بياناتك أو حسابك."
        private const val MAX_JSON_LENGTH = 1900

        private val ALLOWED_SCHEMES = listOf("https://", "http://", "market://", "samsungapps://", "appmarket://")
        private val INVISIBLE_CHARS = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF\\s]+")

        /** Converts Arabic-Indic (٠-٩) and Extended Arabic-Indic (۰-۹) digits to ASCII 0-9. */
        fun normalizeDigits(input: String?): String {
            if (input.isNullOrEmpty()) return ""
            val sb = StringBuilder(input.length)
            for (ch in input) {
                when (ch) {
                    in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
                    in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
                    '٫', '،' -> sb.append('.')
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }

        /** Suggests the next minor version name (e.g. "1.1" -> "1.2", "2" -> "2.1"). */
        fun nextSuggestedVersionName(installedVersionName: String): String {
            val clean = normalizeDigits(installedVersionName).trim().removePrefix("v").removePrefix("V")
            val parts = clean.split(".").mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
            return when {
                parts.isEmpty() -> "1.2"
                parts.size == 1 -> "${parts[0]}.1"
                else -> {
                    val mutable = parts.toMutableList()
                    mutable[mutable.lastIndex] = mutable.last() + 1
                    mutable.joinToString(".")
                }
            }
        }

        fun fromJson(raw: String?): AppUpdatePolicy {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty() || !trimmed.startsWith("{")) return AppUpdatePolicy()
            return runCatching {
                val obj = JSONObject(trimmed)
                AppUpdatePolicy(
                    enabled = obj.optBoolean("enabled", false),
                    forceUpdate = obj.optBoolean("forceUpdate", true),
                    latestVersionCode = obj.optInt("latestVersionCode", 0).coerceAtLeast(0),
                    latestVersionName = normalizeDigits(obj.optString("latestVersionName", "")).trim(),
                    title = obj.optString("title", DEFAULT_TITLE).trim().ifBlank { DEFAULT_TITLE },
                    message = obj.optString("message", DEFAULT_MESSAGE).trim().ifBlank { DEFAULT_MESSAGE },
                    primaryStoreUrl = normalizeUrl(obj.optString("primaryStoreUrl", "")),
                    galaxyStoreUrl = normalizeUrl(obj.optString("galaxyStoreUrl", "")),
                    uptodownUrl = normalizeUrl(obj.optString("uptodownUrl", "")),
                    appGalleryUrl = normalizeUrl(obj.optString("appGalleryUrl", "")),
                    directApkUrl = normalizeUrl(obj.optString("directApkUrl", ""))
                )
            }.getOrDefault(AppUpdatePolicy())
        }

        /**
         * Validates and normalizes store URLs, stripping invisible bidi/whitespace chars
         * commonly added when copying links from WhatsApp/Telegram, and allowing only safe schemes.
         */
        fun normalizeUrl(raw: String?): String {
            val trimmed = raw?.replace(INVISIBLE_CHARS, "").orEmpty()
            if (trimmed.isEmpty()) return ""
            val lower = trimmed.lowercase()
            if (ALLOWED_SCHEMES.any { lower.startsWith(it) }) return trimmed
            // Convenience: allow pasting bare domains like "sohba.en.uptodown.com/android"
            return if (!lower.contains("://") && lower.contains(".") && !lower.contains(":")) {
                "https://$trimmed"
            } else {
                ""
            }
        }

        /**
         * Compares dotted semantic version strings such as "1.1" vs "1.2" or "1.9" vs "1.10".
         * Returns > 0 if [remote] is newer than [local], 0 if equal, < 0 if older.
         */
        fun compareSemVer(remote: String, local: String): Int {
            val rParts = normalizeDigits(remote).trim().removePrefix("v").removePrefix("V").split(".")
                .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
            val lParts = normalizeDigits(local).trim().removePrefix("v").removePrefix("V").split(".")
                .map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return 0
        }

        fun openStoreUrl(context: Context, url: String): Boolean {
            val safe = normalizeUrl(url)
            if (safe.isEmpty()) return false
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safe)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                false
            } catch (_: Throwable) {
                false
            }
        }
    }
}
