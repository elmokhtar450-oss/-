package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudRepository(private val db: FirebaseFirestore) {

    companion object {
        @Volatile
        private var instance: CloudRepository? = null

        fun getInstance(context: Context): CloudRepository {
            return instance ?: synchronized(this) {
                instance ?: run {
                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(dbId)
                    CloudRepository(firestore).also { instance = it }
                }
            }
        }
    }

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    // --- User Profile (Private PII) & Public Sohba Directory ---

    fun observeUserProfile(uid: String): Flow<CloudUserProfile?> {
        val path = "users/$uid"
        return db.document(path).snapshots()
            .map { snap ->
                if (!snap.exists()) null else snap.toObject(CloudUserProfile::class.java, estimate)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeAllUserProfilesForAdmin(
        onSuccess: () -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ): Flow<List<CloudUserProfile>> {
        val path = "users"
        return db.collection(path)
            .limit(500)
            .snapshots()
            .map { qs ->
                onSuccess()
                qs.documents.mapNotNull { it.toObject(CloudUserProfile::class.java, estimate) }
                    .sortedByDescending { it.xp }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                onError(e)
                emit(emptyList())
            }
    }

    suspend fun fetchAllUserProfilesForAdmin(): Result<List<CloudUserProfile>> {
        val path = "users"
        return try {
            val qs = db.collection(path).limit(500).get().await()
            val list = qs.documents
                .mapNotNull { it.toObject(CloudUserProfile::class.java, estimate) }
                .sortedByDescending { it.xp }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeSohbaDirectory(): Flow<List<CloudSohbaMember>> {
        val path = "sohba_directory"
        return db.collection(path)
            .limit(200)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudSohbaMember::class.java, estimate) }
                    .sortedByDescending { it.xp }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun saveUserProfileAndDirectory(
        uid: String,
        displayName: String,
        fullPhone: String,
        email: String,
        country: String,
        governorate: String,
        useGps: Boolean,
        xp: Int,
        streakDays: Int,
        avatarIndex: Int,
        gender: String = "male",
        existingActiveAccount: Boolean = true,
        isNewProfile: Boolean = false
    ): Result<Unit> {
        val safeGender = if (gender == "female") "female" else "male"
        val cleanName = displayName.trim().take(80).ifEmpty { "عضو الصحبة" }
        val cleanPhone = fullPhone.trim().take(24)
        val prefix4 = CloudConstants.extractFirstFourDigits(cleanPhone)
        val cleanCountry = country.trim().take(60)
        val cleanGov = governorate.trim().take(60)
        // Strict privacy rule: female users' real name MUST NEVER appear in public sohba_directory!
        val publicDirectoryName = if (safeGender == "female") {
            if (prefix4.isNotEmpty()) prefix4 else "••••"
        } else {
            cleanName
        }

        return try {
            val batch = db.batch()
            val userRef = db.document("users/$uid")
            val userMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to cleanName,
                "fullPhone" to cleanPhone,
                "email" to email.trim().take(120),
                "country" to cleanCountry,
                "governorate" to cleanGov,
                "useGps" to useGps,
                "xp" to xp.coerceAtLeast(0),
                "streakDays" to streakDays.coerceAtLeast(0),
                "activeAccount" to existingActiveAccount,
                "profileCompleted" to true,
                "gender" to safeGender,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNewProfile) {
                userMap["createdAt"] = FieldValue.serverTimestamp()
            }
            batch.set(userRef, userMap, SetOptions.merge())

            val dirRef = db.document("sohba_directory/$uid")
            val dirMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to publicDirectoryName,
                "phonePrefix4" to prefix4,
                "country" to cleanCountry,
                "governorate" to cleanGov,
                "xp" to xp.coerceAtLeast(0),
                "streakDays" to streakDays.coerceAtLeast(0),
                "activeAccount" to existingActiveAccount,
                "avatarIndex" to avatarIndex.coerceIn(0, 20),
                "gender" to safeGender,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(dirRef, dirMap, SetOptions.merge())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid + sohba_directory/$uid")
            Result.failure(e)
        }
    }

    suspend fun syncPrayerStatusToDirectory(
        uid: String,
        prayerKey: String,
        prayed: Boolean,
        dateKey: String,
        xp: Int,
        streakDays: Int
    ): Result<Unit> {
        val field = when (prayerKey) {
            "fajr" -> "prayedFajr"
            "dhuhr" -> "prayedDhuhr"
            "asr" -> "prayedAsr"
            "maghrib" -> "prayedMaghrib"
            "isha" -> "prayedIsha"
            else -> return Result.failure(IllegalArgumentException("Unknown prayer: $prayerKey"))
        }
        val path = "sohba_directory/$uid"
        return try {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            val prevDate = snap.getString("lastPrayerDate").orEmpty()
            val updates = if (prevDate != dateKey) {
                mutableMapOf<String, Any>(
                    "prayedFajr" to false,
                    "prayedDhuhr" to false,
                    "prayedAsr" to false,
                    "prayedMaghrib" to false,
                    "prayedIsha" to false,
                    field to prayed,
                    "lastPrayerDate" to dateKey,
                    "xp" to xp.coerceAtLeast(0),
                    "streakDays" to streakDays.coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mutableMapOf<String, Any>(
                    field to prayed,
                    "lastPrayerDate" to dateKey,
                    "xp" to xp.coerceAtLeast(0),
                    "streakDays" to streakDays.coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserNameAndAvatar(
        uid: String,
        displayName: String,
        avatarIndex: Int,
        gender: String,
        fullPhone: String
    ): Result<Unit> {
        val cleanName = displayName.trim().take(80).ifEmpty { "عضو الصحبة" }
        val safeGender = if (gender == "female") "female" else "male"
        val prefix4 = CloudConstants.extractFirstFourDigits(fullPhone)
        val publicDirectoryName = if (safeGender == "female") {
            if (prefix4.isNotEmpty()) prefix4 else "••••"
        } else {
            cleanName
        }
        return try {
            val userRef = db.document("users/$uid")
            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Best-effort update to public directory (respecting female privacy rule)
            val dirRef = db.document("sohba_directory/$uid")
            val dirSnap = runCatching { dirRef.get().await() }.getOrNull()
            if (dirSnap?.exists() == true) {
                runCatching {
                    dirRef.update(
                        mapOf(
                            "displayName" to publicDirectoryName,
                            "avatarIndex" to avatarIndex.coerceIn(0, 20),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid + sohba_directory/$uid")
            Result.failure(e)
        }
    }

    suspend fun syncUserXpToCloud(
        uid: String,
        xp: Int,
        streakDays: Int
    ): Result<Unit> {
        val safeXp = xp.coerceAtLeast(0)
        val safeStreak = streakDays.coerceAtLeast(0)
        val payload = mapOf(
            "xp" to safeXp,
            "streakDays" to safeStreak,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            val batch = db.batch()
            batch.update(db.document("users/$uid"), payload)
            batch.update(db.document("sohba_directory/$uid"), payload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Fallback: if sohba_directory doc is missing (e.g. removed or delayed), still persist users/$uid XP
            try {
                db.document("users/$uid").update(payload).await()
                runCatching { db.document("sohba_directory/$uid").update(payload).await() }
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (inner: Throwable) {
                handleFirestoreError(e, OperationType.UPDATE, "users/$uid + sohba_directory/$uid")
                Result.failure(inner)
            }
        }
    }

    suspend fun fetchUserProfileOnce(uid: String): CloudUserProfile? {
        return runCatching {
            val snap = db.document("users/$uid").get().await()
            if (!snap.exists()) null else snap.toObject(CloudUserProfile::class.java, estimate)
        }.getOrNull()
    }

    suspend fun fetchTodayPrayedKeysForUser(uid: String, dateKey: String): List<String> {
        return runCatching {
            val snap = db.document("sohba_directory/$uid").get().await()
            if (!snap.exists()) return@runCatching emptyList()
            if (snap.getString("lastPrayerDate").orEmpty() != dateKey) {
                return@runCatching emptyList()
            }
            buildList {
                if (snap.getBoolean("prayedFajr") == true) add("fajr")
                if (snap.getBoolean("prayedDhuhr") == true) add("dhuhr")
                if (snap.getBoolean("prayedAsr") == true) add("asr")
                if (snap.getBoolean("prayedMaghrib") == true) add("maghrib")
                if (snap.getBoolean("prayedIsha") == true) add("isha")
            }
        }.getOrDefault(emptyList())
    }

    suspend fun adminSetAccountActive(targetUid: String, active: Boolean): Result<Unit> {
        return try {
            val dirRef = db.document("sohba_directory/$targetUid")
            val dirSnap = runCatching { dirRef.get().await() }.getOrNull()
            val batch = db.batch()
            batch.update(
                db.document("users/$targetUid"),
                mapOf("activeAccount" to active, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (!active) {
                if (dirSnap?.exists() == true) {
                    batch.update(dirRef, mapOf("activeAccount" to false, "updatedAt" to FieldValue.serverTimestamp()))
                }
            } else if (dirSnap?.exists() == true) {
                batch.update(dirRef, mapOf("activeAccount" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    /**
     * Permanently bans a user account (activeAccount = false on users/$uid so they cannot
     * re-enter even after signing in again with Google) AND removes them from the public
     * sohba_directory immediately. Only the admin can later restore them.
     */
    suspend fun adminBanAndRemoveFromDirectory(targetUid: String): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.update(
                db.document("users/$targetUid"),
                mapOf("activeAccount" to false, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.delete(db.document("sohba_directory/$targetUid"))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    /**
     * Restores a previously banned account and re-adds it safely to sohba_directory
     * while preserving strict female privacy (never publishing a female user's real name).
     */
    suspend fun adminRestoreAccount(profile: CloudUserProfile): Result<Unit> {
        val targetUid = profile.userId.ifBlank { profile.id }
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Missing userId"))
        val safeGender = if (profile.gender == "female") "female" else "male"
        val prefix4 = CloudConstants.extractFirstFourDigits(profile.fullPhone)
        val publicName = CloudConstants.publicLabelFor(safeGender, profile.displayName, profile.fullPhone)
        return try {
            val batch = db.batch()
            batch.update(
                db.document("users/$targetUid"),
                mapOf("activeAccount" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.document("sohba_directory/$targetUid"),
                mapOf(
                    "userId" to targetUid,
                    "displayName" to publicName,
                    "phonePrefix4" to prefix4,
                    "country" to profile.country.trim().take(60),
                    "governorate" to profile.governorate.trim().take(60),
                    "xp" to profile.xp.coerceAtLeast(0),
                    "streakDays" to profile.streakDays.coerceAtLeast(0),
                    "activeAccount" to true,
                    "gender" to safeGender,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes all registered accounts and their related directory, wake-up, and
     * reminder records from Firestore EXCEPT the admin account (matching adminUid or
     * CloudConstants.ADMIN_BOOTSTRAP_EMAIL). Chunks commits at 400 ops to respect batch limits.
     */
    suspend fun adminDeleteAllNonAdminUsers(adminUid: String, adminEmail: String): Result<Int> {
        return try {
            val bootstrapEmail = CloudConstants.ADMIN_BOOTSTRAP_EMAIL.lowercase()
            val normalizedAdminEmail = adminEmail.trim().lowercase()
            val protectedUids = mutableSetOf<String>()
            if (adminUid.isNotBlank()) protectedUids.add(adminUid)

            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            var deletedAccounts = 0

            val usersSnap = db.collection("users").get().await()
            for (doc in usersSnap.documents) {
                val docUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
                val docEmail = doc.getString("email").orEmpty().trim().lowercase()
                val isProtected = doc.id in protectedUids ||
                    docUid in protectedUids ||
                    docEmail == bootstrapEmail ||
                    (normalizedAdminEmail.isNotBlank() && docEmail == normalizedAdminEmail)
                if (isProtected) {
                    protectedUids.add(doc.id)
                    if (docUid.isNotBlank()) protectedUids.add(docUid)
                } else {
                    refsToDelete.add(doc.reference)
                    deletedAccounts++
                }
            }

            val dirSnap = db.collection("sohba_directory").get().await()
            for (doc in dirSnap.documents) {
                val docUid = doc.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
                if (doc.id !in protectedUids && docUid !in protectedUids) {
                    refsToDelete.add(doc.reference)
                }
            }

            val wakeSnap = db.collection("fajr_wakeup").get().await()
            for (doc in wakeSnap.documents) {
                val docUid = doc.getString("userId").orEmpty()
                if (docUid !in protectedUids) {
                    refsToDelete.add(doc.reference)
                }
            }

            val remSnap = db.collection("prayer_reminders").get().await()
            for (doc in remSnap.documents) {
                val s = doc.getString("senderUid").orEmpty()
                val r = doc.getString("receiverUid").orEmpty()
                if (s !in protectedUids || r !in protectedUids) {
                    refsToDelete.add(doc.reference)
                }
            }

            val pingSnap = db.collection("wakeup_pings").get().await()
            for (doc in pingSnap.documents) {
                val s = doc.getString("senderUid").orEmpty()
                val r = doc.getString("receiverUid").orEmpty()
                if (s !in protectedUids || r !in protectedUids) {
                    refsToDelete.add(doc.reference)
                }
            }

            val juzSnap = db.collection("khatmah_juz").get().await()
            for (doc in juzSnap.documents) {
                val ownerUid = doc.getString("ownerUid").orEmpty()
                if (ownerUid !in protectedUids) {
                    refsToDelete.add(doc.reference)
                }
            }

            for (chunk in refsToDelete.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(deletedAccounts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, "users/*")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateMemberXp(targetUid: String, newXp: Int): Result<Unit> {
        val safeXp = newXp.coerceAtLeast(0)
        val payload = mapOf("xp" to safeXp, "updatedAt" to FieldValue.serverTimestamp())
        return try {
            val dirRef = db.document("sohba_directory/$targetUid")
            val dirExists = runCatching { dirRef.get().await().exists() }.getOrDefault(false)
            val batch = db.batch()
            batch.update(db.document("users/$targetUid"), payload)
            if (dirExists) {
                batch.update(dirRef, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    // --- Live Global Admin Content ---

    fun observeAppConfig(): Flow<List<CloudAppConfig>> {
        val path = "app_config"
        return db.collection(path).snapshots()
            .map { qs -> qs.documents.mapNotNull { it.toObject(CloudAppConfig::class.java, estimate) } }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun fetchAppConfigOnce(): Result<List<CloudAppConfig>> {
        val path = "app_config"
        return try {
            val qs = try {
                db.collection(path).get(com.google.firebase.firestore.Source.SERVER).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                db.collection(path).get().await()
            }
            val list = qs.documents.mapNotNull { it.toObject(CloudAppConfig::class.java, estimate) }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(
        configKey: String,
        title: String,
        value: String,
        category: String,
        updatedBy: String
    ): Result<Unit> {
        val path = "app_config/$configKey"
        return try {
            db.document(path).set(
                mapOf(
                    "configKey" to configKey,
                    "title" to title.trim().take(120),
                    "value" to value.take(2000),
                    "category" to category.trim().take(40).ifEmpty { "texts" },
                    "updatedBy" to updatedBy.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeDailyTasks(): Flow<List<CloudDailyTask>> {
        val path = "daily_tasks"
        return db.collection(path).snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudDailyTask::class.java, estimate) }
                    .sortedBy { it.sortOrder }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun saveDailyTask(task: CloudDailyTask, updatedBy: String): Result<Unit> {
        val col = "daily_tasks"
        val docRef = if (task.id.isNotBlank()) db.document("$col/${task.id}") else db.collection(col).document()
        return try {
            docRef.set(
                mapOf(
                    "title" to task.title.trim().take(120),
                    "description" to task.description.trim().take(600),
                    "category" to task.category.trim().take(40).ifEmpty { "عام" },
                    "xpReward" to task.xpReward.coerceIn(0, 5000),
                    "targetCount" to task.targetCount.coerceIn(1, 10000),
                    "sortOrder" to task.sortOrder,
                    "activeTask" to task.activeTask,
                    "createdBy" to updatedBy.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTask(taskId: String): Result<Unit> {
        val path = "daily_tasks/$taskId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeDailyProgramPosts(): Flow<List<CloudDailyProgramPost>> {
        val path = "daily_program_posts"
        return db.collection(path).limit(500).snapshots()
            .map { qs ->
                qs.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(CloudDailyProgramPost::class.java, estimate) }.getOrNull()
                }.sortedBy { it.sortOrder }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun saveDailyProgramPost(post: CloudDailyProgramPost, updatedBy: String): Result<Unit> =
        saveDailyProgramPostWithId(post, updatedBy).map { Unit }

    suspend fun saveDailyProgramPostWithId(post: CloudDailyProgramPost, updatedBy: String): Result<String> {
        val col = "daily_program_posts"
        val docRef = if (post.id.isNotBlank()) db.document("$col/${post.id}") else db.collection(col).document()
        return try {
            val map = mutableMapOf<String, Any>(
                "sectionKey" to post.sectionKey.trim().take(40),
                "title" to post.title.trim().take(200),
                "body" to post.body.take(4000),
                "subtitle" to post.subtitle.take(300),
                "optionsJson" to post.optionsJson.take(2000),
                "correctOptionIndex" to post.correctOptionIndex.coerceIn(-1, 10),
                "answerText" to post.answerText.take(1000),
                "sortOrder" to post.sortOrder,
                "dateKey" to post.dateKey.ifBlank { CloudConstants.todayDateKey() },
                "createdBy" to updatedBy.take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (post.id.isBlank()) {
                map["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(map, SetOptions.merge()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyProgramPost(postId: String): Result<Unit> {
        val path = "daily_program_posts/$postId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAnnouncements(): Flow<List<CloudAnnouncement>> {
        val path = "announcements"
        return db.collection(path).orderBy("createdAt", Query.Direction.DESCENDING).limit(50).snapshots()
            .map { qs -> qs.documents.mapNotNull { it.toObject(CloudAnnouncement::class.java, estimate) } }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun saveAnnouncement(
        title: String,
        body: String,
        priority: String,
        updatedBy: String
    ): Result<Unit> {
        val docRef = db.collection("announcements").document()
        return try {
            docRef.set(
                mapOf(
                    "title" to title.trim().take(160),
                    "body" to body.trim().take(2000),
                    "priority" to if (priority in listOf("normal", "high", "urgent")) priority else "normal",
                    "activeAnnouncement" to true,
                    "createdBy" to updatedBy.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(annId: String): Result<Unit> {
        val path = "announcements/$annId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Cross-Device Prayer Reminders (Nudges) ---

    fun observeIncomingReminders(uid: String): Flow<List<CloudPrayerReminder>> {
        val path = "prayer_reminders"
        return db.collection(path)
            .whereEqualTo("receiverUid", uid)
            .limit(200)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudPrayerReminder::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeSentReminders(uid: String): Flow<List<CloudPrayerReminder>> {
        val path = "prayer_reminders"
        return db.collection(path)
            .whereEqualTo("senderUid", uid)
            .limit(100)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudPrayerReminder::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun sendPrayerReminder(
        senderUid: String,
        senderName: String,
        receiverUid: String,
        receiverName: String,
        prayerKey: String,
        prayerLabel: String,
        message: String
    ): Result<Unit> {
        val docRef = db.collection("prayer_reminders").document()
        return try {
            docRef.set(
                mapOf(
                    "senderUid" to senderUid,
                    "senderName" to senderName.trim().take(80).ifEmpty { "أخ في الله" },
                    "receiverUid" to receiverUid,
                    "receiverName" to receiverName.trim().take(80).ifEmpty { "عضو الصحبة" },
                    "prayerKey" to prayerKey,
                    "prayerLabel" to prayerLabel.trim().take(40),
                    "message" to message.trim().take(300).ifEmpty { "يلا قوم صلي $prayerLabel 🤍" },
                    "status" to "pending",
                    "dateKey" to CloudConstants.todayDateKey(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markReminderPrayed(reminderId: String): Result<Unit> {
        val path = "prayer_reminders/$reminderId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to "prayed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Shared 30-Juz Owner-Locked Auto-Rolling Group Khatmah ---

    fun observeKhatmahMeta(): Flow<CloudKhatmahMeta> {
        val path = "khatmah_meta/state"
        return db.document(path).snapshots()
            .map { snap ->
                snap.toObject(CloudKhatmahMeta::class.java, estimate)
                    ?: CloudKhatmahMeta(id = "state", roundNumber = 1, completedCount = 0)
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.GET, path)
                emit(CloudKhatmahMeta(id = "state", roundNumber = 1, completedCount = 0))
            }
    }

    fun observeKhatmahJuz(roundNumber: Int): Flow<Map<Int, CloudKhatmahJuz>> {
        val path = "khatmah_juz"
        return db.collection(path)
            .whereEqualTo("roundNumber", roundNumber)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudKhatmahJuz::class.java, estimate) }
                    .associateBy { it.juzNumber }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyMap())
            }
    }

    suspend fun reserveJuz(
        roundNumber: Int,
        juzNumber: Int,
        uid: String,
        displayName: String
    ): Result<Unit> {
        val docId = "r${roundNumber}_j${juzNumber}"
        val docRef = db.document("khatmah_juz/$docId")
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (snap.exists()) {
                    val status = snap.getString("status").orEmpty()
                    val owner = snap.getString("ownerUid").orEmpty()
                    if (status == "completed") throw IllegalStateException("ALREADY_COMPLETED")
                    if (owner != uid) throw IllegalStateException("ALREADY_RESERVED")
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "roundNumber" to roundNumber,
                            "juzNumber" to juzNumber,
                            "status" to "reserved",
                            "ownerUid" to uid,
                            "ownerName" to displayName.trim().take(80).ifEmpty { "عضو الصحبة" },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Completes an owner-reserved Juz and atomically rolls over to round + 1
     * as soon as the 30th Juz in the current round is completed!
     * Returns true if a brand-new Khatmah cycle was just started!
     */
    suspend fun completeJuzAndAutoRollover(
        roundNumber: Int,
        juzNumber: Int,
        uid: String
    ): Result<Boolean> {
        val juzRef = db.document("khatmah_juz/r${roundNumber}_j${juzNumber}")
        val metaRef = db.document("khatmah_meta/state")

        // Step 1: Mark only the owner-reserved Juz as permanently completed
        try {
            db.runTransaction { tx ->
                val juzSnap = tx.get(juzRef)
                if (!juzSnap.exists()) throw IllegalStateException("NOT_OWNER")
                val status = juzSnap.getString("status").orEmpty()
                val owner = juzSnap.getString("ownerUid").orEmpty()
                if (status == "completed") throw IllegalStateException("ALREADY_COMPLETED")
                if (owner != uid) throw IllegalStateException("NOT_OWNER")

                tx.update(
                    juzRef,
                    mapOf(
                        "status" to "completed",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, juzRef.path)
            return Result.failure(e)
        }

        // Step 2: Sync round completedCount & auto-rollover to round + 1 when all 30 Juz finish
        val didRollover = try {
            val roundDocs = db.collection("khatmah_juz")
                .whereEqualTo("roundNumber", roundNumber)
                .get()
                .await()
            val trueCompletedCount = roundDocs.documents
                .count { it.getString("status") == "completed" }
                .coerceIn(0, 30)

            val result = db.runTransaction { tx ->
                val metaSnap = tx.get(metaRef)
                val currentMetaRound = (metaSnap.get("roundNumber") as? Number)?.toInt() ?: 1
                val currentCompleted = (metaSnap.get("completedCount") as? Number)?.toInt() ?: 0

                if (!metaSnap.exists()) {
                    tx.set(
                        metaRef,
                        mapOf(
                            "roundNumber" to 1,
                            "completedCount" to trueCompletedCount.coerceIn(0, 30),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    if (trueCompletedCount >= 30) "NEEDS_ROLLOVER" else "DONE"
                } else if (currentMetaRound == roundNumber) {
                    if (trueCompletedCount >= 30 && currentCompleted >= 29) {
                        tx.update(
                            metaRef,
                            mapOf(
                                "roundNumber" to roundNumber + 1,
                                "completedCount" to 0,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        "ROLLED_OVER"
                    } else if (trueCompletedCount > currentCompleted) {
                        tx.update(
                            metaRef,
                            mapOf(
                                "roundNumber" to roundNumber,
                                "completedCount" to trueCompletedCount,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (trueCompletedCount >= 30) "NEEDS_ROLLOVER" else "DONE"
                    } else {
                        if (trueCompletedCount >= 30 && currentCompleted >= 29) "NEEDS_ROLLOVER" else "DONE"
                    }
                } else {
                    "DONE"
                }
            }.await()

            if (result == "ROLLED_OVER") {
                true
            } else if (result == "NEEDS_ROLLOVER") {
                db.runTransaction { tx ->
                    val metaSnap = tx.get(metaRef)
                    val curRound = (metaSnap.get("roundNumber") as? Number)?.toInt() ?: 1
                    val curCount = (metaSnap.get("completedCount") as? Number)?.toInt() ?: 0
                    if (curRound == roundNumber && curCount >= 29) {
                        tx.update(
                            metaRef,
                            mapOf(
                                "roundNumber" to roundNumber + 1,
                                "completedCount" to 0,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        true
                    } else false
                }.await()
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, metaRef.path)
            false
        }

        return Result.success(didRollover)
    }

    // --- Global Fajr Wake-up Call ---

    fun observeFajrWakeupEntries(): Flow<List<CloudFajrWakeup>> {
        val path = "fajr_wakeup"
        return db.collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudFajrWakeup::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun postFajrWakeup(
        uid: String,
        displayName: String,
        governorate: String,
        message: String,
        status: String
    ): Result<Unit> {
        val docRef = db.collection("fajr_wakeup").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().take(80),
                    "governorate" to governorate.trim().take(60),
                    "message" to message.trim().take(300),
                    "status" to if (status == "prayed") "prayed" else "waiting",
                    "dateKey" to CloudConstants.todayDateKey(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFajrWakeup(entryId: String): Result<Unit> {
        val path = "fajr_wakeup/$entryId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes all Fajr wake-up requests created by this user once they confirm they are awake
     * or have prayed Fajr today, so their request is immediately removed from "مين عايز يصحى".
     */
    suspend fun markMyFajrWakeupsAwake(uid: String, dateKey: String): Result<Unit> {
        val path = "fajr_wakeup"
        return try {
            val qs = db.collection(path)
                .whereEqualTo("userId", uid)
                .get()
                .await()
            for (doc in qs.documents) {
                runCatching { doc.reference.delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Cross-Device "Are you awake?" (مين صاحي؟) Pings & Replies ---

    fun observeIncomingWakeupPings(uid: String): Flow<List<CloudWakeupPing>> {
        val path = "wakeup_pings"
        return db.collection(path)
            .whereEqualTo("receiverUid", uid)
            .limit(80)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudWakeupPing::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeSentWakeupPings(uid: String): Flow<List<CloudWakeupPing>> {
        val path = "wakeup_pings"
        return db.collection(path)
            .whereEqualTo("senderUid", uid)
            .limit(80)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudWakeupPing::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeAllWakeupPingsForAdmin(): Flow<List<CloudWakeupPing>> {
        val path = "wakeup_pings"
        return db.collection(path)
            .limit(200)
            .snapshots()
            .map { qs ->
                qs.documents.mapNotNull { it.toObject(CloudWakeupPing::class.java, estimate) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun sendWakeupPing(
        senderUid: String,
        senderName: String,
        receiverUid: String,
        receiverName: String,
        message: String = "أنت صاحي ولا لأ عشان صلاة الفجر؟ 🤍"
    ): Result<Unit> {
        val docRef = db.collection("wakeup_pings").document()
        return try {
            docRef.set(
                mapOf(
                    "senderUid" to senderUid,
                    "senderName" to senderName.trim().take(80).ifEmpty { "عضو الصحبة" },
                    "receiverUid" to receiverUid,
                    "receiverName" to receiverName.trim().take(80).ifEmpty { "عضو الصحبة" },
                    "message" to message.trim().take(300),
                    "status" to "pending",
                    "dateKey" to CloudConstants.todayDateKey(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun replyWakeupPing(pingId: String, status: String): Result<Unit> {
        if (status !in listOf("awake", "prayed", "sleeping")) {
            return Result.failure(IllegalArgumentException("Invalid reply status"))
        }
        val path = "wakeup_pings/$pingId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Server-Enforced Immutable Quiz Attempts & Admin Per-User Quiz History ---

    fun sanitizeQuizKey(rawKey: String): String {
        val cleaned = rawKey.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        return cleaned.take(120).ifEmpty { "quiz_unknown" }
    }

    fun observeMyQuizAttempts(
        uid: String,
        onLoaded: () -> Unit = {}
    ): Flow<List<CloudQuizAttempt>> {
        val path = "quiz_attempts"
        return db.collection(path)
            .whereEqualTo("userId", uid)
            .limit(200)
            .snapshots()
            .map { qs ->
                onLoaded()
                qs.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(CloudQuizAttempt::class.java, estimate) }.getOrNull()
                }.sortedByDescending { it.completedAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeAllQuizAttemptsForAdmin(
        onSuccess: () -> Unit = {},
        onError: ((Throwable) -> Unit)? = null
    ): Flow<List<CloudQuizAttempt>> {
        val path = "quiz_attempts"
        return db.collection(path)
            .limit(500)
            .snapshots()
            .map { qs ->
                onSuccess()
                qs.documents.mapNotNull { doc ->
                    runCatching { doc.toObject(CloudQuizAttempt::class.java, estimate) }.getOrNull()
                }.sortedByDescending { it.completedAt?.seconds ?: 0L }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError(e, OperationType.LIST, path)
                onError?.invoke(e)
                emit(emptyList())
            }
    }

    suspend fun fetchAllQuizAttemptsForAdmin(): Result<List<CloudQuizAttempt>> {
        val path = "quiz_attempts"
        return try {
            val qs = db.collection(path).limit(500).get().await()
            val list = qs.documents.mapNotNull { doc ->
                runCatching { doc.toObject(CloudQuizAttempt::class.java, estimate) }.getOrNull()
            }.sortedByDescending { it.completedAt?.seconds ?: 0L }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun submitQuizAttempt(
        userId: String,
        userDisplayName: String,
        quizKey: String,
        quizTitle: String,
        categoryLabel: String,
        score: Int,
        total: Int,
        earnedXp: Int,
        isGlobalQuiz: Boolean
    ): Result<Boolean> {
        val safeKey = sanitizeQuizKey(quizKey)
        val docId = "${userId}_$safeKey"
        val docRef = db.document("quiz_attempts/$docId")
        val safeTotal = total.coerceAtLeast(1)
        val safeScore = score.coerceIn(0, safeTotal)
        val safeXp = earnedXp.coerceIn(0, 5000)
        return try {
            val created = db.runTransaction { tx ->
                val existing = tx.get(docRef)
                if (existing.exists()) {
                    false
                } else {
                    tx.set(
                        docRef,
                        mapOf(
                            "userId" to userId,
                            "userDisplayName" to userDisplayName.trim().take(80).ifEmpty { "عضو الصحبة" },
                            "quizKey" to safeKey,
                            "quizTitle" to quizTitle.trim().take(200).ifEmpty { "مسابقة" },
                            "categoryLabel" to categoryLabel.trim().take(80),
                            "score" to safeScore,
                            "total" to safeTotal,
                            "earnedXp" to safeXp,
                            "isGlobalQuiz" to isGlobalQuiz,
                            "completedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeIsAdminDoc(uid: String): Flow<Boolean> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(false)
        return db.document("admins/$uid").snapshots()
            .map { it.exists() }
            .catch { emit(false) }
    }

    fun observeAdminUids(): Flow<Set<String>> {
        return db.collection("admins").snapshots()
            .map { qs -> qs.documents.map { it.id }.toSet() }
            .catch { emit(emptySet()) }
    }

    suspend fun adminGrantGlobalAdmin(
        targetUid: String,
        targetEmail: String,
        grantedByUid: String
    ): Result<Unit> {
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Missing userId"))
        val path = "admins/$targetUid"
        return try {
            db.document(path).set(
                mapOf(
                    "role" to "global_admin",
                    "email" to targetEmail.trim().take(120),
                    "grantedBy" to grantedByUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRevokeGlobalAdmin(targetUid: String): Result<Unit> {
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Missing userId"))
        val path = "admins/$targetUid"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
