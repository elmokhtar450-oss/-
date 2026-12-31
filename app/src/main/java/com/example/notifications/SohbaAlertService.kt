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
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var pendingWakeupRetry: Runnable? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTimeout(startId: Int, fgsType: Int) {
        android.util.Log.w(TAG, "SohbaAlertService reached OS fgs timeout (type=$fgsType); stopping cleanly.")
        detachListeners()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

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
        val todayKey = com.example.data.cloud.CloudConstants.todayDateKey()

        fun alreadyNotified(key: String): Boolean = prefs.getBoolean(key, false)
        fun markNotified(key: String) {
            prefs.edit().putBoolean(key, true).apply()
        }

        fun handleReminderDocs(docs: List<DocumentSnapshot>) {
            val cutoffMs = System.currentTimeMillis() - 60L * 60_000L
            val curToday = com.example.data.cloud.CloudConstants.todayDateKey()
            for (doc in docs) {
                val rem = doc.toObject(CloudPrayerReminder::class.java, estimate) ?: continue
                val remId = rem.id.ifBlank { doc.id }
                val createdMs = rem.createdAt?.toDate()?.time
                    ?: if (rem.dateKey == curToday || doc.metadata.hasPendingWrites()) System.currentTimeMillis() else 0L
                val key = "rem_$remId"
                if (remId.isNotBlank() && rem.status == "pending" && createdMs >= cutoffMs && !alreadyNotified(key)) {
                    markNotified(key)
                    ReminderNotifier.showNotification(
                        context = this,
                        channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                        notificationId = 4100 + (remId.hashCode() and 0x7FFF),
                        title = "تذكير بصلاة ${rem.prayerLabel} • ${rem.senderName}",
                        body = rem.message.ifBlank { "قوم يلا صلِّ ${rem.prayerLabel} في الصحبة 🤍" }
                    )
                }
            }
        }

        fun handleWakeupPingDocs(docs: List<DocumentSnapshot>) {
            val cutoffMs = System.currentTimeMillis() - 90L * 60_000L
            val curToday = com.example.data.cloud.CloudConstants.todayDateKey()
            var hasWaitingForWindow = false
            for (doc in docs) {
                val ping = doc.toObject(CloudWakeupPing::class.java, estimate) ?: continue
                val pingId = ping.id.ifBlank { doc.id }
                val createdMs = ping.createdAt?.toDate()?.time
                    ?: if (ping.dateKey == curToday || doc.metadata.hasPendingWrites()) System.currentTimeMillis() else 0L
                val key = "wake_$pingId"
                if (pingId.isNotBlank() && ping.status == "pending" && createdMs >= cutoffMs && !alreadyNotified(key)) {
                    val awakeToday = FajrWakeHelper.isAwakeTodayForUid(this, uid)
                    val windowOpen = FajrWakeHelper.isFajrWakeWindowActiveNow(this)
                    if (!awakeToday && windowOpen) {
                        markNotified(key)
                        WakeAlarmService.start(
                            context = this,
                            docId = pingId,
                            senderName = ping.senderName,
                            message = ping.message.ifBlank { "يلا قوم اصحى لصلاة الفجر! ⏰" }
                        )
                    } else if (!awakeToday) {
                        hasWaitingForWindow = true
                        android.util.Log.d(
                            TAG,
                            "Deferring wakeup ping $pingId until Fajr window opens"
                        )
                    }
                }
            }
            pendingWakeupRetry?.let { mainHandler.removeCallbacks(it) }
            pendingWakeupRetry = null
            if (hasWaitingForWindow) {
                val retry = Runnable {
                    if (activeUid == uid) {
                        handleWakeupPingDocs(docs)
                    }
                }
                pendingWakeupRetry = retry
                mainHandler.postDelayed(retry, 60_000L)
            }
        }

        fun handleFajrWakeupDocs(docs: List<DocumentSnapshot>) {
            val cutoffMs = System.currentTimeMillis() - 30L * 60_000L
            val curToday = com.example.data.cloud.CloudConstants.todayDateKey()
            for (doc in docs) {
                val entry = doc.toObject(CloudFajrWakeup::class.java, estimate) ?: continue
                val entryId = entry.id.ifBlank { doc.id }
                val rawTime = entry.createdAt?.toDate()?.time
                val isFresh = if (rawTime != null) {
                    rawTime >= cutoffMs
                } else {
                    entry.dateKey == curToday || doc.metadata.hasPendingWrites()
                }
                val key = "fw_$entryId"
                if (
                    entryId.isNotBlank() &&
                    entry.userId != uid &&
                    entry.status == "waiting" &&
                    isFresh &&
                    !alreadyNotified(key)
                ) {
                    markNotified(key)
                    ReminderNotifier.showNotification(
                        context = this,
                        channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                        notificationId = 6600 + (entryId.hashCode() and 0x7FFF),
                        title = "${entry.displayName} عايز يصحى للفجر ⏰",
                        body = entry.message.ifBlank { "ادخل التطبيق واضغط «صحّيه» وقت الفجر لتنبيهه 🤍" }
                    )
                }
            }
        }

        fun handleAnnouncementDocs(docs: List<DocumentSnapshot>) {
            val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60_000L
            for (doc in docs) {
                val ann = doc.toObject(CloudAnnouncement::class.java, estimate) ?: continue
                val annId = ann.id.ifBlank { doc.id }
                val rawTime = ann.createdAt?.toDate()?.time
                val isFresh = if (rawTime != null) {
                    rawTime >= cutoffMs
                } else {
                    doc.metadata.hasPendingWrites()
                }
                val key = "ann_$annId"
                if (
                    annId.isNotBlank() &&
                    ann.activeAnnouncement &&
                    isFresh &&
                    !alreadyNotified(key)
                ) {
                    markNotified(key)
                    ReminderNotifier.showNotification(
                        context = this,
                        channelId = ReminderNotifier.CHANNEL_SOHBA_REMINDER,
                        notificationId = 7700 + (annId.hashCode() and 0x7FFF),
                        title = ann.title.ifBlank { "رسالة من إدارة الصحبة الصالحة" },
                        body = ann.body
                    )
                }
            }
        }

        // 1) Cross-device Prayer Reminders — composite query with automatic single-field fallback
        var remFallbackAttached = false
        registrations += db.collection("prayer_reminders")
            .whereEqualTo("receiverUid", uid)
            .whereEqualTo("status", "pending")
            .limit(100)
            .addSnapshotListener { qs, err ->
                if (err != null) {
                    android.util.Log.w(TAG, "prayer_reminders composite listener failed; switching to fallback", err)
                    if (!remFallbackAttached) {
                        remFallbackAttached = true
                        registrations += db.collection("prayer_reminders")
                            .whereEqualTo("receiverUid", uid)
                            .limit(150)
                            .addSnapshotListener { fallbackQs, fbErr ->
                                if (fbErr != null) {
                                    android.util.Log.w(TAG, "prayer_reminders fallback listener failed", fbErr)
                                    return@addSnapshotListener
                                }
                                if (fallbackQs != null) handleReminderDocs(fallbackQs.documents)
                            }
                    }
                    return@addSnapshotListener
                }
                if (qs != null) handleReminderDocs(qs.documents)
            }

        // 2) Urgent "صحّيه!" Wake-Up Alarms — composite query with automatic single-field fallback
        var wakeFallbackAttached = false
        registrations += db.collection("wakeup_pings")
            .whereEqualTo("receiverUid", uid)
            .whereEqualTo("status", "pending")
            .limit(100)
            .addSnapshotListener { qs, err ->
                if (err != null) {
                    android.util.Log.w(TAG, "wakeup_pings composite listener failed; switching to fallback", err)
                    if (!wakeFallbackAttached) {
                        wakeFallbackAttached = true
                        registrations += db.collection("wakeup_pings")
                            .whereEqualTo("receiverUid", uid)
                            .limit(150)
                            .addSnapshotListener { fallbackQs, fbErr ->
                                if (fbErr != null) {
                                    android.util.Log.w(TAG, "wakeup_pings fallback listener failed", fbErr)
                                    return@addSnapshotListener
                                }
                                if (fallbackQs != null) handleWakeupPingDocs(fallbackQs.documents)
                            }
                    }
                    return@addSnapshotListener
                }
                if (qs != null) handleWakeupPingDocs(qs.documents)
            }

        // 3) Global "مين عايز يصحى" Fajr wake-up requests ordered by newest first with fallback
        var fwFallbackAttached = false
        registrations += db.collection("fajr_wakeup")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { qs, err ->
                if (err != null) {
                    android.util.Log.w(TAG, "fajr_wakeup ordered listener failed; switching to fallback", err)
                    if (!fwFallbackAttached) {
                        fwFallbackAttached = true
                        registrations += db.collection("fajr_wakeup")
                            .limit(200)
                            .addSnapshotListener { fallbackQs, fbErr ->
                                if (fbErr != null) {
                                    android.util.Log.w(TAG, "fajr_wakeup fallback listener failed", fbErr)
                                    return@addSnapshotListener
                                }
                                if (fallbackQs != null) handleFajrWakeupDocs(fallbackQs.documents)
                            }
                    }
                    return@addSnapshotListener
                }
                if (qs != null) handleFajrWakeupDocs(qs.documents)
            }

        // 4) Admin Global Broadcast Messages (24h freshness cutoff) with fallback
        var annFallbackAttached = false
        registrations += db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { qs, err ->
                if (err != null) {
                    android.util.Log.w(TAG, "announcements ordered listener failed; switching to fallback", err)
                    if (!annFallbackAttached) {
                        annFallbackAttached = true
                        registrations += db.collection("announcements")
                            .limit(50)
                            .addSnapshotListener { fallbackQs, fbErr ->
                                if (fbErr != null) {
                                    android.util.Log.w(TAG, "announcements fallback listener failed", fbErr)
                                    return@addSnapshotListener
                                }
                                if (fallbackQs != null) handleAnnouncementDocs(fallbackQs.documents)
                            }
                    }
                    return@addSnapshotListener
                }
                if (qs != null) handleAnnouncementDocs(qs.documents)
            }
    }

    private fun detachListeners() {
        pendingWakeupRetry?.let { mainHandler.removeCallbacks(it) }
        pendingWakeupRetry = null
        registrations.forEach { runCatching { it.remove() } }
        registrations.clear()
        activeUid = null
    }

    override fun onDestroy() {
        detachListeners()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "SohbaAlertService"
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
