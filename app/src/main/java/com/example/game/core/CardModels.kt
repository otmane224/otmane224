package com.example.game.core

import kotlin.random.Random

enum class GameType(
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val deckLabelAr: String,
    val playersLabelAr: String,
    val isPlayable: Boolean = true
) {
    RONDA(
        titleAr = "الروندا",
        titleEn = "RONDA",
        subtitleAr = "الملكة التقليدية للمقاهي المغربية — تسلسل، ميسة واستي",
        deckLabelAr = "40 ورقة إسبانية",
        playersLabelAr = "2 - 4 لاعبين"
    ),
    CHKOBA(
        titleAr = "الشكوبا",
        titleEn = "CHKOBA",
        subtitleAr = "سباق حيا (7 دهب)، برميلة، ديناري والكارطة",
        deckLabelAr = "40 ورقة إسبانية",
        playersLabelAr = "2 لاعبين"
    ),
    RAMI(
        titleAr = "الرامي",
        titleEn = "RAMI",
        subtitleAr = "تشكيلات وسلاسل احترافية مع النزول 51 والجوكر",
        deckLabelAr = "52 ورقة + جوكر",
        playersLabelAr = "2 لاعبين"
    );

    companion object {
        fun fromString(raw: String?): GameType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RONDA
    }
}

enum class Difficulty(
    val labelAr: String,
    val descriptionAr: String,
    val ratingDeltaWin: Int,
    val ratingDeltaLoss: Int
) {
    EASY("سهل", "مناسب للمبتدئين", 8, -4),
    MEDIUM("متوسط", "خصم متوازن وتكتيكي", 14, -7),
    HARD("صعب", "يعدّ الأوراق ويمنع الفخاخ", 22, -10);

    companion object {
        fun fromString(raw: String?): Difficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class SpanishSuit(val arabicName: String, val symbol: String) {
    COINS("دهب", "☀"),
    CUPS("جبان", "🏆"),
    SWORDS("سيوف", "⚔"),
    CLUBS("زرّوط", "♣");

    companion object {
        fun fromString(raw: String?): SpanishSuit =
            entries.firstOrNull { it.name == raw } ?: COINS
    }
}

enum class RamiSuit(val arabicName: String, val symbol: String, val isRed: Boolean) {
    HEARTS("كوب", "♥", true),
    DIAMONDS("كارّو", "♦", true),
    CLUBS("تريفل", "♣", false),
    SPADES("بيك", "♠", false),
    JOKER("جوكر", "★", true);

    companion object {
        fun fromString(raw: String?): RamiSuit =
            entries.firstOrNull { it.name == raw } ?: SPADES
    }
}

/**
 * Unified immutable card representation shared across all CARTA MAROC game engines.
 */
data class Card(
    val id: String,
    val suitName: String,
    val rank: Int,
    val isSpanish: Boolean = true,
    val isJoker: Boolean = false
) {
    val spanishSuit: SpanishSuit
        get() = SpanishSuit.fromString(suitName)

    val ramiSuit: RamiSuit
        get() = RamiSuit.fromString(suitName)

    val rankLabel: String
        get() = when {
            isJoker -> "J★"
            isSpanish -> when (rank) {
                10 -> "10"
                11 -> "11"
                12 -> "12"
                else -> rank.toString()
            }
            else -> when (rank) {
                1 -> "A"
                11 -> "J"
                12 -> "Q"
                13 -> "K"
                else -> rank.toString()
            }
        }

    val arabicRankName: String
        get() = when {
            isJoker -> "جوكر"
            isSpanish -> when (rank) {
                1 -> "الآس"
                10 -> "سوطا (10)"
                11 -> "كابايو (11)"
                12 -> "ري (12)"
                else -> "$rank"
            }
            else -> when (rank) {
                1 -> "آس"
                11 -> "فاليه"
                12 -> "دام"
                13 -> "روا"
                else -> "$rank"
            }
        }

    /** Chkoba numeric value: 1..7 keep face value, 10=8, 11=9, 12=10. */
    val chkobaValue: Int
        get() = when (rank) {
            10 -> 8
            11 -> 9
            12 -> 10
            else -> rank
        }

    /** Ronda ordered sequence index for ascending chain captures (1,2,3,4,5,6,7,10,11,12). */
    val rondaOrderIndex: Int
        get() = RONDA_RANKS.indexOf(rank)

    /** Rami deadwood/opening point value. */
    val ramiPointValue: Int
        get() = when {
            isJoker -> 25
            rank == 1 -> 11
            rank >= 10 -> 10
            else -> rank
        }

    fun shortDescription(): String = if (isJoker) {
        "جوكر"
    } else if (isSpanish) {
        "$arabicRankName ${spanishSuit.arabicName}"
    } else {
        "$rankLabel ${ramiSuit.symbol}"
    }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "suitName" to suitName,
        "rank" to rank.toLong(),
        "isSpanish" to isSpanish,
        "isJoker" to isJoker
    )

    companion object {
        val RONDA_RANKS: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7, 10, 11, 12)

        fun fromMap(map: Map<*, *>): Card {
            val suitName = map["suitName"] as? String ?: SpanishSuit.COINS.name
            val rank = (map["rank"] as? Number)?.toInt() ?: 1
            val isSpanish = map["isSpanish"] as? Boolean ?: true
            val isJoker = map["isJoker"] as? Boolean ?: false
            val id = map["id"] as? String ?: "${suitName}_$rank"
            return Card(
                id = id,
                suitName = suitName,
                rank = rank,
                isSpanish = isSpanish,
                isJoker = isJoker
            )
        }
    }
}

