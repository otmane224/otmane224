package com.example.data

import com.example.game.core.GameType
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

class PlayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    /** Ensures player profile, private account prefs, and initial leaderboard entry exist. */
    suspend fun ensurePlayerProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val uid = user.uid
        val path = "players/$uid"
        return try {
            val docRef = db.collection("players").document(uid)
            val snap = docRef.get().await()
            val safeName = (user.displayName?.trim().orEmpty()
                .ifBlank { "لاعب مغربي" }).take(40)
            if (!snap.exists()) {
                val profileMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "preferredCity" to "الدار البيضاء",
                    "rating" to 1000L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "totalMatches" to 0L,
                    "rondaWins" to 0L,
                    "chkobaWins" to 0L,
                    "ramiWins" to 0L,
                    "winStreak" to 0L,
                    "bestStreak" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(profileMap).await()
            }

            // Ensure owner-only private PII/prefs doc
            val privRef = docRef.collection("private").document("account")
            val privSnap = privRef.get().await()
            if (!privSnap.exists()) {
                val privMap = mapOf(
                    "userId" to uid,
                    "email" to user.email?.take(254),
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                privRef.set(privMap).await()
            }

            // Ensure public leaderboard entry exists
            val lbRef = db.collection("leaderboard").document(uid)
            val lbSnap = lbRef.get().await()
            if (!lbSnap.exists()) {
                val lbMap = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "city" to "الدار البيضاء",
                    "rating" to 1000L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "totalMatches" to 0L,
                    "rondaWins" to 0L,
                    "chkobaWins" to 0L,
                    "ramiWins" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                lbRef.set(lbMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = userId.ifBlank { return@flow }
        val path = "players/$uid"
        emitAll(
            db.collection("players").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchRecord>> = flow {
        val uid = userId.ifBlank { return@flow }
        val path = "players/$uid/matches"
        emitAll(
            db.collection("players").document(uid).collection("matches")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap -> snap.toObjects(MatchRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereGreaterThanOrEqualTo("rating", 0L)
            .orderBy("rating", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snap -> snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsError ?: error, OperationType.LIST, "leaderboard")
                throw error
            }

    suspend fun updateProfileIdentity(displayName: String, city: String): Result<Unit> {
        val cleanName = displayName.trim().take(40)
        val cleanCity = city.trim().take(60)
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("يجب أن يكون الاسم من حرفين على الأقل"))
        }
        var path = "players"
        return try {
            val uid = requireUserId()
            path = "players/$uid"
            db.collection("players").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "preferredCity" to cleanCity,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "city" to cleanCity,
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

    suspend fun recordMatchResult(
        gameType: GameType,
        mode: String,
        opponentName: String,
        playerScore: Int,
        opponentScore: Int,
        result: String,
        ratingDelta: Int,
        roomId: String? = null
    ): Result<Unit> {
        var path = "players"
        return try {
            val uid = requireUserId()
            val playerRef = db.collection("players").document(uid)
            path = playerRef.path
            val snap = playerRef.get().await()
            val current = snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("ملف اللاعب غير موجود"))

            val isWin = result == "WIN"
            val isLoss = result == "LOSS"
            val isDraw = result == "DRAW"
            val newRating = (current.rating + ratingDelta).coerceIn(100L, 9999L)
            val newWins = current.wins + if (isWin) 1L else 0L
            val newLosses = current.losses + if (isLoss) 1L else 0L
            val newDraws = current.draws + if (isDraw) 1L else 0L
            val newTotal = current.totalMatches + 1L
            val newStreak = if (isWin) current.winStreak + 1L else 0L
            val newBestStreak = maxOf(current.bestStreak, newStreak)
            val newRondaWins = current.rondaWins + if (isWin && gameType == GameType.RONDA) 1L else 0L
            val newChkobaWins = current.chkobaWins + if (isWin && gameType == GameType.CHKOBA) 1L else 0L
            val newRamiWins = current.ramiWins + if (isWin && gameType == GameType.RAMI) 1L else 0L

            playerRef.update(
                mapOf(
                    "rating" to newRating,
                    "wins" to newWins,
                    "losses" to newLosses,
                    "draws" to newDraws,
                    "totalMatches" to newTotal,
                    "rondaWins" to newRondaWins,
                    "chkobaWins" to newChkobaWins,
                    "ramiWins" to newRamiWins,
                    "winStreak" to newStreak,
                    "bestStreak" to newBestStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Save match history record
            val matchMap = mapOf(
                "gameType" to gameType.name,
                "mode" to mode,
                "opponentName" to opponentName.take(60).ifBlank { "خصم" },
                "playerScore" to playerScore.coerceIn(0, 5000).toLong(),
                "opponentScore" to opponentScore.coerceIn(0, 5000).toLong(),
                "result" to result,
                "ratingDelta" to ratingDelta.coerceIn(-100, 100).toLong(),
                "roomId" to roomId?.take(64),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            playerRef.collection("matches").document().set(matchMap).await()

            // Sync public leaderboard
            val lbMap = mapOf(
                "displayName" to current.displayName,
                "city" to (current.preferredCity ?: "الدار البيضاء"),
                "rating" to newRating,
                "wins" to newWins,
                "losses" to newLosses,
                "totalMatches" to newTotal,
                "rondaWins" to newRondaWins,
                "chkobaWins" to newChkobaWins,
                "ramiWins" to newRamiWins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("leaderboard").document(uid).update(lbMap).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
