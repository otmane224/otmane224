package com.example.game.chkoba

import com.example.game.core.Card

enum class ChkobaCaptureMode(val labelAr: String, val descAr: String) {
    MATCH_CARD_VALUE("مطابقة قيمة الورقة", "تلقط ورقة مماثلة أو مجموعاً يساوي ورقتك"),
    SUM_TO_15("مجموع 15 (إسكوبا)", "مجموع ورقتك + أوراق الطاولة = 15");

    companion object {
        fun fromString(raw: String?): ChkobaCaptureMode =
            entries.firstOrNull { it.name == raw } ?: MATCH_CARD_VALUE
    }
}

data class ChkobaRulesConfig(
    val targetScore: Int = 11,
    val captureMode: ChkobaCaptureMode = ChkobaCaptureMode.MATCH_CARD_VALUE,
    val enableSevenOfCoins: Boolean = true,
    val enableBermila: Boolean = true,
    val enableDinari: Boolean = true,
    val enableCarta: Boolean = true,
    val enableChkobaSweep: Boolean = true,
    val allowLastCardChkoba: Boolean = false
) {
    fun summaryArabic(): String {
        val parts = mutableListOf("$targetScore نقطة", captureMode.labelAr)
        if (enableSevenOfCoins) parts.add("حيا")
        if (enableBermila) parts.add("برميلة")
        return parts.joinToString(" • ")
    }

    fun toMap(): Map<String, Any> = mapOf(
        "targetScore" to targetScore.toLong(),
        "captureMode" to captureMode.name,
        "enableSevenOfCoins" to enableSevenOfCoins,
        "enableBermila" to enableBermila,
        "enableDinari" to enableDinari,
        "enableCarta" to enableCarta,
        "enableChkobaSweep" to enableChkobaSweep,
        "allowLastCardChkoba" to allowLastCardChkoba
    )

    companion object {
        fun fromMap(map: Map<*, *>?): ChkobaRulesConfig {
            if (map == null) return ChkobaRulesConfig()
            return ChkobaRulesConfig(
                targetScore = ((map["targetScore"] as? Number)?.toInt() ?: 11).let { if (it in listOf(11, 16, 21)) it else 11 },
                captureMode = ChkobaCaptureMode.fromString(map["captureMode"] as? String),
                enableSevenOfCoins = map["enableSevenOfCoins"] as? Boolean ?: true,
                enableBermila = map["enableBermila"] as? Boolean ?: true,
                enableDinari = map["enableDinari"] as? Boolean ?: true,
                enableCarta = map["enableCarta"] as? Boolean ?: true,
                enableChkobaSweep = map["enableChkobaSweep"] as? Boolean ?: true,
                allowLastCardChkoba = map["allowLastCardChkoba"] as? Boolean ?: false
            )
        }
    }
}

enum class ChkobaPhase {
    PLAYING,
    DEAL_OVER,
    MATCH_OVER;

    companion object {
        fun fromString(raw: String?): ChkobaPhase =
            entries.firstOrNull { it.name == raw } ?: PLAYING
    }
}

data class ChkobaDealBreakdown(
    val p0Carta: Int = 0,
    val p1Carta: Int = 0,
    val p0Dinari: Int = 0,
    val p1Dinari: Int = 0,
    val p0Sevens: Int = 0,
    val p1Sevens: Int = 0,
    val p0HasHaya: Boolean = false,
    val p1HasHaya: Boolean = false,
    val p0Chkobas: Int = 0,
    val p1Chkobas: Int = 0,
    val summaryLinesAr: List<String> = emptyList()
)

data class ChkobaPlayerState(
    val name: String,
    val hand: List<Card> = emptyList(),
    val capturedCards: List<Card> = emptyList(),
    val score: Int = 0,
    val chkobaCount: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "hand" to hand.map { it.toMap() },
        "capturedCards" to capturedCards.map { it.toMap() },
        "score" to score.toLong(),
        "chkobaCount" to chkobaCount.toLong()
    )

    companion object {
        fun fromMap(map: Map<*, *>): ChkobaPlayerState {
            val h = (map["hand"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<*, *>)?.let(Card::fromMap) }
            val c = (map["capturedCards"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<*, *>)?.let(Card::fromMap) }
            return ChkobaPlayerState(
                name = map["name"] as? String ?: "لاعب",
                hand = h,
                capturedCards = c,
                score = (map["score"] as? Number)?.toInt() ?: 0,
                chkobaCount = (map["chkobaCount"] as? Number)?.toInt() ?: 0
            )
        }
    }
}

data class ChkobaState(
    val rules: ChkobaRulesConfig = ChkobaRulesConfig(),
    val players: List<ChkobaPlayerState>,
    val tableCards: List<Card> = emptyList(),
    val deck: List<Card> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val dealNumber: Int = 1,
    val lastCapturerIndex: Int = -1,
    val phase: ChkobaPhase = ChkobaPhase.PLAYING,
    val winnerIndex: Int? = null,
    val bannerTitleAr: String? = null,
    val bannerSubAr: String? = null,
    val lastBreakdown: ChkobaDealBreakdown? = null
) {
    fun toMap(): Map<String, Any> {
        val m = mutableMapOf<String, Any>(
            "rules" to rules.toMap(),
            "players" to players.map { it.toMap() },
            "tableCards" to tableCards.map { it.toMap() },
            "deck" to deck.map { it.toMap() },
            "currentPlayerIndex" to currentPlayerIndex.toLong(),
            "dealNumber" to dealNumber.toLong(),
            "lastCapturerIndex" to lastCapturerIndex.toLong(),
            "phase" to phase.name
        )
        winnerIndex?.let { m["winnerIndex"] = it.toLong() }
        bannerTitleAr?.let { m["bannerTitleAr"] = it }
        bannerSubAr?.let { m["bannerSubAr"] = it }
        return m
    }

    companion object {
        fun fromMap(map: Map<*, *>): ChkobaState {
            val ps = (map["players"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<*, *>)?.let(ChkobaPlayerState::fromMap) }
            val tc = (map["tableCards"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<*, *>)?.let(Card::fromMap) }
            val dk = (map["deck"] as? List<*> ?: emptyList<Any>()).mapNotNull { (it as? Map<*, *>)?.let(Card::fromMap) }
            return ChkobaState(
                rules = ChkobaRulesConfig.fromMap(map["rules"] as? Map<*, *>),
                players = ps,
                tableCards = tc,
                deck = dk,
                currentPlayerIndex = (map["currentPlayerIndex"] as? Number)?.toInt() ?: 0,
                dealNumber = (map["dealNumber"] as? Number)?.toInt() ?: 1,
                lastCapturerIndex = (map["lastCapturerIndex"] as? Number)?.toInt() ?: -1,
                phase = ChkobaPhase.fromString(map["phase"] as? String),
                winnerIndex = (map["winnerIndex"] as? Number)?.toInt(),
                bannerTitleAr = map["bannerTitleAr"] as? String,
                bannerSubAr = map["bannerSubAr"] as? String
            )
        }
    }
}
