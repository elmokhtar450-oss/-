package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.SeedData
import com.example.data.local.UserPreferences
import com.example.data.model.CalculationMethod
import com.example.data.model.CityPresets
import com.example.data.model.PrayerType
import com.example.util.PrayerTimesCalculator
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Re-arms all exact Adhan alarms, post-Fajr Morning Adhkar, post-prayer Adhkar,
 * and 30-minute Salawat/Dhikr reminders after phone reboot or time/timezone change.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                "android.intent.action.QUICKBOOT_POWERON"
            )
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val p = UserPreferences(context).state.first()
                val city = CityPresets.firstOrNull { it.id == p.cityId } ?: CityPresets.first()
                val lat = if (p.useGps) p.gpsLat else city.lat
                val lon = if (p.useGps) p.gpsLon else city.lon
                val nowCal = Calendar.getInstance()
                val tz = if (p.useGps) {
                    nowCal.timeZone.getOffset(nowCal.timeInMillis) / 3_600_000.0
                } else {
                    PrayerTimesCalculator.tzOffsetHours(city.timeZoneId, nowCal)
                }
                val sched = PrayerTimesCalculator.calculate(
                    lat = lat,
                    lon = lon,
                    tzOffsetHours = tz,
                    method = CalculationMethod.fromKey(p.calculationMethod),
                    calendar = nowCal
                )
                // Arm automatic full-screen wake alarm before Fajr based on user setting (default ON, 10 min)
                if (p.autoFajrWakeEnabled) {
                    sched.timesMinutes[PrayerType.FAJR]?.let { fajrMin ->
                        ReminderNotifier.scheduleAutoFajrWakeAlarm(context, fajrMin, p.autoFajrWakeMinutesBefore)
                    }
                } else {
                    ReminderNotifier.cancelAutoFajrWakeAlarm(context)
                }
                if (p.prayerNotificationsEnabled) {
                    val muadhin = SeedData.muadhins.firstOrNull { it.id == p.selectedMuadhinId }
                        ?: SeedData.muadhins.first()
                    val fallback = if (muadhin.id == "makkah") {
                        "https://cdn.aladhan.com/audio/adhans/a2.mp3"
                    } else {
                        "https://cdn.aladhan.com/audio/adhans/a1.mp3"
                    }
                    val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
                    PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, prayer ->
                        val prayerMin = sched.timesMinutes[prayer] ?: return@forEachIndexed
                        if (!p.isPrayerReminderEnabled(prayer.key)) {
                            ReminderNotifier.cancelAlarm(context, 6000 + idx)
                            ReminderNotifier.cancelAlarm(context, 1100 + idx)
                            ReminderNotifier.cancelAlarm(context, 6200 + idx)
                            return@forEachIndexed
                        }
                        val targetCal = Calendar.getInstance().apply {
                            set(Calendar.HOUR_OF_DAY, prayerMin / 60)
                            set(Calendar.MINUTE, prayerMin % 60)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                            if (prayerMin <= nowMin) add(Calendar.DAY_OF_YEAR, 1)
                        }
                        val formatted = PrayerTimesCalculator.formatMinutes12h(prayerMin)
                        ReminderNotifier.scheduleExactAdhanAlarm(
                            context = context,
                            requestCode = 6000 + idx,
                            triggerAtMillis = targetCal.timeInMillis,
                            prayerLabel = prayer.labelAr,
                            prayerTimeText = formatted,
                            muadhinName = muadhin.nameAr,
                            adhanUrl = muadhin.sampleUrl,
                            fallbackUrl = fallback,
                            muadhinId = muadhin.id
                        )
                        // Pre-prayer reminder (e.g. 10 min before Adhan)
                        if (p.preAdhanMinutes > 0) {
                            ReminderNotifier.schedulePrePrayerAlarm(
                                context = context,
                                requestCode = 1100 + idx,
                                prayerLabel = prayer.labelAr,
                                prayerMinOfDay = prayerMin,
                                preMinutes = p.preAdhanMinutes
                            )
                        } else {
                            ReminderNotifier.cancelAlarm(context, 1100 + idx)
                        }
                    }
                } else {
                    PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, _ ->
                        ReminderNotifier.cancelAlarm(context, 6000 + idx)
                        ReminderNotifier.cancelAlarm(context, 1100 + idx)
                    }
                }
                // Daily self-rescheduling Adhkar reminders (independent of Adhan mute toggle)
                if (p.adhkarRemindersEnabled) {
                    PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, prayer ->
                        val prayerMin = sched.timesMinutes[prayer] ?: return@forEachIndexed
                        ReminderNotifier.scheduleDailyClockAlarm(
                            context = context,
                            requestCode = 6200 + idx,
                            targetMinOfDay = (prayerMin + 10) % 1440,
                            title = "أذكار بعد صلاة ${prayer.labelAr} 🤍",
                            body = "لا تنسَ أذكار ما بعد الصلاة: أستغفر الله (٣ مرات)، سبحان الله (٣٣)، الحمد لله (٣٣)، الله أكبر (٣٣)."
                        )
                        if (prayer == PrayerType.FAJR) {
                            ReminderNotifier.scheduleDailyClockAlarm(
                                context = context,
                                requestCode = 6300,
                                targetMinOfDay = (prayerMin + 20) % 1440,
                                title = "أذكار الصباح 🌅",
                                body = "حان وقت أذكار الصباح بعد صلاة الفجر — حصّن يومك بذكر الله 🤍"
                            )
                        }
                        if (prayer == PrayerType.ASR) {
                            ReminderNotifier.scheduleDailyClockAlarm(
                                context = context,
                                requestCode = 6301,
                                targetMinOfDay = (prayerMin + 20) % 1440,
                                title = "أذكار المساء 🌇",
                                body = "حان وقت أذكار المساء — أمسينا وأمسى الملك لله، حصّن ليلتك بذكر الله 🤍"
                            )
                        }
                    }
                    // Also re-arm the 3 daily Dhikr reminders (08:30, 13:30, 19:00)
                    listOf(
                        Triple(1501, 8 * 60 + 30, "ذكر الصباح • سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"),
                        Triple(1502, 13 * 60 + 30, "ذكر الظهر • الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا"),
                        Triple(1503, 19 * 60 + 0, "ذكر المساء • اللَّهُمَّ صَلِّ عَلَى نَبِيِّنَا مُحَمَّدٍ")
                    ).forEach { (reqId, minOfDay, title) ->
                        ReminderNotifier.scheduleDailyClockAlarm(
                            context = context,
                            requestCode = reqId,
                            targetMinOfDay = minOfDay,
                            title = title,
                            body = "دقيقة واحدة تملأ ميزانك بالحسنات — افتح التطبيق وسبّح الآن 🤍"
                        )
                    }
                    // Weekly Friday Salawat & Surah Al-Kahf reminder
                    ReminderNotifier.scheduleSingleWeeklyReminder(
                        context = context,
                        requestCode = 1305,
                        dayOfWeek = Calendar.FRIDAY,
                        hour = 9,
                        minute = 0,
                        title = "جمعة مباركة 🌿 أكثروا من الصلاة على النبي ﷺ",
                        body = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ • لا تنسَ سورة الكهف والدعاء في ساعة الإجابة"
                    )
                } else {
                    PrayerType.entries.filter { it.isTrackable }.forEachIndexed { idx, _ ->
                        ReminderNotifier.cancelAlarm(context, 6200 + idx)
                    }
                    ReminderNotifier.cancelAlarm(context, 6300)
                    ReminderNotifier.cancelAlarm(context, 6301)
                    ReminderNotifier.cancelAlarm(context, 1501)
                    ReminderNotifier.cancelAlarm(context, 1502)
                    ReminderNotifier.cancelAlarm(context, 1503)
                    ReminderNotifier.cancelAlarm(context, 1305)
                }
                if (p.halfHourDhikrEnabled) {
                    ReminderNotifier.scheduleHalfHourDhikr(context, onlyIfNotScheduled = true)
                } else {
                    ReminderNotifier.cancelHalfHourDhikr(context)
                }
                if (p.fastingRemindersEnabled) {
                    ReminderNotifier.scheduleBothFastingReminders(context)
                } else {
                    ReminderNotifier.cancelBothFastingReminders(context)
                }
                ReminderNotifier.getReservedKhatmahJuz(context)?.let { (round, juz) ->
                    ReminderNotifier.scheduleHourlyKhatmahReminder(context, round, juz)
                }
                if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM &&
                    runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
                ) {
                    SohbaAlertService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
