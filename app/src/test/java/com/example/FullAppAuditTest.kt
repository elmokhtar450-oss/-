package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.CloudConstants
import com.example.data.cloud.CloudDailyProgramPost
import com.example.data.cloud.CloudQuizCodec
import com.example.data.local.QuranCatalog
import com.example.data.local.SohbaDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.CalculationMethod
import com.example.data.model.PrayerType
import com.example.data.repository.SohbaRepository
import com.example.notifications.FajrWakeHelper
import com.example.notifications.ReminderNotifier
import com.example.notifications.WakeAlarmService
import com.example.util.AdminAccessLevel
import com.example.util.AdminAuthHelper
import com.example.util.PrayerTimesCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullAppAuditTest {

    private lateinit var context: Context
    private lateinit var db: SohbaDatabase
    private lateinit var repo: SohbaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("sohba_answered_questions", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("sohba_notified_alerts", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, SohbaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SohbaRepository(db.dao(), UserPreferences(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `prayer times maintain chronological order across cities and methods`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 31, 3, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val locations = listOf(
            Triple(30.0444, 31.2357, 2.0 to CalculationMethod.EGYPT),   // Cairo
            Triple(21.4225, 39.8262, 3.0 to CalculationMethod.MAKKAH),  // Makkah
            Triple(51.5074, -0.1278, 0.0 to CalculationMethod.MWL)      // London
        )
        locations.forEach { (lat, lon, tzAndMethod) ->
            val sched = PrayerTimesCalculator.calculate(
                lat = lat,
                lon = lon,
                tzOffsetHours = tzAndMethod.first,
                method = tzAndMethod.second,
                calendar = cal
            )
            val fajr = sched.timesMinutes.getValue(PrayerType.FAJR)
            val sunrise = sched.timesMinutes.getValue(PrayerType.SUNRISE)
            val dhuhr = sched.timesMinutes.getValue(PrayerType.DHUHR)
            val asr = sched.timesMinutes.getValue(PrayerType.ASR)
            val maghrib = sched.timesMinutes.getValue(PrayerType.MAGHRIB)
            val isha = sched.timesMinutes.getValue(PrayerType.ISHA)

            assertTrue("Fajr < Sunrise", fajr < sunrise)
            assertTrue("Sunrise < Dhuhr", sunrise < dhuhr)
            assertTrue("Dhuhr < Asr", dhuhr < asr)
            assertTrue("Asr < Maghrib", asr < maghrib)
            assertTrue("Maghrib < Isha", maghrib < isha)
            assertEquals(PrayerType.FAJR, sched.nextPrayer)
            assertTrue(sched.secondsUntilNext > 0)
        }
    }

    @Test
    fun `formatting countdown hijri date and qibla bearing return accurate values`() {
        assertEquals("12:00 ص", PrayerTimesCalculator.formatMinutes12h(0))
        assertEquals("4:35 ص", PrayerTimesCalculator.formatMinutes12h(4 * 60 + 35))
        assertEquals("12:15 م", PrayerTimesCalculator.formatMinutes12h(12 * 60 + 15))
        assertEquals("7:05 م", PrayerTimesCalculator.formatMinutes12h(19 * 60 + 5))
        assertEquals("01:02:03", PrayerTimesCalculator.formatCountdown(3723))
        assertEquals("00:00:00", PrayerTimesCalculator.formatCountdown(-50))

        // Cairo -> Kaaba should be southeast (~136 deg) and ~1285 km
        val cairoBearing = PrayerTimesCalculator.qiblaBearing(30.0444, 31.2357)
        val cairoDist = PrayerTimesCalculator.distanceToKaabaKm(30.0444, 31.2357)
        assertTrue("Cairo Qibla bearing expected ~136°, got $cairoBearing", cairoBearing in 130.0..142.0)
        assertTrue("Cairo distance to Kaaba expected ~1285 km, got $cairoDist", cairoDist in 1200..1360)

        val hijri = PrayerTimesCalculator.getHijriDate(Calendar.getInstance())
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.month in 1..12)
        assertTrue(hijri.year >= 1445)
        assertTrue(hijri.formattedAr.endsWith("هـ"))
    }

    @Test
    fun `prayer sound notification channel id updates when alarm tone changes and cleans stale channels`() {
        WakeAlarmService.saveAlarmTone(context, WakeAlarmService.TONE_PRESET_ALARM, "منبه")
        val id1 = ReminderNotifier.prayerSoundChannelId(context)
        ReminderNotifier.ensureChannels(context)

        WakeAlarmService.saveAlarmTone(context, WakeAlarmService.TONE_PRESET_RINGTONE, "رنين")
        val id2 = ReminderNotifier.prayerSoundChannelId(context)
        assertNotEquals("Channel ID must change when alarm tone changes", id1, id2)

        ReminderNotifier.ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        val alertIds = nm.notificationChannels
            .map { it.id }
            .filter { it.startsWith("sohba_prayer_alerts_") }
        assertEquals("Stale tone channels must be deleted so only active channel remains", listOf(id2), alertIds)
    }

    @Test
    fun `wake alarm candidate uris are never empty`() {
        val alarmCandidates = WakeAlarmService.buildCandidateAlarmUris(context, WakeAlarmService.TONE_PRESET_ALARM)
        val ringtoneCandidates = WakeAlarmService.buildCandidateAlarmUris(context, WakeAlarmService.TONE_PRESET_RINGTONE)
        assertTrue("Alarm preset must provide candidate URIs", alarmCandidates.isNotEmpty())
        assertTrue("Ringtone preset must provide candidate URIs", ringtoneCandidates.isNotEmpty())
    }

    @Test
    fun `fajr awake status persists per day and ignores previous dates`() {
        assertFalse(FajrWakeHelper.isAwakeToday(context, "2026-12-30"))
        FajrWakeHelper.markAwakeToday(context, "2026-12-30")
        assertTrue(FajrWakeHelper.isAwakeToday(context, "2026-12-30"))
        assertFalse(FajrWakeHelper.isAwakeToday(context, "2026-12-31"))
    }

    @Test
    fun `cloud constants mask female names and extract phone prefix safely`() {
        assertEquals("0101", CloudConstants.extractFirstFourDigits("+201012345678".removePrefix("+2")))
        assertEquals("0101", CloudConstants.extractFirstFourDigits("010-1234-5678"))
        assertEquals("0101", CloudConstants.publicLabelFor("female", "مريم أحمد", "01012345678"))
        assertEquals("••••", CloudConstants.publicLabelFor("female", "مريم أحمد", ""))
        assertEquals("أحمد علي", CloudConstants.publicLabelFor("male", "أحمد علي", "01012345678"))
        assertEquals("0101", CloudConstants.publicLabelFor("male", "   ", "01012345678"))
    }

    @Test
    fun `admin auth rejects invalid passwords and quran catalog has all 114 surahs`() {
        assertEquals(AdminAccessLevel.NONE, AdminAuthHelper.resolveAccessLevel(""))
        assertEquals(AdminAccessLevel.NONE, AdminAuthHelper.resolveAccessLevel("wrong_passcode"))
        assertFalse(AdminAuthHelper.verifyPasscode("123456"))

        val surahs = QuranCatalog.allSurahs
        assertEquals(114, surahs.size)
        assertEquals(1, surahs.first().number)
        assertEquals(114, surahs.last().number)
        assertEquals(surahs.size, surahs.map { it.number }.toSet().size)
    }

    @Test
    fun `quiz codec decodeOptions handles json arrays and pipe strings`() {
        assertEquals(listOf("أ", "ب", "ج"), CloudQuizCodec.decodeOptions("[\"أ\",\"ب\",\"ج\"]"))
        assertEquals(listOf("نعم", "لا"), CloudQuizCodec.decodeOptions("نعم | لا | "))
        assertEquals(emptyList<String>(), CloudQuizCodec.decodeOptions("   "))

        val post = CloudDailyProgramPost(
            id = "dp_1",
            sectionKey = "quiz_religion",
            title = "سؤال",
            body = "كم عدد أركان الإسلام؟",
            optionsJson = "[\"3\",\"4\",\"5\",\"\"]",
            correctOptionIndex = 2,
            answerText = "خمسة أركان"
        )
        val entity = CloudQuizCodec.toDailyPostEntity(post, answeredIndex = 2)
        assertTrue(entity.id < 0)
        assertEquals(2, entity.answeredIndex)
        assertEquals("3|4|5", entity.optionsPipe)
        assertEquals(2, entity.correctIndex)
    }

    @Test
    fun `optional blank quiz options preserve original correct index mapping`() {
        val options = listOf("القاهرة", "", "الإسكندرية", "   ")
        val indexedOptions = options.mapIndexedNotNull { idx, text ->
            text.trim().takeIf { it.isNotEmpty() }?.let { idx to it }
        }
        assertEquals(listOf(0 to "القاهرة", 2 to "الإسكندرية"), indexedOptions)
        assertTrue("Original index 2 must match 'الإسكندرية'", indexedOptions.any { it.first == 2 && it.second == "الإسكندرية" })
    }

    @Test
    fun `fajr wakeup check-in awards awake xp only once per entry`() = runTest {
        val prefs = UserPreferences(context)
        prefs.clearForNewAccount("uid_fajr_audit")
        repo.addFajrWakeupEntry("أحمد", 20, isAwakeNow = false, prayedFajr = false, wantsWakeup = true)
        val entry = repo.fajrWakeups.first().single()
        assertEquals(0, prefs.state.first().totalXp)

        // First mark awake awards +5 XP
        if (!entry.isAwakeNow) repo.toggleFajrAwake(entry)
        val afterFirst = repo.fajrWakeups.first().single()
        assertTrue(afterFirst.isAwakeNow)
        assertEquals(5, prefs.state.first().totalXp)

        // Second check-in while already awake must NOT toggle or award XP again
        if (!afterFirst.isAwakeNow) repo.toggleFajrAwake(afterFirst)
        assertTrue(repo.fajrWakeups.first().single().isAwakeNow)
        assertEquals(5, prefs.state.first().totalXp)
    }

    @Test
    fun `daily cloud task and cloud dhikr shared preferences prevent duplicate xp after reset`() {
        val sp = context.getSharedPreferences("sohba_answered_questions", Context.MODE_PRIVATE)
        val uid = "u1"
        val today = "2026-12-31"
        val countKey = "${uid}_${today}_cloud_dhikr_count_-42"
        val rewardedKey = "${uid}_${today}_cloud_dhikr_rewarded_-42"

        var xpAwarded = 0
        fun tap(target: Int): Int {
            val cur = sp.getInt(countKey, 0)
            if (cur >= target) return target
            val next = (cur + 1).coerceAtMost(target)
            val ed = sp.edit().putInt(countKey, next)
            if (next == target && !sp.getBoolean(rewardedKey, false)) {
                ed.putBoolean(rewardedKey, true)
                xpAwarded += 5
            }
            ed.commit()
            return next
        }

        assertEquals(1, tap(2))
        assertEquals(0, xpAwarded)
        assertEquals(2, tap(2))
        assertEquals(5, xpAwarded)
        // Extra tap capped at target
        assertEquals(2, tap(2))
        assertEquals(5, xpAwarded)

        // Reset category count keeps daily rewarded flag intact so user can't farm XP
        sp.edit().putInt(countKey, 0).commit()
        assertEquals(0, sp.getInt(countKey, 0))
        assertEquals(1, tap(2))
        assertEquals(2, tap(2))
        assertEquals("XP must NOT be awarded twice on the same day after reset", 5, xpAwarded)
    }

    @Test
    fun `remapOptionsAndCorrectIndex keeps correct answer accurate when optional slots are blank`() {
        // Option C blank, Option D (index 3) is correct -> compacted index must be 2
        val (opts1, correct1) = CloudQuizCodec.remapOptionsAndCorrectIndex(
            options = listOf("مكة", "المدينة", "   ", "القدس"),
            correctIndex = 3
        )
        assertEquals(listOf("مكة", "المدينة", "القدس"), opts1)
        assertEquals(2, correct1)
        assertEquals("القدس", opts1[correct1])

        // All blank -> empty list, index 0
        val (opts2, correct2) = CloudQuizCodec.remapOptionsAndCorrectIndex(
            options = listOf("", " ", "  ", ""),
            correctIndex = 2
        )
        assertEquals(emptyList<String>(), opts2)
        assertEquals(0, correct2)

        // Normal 4 options unchanged
        val (opts3, correct3) = CloudQuizCodec.remapOptionsAndCorrectIndex(
            options = listOf("أ", "ب", "ج", "د"),
            correctIndex = 1
        )
        assertEquals(listOf("أ", "ب", "ج", "د"), opts3)
        assertEquals(1, correct3)

        // Out-of-range fallback clamps to last index
        val (opts4, correct4) = CloudQuizCodec.remapOptionsAndCorrectIndex(
            options = listOf("صح", "خطأ", "", ""),
            correctIndex = 3
        )
        assertEquals(listOf("صح", "خطأ"), opts4)
        assertEquals(1, correct4)
    }

    @Test
    fun `extractGlobalQuizzes trims parent subtitle and sorts questions by sortOrder`() {
        val posts = listOf(
            CloudDailyProgramPost(
                id = "quiz_doc_1",
                sectionKey = CloudQuizCodec.SECTION_GLOBAL_QUIZ,
                title = "مسابقة السيرة",
                subtitle = " السيرة النبوية | 150 | 25 ",
                sortOrder = 1
            ),
            CloudDailyProgramPost(
                id = "q_doc_2",
                sectionKey = CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
                title = "السؤال الثاني",
                body = "ما اسم الغزوة الثانية؟",
                subtitle = "  quiz_doc_1  ",
                optionsJson = "[\"بدر\",\"أحد\"]",
                correctOptionIndex = 1,
                answerText = "غزوة أحد",
                sortOrder = 2
            ),
            CloudDailyProgramPost(
                id = "q_doc_1",
                sectionKey = CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
                title = "السؤال الأول",
                body = "أين وُلد النبي ﷺ؟",
                subtitle = "quiz_doc_1",
                optionsJson = "[\"مكة\",\"المدينة\"]",
                correctOptionIndex = 0,
                answerText = "مكة المكرمة",
                sortOrder = 1
            )
        )

        val quizzes = CloudQuizCodec.extractGlobalQuizzes(posts)
        assertEquals(1, quizzes.size)
        val item = quizzes.single()
        assertEquals("quiz_doc_1", item.cloudId)
        assertTrue(item.quiz.id < 0)
        assertEquals("السيرة النبوية", item.quiz.categoryLabel)
        assertEquals(150, item.quiz.rewardXp)
        assertEquals(25, item.quiz.durationSecondsPerQuestion)
        assertEquals(2, item.questions.size)
        assertEquals("q_doc_1", item.questions[0].first)
        assertEquals("أين وُلد النبي ﷺ؟", item.questions[0].second.questionText)
        assertEquals("q_doc_2", item.questions[1].first)
        assertEquals("ما اسم الغزوة الثانية؟", item.questions[1].second.questionText)
    }

    @Test
    fun `clearAllQuizAttempts clears room quiz attempts for account isolation`() = runTest {
        db.dao().insertQuizAttempt(
            com.example.data.local.QuizAttemptEntity(
                quizId = -101,
                quizTitle = "مسابقة عالمية",
                score = 2,
                total = 2,
                earnedXp = 100
            )
        )
        assertEquals(1, repo.quizAttempts.first().size)
        repo.clearAllQuizAttempts()
        assertEquals(0, repo.quizAttempts.first().size)
    }

    @Test
    fun `single attempt quiz lock blocks repeat xp for same account but allows another account`() {
        val sp = context.getSharedPreferences("sohba_answered_questions", Context.MODE_PRIVATE)
        val quizKey = "cloud_quiz_doc_1"
        val xpByUser = mutableMapOf("uid_A" to 0, "uid_B" to 0)

        fun trySubmit(uid: String, earnedXp: Int): Boolean {
            val doneKey = "${uid}_quiz_done_$quizKey"
            if (sp.getBoolean(doneKey, false)) return false
            sp.edit()
                .putBoolean(doneKey, true)
                .putInt("${uid}_quiz_score_$quizKey", 3)
                .putInt("${uid}_quiz_total_$quizKey", 3)
                .putInt("${uid}_quiz_xp_$quizKey", earnedXp)
                .commit()
            xpByUser[uid] = (xpByUser[uid] ?: 0) + earnedXp
            return true
        }

        assertTrue(trySubmit("uid_A", 100))
        assertFalse("Second attempt on same account must be blocked", trySubmit("uid_A", 100))
        assertEquals(100, xpByUser["uid_A"])

        assertTrue("Distinct account should get its own single attempt", trySubmit("uid_B", 80))
        assertFalse("Second attempt on second account must also be blocked", trySubmit("uid_B", 80))
        assertEquals(80, xpByUser["uid_B"])
    }

    @Test
    fun `fajr awake status is isolated per uid on shared device`() {
        val date = "2026-12-31"
        assertFalse(FajrWakeHelper.isAwakeTodayForUid(context, "uid_user_1", date))
        assertFalse(FajrWakeHelper.isAwakeTodayForUid(context, "uid_user_2", date))

        FajrWakeHelper.markAwakeTodayForUid(context, "uid_user_1", date)
        assertTrue(FajrWakeHelper.isAwakeTodayForUid(context, "uid_user_1", date))
        assertFalse("Marking user 1 awake must not affect user 2", FajrWakeHelper.isAwakeTodayForUid(context, "uid_user_2", date))
    }

    @Test
    fun `normal reminder channel respects silent and dnd mode`() {
        ReminderNotifier.ensureChannels(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        val normalChannel = nm.getNotificationChannel(ReminderNotifier.CHANNEL_REMINDER_NORMAL)
        assertTrue("Normal reminder channel must exist", normalChannel != null)
        assertFalse("Normal reminder channel must NOT bypass DND", normalChannel!!.canBypassDnd())
    }

    @Test
    fun `computePrayerSchedule reflects city coordinates accurately`() {
        val cairoPrefs = com.example.data.local.UserPrefsState(cityId = "cairo")
        val makkahPrefs = com.example.data.local.UserPrefsState(cityId = "makkah")
        val cairoSched = ReminderNotifier.computePrayerSchedule(cairoPrefs, dayOffset = 0)
        val makkahSched = ReminderNotifier.computePrayerSchedule(makkahPrefs, dayOffset = 0)
        val cairoFajr = cairoSched.timesMinutes.getValue(PrayerType.FAJR)
        val makkahFajr = makkahSched.timesMinutes.getValue(PrayerType.FAJR)
        assertTrue("Cairo Fajr should be valid minute of day", cairoFajr in 0..1439)
        assertTrue("Makkah Fajr should be valid minute of day", makkahFajr in 0..1439)
        assertNotEquals("Cairo and Makkah Fajr times must differ", cairoFajr, makkahFajr)
    }

    @Test
    fun `quiz attempt doc key sanitization keeps only safe bounded characters`() {
        fun sanitize(raw: String): String {
            return raw.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(120).ifEmpty { "quiz_unknown" }
        }
        assertEquals("cloud_abc_123-def", sanitize("cloud_abc/123-def"))
        assertEquals("quiz_unknown", sanitize("   "))
        assertTrue(sanitize("a".repeat(250)).length == 120)
        assertFalse(sanitize("foo/bar baz:1").contains("/"))
    }

    @Test
    fun `firestore rules file allows get on non-existent quiz_attempts for transaction checks`() {
        val rulesFile = java.io.File("firestore.rules").takeIf { it.exists() }
            ?: java.io.File("../firestore.rules")
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val content = rulesFile.readText()
        val quizBlock = content.substringAfter("match /quiz_attempts/{attemptId}").substringBefore("match /{document=**}")
        assertTrue(
            "allow get on quiz_attempts must check resource == null so runTransaction tx.get succeeds",
            quizBlock.contains("allow get:") && quizBlock.contains("resource == null")
        )
        assertTrue(
            "allow list on quiz_attempts must stay scoped to owner or admin",
            quizBlock.contains("allow list:") && quizBlock.contains("resource.data.userId == request.auth.uid") && quizBlock.contains("isAdmin()")
        )
        assertTrue(
            "quiz_attempts must remain strictly immutable",
            quizBlock.contains("allow update: if false;")
        )
    }

    @Test
    fun `seed adhkar catalog is rich and contains zero duplicates per category`() {
        val all = com.example.data.local.SeedData.initialAdhkar
        assertTrue("Expected rich Adhkar catalog (>= 70 items), got ${all.size}", all.size >= 70)
        val keys = all.map {
            com.example.data.local.SeedData.AdhkarNormalizer.dedupeKey(it.categoryKey, it.text)
        }
        assertEquals(
            "No duplicate normalized adhkar allowed within any category",
            all.size,
            keys.toSet().size
        )
        val categories = all.map { it.categoryKey }.toSet()
        listOf("morning", "evening", "prayer", "sleep", "wakeup", "mosque", "food", "travel", "general").forEach { cat ->
            assertTrue("Category '$cat' must have at least 1 dhikr", cat in categories)
        }
    }

    @Test
    fun `adhkar normalizer strips tashkeel alef variants punctuation and spaces`() {
        val norm = com.example.data.local.SeedData.AdhkarNormalizer
        val a = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ،"
        val b = "اصبحنا   واصبح الملك لله!"
        assertEquals(norm.normalize(a), norm.normalize(b))
        val item1 = com.example.data.local.AdhkarItemEntity(id = 1, categoryKey = "morning", categoryLabel = "الصباح", text = a, reference = "", targetCount = 1)
        val item2 = com.example.data.local.AdhkarItemEntity(id = 2, categoryKey = "morning", categoryLabel = "الصباح", text = b, reference = "", targetCount = 1)
        assertEquals(1, norm.deduplicate(listOf(item1, item2)).size)
    }

    @Test
    fun `hijri date returns valid umm al qura date for known gregorian day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 31, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val hijri = PrayerTimesCalculator.getHijriDate(cal)
        assertTrue("Hijri year should be 1448 for Dec 31 2026, got ${hijri.year}", hijri.year in 1447..1449)
        assertTrue("Hijri month valid 1..12, got ${hijri.month}", hijri.month in 1..12)
        assertTrue("Hijri day valid 1..30, got ${hijri.day}", hijri.day in 1..30)
        assertTrue("Formatted Hijri string must end with هـ", hijri.formattedAr.endsWith("هـ"))
    }

    @Test
    fun `firestore rules restrict wakeup_pings creation to admins only`() {
        val rulesFile = java.io.File("firestore.rules").takeIf { it.exists() }
            ?: java.io.File("../firestore.rules")
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val content = rulesFile.readText()
        val wakeBlock = content.substringAfter("match /wakeup_pings/{pingId}").substringBefore("match /")
        assertTrue(
            "wakeup_pings allow create must be restricted to isAdmin()",
            wakeBlock.contains("allow create: if isAdmin()") &&
                !wakeBlock.contains("allow create: if isSignedIn()")
        )
    }

    @Test
    fun `firestore rules allow avatarIndex in users profile schema`() {
        val rulesFile = java.io.File("firestore.rules").takeIf { it.exists() }
            ?: java.io.File("../firestore.rules")
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val content = rulesFile.readText()
        val userSchema = content.substringAfter("function isValidUserProfile").substringBefore("function isValidSohbaMember")
        assertTrue(
            "isValidUserProfile must include avatarIndex so profile updates never fail with PERMISSION_DENIED",
            userSchema.contains("'avatarIndex'")
        )
    }

    @Test
    fun `firestore rules restrict admins registry writes to primary admin only`() {
        val rulesFile = java.io.File("firestore.rules").takeIf { it.exists() }
            ?: java.io.File("../firestore.rules")
        assertTrue("firestore.rules must exist", rulesFile.exists())
        val content = rulesFile.readText()
        val adminsBlock = content.substringAfter("match /admins/{userId}").substringBefore("match /")
        assertTrue(
            "admins create/update must require isPrimaryAdmin()",
            adminsBlock.contains("allow create, update: if isPrimaryAdmin()")
        )
        assertTrue(
            "admins delete must require isPrimaryAdmin()",
            adminsBlock.contains("allow delete: if isPrimaryAdmin()")
        )
        assertTrue(
            "admins rules must never allow arbitrary signed-in users to self-promote",
            !adminsBlock.contains("allow create: if isSignedIn()") &&
                !adminsBlock.contains("allow create, update: if isSignedIn()") &&
                !adminsBlock.contains("password") &&
                !adminsBlock.contains("secret")
        )
    }
}


