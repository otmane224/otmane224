package com.example.game.rami

import com.example.game.core.Card

data class RamiRulesConfig(
    val openingThreshold: Int = 51,
    val jokersCount: Int = 2,
    val targetRounds: Int = 3
) {
    fun summaryArabic(): String {
        val openText = if (openingThreshold == 0) "نزول حر" else "نزول $openingThreshold"
        val jokerText = if (jokersCount > 0) "$jokersCount جوكر" else "بدون جوكر"
        return "$openText • $jokerText • $targetRounds جولات"
    }

    fun toMap(): Map<String, Any> = mapOf(
        "openingThreshold" to openingThreshold.toLong(),
        "jokersCount" to jokersCount.toLong(),
        "targetRounds" to targetRounds.toLong()
    )

    companion object {
        fun fromMap(map: Map<*, *>?): RamiRulesConfig {
            if (map == null) return RamiRulesConfig()
            return RamiRulesConfig(
                openingThreshold = ((map["openingThreshold"] as? Number)?.toInt() ?: 51).let { if (it in listOf(0, 41, 51)) it else 51 },
                jokersCount = ((map["jokersCount"] as? Number)?.toInt() ?: 2).let { if (it == 0) 0 else 2 },
                targetRounds = ((map["targetRounds"] as? Number)?.toInt() ?: 3).let { if (it in listOf(1, 3, 5)) it else 3 }
            )
        }
    }
}

enum class RamiTurnStep {
    DRAW,
    MELD_OR_DISCARD
}

enum class RamiPhase {
    PLAYING,
    ROUND_OVER,
    MATCH_OVER
}

data class RamiMeld(
    val id: String,
    val ownerIndex: Int,
    val cards: List<Card>,
    val isRun: Boolean
)

data class RamiPlayerState(
    val name: String,
    val hand: List<Card> = emptyList(),
    val hasOpened: Boolean = false,
    val totalPenaltyPoints: Int = 0,
    val roundsWon: Int = 0
)

data class RamiState(
    val rules: RamiRulesConfig = RamiRulesConfig(),
    val players: List<RamiPlayerState>,
    val deck: List<Card> = emptyList(),
    val discardPile: List<Card> = emptyList(),
    val tableMelds: List<RamiMeld> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val turnStep: RamiTurnStep = RamiTurnStep.DRAW,
    val roundNumber: Int = 1,
    val phase: RamiPhase = RamiPhase.PLAYING,
    val winnerIndex: Int? = null,
    val bannerTitleAr: String? = null,
    val bannerSubAr: String? = null
)
