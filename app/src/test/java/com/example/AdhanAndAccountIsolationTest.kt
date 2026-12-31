package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PrayerLogEntity
import com.example.data.local.SeedData
import com.example.data.local.SohbaDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.PrayerStatus
import com.example.data.model.PrayerType
import com.example.data.repository.SohbaRepository
import com.example.notifications.AdhanAudioResolver
import com.example.notifications.AdhanCacheHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdhanAndAccountIsolationTest {

    private lateinit var context: Context
    private lateinit var db: SohbaDatabase
    private lateinit var repo: SohbaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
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
    fun `all eleven muadhins resolve to distinct readable bundled raw mp3 files`() {
        val ids = SeedData.muadhins.map { it.id }
        assertEquals(
            listOf(
                "makkah", "madinah", "egypt", "alafasy", "aqsa",
                "abdulbasit", "refaat", "minshawi", "naqshbandi", "dosari", "qatami"
            ),
            ids
        )

        val resolvedResIds = ids.map { AdhanAudioResolver.rawResFor(it) }
        assertEquals(
            "Every Muadhin must map to its own unique bundled raw resource",
            ids.size,
            resolvedResIds.toSet().size
        )

        val hashes = mutableSetOf<String>()
        ids.forEach { id ->
            assertTrue("Cache check must always be ready offline for $id", AdhanCacheHelper.hasValidCache(context, id))
            val resId = AdhanAudioResolver.rawResFor(id)
            val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
            assertTrue("Bundled MP3 for $id must be a full audio file (>500KB)", bytes.size > 500_000)

            // Verify valid MP3/ID3 header (either "ID3" tag or MPEG sync word 0xFF 0xE*/0xF*)
            val isId3 = bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
            val isMpegSync = (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xE0) == 0xE0
            assertTrue("Bundled audio for $id must have valid MP3/ID3 header", isId3 || isMpegSync)

            val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
            assertTrue("Bundled audio bytes for $id must be unique (no duplicate fallback!)", hashes.add(sha256))
        }

        // Switching Muadhin IDs must change resolved resource immediately
        assertNotEquals(AdhanAudioResolver.rawResFor("makkah"), AdhanAudioResolver.rawResFor("madinah"))
        assertNotEquals(AdhanAudioResolver.rawResFor("madinah"), AdhanAudioResolver.rawResFor("egypt"))
        assertNotEquals(AdhanAudioResolver.rawResFor("egypt"), AdhanAudioResolver.rawResFor("alafasy"))
        assertNotEquals(AdhanAudioResolver.rawResFor("alafasy"), AdhanAudioResolver.rawResFor("aqsa"))
    }

    @Test
    fun `switching to second account clears prayer logs so missed prayers dialog appears`() = runTest {
        val today = repo.todayKey()
        val dao = db.dao()

        // Account A logs Fajr & Dhuhr today
        dao.upsertPrayerLog(PrayerLogEntity(today, PrayerType.FAJR.key, PrayerStatus.ON_TIME.key))
        dao.upsertPrayerLog(PrayerLogEntity(today, PrayerType.DHUHR.key, PrayerStatus.IN_MOSQUE.key))
        assertEquals(2, repo.observeTodayPrayers().first().size)

        // Switching to Account B clears local prayer logs completely
        repo.clearAllPrayerLogs()
        val accountBLogs = repo.observeTodayPrayers().first()
        assertTrue("Account B must start with zero inherited prayer logs", accountBLogs.isEmpty())

        // Simulate 16:00 (Fajr 05:00, Dhuhr 12:00, Asr 15:15 arrived; Maghrib 17:30, Isha 19:00 not yet)
        val times = mapOf(
            PrayerType.FAJR to 5 * 60,
            PrayerType.DHUHR to 12 * 60,
            PrayerType.ASR to 15 * 60 + 15,
            PrayerType.MAGHRIB to 17 * 60 + 30,
            PrayerType.ISHA to 19 * 60
        )
        val nowMin = 16 * 60
        val pastUnloggedForB = PrayerType.entries.filter { p ->
            p.isTrackable &&
                (times[p] ?: Int.MAX_VALUE) <= nowMin &&
                accountBLogs.firstOrNull { it.prayerKey == p.key }?.let {
                    PrayerStatus.fromKey(it.statusKey) == PrayerStatus.PENDING
                } != false
        }
        assertEquals(
            listOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR),
            pastUnloggedForB
        )

        // Restoring Account A's cloud-logged prayers restores ONLY Fajr & Dhuhr
        repo.restoreTodayPrayedKeys(listOf(PrayerType.FAJR.key, PrayerType.DHUHR.key))
        val accountALogs = repo.observeTodayPrayers().first()
        val pastUnloggedForA = PrayerType.entries.filter { p ->
            p.isTrackable &&
                (times[p] ?: Int.MAX_VALUE) <= nowMin &&
                accountALogs.firstOrNull { it.prayerKey == p.key }?.let {
                    PrayerStatus.fromKey(it.statusKey) == PrayerStatus.PENDING
                } != false
        }
        assertEquals(listOf(PrayerType.ASR), pastUnloggedForA)
    }

    @Test
    fun `auto fajr wake alarm schedules exactly 10 minutes before fajr with rollover`() {
        // Same day: now is 03:00, Fajr is 05:00 -> trigger today at 04:50
        val earlyCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 3, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val triggerSameDay = com.example.notifications.ReminderNotifier.nextAutoFajrWakeTriggerMillis(
            fajrMinutesOfDay = 5 * 60,
            minutesBefore = 10,
            nowCal = earlyCal
        )
        val sameDayCal = java.util.Calendar.getInstance().apply { timeInMillis = triggerSameDay }
        assertEquals(29, sameDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(4, sameDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(50, sameDayCal.get(java.util.Calendar.MINUTE))

        // After Fajr - 10: now is 04:50, Fajr is 05:00 -> roll to tomorrow at 04:50
        val passedCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 4, 50, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val triggerNextDay = com.example.notifications.ReminderNotifier.nextAutoFajrWakeTriggerMillis(
            fajrMinutesOfDay = 5 * 60,
            minutesBefore = 10,
            nowCal = passedCal
        )
        val nextDayCal = java.util.Calendar.getInstance().apply { timeInMillis = triggerNextDay }
        assertEquals(30, nextDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(4, nextDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(50, nextDayCal.get(java.util.Calendar.MINUTE))

        // Midnight wraparound: Fajr is 00:05, now is 22:00 -> 23:55 same evening
        val lateCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 22, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val triggerWrap = com.example.notifications.ReminderNotifier.nextAutoFajrWakeTriggerMillis(
            fajrMinutesOfDay = 5,
            minutesBefore = 10,
            nowCal = lateCal
        )
        val wrapCal = java.util.Calendar.getInstance().apply { timeInMillis = triggerWrap }
        assertEquals(29, wrapCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(23, wrapCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(55, wrapCal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun `weekly sunday and wednesday night fasting reminders schedule and roll over properly`() {
        // Sunday 18:00 -> same Sunday at 20:30
        val sunBefore = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 27, 18, 0, 0) // Dec 27, 2026 is Sunday
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val sunTriggerMs = com.example.notifications.ReminderNotifier.nextWeeklyTriggerMillis(
            dayOfWeek = java.util.Calendar.SUNDAY,
            hour = 20,
            minute = 30,
            nowCal = sunBefore
        )
        val sunTriggerCal = java.util.Calendar.getInstance().apply { timeInMillis = sunTriggerMs }
        assertEquals(java.util.Calendar.SUNDAY, sunTriggerCal.get(java.util.Calendar.DAY_OF_WEEK))
        assertEquals(27, sunTriggerCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(20, sunTriggerCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(30, sunTriggerCal.get(java.util.Calendar.MINUTE))

        // Sunday 21:00 (already passed 20:30) -> next Sunday Jan 3, 2027 at 20:30
        val sunAfter = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 27, 21, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nextSunMs = com.example.notifications.ReminderNotifier.nextWeeklyTriggerMillis(
            dayOfWeek = java.util.Calendar.SUNDAY,
            hour = 20,
            minute = 30,
            nowCal = sunAfter
        )
        val nextSunCal = java.util.Calendar.getInstance().apply { timeInMillis = nextSunMs }
        assertEquals(java.util.Calendar.SUNDAY, nextSunCal.get(java.util.Calendar.DAY_OF_WEEK))
        assertEquals(3, nextSunCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(20, nextSunCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(30, nextSunCal.get(java.util.Calendar.MINUTE))

        // Sunday 18:00 -> upcoming Wednesday Dec 30, 2026 at 20:30
        val wedTriggerMs = com.example.notifications.ReminderNotifier.nextWeeklyTriggerMillis(
            dayOfWeek = java.util.Calendar.WEDNESDAY,
            hour = 20,
            minute = 30,
            nowCal = sunBefore
        )
        val wedTriggerCal = java.util.Calendar.getInstance().apply { timeInMillis = wedTriggerMs }
        assertEquals(java.util.Calendar.WEDNESDAY, wedTriggerCal.get(java.util.Calendar.DAY_OF_WEEK))
        assertEquals(30, wedTriggerCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(20, wedTriggerCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(30, wedTriggerCal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun `daily content bank rotates question, general info, salawat, dua, hadith, and allah name across days`() {
        val day1 = com.example.data.local.DailyContentBank.todayBundle(dayOfYear = 10)
        val day2 = com.example.data.local.DailyContentBank.todayBundle(dayOfYear = 11)
        assertNotEquals(day1.religiousQuestion.questionAr, day2.religiousQuestion.questionAr)
        assertNotEquals(day1.generalQuestion.questionAr, day2.generalQuestion.questionAr)
        assertNotEquals(day1.salawatReminder.formulaAr, day2.salawatReminder.formulaAr)
        assertNotEquals(day1.dua.textAr, day2.dua.textAr)
        assertNotEquals(day1.hadith.textAr, day2.hadith.textAr)
        assertNotEquals(day1.allahName.nameAr, day2.allahName.nameAr)
    }

    @Test
    fun `wake alarm ring duration saves continuous and clamps values properly`() {
        com.example.notifications.WakeAlarmService.saveDurationMinutes(context, 10)
        assertEquals(10, com.example.notifications.WakeAlarmService.getDurationMinutes(context))

        com.example.notifications.WakeAlarmService.saveDurationMinutes(context, 0)
        assertEquals(0, com.example.notifications.WakeAlarmService.getDurationMinutes(context))

        com.example.notifications.WakeAlarmService.saveDurationMinutes(context, 99)
        assertEquals(30, com.example.notifications.WakeAlarmService.getDurationMinutes(context))
    }

    @Test
    fun `per prayer reminder toggles work independently`() {
        val state = com.example.data.local.UserPrefsState(
            prayerReminderFajr = true,
            prayerReminderDhuhr = false,
            prayerReminderAsr = true,
            prayerReminderMaghrib = false,
            prayerReminderIsha = true
        )
        assertEquals(true, state.isPrayerReminderEnabled(PrayerType.FAJR.key))
        assertEquals(false, state.isPrayerReminderEnabled(PrayerType.DHUHR.key))
        assertEquals(true, state.isPrayerReminderEnabled(PrayerType.ASR.key))
        assertEquals(false, state.isPrayerReminderEnabled(PrayerType.MAGHRIB.key))
        assertEquals(true, state.isPrayerReminderEnabled(PrayerType.ISHA.key))
    }

    @Test
    fun `pre prayer reminder schedules exact offset with rollover and midnight wraparound`() {
        // Same day: now is 12:00, Asr is 15:15, offset 10 -> today at 15:05
        val noonCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val sameDayMs = com.example.notifications.ReminderNotifier.nextPrePrayerTriggerMillis(
            prayerMinOfDay = 15 * 60 + 15,
            preMinutes = 10,
            nowCal = noonCal
        )
        val sameDayCal = java.util.Calendar.getInstance().apply { timeInMillis = sameDayMs }
        assertEquals(29, sameDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(15, sameDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(5, sameDayCal.get(java.util.Calendar.MINUTE))

        // Already passed: now is 15:05, Asr is 15:15, offset 10 -> tomorrow at 15:05
        val atTriggerCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 15, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nextDayMs = com.example.notifications.ReminderNotifier.nextPrePrayerTriggerMillis(
            prayerMinOfDay = 15 * 60 + 15,
            preMinutes = 10,
            nowCal = atTriggerCal
        )
        val nextDayCal = java.util.Calendar.getInstance().apply { timeInMillis = nextDayMs }
        assertEquals(30, nextDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(15, nextDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(5, nextDayCal.get(java.util.Calendar.MINUTE))

        // Midnight wraparound: prayer at 00:05, offset 10, now 22:00 -> same evening at 23:55
        val lateCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 29, 22, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val wrapMs = com.example.notifications.ReminderNotifier.nextPrePrayerTriggerMillis(
            prayerMinOfDay = 5,
            preMinutes = 10,
            nowCal = lateCal
        )
        val wrapCal = java.util.Calendar.getInstance().apply { timeInMillis = wrapMs }
        assertEquals(29, wrapCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(23, wrapCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(55, wrapCal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun `khatmah juz page ranges cover all 30 juzs cleanly from page 1 to 604`() {
        val ranges = com.example.data.cloud.CloudConstants.JUZ_PAGE_RANGES
        assertEquals(30, ranges.size)
        assertEquals(1 to 21, ranges[1])
        assertEquals(582 to 604, ranges[30])
        for (juz in 1..30) {
            val range = ranges[juz]
            assertTrue("Juz $juz range must exist", range != null)
            assertTrue("Juz $juz start <= end", range!!.first <= range.second)
            if (juz > 1) {
                val prev = ranges[juz - 1]!!
                assertTrue("Juz $juz must start after Juz ${juz - 1} starts", range.first > prev.first)
                assertTrue("Juz $juz must end after Juz ${juz - 1} ends", range.second > prev.second)
            }
        }
    }

    @Test
    fun `cloud quiz codec round trips quiz metadata and questions cleanly`() {
        val meta = com.example.data.cloud.CloudQuizCodec.encodeQuizMeta("السيرة النبوية", 150, 25)
        val quizPost = com.example.data.cloud.CloudDailyProgramPost(
            id = "quiz_doc_1",
            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ,
            title = "غزوات الرسول ﷺ",
            subtitle = meta
        )
        val questionPost = com.example.data.cloud.CloudDailyProgramPost(
            id = "q_doc_1",
            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
            title = "سؤال 1",
            subtitle = "quiz_doc_1",
            body = "في أي عام وقعت غزوة بدر؟",
            optionsJson = com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(
                listOf("1 هـ", "2 هـ", "3 هـ", "4 هـ")
            ),
            correctOptionIndex = 1,
            answerText = "وقعت في السنة الثانية للهجرة"
        )
        val extracted = com.example.data.cloud.CloudQuizCodec.extractGlobalQuizzes(listOf(quizPost, questionPost))
        assertEquals(1, extracted.size)
        val item = extracted.first()
        assertEquals("غزوات الرسول ﷺ", item.quiz.title)
        assertEquals("السيرة النبوية", item.quiz.categoryLabel)
        assertEquals(150, item.quiz.rewardXp)
        assertEquals(25, item.quiz.durationSecondsPerQuestion)
        assertEquals(1, item.questions.size)
        val (_, q) = item.questions.first()
        assertEquals("في أي عام وقعت غزوة بدر؟", q.questionText)
        assertEquals("2 هـ", q.optionB)
        assertEquals(1, q.correctIndex)
        assertEquals("وقعت في السنة الثانية للهجرة", q.explanation)
    }

    @Test
    fun `hourly khatmah reminder persists reserved juz and clears on cancel`() {
        com.example.notifications.ReminderNotifier.scheduleHourlyKhatmahReminder(
            context = context,
            roundNumber = 3,
            juzNumber = 12
        )
        assertEquals(
            3 to 12,
            com.example.notifications.ReminderNotifier.getReservedKhatmahJuz(context)
        )

        com.example.notifications.ReminderNotifier.cancelHourlyKhatmahReminder(context)
        assertEquals(
            null,
            com.example.notifications.ReminderNotifier.getReservedKhatmahJuz(context)
        )
    }

    @Test
    fun `quran playback key parser extracts reciter id and surah number cleanly`() {
        assertEquals(
            "alafasy" to 2,
            com.example.notifications.QuranPlaybackService.parseQuranKey("quran_alafasy_002")
        )
        assertEquals(
            "abdul_basit" to 114,
            com.example.notifications.QuranPlaybackService.parseQuranKey("quran_abdul_basit_114")
        )
        assertEquals(
            null,
            com.example.notifications.QuranPlaybackService.parseQuranKey("adhan_makkah")
        )
        assertEquals(
            null,
            com.example.notifications.QuranPlaybackService.parseQuranKey("quran_alafasy_999")
        )
        assertEquals(
            null,
            com.example.notifications.QuranPlaybackService.parseQuranKey(null)
        )
    }

    @Test
    fun `new accounts start at zero xp and accumulate points across activities`() = runTest {
        val prefs = UserPreferences(context)
        prefs.clearForNewAccount("uid_unified_test")
        assertEquals(0, prefs.state.first().totalXp)

        // Prayer on time (+15)
        prefs.addXp(15)
        // Daily religious question (+15)
        prefs.addXp(15)
        // Quiz reward (+80)
        prefs.addXp(80)
        // Shared Khatmah juz (+40)
        prefs.addXp(40)
        // First Quran Surah listen (+5)
        prefs.addXp(5)
        // Sohba prayer reminder (+5)
        prefs.addXp(5)

        val state = prefs.state.first()
        assertEquals(160, state.totalXp)
        assertEquals(160, state.weeklyXp)
    }

    @Test
    fun `daily adhkar alarm trigger handles same day and next day rollover cleanly`() {
        val morningCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 30, 5, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        // Target 15:35 (Evening Adhkar) from 05:00 -> same day 15:35
        val sameDayMs = com.example.notifications.ReminderNotifier.nextDailyTriggerMillis(
            targetMinOfDay = 15 * 60 + 35,
            nowCal = morningCal
        )
        val sameDayCal = java.util.Calendar.getInstance().apply { timeInMillis = sameDayMs }
        assertEquals(30, sameDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(15, sameDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(35, sameDayCal.get(java.util.Calendar.MINUTE))

        // Target 05:00 from 05:00 (already reached) -> next day Dec 31 at 05:00
        val nextDayMs = com.example.notifications.ReminderNotifier.nextDailyTriggerMillis(
            targetMinOfDay = 5 * 60,
            nowCal = morningCal
        )
        val nextDayCal = java.util.Calendar.getInstance().apply { timeInMillis = nextDayMs }
        assertEquals(31, nextDayCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(5, nextDayCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(0, nextDayCal.get(java.util.Calendar.MINUTE))
    }

    @Test
    fun `half hour dhikr reminder persists and respects saved step index`() {
        com.example.notifications.ReminderNotifier.scheduleHalfHourDhikr(context, stepIndex = 3)
        val prefs = context.getSharedPreferences("sohba_dhikr_cycle", Context.MODE_PRIVATE)
        assertEquals(3, prefs.getInt("step_index", -1))

        // Calling without an explicit stepIndex (-1) must keep step 3 instead of resetting to 0
        com.example.notifications.ReminderNotifier.scheduleHalfHourDhikr(context)
        assertEquals(3, prefs.getInt("step_index", -1))
    }

    @Test
    fun `app update policy round trips json compares versions and enforces update safely`() {
        val policy = com.example.data.cloud.AppUpdatePolicy(
            enabled = true,
            forceUpdate = true,
            latestVersionCode = 3,
            latestVersionName = "1.2",
            title = "تحديث مهم",
            message = "يرجى التحديث للمتابعة",
            primaryStoreUrl = "https://galaxystore.samsung.com/detail/com.aistudio.sohbasaliha.mrxqkp",
            uptodownUrl = "sohba.en.uptodown.com/android",
            appGalleryUrl = "javascript:alert(1)" // must be rejected
        )
        val parsed = com.example.data.cloud.AppUpdatePolicy.fromJson(policy.toJsonString())
        assertEquals(true, parsed.enabled)
        assertEquals(true, parsed.forceUpdate)
        assertEquals(3, parsed.latestVersionCode)
        assertEquals("1.2", parsed.latestVersionName)
        assertEquals(
            listOf("primary", "uptodown"),
            parsed.availableStoreLinks().map { it.id }
        )
        assertEquals(
            "https://sohba.en.uptodown.com/android",
            parsed.availableStoreLinks().last().url
        )

        // Older installed version must trigger update
        assertTrue(parsed.isUpdateRequired(installedVersionCode = 2, installedVersionName = "1.1"))
        // Equal or newer version must NOT trigger update
        assertEquals(false, parsed.isUpdateRequired(installedVersionCode = 3, installedVersionName = "1.2"))
        assertEquals(false, parsed.isUpdateRequired(installedVersionCode = 4, installedVersionName = "1.3"))
        // Disabled policy must never block
        assertEquals(false, parsed.copy(enabled = false).isUpdateRequired(1, "1.0"))
        // SemVer handles multi-digit minor versions properly (1.10 > 1.9)
        assertTrue(com.example.data.cloud.AppUpdatePolicy.compareSemVer("1.10", "1.9") > 0)
        // Name-only bump works when latestVersionCode is 0
        val nameOnly = parsed.copy(latestVersionCode = 0, latestVersionName = "1.2")
        assertTrue(nameOnly.isUpdateRequired(installedVersionCode = 2, installedVersionName = "1.1"))
        assertEquals(false, nameOnly.isUpdateRequired(installedVersionCode = 2, installedVersionName = "1.2"))

        // Arabic-Indic digits & invisible bidi chars in pasted links must work cleanly
        val arabicPolicy = com.example.data.cloud.AppUpdatePolicy(
            enabled = true,
            latestVersionName = "١.٢",
            primaryStoreUrl = "\u200F https://galaxystore.samsung.com/app \n"
        )
        assertTrue(arabicPolicy.isUpdateRequired(2, "1.1"))
        assertEquals("https://galaxystore.samsung.com/app", arabicPolicy.availableStoreLinks().first().url)
        assertEquals("1.2", com.example.data.cloud.AppUpdatePolicy.nextSuggestedVersionName("1.1"))

        // Very long messages + 5 long URLs must never exceed Firestore's 2000-char value cap
        val longPolicy = com.example.data.cloud.AppUpdatePolicy(
            enabled = true,
            title = "تحديث".repeat(50),
            message = "رسالة طويلة جداً ".repeat(80),
            primaryStoreUrl = "https://example.com/" + "a".repeat(300),
            galaxyStoreUrl = "https://example.com/" + "b".repeat(300),
            uptodownUrl = "https://example.com/" + "c".repeat(300),
            appGalleryUrl = "https://example.com/" + "d".repeat(300),
            directApkUrl = "https://example.com/" + "e".repeat(300)
        )
        val json = longPolicy.toJsonString()
        assertTrue("Serialized policy JSON (${json.length}) must stay <= 1900 chars", json.length <= 1900)
        assertEquals(true, com.example.data.cloud.AppUpdatePolicy.fromJson(json).enabled)
    }

    @Test
    fun `editing local quiz quiz question and daily post persists cleanly in room`() = runTest {
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.local.SohbaDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val repo = com.example.data.repository.SohbaRepository(db.dao(), UserPreferences(context))

            repo.createQuizWithQuestion(
                title = "مسابقة قديمة",
                category = "عام",
                rewardXp = 50,
                seconds = 15,
                questionText = "سؤال قبل التعديل",
                options = listOf("أ", "ب", "ج", "د"),
                correctIndex = 0,
                explanation = "شرح قديم",
                roleLabel = "مشرف"
            )
            val createdQuiz = repo.quizzes.first().first()
            repo.updateQuiz(
                quiz = createdQuiz,
                title = "مسابقة بعد التعديل",
                category = "السيرة النبوية",
                rewardXp = 180,
                seconds = 30,
                roleLabel = "مشرف"
            )
            val editedQuiz = repo.quizzes.first().first()
            assertEquals("مسابقة بعد التعديل", editedQuiz.title)
            assertEquals("السيرة النبوية", editedQuiz.categoryLabel)
            assertEquals(180, editedQuiz.rewardXp)
            assertEquals(30, editedQuiz.durationSecondsPerQuestion)

            val createdQ = repo.getQuizQuestions(editedQuiz.id).first()
            repo.updateQuizQuestion(
                question = createdQ,
                questionText = "سؤال بعد التعديل",
                options = listOf("١", "٢", "٣", "٤"),
                correctIndex = 2,
                explanation = "شرح جديد",
                roleLabel = "مشرف"
            )
            val editedQ = repo.getQuizQuestions(editedQuiz.id).first()
            assertEquals("سؤال بعد التعديل", editedQ.questionText)
            assertEquals("٣", editedQ.optionC)
            assertEquals(2, editedQ.correctIndex)
            assertEquals("شرح جديد", editedQ.explanation)

            repo.addDailyPost(
                typeKey = "quiz_religion",
                title = "عنوان قديم",
                content = "سؤال ديني قديم",
                secondaryText = "شرح قديم",
                optionsPipe = "خيار١|خيار٢",
                correctIndex = 0,
                targetCount = 1,
                adminName = "مشرف"
            )
            val createdPost = repo.dailyPosts.first().first()
            repo.updateDailyPost(
                post = createdPost,
                typeKey = "quiz_religion",
                title = "عنوان محدّث",
                content = "سؤال ديني محدّث",
                secondaryText = "شرح محدّث",
                optionsPipe = "أ|ب|ج",
                correctIndex = 2,
                targetCount = 1,
                adminName = "مشرف"
            )
            val editedPost = repo.dailyPosts.first().first()
            assertEquals("عنوان محدّث", editedPost.title)
            assertEquals("سؤال ديني محدّث", editedPost.content)
            assertEquals("شرح محدّث", editedPost.secondaryText)
            assertEquals("أ|ب|ج", editedPost.optionsPipe)
            assertEquals(2, editedPost.correctIndex)
        } finally {
            db.close()
        }
    }

    @Test
    fun `cloud quiz codec reflects edited quiz metadata and edited question cleanly`() {
        val editedQuizPost = com.example.data.cloud.CloudDailyProgramPost(
            id = "quiz_edit_1",
            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ,
            title = "مسابقة رمضان المعدّلة",
            subtitle = com.example.data.cloud.CloudQuizCodec.encodeQuizMeta("الفقه", 250, 35)
        )
        val editedQuestionPost = com.example.data.cloud.CloudDailyProgramPost(
            id = "q_edit_1",
            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_QUIZ_Q,
            title = "متى فُرض الصيام؟",
            subtitle = "quiz_edit_1",
            body = "في أي سنة هجرية فُرض صيام رمضان؟",
            optionsJson = com.example.data.cloud.CloudQuizCodec.encodeOptionsJson(
                listOf("السنة الأولى", "السنة الثانية", "السنة الثالثة", "السنة الرابعة")
            ),
            correctOptionIndex = 1,
            answerText = "فُرض في شهر شعبان من السنة الثانية للهجرة"
        )
        val result = com.example.data.cloud.CloudQuizCodec.extractGlobalQuizzes(
            listOf(editedQuizPost, editedQuestionPost)
        ).single()
        assertEquals("مسابقة رمضان المعدّلة", result.quiz.title)
        assertEquals("الفقه", result.quiz.categoryLabel)
        assertEquals(250, result.quiz.rewardXp)
        assertEquals(35, result.quiz.durationSecondsPerQuestion)
        val q = result.questions.single().second
        assertEquals("في أي سنة هجرية فُرض صيام رمضان؟", q.questionText)
        assertEquals("السنة الثانية", q.optionB)
        assertEquals(1, q.correctIndex)
        assertEquals("فُرض في شهر شعبان من السنة الثانية للهجرة", q.explanation)
    }

    @Test
    fun `fajr wake window opens 30 minutes before fajr and handles midnight wraparound`() {
        val fajr5am = 5 * 60
        val sunrise630 = 6 * 60 + 30
        val openMin = com.example.notifications.FajrWakeHelper.windowOpenMinute(fajr5am)
        assertEquals(4 * 60 + 30, openMin)

        // 04:29 closed, 04:30 open, 05:15 open, 06:29 open, 06:30 closed
        assertEquals(false, com.example.notifications.FajrWakeHelper.isMinuteInWindow(4 * 60 + 29, openMin, sunrise630))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(4 * 60 + 30, openMin, sunrise630))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(5 * 60 + 15, openMin, sunrise630))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(6 * 60 + 29, openMin, sunrise630))
        assertEquals(false, com.example.notifications.FajrWakeHelper.isMinuteInWindow(6 * 60 + 30, openMin, sunrise630))

        // Midnight wraparound: Fajr 00:15 -> opens 23:45 previous evening, sunrise 01:45
        val fajrLate = 15
        val sunriseLate = 105
        val openLate = com.example.notifications.FajrWakeHelper.windowOpenMinute(fajrLate)
        assertEquals(23 * 60 + 45, openLate)
        assertEquals(false, com.example.notifications.FajrWakeHelper.isMinuteInWindow(23 * 60 + 44, openLate, sunriseLate))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(23 * 60 + 45, openLate, sunriseLate))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(23 * 60 + 55, openLate, sunriseLate))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(10, openLate, sunriseLate))
        assertEquals(true, com.example.notifications.FajrWakeHelper.isMinuteInWindow(104, openLate, sunriseLate))
        assertEquals(false, com.example.notifications.FajrWakeHelper.isMinuteInWindow(105, openLate, sunriseLate))
    }

    @Test
    fun `cloud dhikr codec round trips metadata and produces stable negative id`() {
        val meta = com.example.data.cloud.CloudQuizCodec.encodeDhikrMeta(
            categoryKey = "morning",
            categoryLabel = "أذكار الصباح",
            targetCount = 33
        )
        val post = com.example.data.cloud.CloudDailyProgramPost(
            id = "dhikr_doc_1",
            sectionKey = com.example.data.cloud.CloudQuizCodec.SECTION_GLOBAL_DHIKR,
            title = "فضل التسبيح",
            subtitle = meta,
            body = "سبحان الله وبحمده",
            answerText = "رواه البخاري ومسلم"
        )
        val extracted = com.example.data.cloud.CloudQuizCodec.extractGlobalAdhkar(listOf(post))
        assertEquals(1, extracted.size)
        val item = extracted.single()
        assertEquals("dhikr_doc_1", item.cloudId)
        assertTrue("Global dhikr id must be negative to avoid Room collision", item.entity.id < 0)
        assertEquals(com.example.data.cloud.CloudQuizCodec.stableNegId("dhikr_doc_1"), item.entity.id)
        assertEquals("morning", item.entity.categoryKey)
        assertEquals("أذكار الصباح", item.entity.categoryLabel)
        assertEquals(33, item.entity.targetCount)
        assertEquals("سبحان الله وبحمده", item.entity.text)
        assertEquals("رواه البخاري ومسلم", item.entity.reference)
        assertEquals("فضل التسبيح", item.entity.benefit)
    }

    @Test
    fun `wake alarm tone uri and label persist cleanly and default safely`() {
        com.example.notifications.WakeAlarmService.saveAlarmTone(
            context = context,
            uriString = com.example.notifications.WakeAlarmService.TONE_PRESET_RINGTONE,
            label = "رنين عالي"
        )
        assertEquals(
            com.example.notifications.WakeAlarmService.TONE_PRESET_RINGTONE,
            com.example.notifications.WakeAlarmService.getAlarmToneUri(context)
        )
        assertEquals(
            "رنين عالي",
            com.example.notifications.WakeAlarmService.getAlarmToneLabel(context)
        )

        // Blank values fall back to default alarm tone preset & label
        com.example.notifications.WakeAlarmService.saveAlarmTone(context, "   ", "   ")
        assertEquals(
            com.example.notifications.WakeAlarmService.TONE_PRESET_ALARM,
            com.example.notifications.WakeAlarmService.getAlarmToneUri(context)
        )
        assertEquals(
            com.example.notifications.WakeAlarmService.DEFAULT_TONE_LABEL,
            com.example.notifications.WakeAlarmService.getAlarmToneLabel(context)
        )
    }
}
