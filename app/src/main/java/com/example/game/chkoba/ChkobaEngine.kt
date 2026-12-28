package com.example.game.chkoba

import com.example.game.core.Card
import com.example.game.core.DeckBuilder
import com.example.game.core.Difficulty
import com.example.game.core.SpanishSuit

/**
 * Pure deterministic engine for traditional Chkoba / Escoba.
 * Supports both MATCH_CARD_VALUE (classic Maghrebi Chkoba) and SUM_TO_15 (Escoba).
 */
object ChkobaEngine {

    fun startNewMatch(
        player0Name: String,
        player1Name: String,
        rules: ChkobaRulesConfig = ChkobaRulesConfig(),
        seed: Long? = null
    ): ChkobaState = startDeal(
        players = listOf(ChkobaPlayerState(player0Name), ChkobaPlayerState(player1Name)),
        rules = rules,
        dealNumber = 1,
        startingPlayer = 0,
        seed = seed
    )

    fun startNextDeal(state: ChkobaState, seed: Long? = null): ChkobaState {
        if (state.phase == ChkobaPhase.MATCH_OVER) return state
        val reset = state.players.map { it.copy(hand = emptyList(), capturedCards = emptyList(), chkobaCount = 0) }
        return startDeal(reset, state.rules, state.dealNumber + 1, state.dealNumber % 2, seed)
    }

    private fun startDeal(
        players: List<ChkobaPlayerState>,
        rules: ChkobaRulesConfig,
        dealNumber: Int,
        startingPlayer: Int,
        seed: Long?
    ): ChkobaState {
        val deck = DeckBuilder.buildSpanishDeck(seed).toMutableList()
        val table = mutableListOf<Card>()
        repeat(4) { table.add(deck.removeAt(0)) }
        val h0 = mutableListOf<Card>()
        val h1 = mutableListOf<Card>()
        repeat(3) {
            h0.add(deck.removeAt(0))
            h1.add(deck.removeAt(0))
        }
        return ChkobaState(
            rules = rules,
            players = listOf(players[0].copy(hand = h0), players[1].copy(hand = h1)),
            tableCards = table,
            deck = deck,
            currentPlayerIndex = startingPlayer,
            dealNumber = dealNumber
        )
    }

    /**
     * Returns all legal capture subsets on the table for `playedCard`.
     * Empty list means the card cannot capture anything and must be placed on the table.
     */
    fun findCaptureOptions(
        playedCard: Card,
        tableCards: List<Card>,
        rules: ChkobaRulesConfig
    ): List<List<Card>> {
        if (tableCards.isEmpty()) return emptyList()
        return when (rules.captureMode) {
            ChkobaCaptureMode.MATCH_CARD_VALUE -> {
                val target = playedCard.chkobaValue
                val exactSingles = tableCards.filter { it.chkobaValue == target }.map { listOf(it) }
                // In classic Chkoba, an exact single-card match takes precedence when available
                if (exactSingles.isNotEmpty()) exactSingles
                else findSubsetsSummingTo(tableCards, target)
            }
            ChkobaCaptureMode.SUM_TO_15 -> {
                val needed = 15 - playedCard.chkobaValue
                if (needed <= 0) emptyList() else findSubsetsSummingTo(tableCards, needed)
            }
        }
    }

    private fun findSubsetsSummingTo(cards: List<Card>, targetSum: Int): List<List<Card>> {
        val results = mutableListOf<List<Card>>()
        fun backtrack(start: Int, current: MutableList<Card>, sum: Int) {
            if (sum == targetSum && current.isNotEmpty()) {
                results.add(current.toList())
                return
            }
            if (sum > targetSum || start >= cards.size) return
            for (i in start until cards.size) {
                val c = cards[i]
                current.add(c)
                backtrack(i + 1, current, sum + c.chkobaValue)
                current.removeAt(current.lastIndex)
            }
        }
        backtrack(0, mutableListOf(), 0)
        return results
    }

