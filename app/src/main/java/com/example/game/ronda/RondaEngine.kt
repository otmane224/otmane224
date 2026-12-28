package com.example.game.ronda

import com.example.game.core.Card
import com.example.game.core.DeckBuilder
import com.example.game.core.Difficulty
import kotlin.random.Random

/**
 * Pure deterministic engine for traditional Moroccan Ronda (2-player).
 * Supports configurable regional rules: targetScore (21/41), chain capture (تسلسل),
 * Missa (ميسة), Esti (استي), Tringa (ترينغا), and no-pair opening table.
 */
object RondaEngine {

    fun startNewMatch(
        player0Name: String,
        player1Name: String,
        rules: RondaRulesConfig = RondaRulesConfig(),
        seed: Long? = null
    ): RondaState {
        val players = listOf(
            RondaPlayerState(name = player0Name),
            RondaPlayerState(name = player1Name)
        )
        return startNewDeal(
            players = players,
            rules = rules,
            dealNumber = 1,
            startingPlayerIndex = 0,
            seed = seed
        )
    }

    fun startNextDeal(state: RondaState, seed: Long? = null): RondaState {
        if (state.phase == RondaPhase.MATCH_OVER) return state
        val resetPlayers = state.players.map { it.copy(hand = emptyList(), capturedCount = 0) }
        val nextStarter = (state.dealNumber) % 2
        return startNewDeal(
            players = resetPlayers,
            rules = state.rules,
            dealNumber = state.dealNumber + 1,
            startingPlayerIndex = nextStarter,
            seed = seed
        )
    }

    private fun startNewDeal(
        players: List<RondaPlayerState>,
        rules: RondaRulesConfig,
        dealNumber: Int,
        startingPlayerIndex: Int,
        seed: Long?
    ): RondaState {
        val fullDeck = DeckBuilder.buildSpanishDeck(seed).toMutableList()
        val table = mutableListOf<Card>()

        if (rules.strictNoPairTableStart) {
            val usedRanks = mutableSetOf<Int>()
            val iterator = fullDeck.iterator()
            while (iterator.hasNext() && table.size < 4) {
                val c = iterator.next()
                if (usedRanks.add(c.rank)) {
                    table.add(c)
                    iterator.remove()
                }
            }
        } else {
            repeat(4) { table.add(fullDeck.removeAt(0)) }
        }

        // Deal 3 cards to each player
        val hand0 = mutableListOf<Card>()
        val hand1 = mutableListOf<Card>()
        repeat(3) {
            hand0.add(fullDeck.removeAt(0))
            hand1.add(fullDeck.removeAt(0))
        }

        val dealtPlayers = listOf(
            players[0].copy(hand = hand0),
            players[1].copy(hand = hand1)
        )

        val (scoredPlayers, announce) = evaluateHandAnnouncements(dealtPlayers, rules)

        // Check immediate win from Ronda/Tringa
        val immediateWinner = findWinner(scoredPlayers, rules.targetScore)

        return RondaState(
            rules = rules,
            players = scoredPlayers,
            tableCards = table,
            deck = fullDeck,
            currentPlayerIndex = startingPlayerIndex,
            dealNumber = dealNumber,
            lastPlayedCard = null,
            lastPlayedByIndex = -1,
            lastCapturerIndex = -1,
            phase = if (immediateWinner != null) RondaPhase.MATCH_OVER else RondaPhase.PLAYING,
            winnerIndex = immediateWinner,
            banner = announce
        )
    }

    /**
     * Returns the list of cards on the table that would be captured if `playedCard` is played.
     */
    fun previewCaptures(
        playedCard: Card,
        tableCards: List<Card>,
        rules: RondaRulesConfig
    ): List<Card> {
        val directMatch = tableCards.filter { it.rank == playedCard.rank }
        if (directMatch.isEmpty()) return emptyList()

        val captured = mutableListOf<Card>()
        captured.add(directMatch.first())

        if (rules.allowMesaChainCapture) {
            val remaining = tableCards.toMutableList()
            remaining.remove(directMatch.first())
            var nextIdx = playedCard.rondaOrderIndex + 1
            while (nextIdx in Card.RONDA_RANKS.indices) {
                val targetRank = Card.RONDA_RANKS[nextIdx]
                val chainCard = remaining.firstOrNull { it.rank == targetRank } ?: break
                captured.add(chainCard)
                remaining.remove(chainCard)
                nextIdx++
            }
        }
        return captured
    }

