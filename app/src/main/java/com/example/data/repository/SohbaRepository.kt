package com.example.data.repository

import com.example.data.local.*
import com.example.data.model.PrayerStatus
import com.example.data.model.PrayerType
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SohbaRepository(
    private val dao: SohbaDao,
    val prefs: UserPreferences
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateFormat.format(Calendar.getInstance().time)

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateFormat.format(cal.time)
    }

    fun observeTodayPrayers(): Flow<List<PrayerLogEntity>> =
        dao.observePrayerLogsForDate(todayKey())

    fun observePrayersForDate(dateKey: String): Flow<List<PrayerLogEntity>> =
        dao.observePrayerLogsForDate(dateKey)

    fun observePrayerHistory(days: Int = 30): Flow<List<PrayerLogEntity>> =
        dao.observePrayerLogsSince(dateKeyDaysAgo(days))

    suspend fun logPrayer(prayer: PrayerType, status: PrayerStatus, oldStatus: PrayerStatus) {
        dao.upsertPrayerLog(
            PrayerLogEntity(
                dateKey = todayKey(),
                prayerKey = prayer.key,
                statusKey = status.key
            )
        )
        val delta = status.points - oldStatus.points
        if (delta != 0) prefs.addXp(delta)
    }

    suspend fun clearAllPrayerLogs() {
        dao.clearAllPrayerLogs()
    }

    suspend fun clearAllQuizAttempts() {
        dao.clearAllQuizAttempts()
    }

    suspend fun restoreTodayPrayedKeys(prayedKeys: List<String>) {
        val today = todayKey()
        prayedKeys.forEach { key ->
            dao.upsertPrayerLog(
                PrayerLogEntity(
                    dateKey = today,
                    prayerKey = key,
                    statusKey = PrayerStatus.ON_TIME.key
                )
            )
        }
    }

    val allAdhkar: Flow<List<AdhkarItemEntity>> = dao.observeAllAdhkar()
    val tasbihFormulas: Flow<List<TasbihFormulaEntity>> = dao.observeTasbihFormulas()
    val memorizedVerses: Flow<List<MemorizedVerseEntity>> = dao.observeMemorizedVerses()
    val bookmark: Flow<BookmarkEntity?> = dao.observeBookmark()
    val circles: Flow<List<SohbaCircleEntity>> = dao.observeCircles()
    val members: Flow<List<SohbaMemberEntity>> = dao.observeMembers()
    val nudges: Flow<List<NudgeEntity>> = dao.observeNudges()
    val khatmahJuz: Flow<List<KhatmahJuzEntity>> = dao.observeKhatmahJuz()
    val quizzes: Flow<List<QuizEntity>> = dao.observeQuizzes()
    val quizAttempts: Flow<List<QuizAttemptEntity>> = dao.observeQuizAttempts()
    val allQuestions: Flow<List<QuizQuestionEntity>> = dao.observeAllQuestions()
    val announcements: Flow<List<AnnouncementEntity>> = dao.observeAnnouncements()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()
    val challengeDays: Flow<List<ChallengeDayEntity>> = dao.observeChallengeDays()
    val dailyTasks: Flow<List<DailyTaskEntity>> = dao.observeDailyTasks()
    val appConfigs: Flow<List<AppConfigEntity>> = dao.observeAppConfig()
    val dailyPosts: Flow<List<DailyProgramPostEntity>> = dao.observeDailyPosts()
    val fajrWakeups: Flow<List<FajrWakeupEntity>> = dao.observeFajrWakeups()

    suspend fun incrementDhikr(item: AdhkarItemEntity): Boolean {
        val next = (item.currentCount + 1).coerceAtMost(item.targetCount)
        dao.updateDhikr(item.copy(currentCount = next))
        if (next == item.targetCount && item.currentCount < item.targetCount) {
            prefs.addXp(10)
            return true
        }
        return false
    }

    suspend fun resetAdhkarCategory(categoryKey: String) = dao.resetAdhkarCategory(categoryKey)

    suspend fun addDhikr(
        categoryKey: String,
        categoryLabel: String,
        text: String,
        reference: String,
        targetCount: Int,
        benefit: String,
        roleLabel: String
    ) {
        dao.insertDhikr(
            AdhkarItemEntity(
                categoryKey = categoryKey,
                categoryLabel = categoryLabel,
                text = text.trim(),
                reference = reference.trim().ifEmpty { "إضافة مشرف" },
                targetCount = targetCount.coerceIn(1, 1000),
                benefit = benefit.trim(),
                isCustom = true
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "إضافة ذكر جديد",
                details = "$categoryLabel: ${text.take(36)}"
            )
        )
    }

    suspend fun updateDhikrItem(item: AdhkarItemEntity, adminName: String) {
        dao.updateDhikr(item)
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "تعديل ذكر", details = item.text.take(36)))
    }

    suspend fun deleteDhikr(id: Int, roleLabel: String) {
        dao.deleteDhikrById(id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = roleLabel, action = "حذف ذكر", details = "معرف #$id"))
    }

    suspend fun addTasbihFormula(text: String, defaultTarget: Int) {
        dao.insertTasbihFormula(TasbihFormulaEntity(text = text.trim(), defaultTarget = defaultTarget))
    }

    suspend fun incrementTasbih(formulaId: Int) {
        dao.incrementTasbihFormula(formulaId)
        prefs.incrementTasbihTotal()
    }

    suspend fun deleteTasbihFormula(id: Int) = dao.deleteTasbihFormula(id)

    suspend fun toggleMemorizedVerse(surahNumber: Int, ayahNumber: Int, isCurrentlyMemorized: Boolean) {
        if (isCurrentlyMemorized) {
            dao.deleteMemorizedVerse(surahNumber, ayahNumber)
        } else {
            dao.insertMemorizedVerse(MemorizedVerseEntity(surahNumber, ayahNumber))
            prefs.addXp(5)
        }
    }

    suspend fun saveBookmark(surahNumber: Int, surahName: String, ayahNumber: Int) {
        dao.saveBookmark(BookmarkEntity(id = 1, surahNumber = surahNumber, surahName = surahName, ayahNumber = ayahNumber))
    }

    suspend fun addKhatmahPages(currentTargetDays: Int, currentPages: Int, addPages: Int) {
        prefs.updateKhatmah(currentTargetDays, currentPages + addPages)
        prefs.addXp(10)
    }

    suspend fun createCircle(name: String, description: String): String {
        val code = "SHB-${(10..99).random()}"
        dao.insertCircle(
            SohbaCircleEntity(
                name = name.trim(),
                inviteCode = code,
                description = description.trim().ifEmpty { "مجموعة صحبة صالحة للتعاون على الطاعة" }
            )
        )
        prefs.addXp(15)
        return code
    }

    suspend fun sendNudge(senderName: String, receiverName: String, message: String) {
        dao.insertNudge(NudgeEntity(senderName = senderName, receiverName = receiverName, message = message))
        prefs.addXp(5)
    }

    suspend fun cheerMember(memberId: Int) {
        dao.cheerMember(memberId)
        prefs.addXp(2)
    }

    suspend fun updateJuz(item: KhatmahJuzEntity, newStatus: String, userName: String) {
        val updated = when (newStatus) {
            "available" -> item.copy(status = "available", assignedTo = "")
            "reserved" -> item.copy(status = "reserved", assignedTo = userName)
            else -> item.copy(status = "completed", assignedTo = item.assignedTo.ifBlank { userName })
        }
        dao.updateJuz(updated)
        if (newStatus == "completed" && item.status != "completed") prefs.addXp(40)
    }

    suspend fun resetKhatmahJuz() = dao.resetKhatmahJuz()

    suspend fun getQuizQuestions(quizId: Int): List<QuizQuestionEntity> =
        dao.getQuestionsForQuiz(quizId)

    suspend fun saveQuizAttempt(quiz: QuizEntity, score: Int, total: Int): Int {
        val earned = ((score.toFloat() / total.coerceAtLeast(1)) * quiz.rewardXp).toInt()
        dao.insertQuizAttempt(
            QuizAttemptEntity(
                quizId = quiz.id,
                quizTitle = quiz.title,
                score = score,
                total = total,
                earnedXp = earned
            )
        )
        if (earned > 0) prefs.addXp(earned)
        return earned
    }

    suspend fun createQuizWithQuestion(
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        roleLabel: String
    ) {
        val quizId = dao.insertQuiz(
            QuizEntity(
                title = title.trim(),
                categoryLabel = category,
                durationSecondsPerQuestion = seconds.coerceIn(10, 60),
                rewardXp = rewardXp.coerceIn(20, 500),
                description = "مسابقة منشأة من لوحة المشرفين"
            )
        ).toInt()
        dao.insertQuestions(
            listOf(
                QuizQuestionEntity(
                    quizId = quizId,
                    questionText = questionText.trim(),
                    optionA = options.getOrElse(0) { "" }.trim(),
                    optionB = options.getOrElse(1) { "" }.trim(),
                    optionC = options.getOrElse(2) { "" }.trim(),
                    optionD = options.getOrElse(3) { "" }.trim(),
                    correctIndex = correctIndex.coerceIn(0, 3),
                    explanation = explanation.trim()
                )
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "إنشاء مسابقة",
                details = "$title • جائزة $rewardXp نقطة"
            )
        )
    }

    suspend fun createQuizWithQuestions(
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        questions: List<QuizQuestionEntity>,
        roleLabel: String
    ) {
        val quizId = dao.insertQuiz(
            QuizEntity(
                title = title.trim(),
                categoryLabel = category.ifBlank { "مسابقة دينية" },
                durationSecondsPerQuestion = seconds.coerceIn(10, 60),
                rewardXp = rewardXp.coerceIn(20, 1000),
                description = "مسابقة منشأة من لوحة الإدارة (${questions.size} أسئلة)"
            )
        ).toInt()
        val mapped = questions.map { q ->
            q.copy(
                id = 0,
                quizId = quizId,
                questionText = q.questionText.trim(),
                optionA = q.optionA.trim(),
                optionB = q.optionB.trim(),
                optionC = q.optionC.trim(),
                optionD = q.optionD.trim(),
                correctIndex = q.correctIndex.coerceIn(0, 3),
                explanation = q.explanation.trim()
            )
        }
        if (mapped.isNotEmpty()) {
            dao.insertQuestions(mapped)
        }
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "إنشاء مسابقة متعددة الأسئلة",
                details = "$title • ${mapped.size} أسئلة • جائزة $rewardXp نقطة"
            )
        )
    }

    suspend fun addQuestionToQuiz(
        quizId: Int,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        roleLabel: String
    ) {
        dao.insertQuestions(
            listOf(
                QuizQuestionEntity(
                    quizId = quizId,
                    questionText = questionText.trim(),
                    optionA = options.getOrElse(0) { "" }.trim(),
                    optionB = options.getOrElse(1) { "" }.trim(),
                    optionC = options.getOrElse(2) { "" }.trim(),
                    optionD = options.getOrElse(3) { "" }.trim(),
                    correctIndex = correctIndex.coerceIn(0, 3),
                    explanation = explanation.trim()
                )
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "إضافة سؤال لمسابقة",
                details = "مسابقة #$quizId • ${questionText.take(40)}"
            )
        )
    }

    suspend fun updateQuiz(
        quiz: QuizEntity,
        title: String,
        category: String,
        rewardXp: Int,
        seconds: Int,
        roleLabel: String
    ) {
        val updated = quiz.copy(
            title = title.trim().ifBlank { quiz.title },
            categoryLabel = category.trim().ifBlank { "مسابقة دينية" },
            rewardXp = rewardXp.coerceIn(1, 5000),
            durationSecondsPerQuestion = seconds.coerceIn(5, 300)
        )
        dao.updateQuiz(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "تعديل مسابقة",
                details = "${updated.title} • ${updated.rewardXp} نقطة • ${updated.durationSecondsPerQuestion} ث"
            )
        )
    }

    suspend fun updateQuizQuestion(
        question: QuizQuestionEntity,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        roleLabel: String
    ) {
        val cleanOpts = options.map { it.trim() }
        val nonEmptyCount = cleanOpts.count { it.isNotEmpty() }.coerceAtLeast(1)
        val updated = question.copy(
            questionText = questionText.trim().ifBlank { question.questionText },
            optionA = cleanOpts.getOrElse(0) { "" },
            optionB = cleanOpts.getOrElse(1) { "" },
            optionC = cleanOpts.getOrElse(2) { "" },
            optionD = cleanOpts.getOrElse(3) { "" },
            correctIndex = correctIndex.coerceIn(0, (nonEmptyCount - 1).coerceAtLeast(0)),
            explanation = explanation.trim()
        )
        dao.updateQuizQuestion(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "تعديل سؤال في مسابقة",
                details = "سؤال #${question.id} • ${updated.questionText.take(40)}"
            )
        )
    }

    suspend fun deleteQuizQuestion(questionId: Int, roleLabel: String) {
        dao.deleteQuestionById(questionId)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "حذف سؤال من مسابقة",
                details = "سؤال #$questionId"
            )
        )
    }

    suspend fun deleteQuiz(id: Int, roleLabel: String) {
        dao.deleteQuestionsForQuiz(id)
        dao.deleteQuiz(id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = roleLabel, action = "حذف مسابقة", details = "معرف #$id"))
    }

    suspend fun addAnnouncement(title: String, body: String, audience: String, roleLabel: String) {
        dao.insertAnnouncement(AnnouncementEntity(title = title.trim(), body = body.trim(), audience = audience))
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "إرسال إشعار عام",
                details = "$title ($audience)"
            )
        )
    }

    suspend fun deleteAnnouncement(id: Int, roleLabel: String) {
        dao.deleteAnnouncement(id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = roleLabel, action = "حذف إشعار", details = "معرف #$id"))
    }

    suspend fun toggleMemberActive(member: SohbaMemberEntity, roleLabel: String) {
        dao.setMemberActive(member.id, !member.isActive)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = if (member.isActive) "إيقاف حساب" else "تفعيل حساب",
                details = member.name
            )
        )
    }

    suspend fun adjustMemberXp(member: SohbaMemberEntity, delta: Int, roleLabel: String) {
        dao.adjustMemberXp(member.id, delta)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = roleLabel,
                action = "تعديل نقاط",
                details = "${member.name}: ${if (delta >= 0) "+$delta" else "$delta"}"
            )
        )
    }

    suspend fun addMember(name: String, xp: Int, streak: Int, adminName: String) {
        dao.insertMember(
            SohbaMemberEntity(
                circleId = 1,
                name = name.trim(),
                xp = xp.coerceAtLeast(0),
                weeklyXp = xp.coerceAtLeast(0),
                streakDays = streak.coerceAtLeast(0),
                fajrDone = false, dhuhrDone = false, asrDone = false, maghribDone = false, ishaDone = false,
                avatarIndex = (0..4).random()
            )
        )
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "إضافة حساب عضو", details = name))
    }

    suspend fun updateMemberDetails(member: SohbaMemberEntity, newName: String, newXp: Int, newStreak: Int, adminName: String) {
        dao.updateMember(member.copy(name = newName.trim(), xp = newXp.coerceAtLeast(0), streakDays = newStreak.coerceAtLeast(0)))
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "تعديل بيانات عضو", details = "$newName ($newXp نقطة)"))
    }

    suspend fun deleteMember(member: SohbaMemberEntity, adminName: String) {
        dao.deleteMemberById(member.id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "حذف حساب عضو", details = member.name))
    }

    suspend fun toggleChallengeDay(day: ChallengeDayEntity) {
        val next = !day.completed
        dao.setChallengeDay(day.dayNumber, next)
        prefs.addXp(if (next) 20 else -20)
    }

    suspend fun toggleDailyTask(task: DailyTaskEntity) {
        val next = !task.completed
        dao.updateDailyTask(task.copy(completed = next))
        prefs.addXp(if (next) task.xpReward else -task.xpReward)
    }

    suspend fun addDailyTask(
        title: String,
        description: String,
        category: String,
        xpReward: Int,
        adminName: String
    ) {
        dao.insertDailyTask(
            DailyTaskEntity(
                title = title.trim(),
                description = description.trim(),
                category = category.trim().ifEmpty { "عبادة يومية" },
                xpReward = xpReward.coerceIn(5, 500),
                createdBy = adminName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = adminName,
                action = "إضافة مهمة يومية",
                details = "$title (+$xpReward نقطة)"
            )
        )
    }

    suspend fun deleteDailyTask(id: Int, adminName: String) {
        dao.deleteDailyTaskById(id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "حذف مهمة", details = "معرف #$id"))
    }

    suspend fun updateAppConfig(entry: AppConfigEntity, newValue: String, adminName: String) {
        dao.upsertAppConfig(entry.copy(value = newValue.trim()))
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = adminName,
                action = "تعديل نص في التطبيق",
                details = "${entry.labelAr} → ${newValue.take(40)}"
            )
        )
    }

    // Daily 15-Item Program Actions
    suspend fun addDailyPost(
        typeKey: String,
        title: String,
        content: String,
        secondaryText: String,
        optionsPipe: String,
        correctIndex: Int,
        targetCount: Int,
        adminName: String
    ) {
        dao.insertDailyPost(
            DailyProgramPostEntity(
                typeKey = typeKey,
                title = title.trim(),
                content = content.trim(),
                secondaryText = secondaryText.trim(),
                optionsPipe = optionsPipe.trim(),
                correctIndex = correctIndex.coerceIn(0, 3),
                targetCount = targetCount.coerceIn(1, 1000),
                createdBy = adminName
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = adminName,
                action = "إضافة بند برنامج يومي",
                details = "$typeKey: ${title.take(36)}"
            )
        )
    }

    suspend fun updateDailyPost(
        post: DailyProgramPostEntity,
        typeKey: String,
        title: String,
        content: String,
        secondaryText: String,
        optionsPipe: String,
        correctIndex: Int,
        targetCount: Int,
        adminName: String
    ) {
        val updated = post.copy(
            typeKey = typeKey.ifBlank { post.typeKey },
            title = title.trim().ifBlank { post.title },
            content = content.trim().ifBlank { post.content },
            secondaryText = secondaryText.trim(),
            optionsPipe = optionsPipe.trim(),
            correctIndex = correctIndex.coerceIn(0, 3),
            targetCount = targetCount.coerceIn(1, 1000)
        )
        dao.updateDailyPost(updated)
        dao.insertAuditLog(
            AuditLogEntity(
                roleLabel = adminName,
                action = "تعديل بند برنامج يومي",
                details = "${updated.typeKey}: ${updated.title.take(36)}"
            )
        )
    }

    suspend fun answerDailyPost(post: DailyProgramPostEntity, selectedIndex: Int): Boolean {
        val isCorrect = selectedIndex == post.correctIndex
        val alreadyAnswered = post.answeredIndex != -1
        dao.updateDailyPost(post.copy(answeredIndex = selectedIndex, isCompleted = true))
        if (!alreadyAnswered && isCorrect) prefs.addXp(15)
        return isCorrect
    }

    suspend fun toggleDailyPostCompleted(post: DailyProgramPostEntity) {
        val next = !post.isCompleted
        dao.updateDailyPost(post.copy(isCompleted = next))
        prefs.addXp(if (next) 10 else -10)
    }

    suspend fun tapDhikr3x(post: DailyProgramPostEntity): Boolean {
        val next = (post.tapCount + 1).coerceAtMost(post.targetCount)
        val completedNow = next >= post.targetCount && !post.isCompleted
        dao.updateDailyPost(post.copy(tapCount = next, isCompleted = next >= post.targetCount))
        if (completedNow) prefs.addXp(10)
        return completedNow
    }

    suspend fun resetDhikr3x(post: DailyProgramPostEntity) {
        dao.updateDailyPost(post.copy(tapCount = 0, isCompleted = false))
    }

    suspend fun deleteDailyPost(id: Int, adminName: String) {
        dao.deleteDailyPostById(id)
        dao.insertAuditLog(AuditLogEntity(roleLabel = adminName, action = "حذف بند برنامج يومي", details = "معرف #$id"))
    }

    // Fajr Wake-up & Check-in Actions
    suspend fun addFajrWakeupEntry(
        personName: String,
        minutesBefore: Int,
        isAwakeNow: Boolean,
        prayedFajr: Boolean,
        wantsWakeup: Boolean
    ) {
        dao.insertFajrWakeup(
            FajrWakeupEntity(
                personName = personName.trim(),
                minutesBefore = minutesBefore.coerceIn(5, 120),
                isAwakeNow = isAwakeNow,
                prayedFajr = prayedFajr,
                wantsWakeup = wantsWakeup
            )
        )
        if (isAwakeNow || prayedFajr) prefs.addXp(10)
    }

    suspend fun toggleFajrAwake(entry: FajrWakeupEntity) {
        val next = !entry.isAwakeNow
        dao.updateFajrWakeup(entry.copy(isAwakeNow = next))
        if (next) prefs.addXp(5)
    }

    suspend fun toggleFajrPrayed(entry: FajrWakeupEntity) {
        val next = !entry.prayedFajr
        dao.updateFajrWakeup(entry.copy(prayedFajr = next, isAwakeNow = if (next) true else entry.isAwakeNow))
        if (next) prefs.addXp(15)
    }

    suspend fun deleteFajrWakeup(id: Int) {
        dao.deleteFajrWakeupById(id)
    }

    suspend fun clearAuditLogs() = dao.clearAuditLogs()

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun ensureSeeded() = SohbaDatabase.seedIfEmpty(dao)
}