    fun playCard(
        state: ChkobaState,
        playerIndex: Int,
        cardId: String,
        chosenCaptureIds: Set<String>? = null
    ): ChkobaState {
        if (state.phase != ChkobaPhase.PLAYING || state.currentPlayerIndex != playerIndex) return state
        val player = state.players.getOrNull(playerIndex) ?: return state
        val card = player.hand.firstOrNull { it.id == cardId } ?: return state

        val options = findCaptureOptions(card, state.tableCards, state.rules)
        val chosenCapture: List<Card> = when {
            options.isEmpty() -> emptyList()
            chosenCaptureIds != null && chosenCaptureIds.isNotEmpty() -> {
                options.firstOrNull { opt -> opt.map { it.id }.toSet() == chosenCaptureIds }
                    ?: options.maxByOrNull { scoreCaptureValue(it) } ?: emptyList()
            }
            else -> options.maxByOrNull { scoreCaptureValue(it) } ?: emptyList()
        }

        val updatedHand = player.hand.filterNot { it.id == cardId }
        val tableMutable = state.tableCards.toMutableList()
        val capturedMutable = player.capturedCards.toMutableList()
        var newScore = player.score
        var newChkobas = player.chkobaCount
        var lastCap = state.lastCapturerIndex
        var bannerTitle: String? = null
        var bannerSub: String? = null

        if (chosenCapture.isEmpty()) {
            tableMutable.add(card)
        } else {
            tableMutable.removeAll(chosenCapture.toSet())
            capturedMutable.add(card)
            capturedMutable.addAll(chosenCapture)
            lastCap = playerIndex

            val isLastMove = state.deck.isEmpty() && state.players.withIndex().all { (i, p) ->
                if (i == playerIndex) updatedHand.isEmpty() else p.hand.isEmpty()
            }
            val sweepAllowed = state.rules.enableChkobaSweep &&
                tableMutable.isEmpty() &&
                (!isLastMove || state.rules.allowLastCardChkoba)
            if (sweepAllowed) {
                newScore += 1
                newChkobas += 1
                bannerTitle = "شكوبا!"
                bannerSub = "${player.name} مسح الطاولة (+1)"
            }
        }

        val mutablePlayers = state.players.toMutableList()
        mutablePlayers[playerIndex] = player.copy(
            hand = updatedHand,
            capturedCards = capturedMutable,
            score = newScore,
            chkobaCount = newChkobas
        )

        var nextDeck = state.deck
        var nextTable = tableMutable.toList()
        var nextPhase = ChkobaPhase.PLAYING
        var breakdown: ChkobaDealBreakdown? = null
        var winner: Int? = findWinner(mutablePlayers, state.rules.targetScore)

        if (winner != null) {
            nextPhase = ChkobaPhase.MATCH_OVER
        } else if (mutablePlayers.all { it.hand.isEmpty() }) {
            if (nextDeck.size >= 6) {
                val deckM = nextDeck.toMutableList()
                val h0 = mutableListOf<Card>()
                val h1 = mutableListOf<Card>()
                repeat(3) {
                    h0.add(deckM.removeAt(0))
                    h1.add(deckM.removeAt(0))
                }
                mutablePlayers[0] = mutablePlayers[0].copy(hand = h0)
                mutablePlayers[1] = mutablePlayers[1].copy(hand = h1)
                nextDeck = deckM
            } else {
                // End of deal: give remaining table cards to last capturer
                if (nextTable.isNotEmpty() && lastCap in mutablePlayers.indices) {
                    val lc = mutablePlayers[lastCap]
                    mutablePlayers[lastCap] = lc.copy(capturedCards = lc.capturedCards + nextTable)
                    nextTable = emptyList()
                }
                val (scored, bd) = scoreDeal(mutablePlayers, state.rules)
                mutablePlayers[0] = scored[0]
                mutablePlayers[1] = scored[1]
                breakdown = bd
                bannerTitle = "نهاية الجولة ${state.dealNumber}"
                bannerSub = bd.summaryLinesAr.joinToString(" • ")
                winner = findWinner(mutablePlayers, state.rules.targetScore)
                nextPhase = if (winner != null) ChkobaPhase.MATCH_OVER else ChkobaPhase.DEAL_OVER
            }
        }

        return ChkobaState(
            rules = state.rules,
            players = mutablePlayers,
            tableCards = nextTable,
            deck = nextDeck,
            currentPlayerIndex = (playerIndex + 1) % 2,
            dealNumber = state.dealNumber,
            lastCapturerIndex = lastCap,
            phase = nextPhase,
            winnerIndex = winner,
            bannerTitleAr = bannerTitle,
            bannerSubAr = bannerSub,
            lastBreakdown = breakdown
        )
    }