    fun playCard(state: RondaState, playerIndex: Int, cardId: String): RondaState {
        if (state.phase != RondaPhase.PLAYING || state.currentPlayerIndex != playerIndex) return state
        val player = state.players.getOrNull(playerIndex) ?: return state
        val playedCard = player.hand.firstOrNull { it.id == cardId } ?: return state

        val updatedHand = player.hand.filterNot { it.id == cardId }
        val tableMutable = state.tableCards.toMutableList()
        val capturedFromTable = previewCaptures(playedCard, state.tableCards, state.rules)

        var newCapturedCount = player.capturedCount
        var newScore = player.score
        var newMissa = player.missaCount
        var newEsti = player.estiCount
        var lastCapturer = state.lastCapturerIndex
        var banner: RondaEventBanner? = null
        val bannerParts = mutableListOf<String>()
        var totalBonusPts = 0

        if (capturedFromTable.isEmpty()) {
            tableMutable.add(playedCard)
        } else {
            tableMutable.removeAll(capturedFromTable.toSet())
            val capturedAll = capturedFromTable + playedCard
            newCapturedCount += capturedAll.size
            lastCapturer = playerIndex

            // Check Esti (immediate capture of opponent's just-played card of same rank)
            val isEsti = state.rules.enableEsti &&
                state.lastPlayedByIndex != playerIndex &&
                state.lastPlayedByIndex != -1 &&
                state.lastPlayedCard != null &&
                state.lastPlayedCard.rank == playedCard.rank &&
                capturedFromTable.any { it.id == state.lastPlayedCard.id }

            if (isEsti) {
                newScore += 1
                newEsti += 1
                totalBonusPts += 1
                bannerParts.add("استي!")
            }

            if (capturedFromTable.size > 1) {
                bannerParts.add("تسلسل ×${capturedFromTable.size}")
            }

            // Check Missa (table cleared, not last card of entire deal)
            val isVeryLastMoveOfDeal = state.deck.isEmpty() &&
                state.players.allIndexed { idx, p ->
                    if (idx == playerIndex) updatedHand.isEmpty() else p.hand.isEmpty()
                }
            if (state.rules.enableMissa && tableMutable.isEmpty() && !isVeryLastMoveOfDeal) {
                newScore += 1
                newMissa += 1
                totalBonusPts += 1
                bannerParts.add("ميسة!")
            }

            if (bannerParts.isNotEmpty()) {
                banner = RondaEventBanner(
                    titleAr = bannerParts.joinToString(" + "),
                    subtitleAr = if (totalBonusPts > 0) "${player.name} (+$totalBonusPts)" else player.name,
                    playerIndex = playerIndex,
                    pointsDelta = totalBonusPts
                )
            }
        }

        val mutablePlayers = state.players.toMutableList()
        mutablePlayers[playerIndex] = player.copy(
            hand = updatedHand,
            capturedCount = newCapturedCount,
            score = newScore,
            missaCount = newMissa,
            estiCount = newEsti
        )

        var nextDeck = state.deck
        var nextTable = tableMutable.toList()
        var nextPhase = RondaPhase.PLAYING
        var nextWinner = findWinner(mutablePlayers, state.rules.targetScore)

        // Did all hands run empty?
        val allHandsEmpty = mutablePlayers.all { it.hand.isEmpty() }
        if (nextWinner != null) {
            nextPhase = RondaPhase.MATCH_OVER
        } else if (allHandsEmpty) {
            if (nextDeck.size >= 6) {
                val deckMutable = nextDeck.toMutableList()
                val h0 = mutableListOf<Card>()
                val h1 = mutableListOf<Card>()
                repeat(3) {
                    h0.add(deckMutable.removeAt(0))
                    h1.add(deckMutable.removeAt(0))
                }
                mutablePlayers[0] = mutablePlayers[0].copy(hand = h0)
                mutablePlayers[1] = mutablePlayers[1].copy(hand = h1)
                nextDeck = deckMutable
                val (announcedPlayers, dealBanner) = evaluateHandAnnouncements(mutablePlayers, state.rules)
                for (i in announcedPlayers.indices) mutablePlayers[i] = announcedPlayers[i]
                if (dealBanner != null) banner = dealBanner
                nextWinner = findWinner(mutablePlayers, state.rules.targetScore)
                if (nextWinner != null) nextPhase = RondaPhase.MATCH_OVER
            } else {
                // End of deal: remaining table cards go to last capturer
                if (state.rules.enableLastHandRemainder && nextTable.isNotEmpty() && lastCapturer in mutablePlayers.indices) {
                    val lc = mutablePlayers[lastCapturer]
                    mutablePlayers[lastCapturer] = lc.copy(capturedCount = lc.capturedCount + nextTable.size)
                    nextTable = emptyList()
                }

                // Majority bonus: > 20 cards gives surplus points
                val c0 = mutablePlayers[0].capturedCount
                val c1 = mutablePlayers[1].capturedCount
                val majorityBanner = when {
                    c0 > 20 -> {
                        val pts = c0 - 20
                        mutablePlayers[0] = mutablePlayers[0].copy(score = mutablePlayers[0].score + pts)
                        RondaEventBanner("نهاية الجولة", "${mutablePlayers[0].name} فاز بالأغلبية (+$pts)", 0, pts)
                    }
                    c1 > 20 -> {
                        val pts = c1 - 20
                        mutablePlayers[1] = mutablePlayers[1].copy(score = mutablePlayers[1].score + pts)
                        RondaEventBanner("نهاية الجولة", "${mutablePlayers[1].name} فاز بالأغلبية (+$pts)", 1, pts)
                    }
                    else -> RondaEventBanner("نهاية الجولة", "تعادل في عدد الأوراق (20 - 20)", -1, 0)
                }
                banner = majorityBanner
                nextWinner = findWinner(mutablePlayers, state.rules.targetScore)
                nextPhase = if (nextWinner != null) RondaPhase.MATCH_OVER else RondaPhase.DEAL_OVER
            }
        }

        val nextPlayer = (playerIndex + 1) % 2
        return RondaState(
            rules = state.rules,
            players = mutablePlayers,
            tableCards = nextTable,
            deck = nextDeck,
            currentPlayerIndex = nextPlayer,
            dealNumber = state.dealNumber,
            lastPlayedCard = if (capturedFromTable.isEmpty()) playedCard else null,
            lastPlayedByIndex = if (capturedFromTable.isEmpty()) playerIndex else -1,
            lastCapturerIndex = lastCapturer,
            phase = nextPhase,
            winnerIndex = nextWinner,
            banner = banner,
            lastCapturedCards = capturedFromTable
        )
    }

