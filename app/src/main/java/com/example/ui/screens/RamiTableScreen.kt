package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.core.Difficulty
import com.example.game.rami.RamiAI
import com.example.game.rami.RamiEngine
import com.example.game.rami.RamiPhase
import com.example.game.rami.RamiRulesConfig
import com.example.game.rami.RamiTurnStep
import com.example.ui.components.CardBackView
import com.example.ui.components.PlayingCardView
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNight
import com.example.ui.theme.ForestSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.theme.TerracottaRed
import kotlinx.coroutines.delay

@Composable
fun RamiTableScreen(
    playerName: String,
    opponentName: String,
    difficulty: Difficulty,
    rules: RamiRulesConfig,
    onMatchFinished: (playerScore: Int, opponentScore: Int, result: String) -> Unit,
    onExit: () -> Unit
) {
    var state by remember(rules, playerName, opponentName) {
        mutableStateOf(RamiEngine.startNewMatch(playerName, opponentName, rules))
    }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var recordedMatch by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val me = state.players[0]
    val opp = state.players[1]
    val isMyTurn = state.phase == RamiPhase.PLAYING && state.currentPlayerIndex == 0

    BackHandler { showLeaveDialog = true }

    LaunchedEffect(state.currentPlayerIndex, state.phase, state.roundNumber) {
        if (state.phase == RamiPhase.PLAYING && state.currentPlayerIndex == 1) {
            delay(850L)
            state = RamiAI.performTurn(state, 1, difficulty)
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == RamiPhase.MATCH_OVER && !recordedMatch) {
            recordedMatch = true
            val res = if (state.winnerIndex == 0) "WIN" else "LOSS"
            onMatchFinished(me.roundsWon, opp.roundsWon, res)
        }
    }

    val feltPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_table_felt) else null

    Box(modifier = Modifier.fillMaxSize().background(EmeraldDeep)) {
        AsyncImage(
            model = R.drawable.img_table_felt,
            contentDescription = null,
            placeholder = feltPreview,
            error = feltPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showLeaveDialog = true }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = IvoryText)
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = EmeraldNight.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        "الرامي • جولة ${state.roundNumber}/${state.rules.targetRounds} • نزول ${if (state.rules.openingThreshold == 0) "حر" else state.rules.openingThreshold}",
                        color = MoroccanGoldLight,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val minPts = if (me.hasOpened) 0 else state.rules.openingThreshold
                        val hint = RamiEngine.findBestMeld(me.hand, minPts)
                        if (hint != null) {
                            selectedIds = hint.map { it.id }.toSet()
                            feedback = "تلميح: تشكيلة بقيمة ${RamiEngine.meldPointValue(hint)} نقطة!"
                        } else {
                            feedback = "لا توجد تشكيلة جاهزة حالياً (ارمِ أعلى ورقة غير مستفاد منها)"
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Lightbulb, "تلميح", tint = MoroccanGoldLight)
                }
            }

            // Opponent strip
            Surface(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldNight.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, if (!isMyTurn) MoroccanGold else MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    "${opp.name} • ${opp.hand.size} أوراق • عقوبات: ${opp.totalPenaltyPoints}",
                    color = IvoryText,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Draw deck + Discard pile
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Deck
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.clickable(enabled = isMyTurn && state.turnStep == RamiTurnStep.DRAW) {
                            state = RamiEngine.drawFromDeck(state, 0)
                            feedback = null
                        }
                    ) {
                        CardBackView(width = 62.dp, height = 90.dp)
                    }
                    Text("الرزمة (${state.deck.size})", style = MaterialTheme.typography.labelSmall, color = MutedSage)
                }
                Spacer(Modifier.width(26.dp))
                // Discard
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val topDiscard = state.discardPile.lastOrNull()
                    if (topDiscard != null) {
                        PlayingCardView(
                            card = topDiscard,
                            width = 62.dp,
                            height = 90.dp,
                            highlighted = isMyTurn && state.turnStep == RamiTurnStep.DRAW,
                            enabled = isMyTurn && state.turnStep == RamiTurnStep.DRAW,
                            onClick = {
                                state = RamiEngine.drawFromDiscard(state, 0)
                                feedback = null
                            }
                        )
                    } else {
                        Surface(
                            modifier = Modifier.size(62.dp, 90.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldNight.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {}
                    }
                    Text("المكشوف", style = MaterialTheme.typography.labelSmall, color = MutedSage)
                }
            }

            // Table Melds Area
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                if (state.tableMelds.isEmpty()) {
                    Text(
                        text = if (isMyTurn && state.turnStep == RamiTurnStep.DRAW) "اسحب ورقة من الرزمة أو المكشوف لتبدأ"
                        else "لا توجد تشكيلات على الطاولة بعد",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSage,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(state.tableMelds, key = { it.id }) { meld ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldNight.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.4f)),
                                modifier = Modifier.clickable(enabled = isMyTurn && selectedIds.size == 1 && me.hasOpened) {
                                    val cid = selectedIds.first()
                                    val (next, err) = RamiEngine.extendMeld(state, 0, meld.id, cid)
                                    if (err == null) {
                                        state = next
                                        selectedIds = emptySet()
                                        feedback = "تمت الإضافة بنجاح"
                                    } else feedback = err
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy((-18).dp)
                                ) {
                                    meld.cards.forEach { c ->
                                        PlayingCardView(card = c, width = 46.dp, height = 68.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Status / Feedback
            val statusText = feedback ?: state.bannerSubAr ?: when {
                !isMyTurn -> "دور ${opp.name}..."
                state.turnStep == RamiTurnStep.DRAW -> "اسحب ورقة أولاً"
                else -> "اختر تشكيلة للنزول أو اختر ورقة واحدة للرمي"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelLarge,
                color = if (feedback != null) MoroccanGoldLight else IvoryText,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp)
            )

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val (next, err) = RamiEngine.layMeld(state, 0, selectedIds)
                        if (err == null) {
                            state = next
                            selectedIds = emptySet()
                            feedback = null
                        } else feedback = err
                    },
                    enabled = isMyTurn && state.turnStep == RamiTurnStep.MELD_OR_DISCARD && selectedIds.size >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSuccess, contentColor = EmeraldDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Style, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إنزال (${selectedIds.size})", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val cid = selectedIds.firstOrNull() ?: return@OutlinedButton
                        state = RamiEngine.discardCard(state, 0, cid)
                        selectedIds = emptySet()
                        feedback = null
                    },
                    enabled = isMyTurn && state.turnStep == RamiTurnStep.MELD_OR_DISCARD && selectedIds.size == 1,
                    border = BorderStroke(1.dp, MoroccanGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = MoroccanGoldLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("رمي ورقة", color = MoroccanGoldLight, fontWeight = FontWeight.Bold)
                }
            }

            // Player Hand
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
            ) {
                items(me.hand, key = { it.id }) { card ->
                    val isSelected = card.id in selectedIds
                    PlayingCardView(
                        card = card,
                        width = 62.dp,
                        height = 92.dp,
                        selected = isSelected,
                        enabled = isMyTurn,
                        onClick = {
                            selectedIds = if (isSelected) selectedIds - card.id else selectedIds + card.id
                        }
                    )
                }
            }
        }
    }

    if (state.phase == RamiPhase.ROUND_OVER) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            title = { Text(state.bannerTitleAr ?: "انتهت الجولة", color = MoroccanGoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.bannerSubAr?.let { Text(it, color = IvoryText) }
                    Text("عقوباتك: ${me.totalPenaltyPoints} | عقوبات الخصم: ${opp.totalPenaltyPoints}", color = MutedSage)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedIds = emptySet()
                        feedback = null
                        state = RamiEngine.startNextRound(state)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                ) { Text("الجولة التالية", fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (state.phase == RamiPhase.MATCH_OVER) {
        val iWon = state.winnerIndex == 0
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            icon = { Icon(Icons.Rounded.EmojiEvents, null, tint = if (iWon) MoroccanGoldLight else TerracottaRed, modifier = Modifier.size(44.dp)) },
            title = { Text(if (iWon) "مبروك! فزت بالرامي!" else "انتهت المباراة", color = MoroccanGoldLight) },
            text = { Text("مجموع العقوبات: أنت ${me.totalPenaltyPoints} - الخصم ${opp.totalPenaltyPoints}", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = {
                        recordedMatch = false
                        selectedIds = emptySet()
                        feedback = null
                        state = RamiEngine.startNewMatch(playerName, opponentName, rules)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إعادة اللعب")
                }
            },
            dismissButton = { TextButton(onClick = onExit) { Text("الرئيسية", color = MoroccanGoldLight) } }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = EmeraldNight,
            title = { Text("مغادرة الطاولة؟", color = MoroccanGoldLight) },
            text = { Text("هل تريد إنهاء مباراة الرامي الحالية؟", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = { showLeaveDialog = false; onExit() },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed, contentColor = IvoryText)
                ) { Text("مغادرة") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("متابعة", color = MoroccanGoldLight) } }
        )
    }
}
