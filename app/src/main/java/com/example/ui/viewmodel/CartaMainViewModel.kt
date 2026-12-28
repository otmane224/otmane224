package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRoom
import com.example.data.Invitation
import com.example.data.LeaderboardEntry
import com.example.data.MatchRecord
import com.example.data.MultiplayerRepository
import com.example.data.PlayerProfile
import com.example.data.PlayerRepository
import com.example.data.UiState
import com.example.data.friendlyErrorMessage
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.core.Difficulty
import com.example.game.core.GameType
import com.example.game.rami.RamiRulesConfig
import com.example.game.ronda.RondaRulesConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CartaMainViewModel(
    private val playerRepo: PlayerRepository,
    private val multiplayerRepo: MultiplayerRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    // Configurable regional rule defaults persisted in session
    val rondaRules = MutableStateFlow(RondaRulesConfig())
    val chkobaRules = MutableStateFlow(ChkobaRulesConfig())
    val ramiRules = MutableStateFlow(RamiRulesConfig())
    val selectedDifficulty = MutableStateFlow(Difficulty.MEDIUM)

    init {
        viewModelScope.launch {
            playerRepo.ensurePlayerProfile().onFailure { err ->
                _toastMessage.value = friendlyErrorMessage(err)
            }
        }
    }

    val profileState: StateFlow<UiState<PlayerProfile?>> =
        playerRepo.observeProfile(currentUserId).asUiStateFlow("observeProfile")

    val matchHistoryState: StateFlow<UiState<List<MatchRecord>>> =
        playerRepo.observeMatchHistory(currentUserId).asUiStateFlow("observeMatchHistory")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        playerRepo.observeLeaderboard().asUiStateFlow("observeLeaderboard")

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> =
        multiplayerRepo.observePublicWaitingRooms().asUiStateFlow("observePublicRooms")

    val myRoomsState: StateFlow<UiState<List<GameRoom>>> =
        multiplayerRepo.observeMyRooms(currentUserId).asUiStateFlow("observeMyRooms")

    val invitationsState: StateFlow<UiState<List<Invitation>>> =
        multiplayerRepo.observeIncomingInvitations(currentUserId).asUiStateFlow("observeInvitations")

    private fun <T> Flow<T>.asUiStateFlow(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "$tag failed", root)
                emit(UiState.Error(friendlyErrorMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun currentDisplayName(): String =
        (profileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
            ?: "لاعب مغربي"

    fun clearMessage() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun updateProfile(displayName: String, city: String) {
        viewModelScope.launch {
            _busy.value = true
            playerRepo.updateProfileIdentity(displayName, city)
                .onSuccess { _toastMessage.value = "تم تحديث ملفك الشخصي بنجاح" }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            _busy.value = false
        }
    }

    fun recordAiMatch(
        gameType: GameType,
        difficulty: Difficulty,
        playerScore: Int,
        opponentScore: Int,
        result: String
    ) {
        viewModelScope.launch {
            val delta = when (result) {
                "WIN" -> difficulty.ratingDeltaWin
                "LOSS" -> difficulty.ratingDeltaLoss
                else -> 0
            }
            playerRepo.recordMatchResult(
                gameType = gameType,
                mode = "AI_${difficulty.name}",
                opponentName = "الذكي (${difficulty.labelAr})",
                playerScore = playerScore,
                opponentScore = opponentScore,
                result = result,
                ratingDelta = delta
            ).onFailure {
                _toastMessage.value = friendlyErrorMessage(it)
            }
        }
    }

    fun recordOnlineMatch(
        gameType: GameType,
        opponentName: String,
        playerScore: Int,
        opponentScore: Int,
        result: String,
        roomId: String
    ) {
        viewModelScope.launch {
            val delta = when (result) {
                "WIN" -> 28
                "LOSS" -> -14
                else -> 2
            }
            playerRepo.recordMatchResult(
                gameType = gameType,
                mode = "ONLINE",
                opponentName = opponentName,
                playerScore = playerScore,
                opponentScore = opponentScore,
                result = result,
                ratingDelta = delta,
                roomId = roomId
            )
        }
    }

    fun createRoom(gameType: GameType, isPrivate: Boolean, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val (target, summary, cfg) = rulesTripleFor(gameType)
            multiplayerRepo.createRoom(
                gameType = gameType,
                hostName = currentDisplayName(),
                isPrivate = isPrivate,
                targetScore = target,
                rulesSummary = summary,
                rulesConfig = cfg
            ).onSuccess { code ->
                _toastMessage.value = "تم إنشاء الغرفة: $code"
                onCreated(code)
            }.onFailure {
                _toastMessage.value = friendlyErrorMessage(it)
            }
            _busy.value = false
        }
    }

    fun joinRoomByCode(code: String, onJoined: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            multiplayerRepo.joinRoomByCode(code, currentDisplayName())
                .onSuccess { room ->
                    _toastMessage.value = "تم الانضمام للغرفة ${room.roomCode}"
                    onJoined(room.roomCode)
                }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            _busy.value = false
        }
    }

    fun challengePlayer(
        recipientId: String,
        recipientName: String,
        gameType: GameType,
        onRoomCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val (target, summary, cfg) = rulesTripleFor(gameType)
            multiplayerRepo.sendDirectChallenge(
                senderName = currentDisplayName(),
                recipientId = recipientId,
                recipientName = recipientName,
                gameType = gameType,
                rulesSummary = summary,
                rulesConfig = cfg,
                targetScore = target
            ).onSuccess { code ->
                _toastMessage.value = "تم إرسال تحدي إلى $recipientName"
                onRoomCreated(code)
            }.onFailure {
                _toastMessage.value = friendlyErrorMessage(it)
            }
            _busy.value = false
        }
    }

    fun respondInvitation(invitation: Invitation, accept: Boolean, onJoined: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            multiplayerRepo.respondToInvitation(invitation, accept, currentDisplayName())
                .onSuccess { code ->
                    if (accept && code != null) onJoined(code)
                    else _toastMessage.value = "تم رفض الدعوة"
                }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            _busy.value = false
        }
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = multiplayerRepo.observeRoom(roomCode)

    suspend fun submitOnlineMove(
        room: GameRoom,
        stateMap: Map<String, Any>,
        nextTurnUserId: String,
        hostScore: Int,
        guestScore: Int,
        isFinished: Boolean,
        winnerUserId: String? = null
    ): Result<Unit> = multiplayerRepo.submitOnlineMove(
        room, stateMap, nextTurnUserId, hostScore, guestScore, isFinished, winnerUserId
    )

    fun cancelOrForfeitRoom(room: GameRoom, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            multiplayerRepo.cancelOrForfeitRoom(room)
                .onSuccess { onDone() }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
        }
    }

    private fun rulesTripleFor(gameType: GameType): Triple<Int, String, Map<String, Any>> =
        when (gameType) {
            GameType.RONDA -> {
                val r = rondaRules.value
                Triple(r.targetScore, r.summaryArabic(), r.toMap())
            }
            GameType.CHKOBA -> {
                val r = chkobaRules.value
                Triple(r.targetScore, r.summaryArabic(), r.toMap())
            }
            GameType.RAMI -> {
                val r = ramiRules.value
                Triple(r.targetRounds, r.summaryArabic(), r.toMap())
            }
        }

    private companion object {
        const val TAG = "CartaMainVM"
    }
}
