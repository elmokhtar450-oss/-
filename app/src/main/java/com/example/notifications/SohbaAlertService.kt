package com.example.notifications

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.cloud.CloudAnnouncement
import com.example.data.cloud.CloudFajrWakeup
import com.example.data.cloud.CloudPrayerReminder
import com.example.data.cloud.CloudWakeupPing
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

/**
 * Lightweight background sync ForegroundService that stays alive even when the app is closed,
 * minimized, or while the user is in another app (like TikTok), delivering real-time alerts for:
 *  - Incoming prayer reminders from Sohba friends
 *  - Urgent non-stop "صحّيه!" wake-up alarms (full-screen WakePromptActivity + WakeAlarmService)
 *  - Global "مين عايز يصحى" Fajr wake-up requests
 *  - Admin broadcast announcements ("الإرسال")
 */
class SohbaAlertService : Service() {

    private val registrations = mutableListOf<ListenerRegistration>()
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    private var activeUid: String? = null
    private var initialAnnouncementsSkipped = false
    private var initialWakeupsSkipped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            detachListeners()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        ReminderNotifier.ensureChannels(this)
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, ReminderNotifier.CHANNEL_BG_SYNC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("الصحبة الصالحة")
            .setContentText("متابعة الأذان والتذكيرات ونداء الفجر في الخلفية")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(openPending)
            .build()
        startForeground(NOTIFICATION_ID, notification)

        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            detachListeners()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (uid != activeUid || registrations.isEmpty()) {
            detachListeners()
            activeUid = uid
            attachListeners(uid)
        }

        return START_STICKY
    }

    private fun attachListeners(uid: String) {
        val dbId = getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(dbId)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        fun alreadyNotified(key: String): Boolean = prefs.getBoolean(key, false)
        fun markNotified(key: String) {
            prefs.edit().putBoolean(key, true).apply()
        }

        // 1) Cross-device Prayer Reminders — NOTIFICATION ONLY (high-importance heads-up, even when app closed!)
        registrations += db.collection("prayer_reminders")
            .whereEqualTo("receiverUid", uid)
            .whereEqualTo("status", "pending")
            .limit(100)
            .addSnapshotListener { qs, _ ->
                if (qs == null) return@addSnapshotListener
                val cutoffMs = System.currentTimeMillis() - 60L * 60_000L
                for (doc in qs.documents) {
                    val rem = doc.toObject(CloudPrayerReminder::class.java, estimate) ?: continue
                    val createdMs = rem.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    val key = "rem_${rem.id}"
                    if (rem.id.isNotBlank() && rem.status == "pending" && createdMs >= cutoffMs && !alreadyNotified(key)) {
                        markNotified(key)
                        ReminderNotifier.showNotification(
                            context = this,
                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                            notificationId = 4100 + (rem.id.hashCode() and 0x7FFF),
                            title = "تذكير بصلاة ${rem.prayerLabel} • ${rem.senderName}",
                            body = rem.message.ifBlank { "قوم يلا صلِّ ${rem.prayerLabel} في الصحبة 🤍" }
                        )
                    }
                }
            }

        // 2) Urgent "صحّيه!" Wake-Up Alarms — ONLY during Fajr window AND ONCE per Fajr!
        registrations += db.collection("wakeup_pings")
            .whereEqualTo("receiverUid", uid)
            .whereEqualTo("status", "pending")
            .limit(100)
            .addSnapshotListener { qs, _ ->
                if (qs == null) return@addSnapshotListener
                val cutoffMs = System.currentTimeMillis() - 60L * 60_000L
                for (doc in qs.documents) {
                    val ping = doc.toObject(CloudWakeupPing::class.java, estimate) ?: continue
                    val createdMs = ping.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                    val key = "wake_${ping.id}"
                    if (
                        ping.id.isNotBlank() &&
                        ping.status == "pending" &&
                        createdMs >= cutoffMs &&
                        !alreadyNotified(key) &&
                        !FajrWakeHelper.isAwakeToday(this) &&
                        FajrWakeHelper.isFajrWakeWindowActiveNow(this)
                    ) {
                        markNotified(key)
                        WakeAlarmService.start(
                            context = this,
                            docId = ping.id,
                            senderName = ping.senderName,
                            message = ping.message.ifBlank { "يلا قوم اصحى لصلاة الفجر! ⏰" }
                        )
                    }
                }
            }

        // 3) Global "مين عايز يصحى" Fajr wake-up requests broadcast (30-min freshness cutoff so offline devices never miss recent requests)
        registrations += db.collection("fajr_wakeup")
            .limit(80)
            .addSnapshotListener { qs, _ ->
                if (qs == null) return@addSnapshotListener
                val cutoffMs = System.currentTimeMillis() - 30L * 60_000L
                for (doc in qs.documents) {
                    val entry = doc.toObject(CloudFajrWakeup::class.java, estimate) ?: continue
                    val createdMs = entry.createdAt?.toDate()?.time ?: 0L
                    val key = "fw_${entry.id}"
                    if (
                        entry.id.isNotBlank() &&
                        entry.userId != uid &&
                        entry.status == "waiting" &&
                        createdMs >= cutoffMs &&
                        !alreadyNotified(key)
                    ) {
                        markNotified(key)
                        ReminderNotifier.showNotification(
                            context = this,
                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                            notificationId = 6600 + (entry.id.hashCode() and 0x7FFF),
                            title = "${entry.displayName} عايز يصحى للفجر ⏰",
                            body = entry.message.ifBlank { "ادخل التطبيق واضغط «صحّيه» وقت الفجر لتنبيهه 🤍" }
                        )
                    }
                }
            }

        // 4) Admin Global Broadcast Messages (24h freshness cutoff so users who reconnect still receive broadcasts!)
        registrations += db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { qs, _ ->
                if (qs == null) return@addSnapshotListener
                val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60_000L
                for (doc in qs.documents) {
                    val ann = doc.toObject(CloudAnnouncement::class.java, estimate) ?: continue
                    val createdMs = ann.createdAt?.toDate()?.time ?: 0L
                    val key = "ann_${ann.id}"
                    if (
                        ann.id.isNotBlank() &&
                        ann.activeAnnouncement &&
                        createdMs >= cutoffMs &&
                        !alreadyNotified(key)
                    ) {
                        markNotified(key)
                        ReminderNotifier.showNotification(
                            context = this,
                            channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                            notificationId = 7700 + (ann.id.hashCode() and 0x7FFF),
                            title = ann.title.ifBlank { "رسالة من إدارة الصحبة الصالحة" },
                            body = ann.body
                        )
                    }
                }
            }
    }

    private fun detachListeners() {
        registrations.forEach { runCatching { it.remove() } }
        registrations.clear()
        activeUid = null
    }

    override fun onDestroy() {
        detachListeners()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.notifications.ACTION_STOP_BG_ALERTS"
        const val NOTIFICATION_ID = 9401
        private const val PREFS_NAME = "sohba_notified_alerts"

        fun start(context: Context) {
            val intent = Intent(context, SohbaAlertService::class.java)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SohbaAlertService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
