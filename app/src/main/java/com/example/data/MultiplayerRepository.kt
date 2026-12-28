package com.example.data

import com.example.game.chkoba.ChkobaEngine
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.core.GameType
import com.example.game.ronda.RondaEngine
import com.example.game.ronda.RondaRulesConfig
import com.google.firebase.Firebase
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
import kotlin.random.Random

class MultiplayerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing multiplayer.")

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[Random.nextInt(alphabet.length)]) }
        }
    }

    fun observePublicWaitingRooms(): Flow<List<GameRoom>> =
        db.collection("rooms")
            .whereEqualTo("visibility", "PUBLIC")
            .whereEqualTo("status", "WAITING")
            .limit(30)
            .snapshots()
            .map { snap -> snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) handleFirestoreError(fsError ?: error, OperationType.LIST, "rooms")
                throw error
            }

    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        val uid = userId.ifBlank { return@flow }
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", uid)
                .limit(20)
                .snapshots()
                .map { snap -> snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, "rooms")
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val code = roomCode.trim().uppercase()
        if (code.isBlank()) return@flow
        emitAll(
            db.collection("rooms").document(code)
                .snapshots()
                .map { snap -> snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsError ?: error, OperationType.GET, "rooms/$code")
                    throw error
                }
        )
    }

    fun observeIncomingInvitations(userId: String): Flow<List<Invitation>> = flow {
        val uid = userId.ifBlank { return@flow }
        emitAll(
            db.collection("invitations")
                .whereEqualTo("recipientId", uid)
                .limit(25)
                .snapshots()
                .map { snap -> snap.toObjects(Invitation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fsError ?: error, OperationType.LIST, "invitations")
                    throw error
                }
        )
    }

    suspend fun createRoom(
        gameType: GameType,
        hostName: String,
        isPrivate: Boolean,
        targetScore: Int,
        rulesSummary: String,
        rulesConfig: Map<String, Any>
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val code = generateRoomCode()
            docPath = "rooms/$code"
            val roomPayload = mapOf(
                "roomCode" to code,
                "gameType" to gameType.name,
                "hostId" to uid,
                "hostName" to hostName.trim().take(40).ifBlank { "مضيف" },
                "memberUids" to listOf(uid),
                "visibility" to if (isPrivate) "PRIVATE" else "PUBLIC",
                "status" to "WAITING",
                "targetScore" to targetScore.coerceIn(1, 100).toLong(),
                "rulesSummary" to rulesSummary.take(240),
                "rulesConfig" to rulesConfig,
                "turnUserId" to uid,
                "hostScore" to 0L,
                "guestScore" to 0L,
                "moveNumber" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(roomPayload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(roomCode: String, guestName: String): Result<GameRoom> {
        val code = roomCode.trim().uppercase()
        if (code.length < 4) return Result.failure(IllegalArgumentException("أدخل رمز غرفة صالحاً (6 أحرف/أرقام)"))
        val docPath = "rooms/$code"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(code)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("لم يتم العثور على الغرفة $code"))
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("تعذر قراءة بيانات الغرفة"))

            if (uid in room.memberUids) {
                return Result.success(room)
            }
            if (room.status != "WAITING") {
                return Result.failure(IllegalStateException("هذه الغرفة بدأت بالفعل أو أُغلقت"))
            }

            val cleanGuest = guestName.trim().take(40).ifBlank { "ضيف" }
            val initialGameState: Map<String, Any> = when (GameType.fromString(room.gameType)) {
                GameType.RONDA -> {
                    val rules = RondaRulesConfig.fromMap(room.rulesConfig)
                    RondaEngine.startNewMatch(room.hostName, cleanGuest, rules).toMap()
                }
                GameType.CHKOBA -> {
                    val rules = ChkobaRulesConfig.fromMap(room.rulesConfig)
                    ChkobaEngine.startNewMatch(room.hostName, cleanGuest, rules).toMap()
                }
                GameType.RAMI -> mapOf("phase" to "PLAYING", "note" to "RAMI_ONLINE_READY")
            }

            docRef.update(
                mapOf(
                    "guestId" to uid,
                    "guestName" to cleanGuest,
                    "memberUids" to listOf(room.hostId, uid),
                    "status" to "PLAYING",
                    "gameStateMap" to initialGameState,
                    "turnUserId" to room.hostId,
                    "moveNumber" to 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updated = docRef.get().await().toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room.copy(guestId = uid, guestName = cleanGuest, status = "PLAYING")
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitOnlineMove(
        room: GameRoom,
        newStateMap: Map<String, Any>,
        nextTurnUserId: String,
        hostScore: Int,
        guestScore: Int,
        isFinished: Boolean,
        winnerUserId: String? = null
    ): Result<Unit> {
        val docPath = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "gameStateMap" to newStateMap,
                "turnUserId" to nextTurnUserId,
                "hostScore" to hostScore.coerceIn(0, 5000).toLong(),
                "guestScore" to guestScore.coerceIn(0, 5000).toLong(),
                "status" to if (isFinished) "FINISHED" else "PLAYING",
                "moveNumber" to (room.moveNumber + 1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (winnerUserId != null) updateMap["winnerUserId"] = winnerUserId
            db.collection("rooms").document(room.roomCode).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrForfeitRoom(room: GameRoom): Result<Unit> {
        val docPath = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            if (room.status == "WAITING" && room.hostId == uid) {
                db.collection("rooms").document(room.roomCode).update(
                    mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            } else if (room.status == "PLAYING") {
                val winner = if (uid == room.hostId) room.guestId else room.hostId
                val map = mutableMapOf<String, Any>(
                    "status" to "FINISHED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (winner != null) map["winnerUserId"] = winner
                db.collection("rooms").document(room.roomCode).update(map).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendDirectChallenge(
        senderName: String,
        recipientId: String,
        recipientName: String,
        gameType: GameType,
        rulesSummary: String,
        rulesConfig: Map<String, Any>,
        targetScore: Int
    ): Result<String> {
        return try {
            val uid = requireUserId()
            if (uid == recipientId) return Result.failure(IllegalArgumentException("لا يمكنك تحدي نفسك"))
            val codeResult = createRoom(
                gameType = gameType,
                hostName = senderName,
                isPrivate = true,
                targetScore = targetScore,
                rulesSummary = rulesSummary,
                rulesConfig = rulesConfig
            )
            val code = codeResult.getOrElse { return Result.failure(it) }
            val invMap = mapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().take(40).ifBlank { "منافس" },
                "recipientId" to recipientId,
                "recipientName" to recipientName.trim().take(40).ifBlank { "لاعب" },
                "roomId" to code,
                "roomCode" to code,
                "gameType" to gameType.name,
                "status" to "PENDING",
                "message" to "تحدي ${gameType.titleAr} مباشر!",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("invitations").document().set(invMap).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "invitations")
            Result.failure(e)
        }
    }

    suspend fun respondToInvitation(invitation: Invitation, accept: Boolean, responderName: String): Result<String?> {
        val docPath = "invitations/${invitation.id}"
        return try {
            requireUserId()
            db.collection("invitations").document(invitation.id).update(
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (accept) {
                val joined = joinRoomByCode(invitation.roomCode, responderName)
                Result.success(joined.getOrElse { return Result.failure(it) }.roomCode)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
