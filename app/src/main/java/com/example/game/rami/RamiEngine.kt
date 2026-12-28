package com.example.game.rami

import com.example.game.core.Card
import com.example.game.core.DeckBuilder
import com.example.game.core.Difficulty
import java.util.UUID

/**
 * Pure deterministic engine for Moroccan Rami (52 cards + optional 2 Jokers).
 * Supports valid Set (Carré/Brelan) & Run (Suite) validation, opening threshold (51/41/0),
 * extending existing table melds, and deadwood scoring.
 */
object RamiEngine {

    fun startNewMatch(
        player0Name: String,
        player1Name: String,
        rules: RamiRulesConfig = RamiRulesConfig(),
        seed: Long? = null
    ): RamiState = startRound(
        players = listOf(RamiPlayerState(player0Name), RamiPlayerState(player1Name)),
        rules = rules,
        roundNumber = 1,
        startingPlayer = 0,
        seed = seed
    )

    fun startNextRound(state: RamiState, seed: Long? = null): RamiState {
        if (state.phase == RamiPhase.MATCH_OVER) return state
        val reset = state.players.map { it.copy(hand = emptyList(), hasOpened = false) }
        return startRound(reset, state.rules, state.roundNumber + 1, state.roundNumber % 2, seed)
    }

    private fun startRound(
        players: List<RamiPlayerState>,
        rules: RamiRulesConfig,
        roundNumber: Int,
        startingPlayer: Int,
        seed: Long?
    ): RamiState {
        val deck = DeckBuilder.buildRamiDeck(rules.jokersCount, seed).toMutableList()
        val h0 = mutableListOf<Card>()
        val h1 = mutableListOf<Card>()
        repeat(13) {
            h0.add(deck.removeAt(0))
            h1.add(deck.removeAt(0))
        }
        // Starter gets 14th card and starts directly at MELD_OR_DISCARD
        if (startingPlayer == 0) h0.add(deck.removeAt(0)) else h1.add(deck.removeAt(0))
        val firstDiscard = deck.removeAt(0)

        return RamiState(
            rules = rules,
            players = listOf(
                players[0].copy(hand = sortHand(h0)),
                players[1].copy(hand = sortHand(h1))
            ),
            deck = deck,
            discardPile = listOf(firstDiscard),
            tableMelds = emptyList(),
            currentPlayerIndex = startingPlayer,
            turnStep = RamiTurnStep.MELD_OR_DISCARD,
            roundNumber = roundNumber,
            phase = RamiPhase.PLAYING
        )
    }

    fun sortHand(hand: List<Card>): List<Card> =
        hand.sortedWith(compareBy({ it.isJoker }, { it.suitName }, { it.rank }))

    fun drawFromDeck(state: RamiState, playerIndex: Int): RamiState {
        if (state.phase != RamiPhase.PLAYING || state.currentPlayerIndex != playerIndex || state.turnStep != RamiTurnStep.DRAW) return state
        var deckM = state.deck.toMutableList()
        var discardM = state.discardPile.toMutableList()
        if (deckM.isEmpty()) {
            if (discardM.size <= 1) return finishRoundByStalemate(state)
            val top = discardM.removeAt(discardM.lastIndex)
            deckM = discardM.shuffled().toMutableList()
            discardM = mutableListOf(top)
        }
        val drawn = deckM.removeAt(0)
        val playersM = state.players.toMutableList()
        val p = playersM[playerIndex]
        playersM[playerIndex] = p.copy(hand = sortHand(p.hand + drawn))
        return state.copy(
            players = playersM,
            deck = deckM,
            discardPile = discardM,
            turnStep = RamiTurnStep.MELD_OR_DISCARD,
            bannerTitleAr = null,
            bannerSubAr = null
        )
    }

    fun drawFromDiscard(state: RamiState, playerIndex: Int): RamiState {
        if (state.phase != RamiPhase.PLAYING || state.currentPlayerIndex != playerIndex || state.turnStep != RamiTurnStep.DRAW) return state
        if (state.discardPile.isEmpty()) return state
        val discardM = state.discardPile.toMutableList()
        val top = discardM.removeAt(discardM.lastIndex)
        val playersM = state.players.toMutableList()
        val p = playersM[playerIndex]
        playersM[playerIndex] = p.copy(hand = sortHand(p.hand + top))
        return state.copy(
            players = playersM,
            discardPile = discardM,
            turnStep = RamiTurnStep.MELD_OR_DISCARD,
            bannerTitleAr = null,
            bannerSubAr = null
        )
    }

