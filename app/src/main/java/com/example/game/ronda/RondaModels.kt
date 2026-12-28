package com.example.game.ronda

import com.example.game.core.Card

/**
 * Independently configurable authentic Moroccan Ronda rule variants.
 * No invented rules — every regional house difference is exposed as a clear toggle.
 */
data class RondaRulesConfig(
    val targetScore: Int = 21,
    val rondaPoints: Int = 1,
    val tringaPoints: Int = 5,
    val allowMesaChainCapture: Boolean = true,
    val enableMissa: Boolean = true,
    val enableEsti: Boolean = true,
    val enableLastHandRemainder: Boolean = true,
    val enableTringaBonus: Boolean = true,
    val strictNoPairTableStart: Boolean = true
) {
    fun summaryArabic(): String {
        val parts = mutableListOf("$targetScore نقطة")
        if (allowMesaChainCapture) parts.add("تسلسل")
        if (enableMissa) parts.add("ميسة")
        if (enableEsti) parts.add("استي")
        if (enableTringaBonus) parts.add("ترينغا $tringaPoints")
        return parts.joinToString(" • ")
    }

    fun toMap(): Map<String, Any> = mapOf(
        "targetScore" to targetScore.toLong(),
        "rondaPoints" to rondaPoints.toLong(),
        "tringaPoints" to tringaPoints.toLong(),
        "allowMesaChainCapture" to allowMesaChainCapture,
        "enableMissa" to enableMissa,
        "enableEsti" to enableEsti,
        "enableLastHandRemainder" to enableLastHandRemainder,
        "enableTringaBonus" to enableTringaBonus,
        "strictNoPairTableStart" to strictNoPairTableStart
    )

    companion object {
        fun fromMap(map: Map<*, *>?): RondaRulesConfig {
            if (map == null) return RondaRulesConfig()
            return RondaRulesConfig(
                targetScore = ((map["targetScore"] as? Number)?.toInt() ?: 21).let { if (it == 41) 41 else 21 },
                rondaPoints = ((map["rondaPoints"] as? Number)?.toInt() ?: 1).coerceIn(1, 2),
                tringaPoints = ((map["tringaPoints"] as? Number)?.toInt() ?: 5).let { if (it == 4) 4 else 5 },
                allowMesaChainCapture = map["allowMesaChainCapture"] as? Boolean ?: true,
                enableMissa = map["enableMissa"] as? Boolean ?: true,
                enableEsti = map["enableEsti"] as? Boolean ?: true,
                enableLastHandRemainder = map["enableLastHandRemainder"] as? Boolean ?: true,
                enableTringaBonus = map["enableTringaBonus"] as? Boolean ?: true,
                strictNoPairTableStart = map["strictNoPairTableStart"] as? Boolean ?: true
            )
        }
    }
}

enum class RondaPhase {
    PLAYING,
    DEAL_OVER,
    MATCH_OVER;

    companion object {
        fun fromString(raw: String?): RondaPhase =
            entries.firstOrNull { it.name == raw } ?: PLAYING
    }
}

data class RondaEventBanner(
    val titleAr: String,
    val subtitleAr: String,
    val playerIndex: Int,
    val pointsDelta: Int = 0,
    val id: Long = System.nanoTime()
)

data class RondaPlayerState(
    val name: String,
    val hand: List<Card> = emptyList(),
    val capturedCount: Int = 0,
    val score: Int = 0,
    val rondaCount: Int = 0,
    val tringaCount: Int = 0,
    val missaCount: Int = 0,
    val estiCount: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "hand" to hand.map { it.toMap() },
        "capturedCount" to capturedCount.toLong(),
        "score" to score.toLong(),
        "rondaCount" to rondaCount.toLong(),
        "tringaCount" to tringaCount.toLong(),
        "missaCount" to missaCount.toLong(),
        "estiCount" to estiCount.toLong()
    )

    companion object {
        fun fromMap(map: Map<*, *>): RondaPlayerState {
            val rawHand = map["hand"] as? List<*> ?: emptyList<Any>()
            return RondaPlayerState(
                name = map["name"] as? String ?: "لاعب",
                hand = rawHand.mapNotNull { (it as? Map<*, *>)?.let { m -> Card.fromMap(m) } },
                capturedCount = (map["capturedCount"] as? Number)?.toInt() ?: 0,
                score = (map["score"] as? Number)?.toInt() ?: 0,
                rondaCount = (map["rondaCount"] as? Number)?.toInt() ?: 0,
                tringaCount = (map["tringaCount"] as? Number)?.toInt() ?: 0,
                missaCount = (map["missaCount"] as? Number)?.toInt() ?: 0,
                estiCount = (map["estiCount"] as? Number)?.toInt() ?: 0
            )
        }
    }
}

