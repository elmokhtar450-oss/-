package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_logs", primaryKeys = ["dateKey", "prayerKey"])
data class PrayerLogEntity(
    val dateKey: String,
    val prayerKey: String,
    val statusKey: String,
    val loggedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "adhkar_items")
data class AdhkarItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryKey: String,
    val categoryLabel: String,
    val text: String,
    val reference: String,
    val targetCount: Int,
    val currentCount: Int = 0,
    val benefit: String = "",
    val isCustom: Boolean = false
)

@Entity(tableName = "tasbih_formulas")
data class TasbihFormulaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val defaultTarget: Int = 33,
    val totalCount: Int = 0
)

@Entity(tableName = "memorized_verses", primaryKeys = ["surahNumber", "ayahNumber"])
data class MemorizedVerseEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: Int = 1,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sohba_circles")
data class SohbaCircleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val inviteCode: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sohba_members")
data class SohbaMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val circleId: Int,
    val name: String,
    val xp: Int,
    val weeklyXp: Int,
    val streakDays: Int,
    val fajrDone: Boolean,
    val dhuhrDone: Boolean,
    val asrDone: Boolean,
    val maghribDone: Boolean,
    val ishaDone: Boolean,
    val cheersCount: Int = 0,
    val isCurrentUser: Boolean = false,
    val isActive: Boolean = true,
    val avatarIndex: Int = 0
)

@Entity(tableName = "nudges")
data class NudgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderName: String,
    val receiverName: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "khatmah_juz")
data class KhatmahJuzEntity(
    @PrimaryKey val juzNumber: Int,
    val assignedTo: String = "",
    val status: String = "available" // available, reserved, completed
)

@Entity(tableName = "quizzes")
data class QuizEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val categoryLabel: String,
    val durationSecondsPerQuestion: Int = 20,
    val rewardXp: Int = 100,
    val description: String = "",
    val isActive: Boolean = true
)

@Entity(tableName = "quiz_questions")
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val quizId: Int,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val quizId: Int,
    val quizTitle: String,
    val score: Int,
    val total: Int,
    val earnedXp: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class AnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val body: String,
    val audience: String = "الجميع",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roleLabel: String,
    val action: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenge_days")
data class ChallengeDayEntity(
    @PrimaryKey val dayNumber: Int,
    val title: String,
    val completed: Boolean = false
)

@Entity(tableName = "daily_tasks")
data class DailyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String = "",
    val category: String = "عبادة يومية",
    val xpReward: Int = 20,
    val completed: Boolean = false,
    val createdBy: String = "المشرف العام",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val key: String,
    val labelAr: String,
    val value: String,
    val section: String = "عام"
)

@Entity(tableName = "daily_program_posts")
data class DailyProgramPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val typeKey: String, // hadith, allah_name, quiz_religion, quiz_general, wird, dhikr_3x
    val title: String,
    val content: String,
    val secondaryText: String = "",
    val optionsPipe: String = "", // "optA|optB|optC|optD"
    val correctIndex: Int = 0,
    val answeredIndex: Int = -1,
    val isCompleted: Boolean = false,
    val tapCount: Int = 0,
    val targetCount: Int = 33,
    val createdBy: String = "الإدارة",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fajr_wakeup_entries")
data class FajrWakeupEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val personName: String,
    val minutesBefore: Int = 30,
    val isAwakeNow: Boolean = false,
    val prayedFajr: Boolean = false,
    val wantsWakeup: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