    /** Returns true if cards form a valid Set (3-4 same rank, unique suits, jokers fill gaps). */
    fun isValidSet(cards: List<Card>): Boolean {
        if (cards.size !in 3..4) return false
        val normals = cards.filterNot { it.isJoker }
        if (normals.isEmpty()) return false
        val targetRank = normals.first().rank
        if (normals.any { it.rank != targetRank }) return false
        val uniqueSuits = normals.map { it.suitName }.toSet()
        return uniqueSuits.size == normals.size
    }

    /** Returns true if cards form a valid Run (3+ same suit consecutive ranks, jokers fill gaps). */
    fun isValidRun(cards: List<Card>): Boolean {
        if (cards.size < 3) return false
        val normals = cards.filterNot { it.isJoker }
        if (normals.isEmpty()) return false
        val suit = normals.first().suitName
        if (normals.any { it.suitName != suit }) return false
        val jokerCount = cards.size - normals.size

        // Try Ace-low (1..13)
        if (canFormConsecutive(normals.map { it.rank }, jokerCount)) return true
        // Try Ace-high (2..14)
        if (normals.any { it.rank == 1 }) {
            val aceHigh = normals.map { if (it.rank == 1) 14 else it.rank }
            if (canFormConsecutive(aceHigh, jokerCount)) return true
        }
        return false
    }

    private fun canFormConsecutive(ranks: List<Int>, jokers: Int): Boolean {
        if (ranks.toSet().size != ranks.size) return false
        val sorted = ranks.sorted()
        var gapsNeeded = 0
        for (i in 0 until sorted.lastIndex) {
            val diff = sorted[i + 1] - sorted[i]
            if (diff <= 0) return false
            gapsNeeded += diff - 1
        }
        return gapsNeeded <= jokers
    }

    fun meldPointValue(cards: List<Card>): Int {
        // Jokers inherit lowest needed value (approximated at 10 for opening threshold check if paired)
        val normals = cards.filterNot { it.isJoker }
        val jokerValue = if (isValidSet(cards) && normals.isNotEmpty()) normals.first().ramiPointValue else 10
        return cards.sumOf { if (it.isJoker) jokerValue else it.ramiPointValue }
    }

    /** Lays one or more valid melds from player's hand onto the table. */
    fun layMeld(state: RamiState, playerIndex: Int, cardIds: Set<String>): Pair<RamiState, String?> {
        if (state.phase != RamiPhase.PLAYING || state.currentPlayerIndex != playerIndex || state.turnStep != RamiTurnStep.MELD_OR_DISCARD) {
            return state to "ليس دورك الآن"
        }
        val player = state.players.getOrNull(playerIndex) ?: return state to "لاعب غير صالح"
        val selected = player.hand.filter { it.id in cardIds }
        val isSet = isValidSet(selected)
        val isRun = !isSet && isValidRun(selected)
        if (!isSet && !isRun) {
            return state to "الأوراق المختارة لا تشكل تشكيلة صالحة (3 متشابهة أو سلسلة من نفس اللون)"
        }
        if (player.hand.size - selected.size < 1) {
            return state to "يجب الاحتفاظ بورقة واحدة على الأقل للرمي"
        }
        val pts = meldPointValue(selected)
        if (!player.hasOpened && state.rules.openingThreshold > 0 && pts < state.rules.openingThreshold) {
            return state to "النزول الأول يتطلب ${state.rules.openingThreshold} نقطة على الأقل (تشكيلتك: $pts)"
        }

        val ordered = if (isRun) sortRun(selected) else selected
        val newMeld = RamiMeld(
            id = UUID.randomUUID().toString().take(8),
            ownerIndex = playerIndex,
            cards = ordered,
            isRun = isRun
        )
        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[playerIndex] = player.copy(
            hand = player.hand.filterNot { it.id in cardIds },
            hasOpened = true
        )
        return state.copy(
            players = updatedPlayers,
            tableMelds = state.tableMelds + newMeld,
            bannerTitleAr = if (!player.hasOpened) "نزول!" else "تشكيلة جديدة",
            bannerSubAr = "${player.name} وضع ${if (isRun) "سلسلة" else "تشكيلة"} ($pts نقطة)"
        ) to null
    }