    private fun evaluateHandAnnouncements(
        players: List<RondaPlayerState>,
        rules: RondaRulesConfig
    ): Pair<List<RondaPlayerState>, RondaEventBanner?> {
        val announcements = players.mapIndexed { idx, p ->
            val counts = p.hand.groupingBy { it.rank }.eachCount()
            val maxEntry = counts.maxByOrNull { it.value }
            when {
                rules.enableTringaBonus && maxEntry?.value == 3 -> Triple(idx, "TRINGA", maxEntry.key)
                maxEntry?.value == 2 -> Triple(idx, "RONDA", maxEntry.key)
                else -> null
            }
        }

        val p0 = announcements[0]
        val p1 = announcements[1]
        val mutable = players.toMutableList()

        return when {
            p0 == null && p1 == null -> players to null
            p0 != null && p1 == null -> applyAnnouncement(mutable, p0, rules)
            p1 != null && p0 == null -> applyAnnouncement(mutable, p1, rules)
            p0 != null && p1 != null -> {
                // Compare Tringa > Ronda, then higher rank
                val s0 = (if (p0.second == "TRINGA") 100 else 0) + p0.third
                val s1 = (if (p1.second == "TRINGA") 100 else 0) + p1.third
                when {
                    s0 > s1 -> {
                        val pts = if (p0.second == "TRINGA") rules.tringaPoints + rules.rondaPoints else rules.rondaPoints + 1
                        val label = if (p0.second == "TRINGA") "ترينغا!" else "روندا أعلى!"
                        mutable[0] = mutable[0].copy(
                            score = mutable[0].score + pts,
                            rondaCount = mutable[0].rondaCount + if (p0.second == "RONDA") 1 else 0,
                            tringaCount = mutable[0].tringaCount + if (p0.second == "TRINGA") 1 else 0
                        )
                        mutable to RondaEventBanner(label, "${mutable[0].name} (+$pts)", 0, pts)
                    }
                    s1 > s0 -> {
                        val pts = if (p1.second == "TRINGA") rules.tringaPoints + rules.rondaPoints else rules.rondaPoints + 1
                        val label = if (p1.second == "TRINGA") "ترينغا!" else "روندا أعلى!"
                        mutable[1] = mutable[1].copy(
                            score = mutable[1].score + pts,
                            rondaCount = mutable[1].rondaCount + if (p1.second == "RONDA") 1 else 0,
                            tringaCount = mutable[1].tringaCount + if (p1.second == "TRINGA") 1 else 0
                        )
                        mutable to RondaEventBanner(label, "${mutable[1].name} (+$pts)", 1, pts)
                    }
                    else -> {
                        // Equal rank Ronda tie — both score base bonus
                        mutable[0] = mutable[0].copy(score = mutable[0].score + rules.rondaPoints, rondaCount = mutable[0].rondaCount + 1)
                        mutable[1] = mutable[1].copy(score = mutable[1].score + rules.rondaPoints, rondaCount = mutable[1].rondaCount + 1)
                        mutable to RondaEventBanner("روندا مزدوجة!", "اللاعبان معاً (+${rules.rondaPoints})", -1, rules.rondaPoints)
                    }
                }
            }
            else -> players to null
        }
    }