    private fun scoreDeal(
        players: List<ChkobaPlayerState>,
        rules: ChkobaRulesConfig
    ): Pair<List<ChkobaPlayerState>, ChkobaDealBreakdown> {
        val c0 = players[0].capturedCards
        val c1 = players[1].capturedCards
        var p0Add = 0
        var p1Add = 0
        val lines = mutableListOf<String>()

        if (rules.enableCarta) {
            if (c0.size > c1.size) { p0Add++; lines.add("كارطة: ${players[0].name}") }
            else if (c1.size > c0.size) { p1Add++; lines.add("كارطة: ${players[1].name}") }
        }

        val d0 = c0.count { it.spanishSuit == SpanishSuit.COINS }
        val d1 = c1.count { it.spanishSuit == SpanishSuit.COINS }
        if (rules.enableDinari) {
            if (d0 > d1) { p0Add++; lines.add("ديناري: ${players[0].name}") }
            else if (d1 > d0) { p1Add++; lines.add("ديناري: ${players[1].name}") }
        }

        val p0Haya = c0.any { it.spanishSuit == SpanishSuit.COINS && it.rank == 7 }
        val p1Haya = c1.any { it.spanishSuit == SpanishSuit.COINS && it.rank == 7 }
        if (rules.enableSevenOfCoins) {
            if (p0Haya) { p0Add++; lines.add("حيا (7 دهب): ${players[0].name}") }
            else if (p1Haya) { p1Add++; lines.add("حيا (7 دهب): ${players[1].name}") }
        }

        val s0 = c0.count { it.rank == 7 }
        val s1 = c1.count { it.rank == 7 }
        if (rules.enableBermila) {
            when {
                s0 > s1 -> { p0Add++; lines.add("برميلة: ${players[0].name}") }
                s1 > s0 -> { p1Add++; lines.add("برميلة: ${players[1].name}") }
                else -> {
                    val six0 = c0.count { it.rank == 6 }
                    val six1 = c1.count { it.rank == 6 }
                    if (six0 > six1) { p0Add++; lines.add("برميلة (بالـ6): ${players[0].name}") }
                    else if (six1 > six0) { p1Add++; lines.add("برميلة (بالـ6): ${players[1].name}") }
                }
            }
        }

        val updated = listOf(
            players[0].copy(score = players[0].score + p0Add),
            players[1].copy(score = players[1].score + p1Add)
        )
        return updated to ChkobaDealBreakdown(
            p0Carta = c0.size, p1Carta = c1.size,
            p0Dinari = d0, p1Dinari = d1,
            p0Sevens = s0, p1Sevens = s1,
            p0HasHaya = p0Haya, p1HasHaya = p1Haya,
            p0Chkobas = players[0].chkobaCount, p1Chkobas = players[1].chkobaCount,
            summaryLinesAr = lines
        )
    }

    internal fun scoreCaptureValue(cards: List<Card>): Int {
        var score = cards.size * 5
        if (cards.any { it.spanishSuit == SpanishSuit.COINS && it.rank == 7 }) score += 100
        score += cards.count { it.rank == 7 } * 20
        score += cards.count { it.spanishSuit == SpanishSuit.COINS } * 12
        score += cards.count { it.rank == 6 } * 4
        return score
    }

    private fun findWinner(players: List<ChkobaPlayerState>, target: Int): Int? {
        val s0 = players[0].score
        val s1 = players[1].score
        return when {
            s0 >= target && s0 > s1 -> 0
            s1 >= target && s1 > s0 -> 1
            else -> null
        }
    }
}

object ChkobaAI {
    fun chooseMove(state: ChkobaState, aiIndex: Int, difficulty: Difficulty): Pair<Card, Set<String>?>? {
        val hand = state.players.getOrNull(aiIndex)?.hand ?: return null
        if (hand.isEmpty()) return null

        val allMoves = hand.flatMap { card ->
            val opts = ChkobaEngine.findCaptureOptions(card, state.tableCards, state.rules)
            if (opts.isEmpty()) listOf(card to emptyList())
            else opts.map { opt -> card to opt }
        }

        return when (difficulty) {
            Difficulty.EASY -> {
                val chosen = allMoves.random()
                chosen.first to chosen.second.map { it.id }.toSet().takeIf { it.isNotEmpty() }
            }
            Difficulty.MEDIUM -> {
                val best = allMoves.maxByOrNull { (card, cap) ->
                    if (cap.isEmpty()) 0
                    else {
                        var s = ChkobaEngine.scoreCaptureValue(cap + card)
                        if (cap.size == state.tableCards.size && state.rules.enableChkobaSweep) s += 80
                        s
                    }
                } ?: allMoves.first()
                best.first to best.second.map { it.id }.toSet().takeIf { it.isNotEmpty() }
            }
            Difficulty.HARD -> {
                val best = allMoves.maxByOrNull { (card, cap) ->
                    if (cap.isEmpty()) {
                        // Avoid discarding 7 of coins or 7s or coins, avoid leaving sum <= 10 for easy opponent sweep
                        var penalty = 0
                        if (card.spanishSuit == SpanishSuit.COINS && card.rank == 7) penalty -= 90
                        if (card.rank == 7) penalty -= 25
                        if (card.spanishSuit == SpanishSuit.COINS) penalty -= 15
                        val remainingSum = state.tableCards.sumOf { it.chkobaValue } + card.chkobaValue
                        if (state.rules.captureMode == ChkobaCaptureMode.MATCH_CARD_VALUE && remainingSum <= 10) penalty -= 20
                        if (state.rules.captureMode == ChkobaCaptureMode.SUM_TO_15 && remainingSum in 5..14) penalty -= 20
                        penalty
                    } else {
                        var s = ChkobaEngine.scoreCaptureValue(cap + card)
                        if (cap.size == state.tableCards.size && state.rules.enableChkobaSweep) s += 120
                        // Avoid leaving sum <= 10 after capturing
                        val leftSum = state.tableCards.filterNot { it in cap }.sumOf { it.chkobaValue }
                        if (leftSum in 1..10) s -= 15
                        s
                    }
                } ?: allMoves.first()
                best.first to best.second.map { it.id }.toSet().takeIf { it.isNotEmpty() }
            }
        }
    }
}