    /** Extends an existing meld on the table with a card from hand (after opening). */
    fun extendMeld(state: RamiState, playerIndex: Int, meldId: String, cardId: String): Pair<RamiState, String?> {
        if (state.phase != RamiPhase.PLAYING || state.currentPlayerIndex != playerIndex || state.turnStep != RamiTurnStep.MELD_OR_DISCARD) {
            return state to "ليس دورك الآن"
        }
        val player = state.players[playerIndex]
        if (!player.hasOpened) return state to "عليك النزول أولاً قبل إضافة أوراق للطاولة"
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state to "ورقة غير موجودة"
        if (player.hand.size <= 1) return state to "احتفظ بورقة أخيرة للرمي"
        val meld = state.tableMelds.firstOrNull { it.id == meldId } ?: return state to "تشكيلة غير موجودة"

        val candidate = meld.cards + card
        val valid = if (meld.isRun) isValidRun(candidate) else isValidSet(candidate)
        if (!valid) return state to "هذه الورقة لا تناسب هذه التشكيلة"

        val updatedMelds = state.tableMelds.map {
            if (it.id == meldId) it.copy(cards = if (meld.isRun) sortRun(candidate) else candidate) else it
        }
        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[playerIndex] = player.copy(hand = player.hand.filterNot { it.id == cardId })
        return state.copy(
            players = updatedPlayers,
            tableMelds = updatedMelds,
            bannerTitleAr = "إضافة موفقة",
            bannerSubAr = "${player.name} أضاف ${card.shortDescription()}"
        ) to null
    }

    fun discardCard(state: RamiState, playerIndex: Int, cardId: String): RamiState {
        if (state.phase != RamiPhase.PLAYING || state.currentPlayerIndex != playerIndex || state.turnStep != RamiTurnStep.MELD_OR_DISCARD) {
            return state
        }
        val player = state.players[playerIndex]
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state
        val remaining = player.hand.filterNot { it.id == cardId }

        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[playerIndex] = player.copy(hand = remaining)
        val newDiscard = state.discardPile + card

        // Player went out!
        if (remaining.isEmpty()) {
            val oppIdx = (playerIndex + 1) % 2
            val oppPenalty = updatedPlayers[oppIdx].hand.sumOf { it.ramiPointValue }
            updatedPlayers[oppIdx] = updatedPlayers[oppIdx].copy(
                totalPenaltyPoints = updatedPlayers[oppIdx].totalPenaltyPoints + oppPenalty
            )
            updatedPlayers[playerIndex] = updatedPlayers[playerIndex].copy(
                roundsWon = updatedPlayers[playerIndex].roundsWon + 1
            )
            val isMatchOver = state.roundNumber >= state.rules.targetRounds
            val winner = if (isMatchOver) {
                if (updatedPlayers[0].totalPenaltyPoints <= updatedPlayers[1].totalPenaltyPoints) 0 else 1
            } else null
            return state.copy(
                players = updatedPlayers,
                discardPile = newDiscard,
                phase = if (isMatchOver) RamiPhase.MATCH_OVER else RamiPhase.ROUND_OVER,
                winnerIndex = winner,
                bannerTitleAr = "رامي!",
                bannerSubAr = "${player.name} أنهى الجولة (+$oppPenalty عقوبة على الخصم)"
            )
        }

        return state.copy(
            players = updatedPlayers,
            discardPile = newDiscard,
            currentPlayerIndex = (playerIndex + 1) % 2,
            turnStep = RamiTurnStep.DRAW
        )
    }

    private fun finishRoundByStalemate(state: RamiState): RamiState {
        val p0Deadwood = state.players[0].hand.sumOf { it.ramiPointValue }
        val p1Deadwood = state.players[1].hand.sumOf { it.ramiPointValue }
        val updated = listOf(
            state.players[0].copy(
                totalPenaltyPoints = state.players[0].totalPenaltyPoints + p0Deadwood,
                roundsWon = state.players[0].roundsWon + if (p0Deadwood <= p1Deadwood) 1 else 0
            ),
            state.players[1].copy(
                totalPenaltyPoints = state.players[1].totalPenaltyPoints + p1Deadwood,
                roundsWon = state.players[1].roundsWon + if (p1Deadwood < p0Deadwood) 1 else 0
            )
        )
        val isMatchOver = state.roundNumber >= state.rules.targetRounds
        return state.copy(
            players = updated,
            phase = if (isMatchOver) RamiPhase.MATCH_OVER else RamiPhase.ROUND_OVER,
            winnerIndex = if (isMatchOver) (if (updated[0].totalPenaltyPoints <= updated[1].totalPenaltyPoints) 0 else 1) else null,
            bannerTitleAr = "انتهت أوراق الرزمة",
            bannerSubAr = "تم احتساب نقاط الأوراق المتبقية"
        )
    }