object DeckBuilder {
    fun buildSpanishDeck(seed: Long? = null): List<Card> {
        val cards = mutableListOf<Card>()
        for (suit in SpanishSuit.entries) {
            for (rank in Card.RONDA_RANKS) {
                cards.add(
                    Card(
                        id = "${suit.name}_$rank",
                        suitName = suit.name,
                        rank = rank,
                        isSpanish = true
                    )
                )
            }
        }
        return if (seed != null) cards.shuffled(Random(seed)) else cards.shuffled()
    }

    fun buildRamiDeck(jokersCount: Int = 2, seed: Long? = null): List<Card> {
        val cards = mutableListOf<Card>()
        val regularSuits = listOf(RamiSuit.HEARTS, RamiSuit.DIAMONDS, RamiSuit.CLUBS, RamiSuit.SPADES)
        for (suit in regularSuits) {
            for (rank in 1..13) {
                cards.add(
                    Card(
                        id = "${suit.name}_$rank",
                        suitName = suit.name,
                        rank = rank,
                        isSpanish = false
                    )
                )
            }
        }
        repeat(jokersCount.coerceIn(0, 4)) { idx ->
            cards.add(
                Card(
                    id = "JOKER_${idx + 1}",
                    suitName = RamiSuit.JOKER.name,
                    rank = 0,
                    isSpanish = false,
                    isJoker = true
                )
            )
        }
        return if (seed != null) cards.shuffled(Random(seed)) else cards.shuffled()
    }
}

data class ComingSoonGame(
    val titleAr: String,
    val subtitleAr: String,
    val deckInfoAr: String
)

/**
 * Extensible registry interface allowing future Moroccan card games (Hez2, Touti, Kems)
 * to plug in without refactoring the hub, matchmaking, or leaderboard infrastructure.
 */
object GameRegistry {
    val playableGames: List<GameType> = GameType.entries.filter { it.isPlayable }

    val roadmapGames: List<ComingSoonGame> = listOf(
        ComingSoonGame("هزّ 2", "سرعة وذكاء مع تبديل الألوان والمنع", "40 ورقة إسبانية"),
        ComingSoonGame("توتي", "تحدي الفرق والأحكام التقليدية", "40 ورقة إسبانية"),
        ComingSoonGame("كيمس", "إشارات سرية وتنسيق بين الشريكين", "52 ورقة")
    )
}