data class RondaState(
    val rules: RondaRulesConfig = RondaRulesConfig(),
    val players: List<RondaPlayerState>,
    val tableCards: List<Card> = emptyList(),
    val deck: List<Card> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val dealNumber: Int = 1,
    val lastPlayedCard: Card? = null,
    val lastPlayedByIndex: Int = -1,
    val lastCapturerIndex: Int = -1,
    val phase: RondaPhase = RondaPhase.PLAYING,
    val winnerIndex: Int? = null,
    val banner: RondaEventBanner? = null,
    val lastCapturedCards: List<Card> = emptyList()
) {
    fun toMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "rules" to rules.toMap(),
            "players" to players.map { it.toMap() },
            "tableCards" to tableCards.map { it.toMap() },
            "deck" to deck.map { it.toMap() },
            "currentPlayerIndex" to currentPlayerIndex.toLong(),
            "dealNumber" to dealNumber.toLong(),
            "lastPlayedByIndex" to lastPlayedByIndex.toLong(),
            "lastCapturerIndex" to lastCapturerIndex.toLong(),
            "phase" to phase.name
        )
        lastPlayedCard?.let { base["lastPlayedCard"] = it.toMap() }
        winnerIndex?.let { base["winnerIndex"] = it.toLong() }
        banner?.let {
            base["bannerTitle"] = it.titleAr
            base["bannerSub"] = it.subtitleAr
            base["bannerPlayer"] = it.playerIndex.toLong()
            base["bannerPts"] = it.pointsDelta.toLong()
        }
        return base
    }

    companion object {
        fun fromMap(map: Map<*, *>): RondaState {
            val rawPlayers = map["players"] as? List<*> ?: emptyList<Any>()
            val rawTable = map["tableCards"] as? List<*> ?: emptyList<Any>()
            val rawDeck = map["deck"] as? List<*> ?: emptyList<Any>()
            val bTitle = map["bannerTitle"] as? String
            val banner = if (!bTitle.isNullOrBlank()) {
                RondaEventBanner(
                    titleAr = bTitle,
                    subtitleAr = map["bannerSub"] as? String ?: "",
                    playerIndex = (map["bannerPlayer"] as? Number)?.toInt() ?: 0,
                    pointsDelta = (map["bannerPts"] as? Number)?.toInt() ?: 0
                )
            } else null
            return RondaState(
                rules = RondaRulesConfig.fromMap(map["rules"] as? Map<*, *>),
                players = rawPlayers.mapNotNull { (it as? Map<*, *>)?.let { m -> RondaPlayerState.fromMap(m) } },
                tableCards = rawTable.mapNotNull { (it as? Map<*, *>)?.let { m -> Card.fromMap(m) } },
                deck = rawDeck.mapNotNull { (it as? Map<*, *>)?.let { m -> Card.fromMap(m) } },
                currentPlayerIndex = (map["currentPlayerIndex"] as? Number)?.toInt() ?: 0,
                dealNumber = (map["dealNumber"] as? Number)?.toInt() ?: 1,
                lastPlayedCard = (map["lastPlayedCard"] as? Map<*, *>)?.let { Card.fromMap(it) },
                lastPlayedByIndex = (map["lastPlayedByIndex"] as? Number)?.toInt() ?: -1,
                lastCapturerIndex = (map["lastCapturerIndex"] as? Number)?.toInt() ?: -1,
                phase = RondaPhase.fromString(map["phase"] as? String),
                winnerIndex = (map["winnerIndex"] as? Number)?.toInt(),
                banner = banner
            )
        }
    }
}
