package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SohbaDao {
    // Prayer logs
    @Query("SELECT * FROM prayer_logs WHERE dateKey = :dateKey")
    fun observePrayerLogsForDate(dateKey: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE dateKey >= :fromDate ORDER BY dateKey DESC")
    fun observePrayerLogsSince(fromDate: String): Flow<List<PrayerLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrayerLog(log: PrayerLogEntity)

    @Query("DELETE FROM prayer_logs")
    suspend fun clearAllPrayerLogs()

    // Adhkar
    @Query("SELECT * FROM adhkar_items ORDER BY categoryKey, id")
    fun observeAllAdhkar(): Flow<List<AdhkarItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAdhkar(items: List<AdhkarItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikr(item: AdhkarItemEntity)

    @Update
    suspend fun updateDhikr(item: AdhkarItemEntity)

    @Query("DELETE FROM adhkar_items WHERE id = :id")
    suspend fun deleteDhikrById(id: Int)

    @Query("UPDATE adhkar_items SET currentCount = 0 WHERE categoryKey = :categoryKey")
    suspend fun resetAdhkarCategory(categoryKey: String)

    @Query("SELECT * FROM adhkar_items ORDER BY categoryKey, id")
    suspend fun getAllAdhkarOnce(): List<AdhkarItemEntity>

    @Query("SELECT COUNT(*) FROM adhkar_items")
    suspend fun countAdhkar(): Int

    // Tasbih
    @Query("SELECT * FROM tasbih_formulas ORDER BY id")
    fun observeTasbihFormulas(): Flow<List<TasbihFormulaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihFormulas(items: List<TasbihFormulaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbihFormula(item: TasbihFormulaEntity)

    @Query("UPDATE tasbih_formulas SET totalCount = totalCount + 1 WHERE id = :id")
    suspend fun incrementTasbihFormula(id: Int)

    @Query("DELETE FROM tasbih_formulas WHERE id = :id")
    suspend fun deleteTasbihFormula(id: Int)

    // Quran memorization & bookmark
    @Query("SELECT * FROM memorized_verses")
    fun observeMemorizedVerses(): Flow<List<MemorizedVerseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemorizedVerse(verse: MemorizedVerseEntity)

    @Query("DELETE FROM memorized_verses WHERE surahNumber = :surah AND ayahNumber = :ayah")
    suspend fun deleteMemorizedVerse(surah: Int, ayah: Int)

    @Query("SELECT * FROM bookmarks WHERE id = 1")
    fun observeBookmark(): Flow<BookmarkEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBookmark(bookmark: BookmarkEntity)

    // Sohba circles & members
    @Query("SELECT * FROM sohba_circles ORDER BY id DESC")
    fun observeCircles(): Flow<List<SohbaCircleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCircle(circle: SohbaCircleEntity): Long

    @Query("SELECT * FROM sohba_members ORDER BY weeklyXp DESC")
    fun observeMembers(): Flow<List<SohbaMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<SohbaMemberEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: SohbaMemberEntity)

    @Update
    suspend fun updateMember(member: SohbaMemberEntity)

    @Query("UPDATE sohba_members SET cheersCount = cheersCount + 1 WHERE id = :id")
    suspend fun cheerMember(id: Int)

    @Query("UPDATE sohba_members SET isActive = :active WHERE id = :id")
    suspend fun setMemberActive(id: Int, active: Boolean)

    @Query("UPDATE sohba_members SET xp = xp + :delta, weeklyXp = weeklyXp + :delta WHERE id = :id")
    suspend fun adjustMemberXp(id: Int, delta: Int)

    @Query("DELETE FROM sohba_members WHERE id = :id")
    suspend fun deleteMemberById(id: Int)

    // Nudges
    @Query("SELECT * FROM nudges ORDER BY createdAt DESC LIMIT 30")
    fun observeNudges(): Flow<List<NudgeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNudge(nudge: NudgeEntity)

    // Group Khatmah
    @Query("SELECT * FROM khatmah_juz ORDER BY juzNumber ASC")
    fun observeKhatmahJuz(): Flow<List<KhatmahJuzEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllJuz(items: List<KhatmahJuzEntity>)

    @Update
    suspend fun updateJuz(item: KhatmahJuzEntity)

    @Query("UPDATE khatmah_juz SET assignedTo = '', status = 'available'")
    suspend fun resetKhatmahJuz()

    // Quizzes
    @Query("SELECT * FROM quizzes ORDER BY id DESC")
    fun observeQuizzes(): Flow<List<QuizEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Update
    suspend fun updateQuiz(quiz: QuizEntity)

    @Query("DELETE FROM quizzes WHERE id = :id")
    suspend fun deleteQuiz(id: Int)

    @Query("SELECT * FROM quiz_questions WHERE quizId = :quizId ORDER BY id ASC")
    suspend fun getQuestionsForQuiz(quizId: Int): List<QuizQuestionEntity>

    @Query("SELECT * FROM quiz_questions ORDER BY quizId, id")
    fun observeAllQuestions(): Flow<List<QuizQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuizQuestionEntity>)

    @Update
    suspend fun updateQuizQuestion(question: QuizQuestionEntity)

    @Query("DELETE FROM quiz_questions WHERE id = :questionId")
    suspend fun deleteQuestionById(questionId: Int)

    @Query("DELETE FROM quiz_questions WHERE quizId = :quizId")
    suspend fun deleteQuestionsForQuiz(quizId: Int)

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC LIMIT 20")
    fun observeQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity)

    @Query("DELETE FROM quiz_attempts")
    suspend fun clearAllQuizAttempts()

    // Announcements & Audit Logs
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC LIMIT 20")
    fun observeAnnouncements(): Flow<List<AnnouncementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: AnnouncementEntity)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteAnnouncement(id: Int)

    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 50")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAuditLogs()

    // 7-day challenge
    @Query("SELECT * FROM challenge_days ORDER BY dayNumber ASC")
    fun observeChallengeDays(): Flow<List<ChallengeDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallengeDays(days: List<ChallengeDayEntity>)

    @Query("UPDATE challenge_days SET completed = :completed WHERE dayNumber = :day")
    suspend fun setChallengeDay(day: Int, completed: Boolean)

    // Daily Admin Tasks
    @Query("SELECT * FROM daily_tasks ORDER BY completed ASC, id DESC")
    fun observeDailyTasks(): Flow<List<DailyTaskEntity>>

    @Query("SELECT COUNT(*) FROM daily_tasks")
    suspend fun countDailyTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTask(task: DailyTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyTasks(tasks: List<DailyTaskEntity>)

    @Update
    suspend fun updateDailyTask(task: DailyTaskEntity)

    @Query("DELETE FROM daily_tasks WHERE id = :id")
    suspend fun deleteDailyTaskById(id: Int)

    // Live Editable App Config (CMS)
    @Query("SELECT * FROM app_config ORDER BY section, key")
    fun observeAppConfig(): Flow<List<AppConfigEntity>>

    @Query("SELECT COUNT(*) FROM app_config")
    suspend fun countAppConfig(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppConfig(entry: AppConfigEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppConfigs(entries: List<AppConfigEntity>)

    // Daily 15-Item Program Posts
    @Query("SELECT * FROM daily_program_posts ORDER BY id DESC")
    fun observeDailyPosts(): Flow<List<DailyProgramPostEntity>>

    @Query("SELECT COUNT(*) FROM daily_program_posts")
    suspend fun countDailyPosts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyPost(post: DailyProgramPostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyPosts(posts: List<DailyProgramPostEntity>)

    @Update
    suspend fun updateDailyPost(post: DailyProgramPostEntity)

    @Query("DELETE FROM daily_program_posts WHERE id = :id")
    suspend fun deleteDailyPostById(id: Int)

    // Fajr Wake-Up & Check-In List
    @Query("SELECT * FROM fajr_wakeup_entries ORDER BY isAwakeNow DESC, createdAt DESC")
    fun observeFajrWakeups(): Flow<List<FajrWakeupEntity>>

    @Query("SELECT COUNT(*) FROM fajr_wakeup_entries")
    suspend fun countFajrWakeups(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFajrWakeup(entry: FajrWakeupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFajrWakeups(entries: List<FajrWakeupEntity>)

    @Update
    suspend fun updateFajrWakeup(entry: FajrWakeupEntity)

    @Query("DELETE FROM fajr_wakeup_entries WHERE id = :id")
    suspend fun deleteFajrWakeupById(id: Int)
}

