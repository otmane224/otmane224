package com.example

import com.example.game.chkoba.ChkobaAI
import com.example.game.chkoba.ChkobaCaptureMode
import com.example.game.chkoba.ChkobaEngine
import com.example.game.chkoba.ChkobaPlayerState
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.chkoba.ChkobaState
import com.example.game.core.Card
import com.example.game.core.DeckBuilder
import com.example.game.core.Difficulty
import com.example.game.core.RamiSuit
import com.example.game.core.SpanishSuit
import com.example.game.rami.RamiAI
import com.example.game.rami.RamiEngine
import com.example.game.rami.RamiRulesConfig
import com.example.game.ronda.RondaAI
import com.example.game.ronda.RondaEngine
import com.example.game.ronda.RondaPhase
import com.example.game.ronda.RondaPlayerState
import com.example.game.ronda.RondaRulesConfig
import com.example.game.ronda.RondaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CartaGameEnginesTest {

    @Test
    fun spanishDeckHas40UniqueCardsAndNo8Or9() {
        val deck = DeckBuilder.buildSpanishDeck(seed = 42L)
        assertEquals(40, deck.size)
        assertEquals(40, deck.map { it.id }.toSet().size)
        assertTrue(deck.none { it.rank == 8 || it.rank == 9 })
    }

    @Test
    fun rondaOpeningTableHasDistinctRanksWhenStrict() {
        val state = RondaEngine.startNewMatch("أمين", "يوسف", RondaRulesConfig(strictNoPairTableStart = true), seed = 100L)
        assertEquals(4, state.tableCards.size)
        assertEquals(4, state.tableCards.map { it.rank }.toSet().size)
        assertEquals(3, state.players[0].hand.size)
        assertEquals(3, state.players[1].hand.size)
        assertEquals(30, state.deck.size)
    }

    @Test
    fun rondaChainCaptureSkipsEightAndNineAndScoresMissa() {
        val c7 = Card("COINS_7", SpanishSuit.COINS.name, 7)
        val c10 = Card("CUPS_10", SpanishSuit.CUPS.name, 10)
        val c11 = Card("SWORDS_11", SpanishSuit.SWORDS.name, 11)
        val played7 = Card("CLUBS_7", SpanishSuit.CLUBS.name, 7)
        val rules = RondaRulesConfig(allowMesaChainCapture = true, enableMissa = true)

        val preview = RondaEngine.previewCaptures(played7, listOf(c7, c10, c11), rules)
        assertEquals(3, preview.size)

        val initial = RondaState(
            rules = rules,
            players = listOf(
                RondaPlayerState("A", hand = listOf(played7, Card("COINS_1", SpanishSuit.COINS.name, 1))),
                RondaPlayerState("B", hand = listOf(Card("CUPS_2", SpanishSuit.CUPS.name, 2)))
            ),
            tableCards = listOf(c7, c10, c11),
            deck = List(6) { Card("COINS_$it", SpanishSuit.COINS.name, 1) },
            currentPlayerIndex = 0
        )
        val next = RondaEngine.playCard(initial, 0, played7.id)
        assertTrue(next.tableCards.isEmpty())
        assertEquals(4, next.players[0].capturedCount)
        assertEquals(1, next.players[0].missaCount)
        assertEquals(1, next.players[0].score)
    }

    @Test
    fun rondaEstiTriggersOnImmediateCaptureOfOpponentCard() {
        val c5a = Card("COINS_5", SpanishSuit.COINS.name, 5)
        val c5b = Card("CUPS_5", SpanishSuit.CUPS.name, 5)
        val state = RondaState(
            rules = RondaRulesConfig(enableEsti = true, enableMissa = false),
            players = listOf(
                RondaPlayerState("A", hand = listOf(c5a)),
                RondaPlayerState("B", hand = listOf(c5b))
            ),
            tableCards = listOf(Card("SWORDS_1", SpanishSuit.SWORDS.name, 1)),
            currentPlayerIndex = 0
        )
        val afterA = RondaEngine.playCard(state, 0, c5a.id)
        val afterB = RondaEngine.playCard(afterA, 1, c5b.id)
        assertEquals(1, afterB.players[1].estiCount)
        assertEquals(1, afterB.players[1].score)
    }

    @Test
    fun rondaSerializationRoundTripPreservesState() {
        val original = RondaEngine.startNewMatch("A", "B", RondaRulesConfig(targetScore = 41, tringaPoints = 4), seed = 77L)
        val restored = RondaState.fromMap(original.toMap())
        assertEquals(original.rules.targetScore, restored.rules.targetScore)
        assertEquals(original.rules.tringaPoints, restored.rules.tringaPoints)
        assertEquals(original.tableCards.map { it.id }, restored.tableCards.map { it.id })
        assertEquals(original.players[0].hand.map { it.id }, restored.players[0].hand.map { it.id })
    }

    @Test
    fun rondaAiCompletesValidTurnAcrossAllDifficulties() {
        Difficulty.entries.forEach { diff ->
            val state = RondaEngine.startNewMatch("A", "AI", seed = 55L)
            val chosen = RondaAI.chooseCard(state, 0, diff)
            assertNotNull(chosen)
            val next = RondaEngine.playCard(state, 0, chosen!!.id)
            assertEquals(1, next.currentPlayerIndex)
        }
    }

    @Test
    fun chkobaSupportsBothMatchValueAndSumTo15Modes() {
        val table = listOf(
            Card("COINS_3", SpanishSuit.COINS.name, 3),
            Card("CUPS_4", SpanishSuit.CUPS.name, 4),
            Card("CLUBS_10", SpanishSuit.CLUBS.name, 10) // chkobaValue = 8
        )
        val played7 = Card("SWORDS_7", SpanishSuit.SWORDS.name, 7)

        val matchOpts = ChkobaEngine.findCaptureOptions(played7, table, ChkobaRulesConfig(captureMode = ChkobaCaptureMode.MATCH_CARD_VALUE))
        assertEquals(1, matchOpts.size)
        assertEquals(setOf("COINS_3", "CUPS_4"), matchOpts.first().map { it.id }.toSet())

        val sum15Opts = ChkobaEngine.findCaptureOptions(played7, table, ChkobaRulesConfig(captureMode = ChkobaCaptureMode.SUM_TO_15))
        assertEquals(1, sum15Opts.size)
        assertEquals(setOf("CLUBS_10"), sum15Opts.first().map { it.id }.toSet())
    }

    @Test
    fun chkobaAiAndSerializationWork() {
        val s = ChkobaEngine.startNewMatch("A", "B", seed = 19L)
        val restored = ChkobaState.fromMap(s.toMap())
        assertEquals(s.tableCards.size, restored.tableCards.size)
        val move = ChkobaAI.chooseMove(s, 0, Difficulty.HARD)
        assertNotNull(move)
        val next = ChkobaEngine.playCard(s, 0, move!!.first.id, move.second)
        assertEquals(1, next.currentPlayerIndex)
    }

    @Test
    fun ramiDeckAndMeldValidationAreAccurate() {
        val deck = DeckBuilder.buildRamiDeck(jokersCount = 2, seed = 9L)
        assertEquals(54, deck.size)

        val set = listOf(
            Card("HEARTS_10", RamiSuit.HEARTS.name, 10, false),
            Card("SPADES_10", RamiSuit.SPADES.name, 10, false),
            Card("JOKER_1", RamiSuit.JOKER.name, 0, false, true)
        )
        assertTrue(RamiEngine.isValidSet(set))

        val aceHighRun = listOf(
            Card("HEARTS_12", RamiSuit.HEARTS.name, 12, false),
            Card("HEARTS_13", RamiSuit.HEARTS.name, 13, false),
            Card("HEARTS_1", RamiSuit.HEARTS.name, 1, false)
        )
        assertTrue(RamiEngine.isValidRun(aceHighRun))

        val invalidMix = listOf(
            Card("HEARTS_4", RamiSuit.HEARTS.name, 4, false),
            Card("SPADES_5", RamiSuit.SPADES.name, 5, false),
            Card("HEARTS_6", RamiSuit.HEARTS.name, 6, false)
        )
        assertFalse(RamiEngine.isValidRun(invalidMix))
        assertFalse(RamiEngine.isValidSet(invalidMix))
    }

    @Test
    fun ramiAiExecutesFullTurnCleanly() {
        val start = RamiEngine.startNewMatch("A", "AI", RamiRulesConfig(openingThreshold = 51), seed = 21L)
        val afterP0 = RamiEngine.discardCard(start, 0, start.players[0].hand.first().id)
        val afterAi = RamiAI.performTurn(afterP0, 1, Difficulty.HARD)
        assertEquals(0, afterAi.currentPlayerIndex)
    }
}