    private fun applyAnnouncement(
        players: MutableList<RondaPlayerState>,
        info: Triple<Int, String, Int>,
        rules: RondaRulesConfig
    ): Pair<List<RondaPlayerState>, RondaEventBanner> {
        val (idx, type, rank) = info
        val isTringa = type == "TRINGA"
        val pts = if (isTringa) rules.tringaPoints else rules.rondaPoints
        val p = players[idx]
        players[idx] = p.copy(
            score = p.score + pts,
            rondaCount = p.rondaCount + if (!isTringa) 1 else 0,
            tringaCount = p.tringaCount + if (isTringa) 1 else 0
        )
        val title = if (isTringa) "ترينغا ($rank)!" else "روندا ($rank)!"
        return players to RondaEventBanner(title, "${p.name} (+$pts)", idx, pts)
    }

    private fun findWinner(players: List<RondaPlayerState>, targetScore: Int): Int? {
        val s0 = players[0].score
        val s1 = players[1].score
        return when {
            s0 >= targetScore && s0 > s1 -> 0
            s1 >= targetScore && s1 > s0 -> 1
            s0 >= targetScore && s1 >= targetScore -> if (players[0].capturedCount >= players[1].capturedCount) 0 else 1
            else -> null
        }
    }

    private inline fun <T> List<T>.allIndexed(predicate: (Int, T) -> Boolean): Boolean {
        for (i in indices) {
            if (!predicate(i, this[i])) return false
        }
        return true
    }
}

/**
 * Tactical AI opponent for Ronda with Easy / Medium / Hard difficulty tiers.
 */
object RondaAI {
    fun chooseCard(state: RondaState, aiIndex: Int, difficulty: Difficulty): Card? {
        val hand = state.players.getOrNull(aiIndex)?.hand ?: return null
        if (hand.isEmpty()) return null
        if (hand.size == 1) return hand.first()

        return when (difficulty) {
            Difficulty.EASY -> {
                val capturing = hand.filter { RondaEngine.previewCaptures(it, state.tableCards, state.rules).isNotEmpty() }
                if (capturing.isNotEmpty() && Random.nextFloat() < 0.65f) capturing.random()
                else hand.random()
            }
            Difficulty.MEDIUM -> {
                hand.maxByOrNull { card ->
                    val caps = RondaEngine.previewCaptures(card, state.tableCards, state.rules)
                    var score = caps.size * 10
                    if (caps.isNotEmpty() && caps.size == state.tableCards.size && state.rules.enableMissa) score += 25
                    if (state.rules.enableEsti && state.lastPlayedCard?.rank == card.rank) score += 22
                    // Avoid leaving lone pair cards if possible
                    if (caps.isEmpty() && hand.count { it.rank == card.rank } >= 2) score -= 5
                    score
                }
            }
            Difficulty.HARD -> {
                val remainingCounts = state.deck.groupingBy { it.rank }.eachCount()
                hand.maxByOrNull { card ->
                    val caps = RondaEngine.previewCaptures(card, state.tableCards, state.rules)
                    var score = 0
                    if (caps.isNotEmpty()) {
                        score += caps.size * 14
                        if (caps.size == state.tableCards.size && state.rules.enableMissa) score += 35
                        if (state.rules.enableEsti && state.lastPlayedCard?.rank == card.rank) score += 32
                        // Value stripping table cards that start chains
                        score += caps.count { it.rank in 1..6 } * 2
                    } else {
                        // Prefer discarding cards that are rare in remaining deck (less Esti risk!)
                        val unseenSameRank = remainingCounts[card.rank] ?: 0
                        score -= unseenSameRank * 7
                        // Prefer not breaking a potential chain setup
                        val hasAdjacentOnTable = state.tableCards.any {
                            kotlin.math.abs(it.rondaOrderIndex - card.rondaOrderIndex) == 1
                        }
                        if (hasAdjacentOnTable) score -= 6
                        // Keep pairs for bluff/control unless forced
                        if (hand.count { it.rank == card.rank } >= 2) score += 8
                    }
                    score
                }
            }
        }
    }
}