    private fun sortRun(cards: List<Card>): List<Card> {
        val normals = cards.filterNot { it.isJoker }.sortedBy { it.rank }
        val jokers = cards.filter { it.isJoker }
        return normals + jokers
    }

    /** Finds a valid candidate meld inside a hand (used by AI and hint button). */
    fun findBestMeld(hand: List<Card>, minPoints: Int): List<Card>? {
        val candidates = mutableListOf<List<Card>>()
        // Sets by rank
        val normals = hand.filterNot { it.isJoker }
        val byRank = normals.groupBy { it.rank }
        for ((_, group) in byRank) {
            val uniqueBySuit = group.distinctBy { it.suitName }
            if (uniqueBySuit.size >= 3) candidates.add(uniqueBySuit.take(4))
        }
        // Runs by suit
        val bySuit = normals.groupBy { it.suitName }
        for ((_, group) in bySuit) {
            val sorted = group.distinctBy { it.rank }.sortedBy { it.rank }
            var run = mutableListOf<Card>()
            for (c in sorted) {
                if (run.isEmpty() || c.rank == run.last().rank + 1) run.add(c)
                else {
                    if (run.size >= 3) candidates.add(run.toList())
                    run = mutableListOf(c)
                }
            }
            if (run.size >= 3) candidates.add(run.toList())
        }
        return candidates
            .filter { meldPointValue(it) >= minPoints && hand.size - it.size >= 1 }
            .maxByOrNull { meldPointValue(it) }
    }
}

object RamiAI {
    fun performTurn(state: RamiState, aiIndex: Int, difficulty: Difficulty): RamiState {
        var s = state
        if (s.phase != RamiPhase.PLAYING || s.currentPlayerIndex != aiIndex) return s

        // Step 1: Draw
        if (s.turnStep == RamiTurnStep.DRAW) {
            val topDiscard = s.discardPile.lastOrNull()
            val shouldTakeDiscard = difficulty != Difficulty.EASY && topDiscard != null &&
                RamiEngine.findBestMeld(s.players[aiIndex].hand + topDiscard, 0) != null
            s = if (shouldTakeDiscard) RamiEngine.drawFromDiscard(s, aiIndex)
            else RamiEngine.drawFromDeck(s, aiIndex)
        }
        if (s.phase != RamiPhase.PLAYING) return s

        // Step 2: Try laying melds (Medium & Hard)
        if (difficulty != Difficulty.EASY) {
            var guard = 0
            while (guard < 4) {
                guard++
                val player = s.players[aiIndex]
                val minPts = if (player.hasOpened) 0 else s.rules.openingThreshold
                val best = RamiEngine.findBestMeld(player.hand, minPts) ?: break
                val (next, err) = RamiEngine.layMeld(s, aiIndex, best.map { it.id }.toSet())
                if (err != null) break
                s = next
            }
        }

        // Step 3: Extend existing melds (Hard)
        if (difficulty == Difficulty.HARD && s.players[aiIndex].hasOpened) {
            val handCopy = s.players[aiIndex].hand.toList()
            for (c in handCopy) {
                if (s.players[aiIndex].hand.size <= 1) break
                for (m in s.tableMelds) {
                    val (next, err) = RamiEngine.extendMeld(s, aiIndex, m.id, c.id)
                    if (err == null) {
                        s = next
                        break
                    }
                }
            }
        }

        // Step 4: Discard smartly
        val hand = s.players[aiIndex].hand
        val discard = when (difficulty) {
            Difficulty.EASY -> hand.maxByOrNull { if (it.isJoker) -1 else it.ramiPointValue } ?: hand.first()
            else -> hand.filterNot { it.isJoker }.maxByOrNull { card ->
                val sameRank = hand.count { it.rank == card.rank } - 1
                val nearSameSuit = hand.count { it.suitName == card.suitName && kotlin.math.abs(it.rank - card.rank) in 1..2 }
                card.ramiPointValue - (sameRank * 10 + nearSameSuit * 6)
            } ?: hand.first()
        }
        return RamiEngine.discardCard(s, aiIndex, discard.id)
    }
}
