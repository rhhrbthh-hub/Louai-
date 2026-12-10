package com.example.data.firebase

import com.example.data.model.Habit
import com.example.data.model.JournalEntry
import com.example.data.model.MoodType
import com.example.data.model.PillarCategory
import com.example.data.model.StudySession
import com.example.data.model.StudyTechnique
import com.example.data.model.TipUserState
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NamaaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول أولاً قبل الوصول للبيانات.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "تغير الحساب المسجل؛ تم إيقاف العملية." }
        }
        return uid
    }

    fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val today = todayIsoDate()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "مستخدم MHB" }.take(80)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyWaterCups" to 0L,
                    "waterGoalCups" to 8L,
                    "lastWaterDate" to today,
                    "totalFocusMinutes" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val batch = db.batch()
                batch.set(userRef, profilePayload)

                val starterHabits = listOf(
                    Triple("قراءة 15 دقيقة يومياً", PillarCategory.SELF_DEV, "تطوير المهارات والمعرفة"),
                    Triple("تنفس عميق وتأمل لـ 5 دقائق", PillarCategory.MENTAL, "تهدئة الذهن وتقليل التوتر"),
                    Triple("شرب 8 أكواب ماء ومشي 20 دقيقة", PillarCategory.PHYSICAL, "الحفاظ على النشاط البدني"),
                    Triple("جلسة مذاكرة مركّزة بتقنية بومودورو", PillarCategory.STUDY, "25 دقيقة بدون مشتتات")
                )
                starterHabits.forEach { (title, category, note) ->
                    val habitRef = userRef.collection("habits").document()
                    batch.set(
                        habitRef,
                        mapOf(
                            "title" to title,
                            "category" to category.name,
                            "targetNote" to note,
                            "streak" to 0L,
                            "lastCompletedDate" to "",
                            "archived" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val lastDate = snap.getString("lastWaterDate") ?: ""
                if (lastDate != today) {
                    userRef.update(
                        mapOf(
                            "dailyWaterCups" to 0L,
                            "lastWaterDate" to today,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeHabits(userId: String): Flow<List<Habit>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/habits"
        emitAll(
            db.collection("users").document(uid).collection("habits")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Habit::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { !it.archived }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/journalEntries"
        emitAll(
            db.collection("users").document(uid).collection("journalEntries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        JournalEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeStudySessions(userId: String): Flow<List<StudySession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/studySessions"
        emitAll(
            db.collection("users").document(uid).collection("studySessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTipStates(userId: String): Flow<List<TipUserState>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/tipStates"
        emitAll(
            db.collection("users").document(uid).collection("tipStates")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TipUserState::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateWaterCups(userId: String, cups: Int): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val clamped = cups.coerceIn(0, 20).toLong()
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyWaterCups" to clamped,
                    "lastWaterDate" to todayIsoDate(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addHabit(
        userId: String,
        title: String,
        category: PillarCategory,
        targetNote: String
    ): Result<Unit> {
        var path = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 100) {
                "يجب أن يكون عنوان العادة بين 1 و 100 حرف"
            }
            val cleanNote = targetNote.trim().take(120)
            val docRef = db.collection("users").document(uid).collection("habits").document()
            path = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "category" to category.name,
                "targetNote" to cleanNote,
                "streak" to 0L,
                "lastCompletedDate" to "",
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitToday(userId: String, habit: Habit): Result<Unit> {
        val path = "users/$userId/habits/${habit.id}"
        return try {
            val uid = requireUserId(userId)
            require(habit.id.isNotBlank()) { "معرّف العادة غير صالح" }
            val today = todayIsoDate()
            val alreadyDoneToday = habit.lastCompletedDate == today
            val newStreak = if (alreadyDoneToday) {
                (habit.streak - 1L).coerceAtLeast(0L)
            } else {
                (habit.streak + 1L).coerceAtMost(10000L)
            }
            val newDate = if (alreadyDoneToday) "" else today
            db.collection("users").document(uid)
                .collection("habits").document(habit.id)
                .update(
                    mapOf(
                        "streak" to newStreak,
                        "lastCompletedDate" to newDate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank())
            db.collection("users").document(uid)
                .collection("habits").document(habitId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addJournalEntry(
        userId: String,
        mood: MoodType,
        note: String,
        gratitude: String,
        sleepHours: Int
    ): Result<Unit> {
        var path = "users/$userId/journalEntries"
        return try {
            val uid = requireUserId(userId)
            val cleanNote = note.trim()
            require(cleanNote.isNotEmpty() && cleanNote.length <= 600) {
                "يرجى كتابة ملاحظة تتراوح بين 1 و 600 حرف"
            }
            val cleanGratitude = gratitude.trim().take(300)
            val clampedSleep = sleepHours.coerceIn(0, 24).toLong()
            val docRef = db.collection("users").document(uid).collection("journalEntries").document()
            path = docRef.path
            val payload = mapOf(
                "mood" to mood.name,
                "note" to cleanNote,
                "gratitude" to cleanGratitude,
                "sleepHours" to clampedSleep,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJournalEntry(userId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/journalEntries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank())
            db.collection("users").document(uid)
                .collection("journalEntries").document(entryId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStudySession(
        userId: String,
        subject: String,
        durationMinutes: Int,
        technique: StudyTechnique
    ): Result<Unit> {
        var path = "users/$userId/studySessions"
        return try {
            val uid = requireUserId(userId)
            val cleanSubject = subject.trim().ifBlank { "جلسة دراسة مركّزة" }.take(100)
            val clampedDuration = durationMinutes.coerceIn(1, 240).toLong()
            val userRef = db.collection("users").document(uid)
            val sessionRef = userRef.collection("studySessions").document()
            path = sessionRef.path

            val batch = db.batch()
            batch.set(
                sessionRef,
                mapOf(
                    "subject" to cleanSubject,
                    "durationMinutes" to clampedDuration,
                    "technique" to technique.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "totalFocusMinutes" to FieldValue.increment(clampedDuration),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudySession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/studySessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank())
            db.collection("users").document(uid)
                .collection("studySessions").document(sessionId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTipBookmark(
        userId: String,
        tipId: String,
        current: TipUserState?
    ): Result<Unit> {
        val path = "users/$userId/tipStates/$tipId"
        return try {
            val uid = requireUserId(userId)
            require(tipId.isNotBlank() && tipId.length <= 64)
            val docRef = db.collection("users").document(uid)
                .collection("tipStates").document(tipId)
            if (current == null) {
                docRef.set(
                    mapOf(
                        "tipId" to tipId,
                        "bookmarked" to true,
                        "completed" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "bookmarked" to !current.bookmarked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTipCompleted(
        userId: String,
        tipId: String,
        current: TipUserState?
    ): Result<Unit> {
        val path = "users/$userId/tipStates/$tipId"
        return try {
            val uid = requireUserId(userId)
            require(tipId.isNotBlank() && tipId.length <= 64)
            val docRef = db.collection("users").document(uid)
                .collection("tipStates").document(tipId)
            if (current == null) {
                docRef.set(
                    mapOf(
                        "tipId" to tipId,
                        "bookmarked" to false,
                        "completed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completed" to !current.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
