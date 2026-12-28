package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "لاعب",
    val photoUrl: String? = null,
    val preferredCity: String? = null,
    val rating: Long = 1000L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val totalMatches: Long = 0L,
    val rondaWins: Long = 0L,
    val chkobaWins: Long = 0L,
    val ramiWins: Long = 0L,
    val winStreak: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val winRatePercent: Int
        get() = if (totalMatches <= 0L) 0 else ((wins.toFloat() / totalMatches.toFloat()) * 100f).toInt()
}

@Keep
@IgnoreExtraProperties
data class PlayerPrivateAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecord(
    @DocumentId val id: String = "",
    val gameType: String = "RONDA",
    val mode: String = "AI_MEDIUM",
    val opponentName: String = "",
    val playerScore: Long = 0L,
    val opponentScore: Long = 0L,
    val result: String = "WIN",
    val ratingDelta: Long = 0L,
    val roomId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val gameType: String = "RONDA",
    val hostId: String = "",
    val hostName: String = "",
    val guestId: String? = null,
    val guestName: String? = null,
    val memberUids: List<String> = emptyList(),
    val visibility: String = "PUBLIC",
    val status: String = "WAITING",
    val targetScore: Long = 21L,
    val rulesSummary: String = "",
    val rulesConfig: Map<String, Any> = emptyMap(),
    val gameStateMap: Map<String, Any>? = null,
    val turnUserId: String = "",
    val winnerUserId: String? = null,
    val hostScore: Long = 0L,
    val guestScore: Long = 0L,
    val moveNumber: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Invitation(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val roomId: String = "",
    val roomCode: String = "",
    val gameType: String = "RONDA",
    val status: String = "PENDING",
    val message: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String? = null,
    val rating: Long = 1000L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val totalMatches: Long = 0L,
    val rondaWins: Long = 0L,
    val chkobaWins: Long = 0L,
    val ramiWins: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object MoroccanCities {
    val list = listOf(
        "الدار البيضاء", "الرباط", "مراكش", "فاس", "طنجة",
        "أكادير", "مكناس", "وجدة", "تطوان", "القنيطرة",
        "الصويرة", "شفشاون", "بني ملال", "العيون", "ورزازات"
    )
}
