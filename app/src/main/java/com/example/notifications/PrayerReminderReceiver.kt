package com.example.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object ReminderNotifier {
    const val CHANNEL_PRAYER = "sohba_prayer_channel"
    const val CHANNEL_SOHBA_REMINDER = "sohba_prayer_reminder_v2"
    const val CHANNEL_ADHAN = "sohba_adhan_overlay_channel"
    const val CHANNEL_WAKE_PROMPT = "sohba_wake_prompt_channel"
    const val CHANNEL_WAKE_ALARM = "sohba_wake_alarm_channel"
    const val CHANNEL_BG_SYNC = "sohba_bg_sync_channel"
    const val CHANNEL_SOHBA = "sohba_social_channel"
    const val CHANNEL_QURAN_MEDIA = "sohba_quran_media_channel"

    const val REQ_HALF_HOUR_DHIKR = 7100

    val HALF_HOUR_SALAWAT_AND_ADHKAR = listOf(
        "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ ﷺ",
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ",
        "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ الْعَلِيِّ الْعَظِيمِ",
        "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ",
        "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
        "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
        "صَلُّوا عَلَى مَنْ يُنَادِي يَوْمَ الْقِيَامَةِ: أُمَّتِي أُمَّتِي ﷺ"
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                context.getString(R.string.prayer_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.prayer_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 200, 450, 200, 450)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val sohbaReminderChannel = NotificationChannel(
                CHANNEL_SOHBA_REMINDER,
                "إشعارات تذكير الصلاة من الصحبة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات فورية مع صوت واهتزاز عند إرسال تذكير بصلاة أو رسالة من الإدارة"
                enableVibration(true)
                enableLights(true)
                setShowBadge(true)
                vibrationPattern = longArrayOf(0, 450, 200, 450)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                "أذان الصلاة المباشر (شاشة كاملة)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إظهار شاشة الأذان وتشغيل الصوت تلقائياً في وقت كل صلاة"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 250, 600)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                // Audio is played by AdhanPlayerService directly; keep channel silent to avoid double sound
                setSound(null, null)
            }
            val wakeChannel = NotificationChannel(
                CHANNEL_WAKE_PROMPT,
                "نداء مين صاحي وتذكير الصلاة الفوري",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "واجهة فورية عند إرسال تذكير صلاة أو سؤال أنت صاحي؟"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            val wakeAlarmChannel = NotificationChannel(
                CHANNEL_WAKE_ALARM,
                "منبه إيقاظ الفجر العاجل (شاشة كاملة)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إيقاظ فوري بشاشة كاملة وصوت مستمر عند ضغط أحد الأعضاء على زر صحّيه"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 700, 350, 700, 350)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
                // Alarm tone + Arabic TTS are managed by WakeAlarmService to avoid double audio
                setSound(null, null)
            }
            val bgSyncChannel = NotificationChannel(
                CHANNEL_BG_SYNC,
                "الاستماع للتذكيرات في الخلفية",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "إشعار هادئ لإبقاء تذكيرات الصحبة ونداء الفجر وإشعارات الإدارة نشطة"
                enableVibration(false)
                setSound(null, null)
                setShowBadge(false)
            }
            val sohbaChannel = NotificationChannel(
                CHANNEL_SOHBA,
                context.getString(R.string.sohba_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.sohba_channel_desc)
                enableVibration(true)
            }
            val quranMediaChannel = NotificationChannel(
                CHANNEL_QURAN_MEDIA,
                "مشغل تلاوة القرآن الكريم",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إظهار أزرار تشغيل وإيقاف وتبديل السور في ستارة الإشعارات أثناء الاستماع للقرآن"
                enableVibration(false)
                setSound(null, null)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(sohbaReminderChannel)
            manager.createNotificationChannel(adhanChannel)
            manager.createNotificationChannel(wakeChannel)
            manager.createNotificationChannel(wakeAlarmChannel)
            manager.createNotificationChannel(bgSyncChannel)
            manager.createNotificationChannel(sohbaChannel)
            manager.createNotificationChannel(quranMediaChannel)
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val isHigh = channelId == CHANNEL_PRAYER ||
            channelId == CHANNEL_SOHBA_REMINDER ||
            channelId == CHANNEL_ADHAN ||
            channelId == CHANNEL_WAKE_PROMPT
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (isHigh) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (isHigh) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_SOCIAL)
            .apply {
                if (isHigh) {
                    setDefaults(NotificationCompat.DEFAULT_ALL)
                    setVibrate(longArrayOf(0, 450, 200, 450))
                }
            }
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    /**
     * Posts a high-priority full-screen intent notification AND wakes the screen to show
     * WakePromptActivity over lockscreen or other apps.
     */
    fun showWakePromptOverlay(
        context: Context,
        notificationId: Int,
        mode: String,
        docId: String,
        senderName: String,
        prayerLabel: String,
        title: String,
        message: String
    ) {
        ensureChannels(context)
        val overlayIntent = WakePromptActivity.createIntent(
            context = context,
            mode = mode,
            docId = docId,
            senderName = senderName,
            prayerLabel = prayerLabel,
            message = message
        )
        val fullScreenPending = PendingIntent.getActivity(
            context,
            notificationId,
            overlayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Try waking screen directly
        runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            @Suppress("DEPRECATION")
            val wl = pm?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "sohba:wake_prompt_wl"
            )
            wl?.acquire(5_000L)
        }

        // Launch full-screen prompt immediately when allowed
        runCatching { context.startActivity(overlayIntent) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_WAKE_PROMPT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun schedulePrayerReminder(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", requestCode)
            putExtra("isAdhanTime", false)
            putExtra("isHalfHourDhikr", false)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    /**
     * Computes the exact next epoch millis for (prayerMinOfDay - preMinutes),
     * handling midnight wraparound and rolling to tomorrow if already passed.
     */
    fun nextPrePrayerTriggerMillis(
        prayerMinOfDay: Int,
        preMinutes: Int,
        nowCal: Calendar = Calendar.getInstance()
    ): Long {
        val safePre = preMinutes.coerceIn(1, 120)
        val targetMin = ((prayerMinOfDay - safePre) % 1440 + 1440) % 1440
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val targetCal = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, targetMin / 60)
            set(Calendar.MINUTE, targetMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (targetMin <= nowMin) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return targetCal.timeInMillis
    }

    /**
     * Schedules a daily self-rescheduling pre-prayer reminder alarm (e.g. 10 min before Adhan).
     */
    fun schedulePrePrayerAlarm(
        context: Context,
        requestCode: Int,
        prayerLabel: String,
        prayerMinOfDay: Int,
        preMinutes: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safePre = preMinutes.coerceIn(1, 120)
        val triggerAtMillis = nextPrePrayerTriggerMillis(prayerMinOfDay, safePre)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isPrePrayerReminder", true)
            putExtra("prayerLabel", prayerLabel)
            putExtra("prayerMinOfDay", prayerMinOfDay)
            putExtra("preMinutes", safePre)
            putExtra("id", requestCode)
            putExtra("title", "اقترب وقت صلاة $prayerLabel 🕌")
            putExtra("body", "متبقي $safePre دقائق على أذان $prayerLabel — توضأ واستعد للصلاة 🤍")
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    const val REQ_HOURLY_KHATMAH = 6600
    private const val KHATMAH_PREFS = "sohba_khatmah_reminder"
    private const val KEY_KHATMAH_ROUND = "reserved_round"
    private const val KEY_KHATMAH_JUZ = "reserved_juz"

    fun getReservedKhatmahJuz(context: Context): Pair<Int, Int>? {
        val sp = context.applicationContext.getSharedPreferences(KHATMAH_PREFS, Context.MODE_PRIVATE)
        val round = sp.getInt(KEY_KHATMAH_ROUND, -1)
        val juz = sp.getInt(KEY_KHATMAH_JUZ, -1)
        return if (round > 0 && juz in 1..30) round to juz else null
    }

    fun scheduleHourlyKhatmahReminder(
        context: Context,
        roundNumber: Int,
        juzNumber: Int
    ) {
        val safeRound = roundNumber.coerceAtLeast(1)
        val safeJuz = juzNumber.coerceIn(1, 30)
        context.applicationContext.getSharedPreferences(KHATMAH_PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_KHATMAH_ROUND, safeRound)
            .putInt(KEY_KHATMAH_JUZ, safeJuz)
            .apply()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nextTrigger = System.currentTimeMillis() + 60L * 60_000L
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isHourlyKhatmahReminder", true)
            putExtra("khatmahRound", safeRound)
            putExtra("khatmahJuz", safeJuz)
            putExtra("id", REQ_HOURLY_KHATMAH)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_HOURLY_KHATMAH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            }
        }
    }

    fun cancelHourlyKhatmahReminder(context: Context, clearPref: Boolean = true) {
        if (clearPref) {
            context.applicationContext.getSharedPreferences(KHATMAH_PREFS, Context.MODE_PRIVATE).edit()
                .remove(KEY_KHATMAH_ROUND)
                .remove(KEY_KHATMAH_JUZ)
                .apply()
        }
        cancelAlarm(context, REQ_HOURLY_KHATMAH)
    }

    /**
     * Schedules an exact alarm clock wakeup at the exact prayer time to trigger AdhanPlayerService
     * + AdhanOverlayActivity even when the phone is locked, in Doze mode, or using another app.
     */
    fun scheduleExactAdhanAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        prayerLabel: String,
        prayerTimeText: String = "",
        muadhinName: String = "أذان الحرم المكي",
        adhanUrl: String,
        fallbackUrl: String,
        muadhinId: String = "makkah"
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isAdhanTime", true)
            putExtra("prayerLabel", prayerLabel)
            putExtra("prayerTimeText", prayerTimeText)
            putExtra("muadhinId", muadhinId)
            putExtra("muadhinName", muadhinName)
            putExtra("adhanUrl", adhanUrl)
            putExtra("fallbackUrl", fallbackUrl)
            putExtra("id", requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = AdhanOverlayActivity.createIntent(context, prayerLabel, prayerTimeText, muadhinName)
        val showPending = PendingIntent.getActivity(
            context,
            requestCode + 500,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
            alarmManager.setAlarmClock(info, pending)
        }.onFailure {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }.onFailure {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            }
        }
    }

    private const val DHIKR_CYCLE_PREFS = "sohba_dhikr_cycle"
    private const val KEY_DHIKR_STEP = "step_index"

    fun nextDailyTriggerMillis(
        targetMinOfDay: Int,
        nowCal: Calendar = Calendar.getInstance()
    ): Long {
        val safeMin = ((targetMinOfDay % 1440) + 1440) % 1440
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val cal = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, safeMin / 60)
            set(Calendar.MINUTE, safeMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (safeMin <= nowMin) add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /**
     * Schedules a daily self-rescheduling alarm (used for Morning Adhkar, Evening Adhkar,
     * and post-prayer Adhkar) so they keep firing every day even if the app isn't reopened.
     */
    fun scheduleDailyClockAlarm(
        context: Context,
        requestCode: Int,
        targetMinOfDay: Int,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val safeMin = ((targetMinOfDay % 1440) + 1440) % 1440
        val triggerAtMillis = nextDailyTriggerMillis(safeMin)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isDailyAdhkarReminder", true)
            putExtra("targetMinOfDay", safeMin)
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    /**
     * Schedules a self-rescheduling 30-minute rotating Salawat & Dhikr reminder
     * using exact wakeups when allowed and persisting the rotation step.
     */
    fun scheduleHalfHourDhikr(context: Context, stepIndex: Int = -1) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val sp = context.applicationContext.getSharedPreferences(DHIKR_CYCLE_PREFS, Context.MODE_PRIVATE)
        val resolvedStep = if (stepIndex >= 0) {
            (stepIndex % HALF_HOUR_SALAWAT_AND_ADHKAR.size).also {
                sp.edit().putInt(KEY_DHIKR_STEP, it).apply()
            }
        } else {
            sp.getInt(KEY_DHIKR_STEP, 0) % HALF_HOUR_SALAWAT_AND_ADHKAR.size
        }
        val nextTrigger = System.currentTimeMillis() + 30L * 60_000L
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isHalfHourDhikr", true)
            putExtra("dhikrIndex", resolvedStep)
            putExtra("id", REQ_HALF_HOUR_DHIKR)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_HALF_HOUR_DHIKR,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pending)
            }
        }
    }

    const val REQ_AUTO_FAJR_WAKE = 6400
    const val AUTO_FAJR_WAKE_MINUTES_BEFORE = 10

    /**
     * Computes the exact next epoch millis for (Fajr - minutesBefore).
     * Handles midnight wraparound (e.g. Fajr at 00:05 -> 23:55) and rolls to
     * tomorrow if today's trigger time has already passed.
     */
    fun nextAutoFajrWakeTriggerMillis(
        fajrMinutesOfDay: Int,
        minutesBefore: Int = AUTO_FAJR_WAKE_MINUTES_BEFORE,
        nowCal: Calendar = Calendar.getInstance()
    ): Long {
        val wakeMin = ((fajrMinutesOfDay - minutesBefore) % 1440 + 1440) % 1440
        val nowMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val targetCal = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, wakeMin / 60)
            set(Calendar.MINUTE, wakeMin % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (wakeMin <= nowMin) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return targetCal.timeInMillis
    }

    /**
     * Arms the automatic daily full-screen WakeAlarmService 10 minutes before Fajr
     * for EVERY user using setAlarmClock so it wakes the phone from Doze/lockscreen
     * and pops over any other app just like "أنت صاحي / صحّيه".
     */
    fun scheduleAutoFajrWakeAlarm(
        context: Context,
        fajrMinutesOfDay: Int,
        minutesBefore: Int = AUTO_FAJR_WAKE_MINUTES_BEFORE
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = nextAutoFajrWakeTriggerMillis(fajrMinutesOfDay, minutesBefore)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isAutoFajrWake", true)
            putExtra("fajrMinutes", fajrMinutesOfDay)
            putExtra("minutesBefore", minutesBefore)
            putExtra("id", REQ_AUTO_FAJR_WAKE)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_AUTO_FAJR_WAKE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = WakePromptActivity.createIntent(
            context = context,
            mode = WakePromptActivity.MODE_URGENT_ALARM,
            docId = "",
            senderName = "الصُحْبَة الصَّالِحَة",
            prayerLabel = "الفجر",
            message = "باقي $minutesBefore دقايق على أذان الفجر — يلا اصحى وتوضأ 🤍"
        )
        val showPending = PendingIntent.getActivity(
            context,
            REQ_AUTO_FAJR_WAKE + 1,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPending)
            alarmManager.setAlarmClock(info, pending)
        }.onFailure {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }.onFailure {
                runCatching {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            }
        }
    }

    fun cancelAutoFajrWakeAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_AUTO_FAJR_WAKE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pending) }
    }

    fun cancelAlarm(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PrayerReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pending) }
    }

    const val REQ_FASTING_SUN_NIGHT = 6501
    const val REQ_FASTING_WED_NIGHT = 6502
    const val FASTING_REMINDER_HOUR = 20
    const val FASTING_REMINDER_MINUTE = 30

    /**
     * Computes the exact next epoch millis for a weekly day/hour/minute.
     * Example: Sunday 20:30 reminds everyone that tomorrow (Monday) is a Sunnah fasting day.
     */
    fun nextWeeklyTriggerMillis(
        dayOfWeek: Int,
        hour: Int = FASTING_REMINDER_HOUR,
        minute: Int = FASTING_REMINDER_MINUTE,
        nowCal: Calendar = Calendar.getInstance()
    ): Long {
        val targetCal = (nowCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val currentDow = get(Calendar.DAY_OF_WEEK)
            var daysAhead = (dayOfWeek - currentDow + 7) % 7
            if (daysAhead == 0 && timeInMillis <= nowCal.timeInMillis) {
                daysAhead = 7
            }
            add(Calendar.DAY_OF_YEAR, daysAhead)
        }
        return targetCal.timeInMillis
    }

    fun scheduleSingleWeeklyReminder(
        context: Context,
        requestCode: Int,
        dayOfWeek: Int,
        hour: Int,
        minute: Int,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = nextWeeklyTriggerMillis(dayOfWeek, hour, minute)
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra("isWeeklyReminder", true)
            putExtra("weeklyDayOfWeek", dayOfWeek)
            putExtra("weeklyHour", hour)
            putExtra("weeklyMinute", minute)
            putExtra("title", title)
            putExtra("body", body)
            putExtra("id", requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }.onFailure {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun scheduleSingleFastingNightAlarm(
        context: Context,
        requestCode: Int,
        dayOfWeek: Int,
        title: String,
        body: String
    ) {
        scheduleSingleWeeklyReminder(
            context = context,
            requestCode = requestCode,
            dayOfWeek = dayOfWeek,
            hour = FASTING_REMINDER_HOUR,
            minute = FASTING_REMINDER_MINUTE,
            title = title,
            body = body
        )
    }

    fun scheduleBothFastingReminders(context: Context) {
        scheduleSingleFastingNightAlarm(
            context = context,
            requestCode = REQ_FASTING_SUN_NIGHT,
            dayOfWeek = Calendar.SUNDAY,
            title = "بكرة الإثنين صيام سنة 🌙",
            body = "لا تنسَ نية الصيام ووجبة السحور — «تُعرض الأعمال يوم الإثنين والخميس فأحب أن يُعرض عملي وأنا صائم» 🤍"
        )
        scheduleSingleFastingNightAlarm(
            context = context,
            requestCode = REQ_FASTING_WED_NIGHT,
            dayOfWeek = Calendar.WEDNESDAY,
            title = "بكرة الخميس صيام سنة 🌙",
            body = "لا تنسَ نية الصيام ووجبة السحور — «تُعرض الأعمال يوم الإثنين والخميس فأحب أن يُعرض عملي وأنا صائم» 🤍"
        )
    }

    fun cancelBothFastingReminders(context: Context) {
        cancelAlarm(context, REQ_FASTING_SUN_NIGHT)
        cancelAlarm(context, REQ_FASTING_WED_NIGHT)
    }

    fun cancelHalfHourDhikr(context: Context) {
        cancelAlarm(context, REQ_HALF_HOUR_DHIKR)
    }
}

class PrayerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isAutoFajrWake = intent.getBooleanExtra("isAutoFajrWake", false)
        val isAdhanTime = intent.getBooleanExtra("isAdhanTime", false)
        val isHalfHourDhikr = intent.getBooleanExtra("isHalfHourDhikr", false)
        val isFastingSunWed = intent.getBooleanExtra("isFastingSunWed", false)
        val isWeeklyReminder = intent.getBooleanExtra("isWeeklyReminder", false)
        val isDailyAdhkarReminder = intent.getBooleanExtra("isDailyAdhkarReminder", false)
        val isPrePrayerReminder = intent.getBooleanExtra("isPrePrayerReminder", false)
        val isHourlyKhatmahReminder = intent.getBooleanExtra("isHourlyKhatmahReminder", false)

        if (isDailyAdhkarReminder) {
            val id = intent.getIntExtra("id", 6300)
            val targetMin = intent.getIntExtra("targetMinOfDay", -1)
            val title = intent.getStringExtra("title") ?: "أذكار اليوم والليلة 🤍"
            val body = intent.getStringExtra("body") ?: "حصّن نفسك بذكر الله اليوم"
            ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
            if (targetMin in 0..1439) {
                ReminderNotifier.scheduleDailyClockAlarm(context, id, targetMin, title, body)
            }
            return
        }

        if (isWeeklyReminder) {
            val dow = intent.getIntExtra("weeklyDayOfWeek", Calendar.SUNDAY)
            val hour = intent.getIntExtra("weeklyHour", ReminderNotifier.FASTING_REMINDER_HOUR)
            val minute = intent.getIntExtra("weeklyMinute", ReminderNotifier.FASTING_REMINDER_MINUTE)
            val id = intent.getIntExtra("id", ReminderNotifier.REQ_FASTING_SUN_NIGHT)
            val title = intent.getStringExtra("title") ?: "تذكير الصحبة الصالحة 🤍"
            val body = intent.getStringExtra("body").orEmpty()
            ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
            ReminderNotifier.scheduleSingleWeeklyReminder(context, id, dow, hour, minute, title, body)
            return
        }

        if (isPrePrayerReminder) {
            val id = intent.getIntExtra("id", 1100)
            val prayerLabel = intent.getStringExtra("prayerLabel") ?: "الصلاة"
            val prayerMinOfDay = intent.getIntExtra("prayerMinOfDay", -1)
            val preMinutes = intent.getIntExtra("preMinutes", 10)
            val title = intent.getStringExtra("title") ?: "اقترب وقت صلاة $prayerLabel 🕌"
            val body = intent.getStringExtra("body") ?: "متبقي $preMinutes دقائق على أذان $prayerLabel — توضأ واستعد للصلاة 🤍"
            ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
            if (prayerMinOfDay in 0..1439) {
                ReminderNotifier.schedulePrePrayerAlarm(context, id, prayerLabel, prayerMinOfDay, preMinutes)
            }
            return
        }

        if (isHourlyKhatmahReminder) {
            val saved = ReminderNotifier.getReservedKhatmahJuz(context) ?: return
            val round = saved.first
            val juz = saved.second
            ReminderNotifier.showNotification(
                context,
                ReminderNotifier.CHANNEL_PRAYER,
                ReminderNotifier.REQ_HOURLY_KHATMAH,
                "تذكير ورد الختمة الجماعية • الجزء $juz 📖",
                "حجزت الجزء $juz في الختمة رقم $round — عليك ورد لازم تقرأه اليوم عشان تكتمل الختمة مع الصحبة 🤍"
            )
            ReminderNotifier.scheduleHourlyKhatmahReminder(context, round, juz)
            return
        }

        if (isFastingSunWed) {
            val dow = intent.getIntExtra("fastingDayOfWeek", Calendar.SUNDAY)
            val id = intent.getIntExtra("id", ReminderNotifier.REQ_FASTING_SUN_NIGHT)
            val title = intent.getStringExtra("title")
                ?: if (dow == Calendar.WEDNESDAY) "بكرة الخميس صيام سنة 🌙" else "بكرة الإثنين صيام سنة 🌙"
            val body = intent.getStringExtra("body")
                ?: "لا تنسَ نية الصيام ووجبة السحور — «تُعرض الأعمال يوم الإثنين والخميس فأحب أن يُعرض عملي وأنا صائم» 🤍"
            ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
            // Re-arm immediately for next week so every Sunday & Wednesday night fires automatically
            ReminderNotifier.scheduleSingleFastingNightAlarm(context, id, dow, title, body)
            return
        }

        if (isAutoFajrWake) {
            val fajrMin = intent.getIntExtra("fajrMinutes", 4 * 60 + 45)
            val minutesBefore = intent.getIntExtra("minutesBefore", ReminderNotifier.AUTO_FAJR_WAKE_MINUTES_BEFORE)

            // Re-arm for tomorrow immediately so every single day triggers automatically
            ReminderNotifier.scheduleAutoFajrWakeAlarm(context, fajrMin, minutesBefore)

            // Skip only if user already explicitly marked awake/prayed today
            if (FajrWakeHelper.isAwakeToday(context)) return

            runCatching {
                val pm = context.getSystemService(PowerManager::class.java)
                @Suppress("DEPRECATION")
                val wl = pm?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "sohba:auto_fajr_wake_rx_wl"
                )
                wl?.acquire(15_000L)
            }

            WakeAlarmService.start(
                context = context,
                docId = "",
                senderName = "الصُحْبَة الصَّالِحَة",
                message = "باقي $minutesBefore دقايق على أذان الفجر — يلا اصحى وتوضأ 🤍"
            )
            return
        }

        if (isAdhanTime) {
            val reqId = intent.getIntExtra("id", 6000)
            val prayerLabel = intent.getStringExtra("prayerLabel") ?: "الصلاة"
            val prayerTimeText = intent.getStringExtra("prayerTimeText").orEmpty()
            val muadhinId = intent.getStringExtra("muadhinId") ?: "makkah"
            val muadhinName = intent.getStringExtra("muadhinName") ?: "أذان الحرم المكي"
            val adhanUrl = intent.getStringExtra("adhanUrl") ?: "https://cdn.aladhan.com/audio/adhans/a1.mp3"
            val fallbackUrl = intent.getStringExtra("fallbackUrl") ?: "https://cdn.aladhan.com/audio/adhans/a2.mp3"

            // Immediately re-arm tomorrow's Adhan alarm (+24h) so Adhan keeps firing even if the app isn't reopened
            if (reqId in 6000..6010) {
                val nextTrigger = System.currentTimeMillis() + 24L * 60L * 60_000L
                ReminderNotifier.scheduleExactAdhanAlarm(
                    context = context,
                    requestCode = reqId,
                    triggerAtMillis = nextTrigger,
                    prayerLabel = prayerLabel,
                    prayerTimeText = prayerTimeText,
                    muadhinName = muadhinName,
                    adhanUrl = adhanUrl,
                    fallbackUrl = fallbackUrl,
                    muadhinId = muadhinId
                )
            }

            // Wake screen right away before starting foreground service
            runCatching {
                val pm = context.getSystemService(PowerManager::class.java)
                @Suppress("DEPRECATION")
                val wl = pm?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                    "sohba:adhan_rx_wl"
                )
                wl?.acquire(10_000L)
            }

            AdhanPlayerService.start(
                context = context,
                prayerLabel = prayerLabel,
                prayerTimeText = prayerTimeText,
                muadhinName = muadhinName,
                adhanUrl = adhanUrl,
                fallbackUrl = fallbackUrl,
                muadhinId = muadhinId
            )
            return
        }

        if (isHalfHourDhikr) {
            val idx = intent.getIntExtra("dhikrIndex", 0)
            val phrases = ReminderNotifier.HALF_HOUR_SALAWAT_AND_ADHKAR
            val phrase = phrases[idx % phrases.size]
            ReminderNotifier.showNotification(
                context,
                ReminderNotifier.CHANNEL_PRAYER,
                ReminderNotifier.REQ_HALF_HOUR_DHIKR,
                "صلِّ على النبي ﷺ واذكر الله",
                phrase
            )
            // Chain the next 30-minute reminder automatically
            ReminderNotifier.scheduleHalfHourDhikr(context, (idx + 1) % phrases.size)
            return
        }

        val title = intent.getStringExtra("title") ?: "تذكير بالصلاة"
        val body = intent.getStringExtra("body") ?: "حان وقت الصلاة — حيَّ على الفلاح"
        val id = intent.getIntExtra("id", 1001)
        ReminderNotifier.showNotification(context, ReminderNotifier.CHANNEL_PRAYER, id, title, body)
    }
}
