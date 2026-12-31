package com.example.data.cloud

import com.example.data.local.AdhkarItemEntity
import com.example.data.local.DailyProgramPostEntity
import com.example.data.local.QuizEntity
import com.example.data.local.QuizQuestionEntity
import org.json.JSONArray

/**
 * Encodes/decodes global quizzes, global Adhkar, and daily religious/general questions stored in
 * Firestore's existing `daily_program_posts` collection so every signed-in account
 * receives admin-published content live in real time without needing a Firestore rules migration.
 */
data class CloudGlobalQuizItem(
    val cloudId: String,
    val quiz: QuizEntity,
    val questions: List<Pair<String, QuizQuestionEntity>>
)

data class CloudGlobalDhikrItem(
    val cloudId: String,
    val entity: AdhkarItemEntity
)

object CloudQuizCodec {
    const val SECTION_GLOBAL_QUIZ = "global_quiz"
    const val SECTION_GLOBAL_QUIZ_Q = "global_quiz_q"
    const val SECTION_GLOBAL_DHIKR = "global_dhikr"

    fun stableNegId(cloudId: String): Int {
        val h = cloudId.hashCode()
        val positive = if (h == Int.MIN_VALUE) 1 else kotlin.math.abs(h)
        return -(positive.coerceAtLeast(1))
    }

    fun remapOptionsAndCorrectIndex(options: List<String>, correctIndex: Int): Pair<List<String>, Int> {
        val nonBlank = options.mapIndexedNotNull { origIdx, raw ->
            raw.trim().takeIf { it.isNotEmpty() }?.let { origIdx to it }
        }
        if (nonBlank.isEmpty()) return emptyList<String>() to 0
        val mappedIdx = nonBlank.indexOfFirst { it.first == correctIndex }
            .takeIf { it >= 0 }
            ?: correctIndex.coerceIn(0, nonBlank.lastIndex)
        return nonBlank.map { it.second } to mappedIdx
    }

    fun encodeOptionsJson(options: List<String>): String {
        val arr = JSONArray()
        options.map { it.trim() }.filter { it.isNotEmpty() }.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeOptions(optionsJson: String): List<String> {
        val trimmed = optionsJson.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[")) {
            return runCatching {
                val arr = JSONArray(trimmed)
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            }.getOrDefault(emptyList())
        }
        return trimmed.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun encodeQuizMeta(category: String, rewardXp: Int, secondsPerQuestion: Int): String =
        "${category.replace("|", " ").trim().take(80)}|${rewardXp.coerceIn(1, 5000)}|${secondsPerQuestion.coerceIn(5, 300)}"

    fun encodeDhikrMeta(categoryKey: String, categoryLabel: String, targetCount: Int): String =
        "${categoryKey.replace("|", "").trim().ifBlank { "general" }}|${categoryLabel.replace("|", " ").trim().ifBlank { "أذكار عامة" }}|${targetCount.coerceIn(1, 1000)}"

    fun extractGlobalAdhkar(posts: List<CloudDailyProgramPost>): List<CloudGlobalDhikrItem> {
        return posts
            .filter { it.sectionKey == SECTION_GLOBAL_DHIKR && it.id.isNotBlank() }
            .map { p ->
                val parts = p.subtitle.split("|")
                val catKey = parts.getOrNull(0)?.trim()?.ifBlank { "general" } ?: "general"
                val catLabel = parts.getOrNull(1)?.trim()?.ifBlank { "أذكار عامة" } ?: "أذكار عامة"
                val target = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(1, 1000) ?: 1
                CloudGlobalDhikrItem(
                    cloudId = p.id,
                    entity = AdhkarItemEntity(
                        id = stableNegId(p.id),
                        categoryKey = catKey,
                        categoryLabel = catLabel,
                        text = p.body.ifBlank { p.title },
                        reference = p.answerText,
                        targetCount = target,
                        currentCount = 0,
                        benefit = if (p.title.isNotBlank() && p.title != p.body.take(80)) p.title else ""
                    )
                )
            }
    }

    fun extractGlobalQuizzes(posts: List<CloudDailyProgramPost>): List<CloudGlobalQuizItem> {
        val quizPosts = posts.filter { it.sectionKey == SECTION_GLOBAL_QUIZ && it.id.isNotBlank() }
        val qPostsByParent = posts
            .filter { it.sectionKey == SECTION_GLOBAL_QUIZ_Q && it.subtitle.isNotBlank() }
            .groupBy { it.subtitle.trim() }

        return quizPosts.map { qp ->
            val parts = qp.subtitle.split("|")
            val category = parts.getOrNull(0)?.trim()?.ifBlank { "مسابقة دينية" } ?: "مسابقة دينية"
            val rewardXp = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(1, 5000) ?: 100
            val seconds = parts.getOrNull(2)?.trim()?.toIntOrNull()?.coerceIn(5, 300) ?: 20
            val quizLocalId = stableNegId(qp.id)
            val entity = QuizEntity(
                id = quizLocalId,
                title = qp.title,
                categoryLabel = category,
                rewardXp = rewardXp,
                durationSecondsPerQuestion = seconds
            )
            val questions = qPostsByParent[qp.id.trim()].orEmpty()
                .sortedBy { it.sortOrder }
                .map { q ->
                    val opts = decodeOptions(q.optionsJson)
                    q.id to QuizQuestionEntity(
                        id = stableNegId(q.id),
                        quizId = quizLocalId,
                        questionText = q.body.ifBlank { q.title },
                        optionA = opts.getOrElse(0) { "" },
                        optionB = opts.getOrElse(1) { "" },
                        optionC = opts.getOrElse(2) { "" },
                        optionD = opts.getOrElse(3) { "" },
                        correctIndex = q.correctOptionIndex.coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                        explanation = q.answerText
                    )
                }
            CloudGlobalQuizItem(cloudId = qp.id, quiz = entity, questions = questions)
        }
    }

    fun toDailyPostEntity(post: CloudDailyProgramPost, answeredIndex: Int = -1): DailyProgramPostEntity {
        val optsPipe = decodeOptions(post.optionsJson).joinToString("|")
        return DailyProgramPostEntity(
            id = stableNegId(post.id),
            typeKey = post.sectionKey,
            title = post.title,
            content = post.body,
            secondaryText = post.answerText.ifBlank { post.subtitle },
            optionsPipe = optsPipe,
            correctIndex = post.correctOptionIndex.coerceAtLeast(0),
            answeredIndex = answeredIndex
        )
    }
}
