package com.example.util

import android.content.Context
import android.content.Intent

object ShareHelper {
    fun shareText(context: Context, title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$text\n\n— تطبيق الصحبة الصالحة")
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareApp(context: Context, communityUrl: String = "") {
        val linkSection = if (communityUrl.isNotBlank()) {
            "\n\n📲 رابط الانضمام والمجتمع:\n$communityUrl"
        } else {
            ""
        }
        val body = """
            السلام عليكم 🤍
            بشاركك تطبيق «الصُحْبَة الصَّالِحَة» — تطبيق إسلامي شامل يجمعلك:
            • مواقيت الصلاة وأصوات الأذان بدون إنترنت
            • منبه الفجر الذكي وصحبة الخير للتذكير بالصلاة
            • القرآن الكريم، الورد اليومي المحدد، الأذكار والسبحة
            • تحديات ومسابقات يومية ونقاط للتشجيع$linkSection
            
            الدال على الخير كفاعله ✨
        """.trimIndent()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "تطبيق الصُحْبَة الصَّالِحَة 🤍")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, "مشاركة تطبيق الصُحْبَة الصَّالِحَة").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
