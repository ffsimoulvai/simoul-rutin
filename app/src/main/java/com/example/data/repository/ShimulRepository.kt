package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.QuizCategory
import com.example.data.model.QuizResult
import com.example.data.model.RoutineCategory
import com.example.data.model.RoutineItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ShimulRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeRoutines(userId: String): Flow<List<RoutineItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/routines"
        emitAll(
            db.collection("users").document(uid).collection("routines")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoutineItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.timeSortKey() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addRoutine(
        title: String,
        hour: Int,
        minute: Int,
        category: RoutineCategory,
    ): Result<String> {
        val trimmedTitle = title.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines"
        return try {
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 100) {
                "কাজের নাম ১ থেকে ১০০ অক্ষরের মধ্যে হতে হবে"
            }
            require(hour in 0..23 && minute in 0..59) {
                "সঠিক সময় নির্বাচন করুন"
            }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("routines").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to trimmedTitle,
                "hour" to hour.toLong(),
                "minute" to minute.toLong(),
                "enabled" to true,
                "category" to category.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineEnabled(routineId: String, enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            require(routineId.isNotBlank()) { "Routine ID must not be blank" }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("routines").document(routineId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoutine(
        routineId: String,
        title: String,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        category: RoutineCategory,
    ): Result<Unit> {
        val trimmedTitle = title.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            require(routineId.isNotBlank()) { "Routine ID must not be blank" }
            require(trimmedTitle.isNotEmpty() && trimmedTitle.length <= 100) {
                "কাজের নাম ১ থেকে ১০০ অক্ষরের মধ্যে হতে হবে"
            }
            require(hour in 0..23 && minute in 0..59) {
                "সঠিক সময় নির্বাচন করুন"
            }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("routines").document(routineId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to trimmedTitle,
                    "hour" to hour.toLong(),
                    "minute" to minute.toLong(),
                    "enabled" to enabled,
                    "category" to category.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(routineId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/routines/$routineId"
        return try {
            require(routineId.isNotBlank()) { "Routine ID must not be blank" }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("routines").document(routineId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeQuizResults(userId: String): Flow<List<QuizResult>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/quiz_results"
        emitAll(
            db.collection("users").document(uid).collection("quiz_results")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizResult::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveQuizResult(
        category: QuizCategory,
        score: Int,
        totalQuestions: Int,
        bestStreak: Int,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quiz_results"
        return try {
            require(totalQuestions in 1..50) { "Total questions out of bounds" }
            require(score in 0..totalQuestions) { "Score out of bounds" }
            require(bestStreak in 0..totalQuestions) { "Streak out of bounds" }
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("quiz_results").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "category" to category.name,
                "score" to score.toLong(),
                "totalQuestions" to totalQuestions.toLong(),
                "bestStreak" to bestStreak.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
