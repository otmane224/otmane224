package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.chkoba.ChkobaAI
import com.example.game.chkoba.ChkobaEngine
import com.example.game.chkoba.ChkobaPhase
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.chkoba.ChkobaState
import com.example.game.core.Difficulty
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChkobaTableScreen(
    playerName: String,
    opponentName: String,
    difficulty: Difficulty,
    rules: ChkobaRulesConfig,
    onlineState: ChkobaState? = null,
    localPlayerIndex: Int = 0,
    onOnlineMove: ((ChkobaState) -> Unit)? = null,
    onMatchFinished: (playerScore: Int, opponentScore: Int, result: String) -> Unit,
    onExit: () -> Unit
) {
    val isOnline = onlineState != null
    var localState by remember(rules, playerName, opponentName) {
        mutableStateOf(ChkobaEngine.startNewMatch(playerName, opponentName, rules))
    }
    var selectedHandCardId by remember { mutableStateOf<String?>(null) }
    var selectedTableIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var recordedMatch by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val state = onlineState ?: localState
    val meIdx = if (isOnline) localPlayerIndex else 0
    val oppIdx = (meIdx + 1) % 2
    val me = state.players.getOrNull(meIdx) ?: return
    val opp = state.players.getOrNull(oppIdx) ?: return
    val isMyTurn = state.phase == ChkobaPhase.PLAYING && state.currentPlayerIndex == meIdx

    BackHandler { showLeaveDialog = true }

    LaunchedEffect(isOnline, state.currentPlayerIndex, state.phase, state.dealNumber, state.deck.size, opp.hand.size) {
        if (!isOnline && state.phase == ChkobaPhase.PLAYING && state.currentPlayerIndex == 1) {
            delay(700L)
            val move = ChkobaAI.chooseMove(localState, 1, difficulty)
            if (move != null) {
                localState = ChkobaEngine.playCard(localState, 1, move.first.id, move.second)
            }
        }
    }

    LaunchedEffect(state.phase) {
        if (state.phase == ChkobaPhase.MATCH_OVER && !recordedMatch) {
            recordedMatch = true
            val res = when (state.winnerIndex) {
                meIdx -> "WIN"
                oppIdx -> "LOSS"
                else -> "DRAW"
            }
            onMatchFinished(me.score, opp.score, res)
        }
    }

    val captureOptions = remember(selectedHandCardId, state.tableCards) {
        val c = me.hand.firstOrNull { it.id == selectedHandCardId }
        if (c != null) ChkobaEngine.findCaptureOptions(c, state.tableCards, state.rules) else emptyList()
    }
    val highlightIds = remember(captureOptions) { captureOptions.flatten().map { it.id }.toSet() }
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
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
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
                        text = "الشكوبا • ${state.rules.captureMode.labelAr} • هدف ${state.rules.targetScore}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MoroccanGoldLight,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(12.dp), color = EmeraldNight.copy(alpha = 0.85f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Style, null, tint = MoroccanGoldLight, modifier = Modifier.size(16.dp))
                        Text("${state.deck.size}", color = IvoryText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Opponent
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.currentPlayerIndex == oppIdx) EmeraldCardSurface else EmeraldNight.copy(alpha = 0.8f),
                    border = BorderStroke(if (state.currentPlayerIndex == oppIdx) 2.dp else 1.dp, if (state.currentPlayerIndex == oppIdx) MoroccanGold else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "${opp.name}  •  ${opp.score} نقطة  •  ${opp.capturedCards.size} ورقة  •  ${opp.chkobaCount} شكوبا",
                        color = IvoryText,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(opp.hand.size) { CardBackView(width = 46.dp, height = 66.dp) }
                }
            }

            // Table center
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                state.bannerTitleAr?.let { title ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MoroccanGold,
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(title, color = EmeraldDeep, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            state.bannerSubAr?.let { Text(it, color = EmeraldDeep, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                ) {
                    state.tableCards.forEach { card ->
                        val isCapSelected = card.id in selectedTableIds
                        val isCapHint = card.id in highlightIds
                        PlayingCardView(
                            card = card,
                            width = 64.dp,
                            height = 94.dp,
                            selected = isCapSelected,
                            highlighted = isCapHint && !isCapSelected,
                            enabled = isMyTurn && selectedHandCardId != null && isCapHint,
                            onClick = {
                                selectedTableIds = if (isCapSelected) selectedTableIds - card.id else selectedTableIds + card.id
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                if (isMyTurn && selectedHandCardId != null && captureOptions.isNotEmpty()) {
                    val exactChosen = captureOptions.firstOrNull { opt -> opt.map { it.id }.toSet() == selectedTableIds }
                    Button(
                        onClick = {
                            val chosenId = selectedHandCardId ?: return@Button
                            val chosenSet = exactChosen?.map { it.id }?.toSet()
                            selectedHandCardId = null
                            selectedTableIds = emptySet()
                            val next = ChkobaEngine.playCard(state, meIdx, chosenId, chosenSet)
                            if (isOnline) onOnlineMove?.invoke(next) else localState = next
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (exactChosen != null) "التقاط (${exactChosen.size} أوراق)" else "التقاط الأفضل تلقائياً",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = when {
                            !isMyTurn -> "دور ${opp.name}..."
                            selectedHandCardId != null -> "اضغط مجدداً لوضع الورقة على الطاولة"
                            else -> "اختر ورقة من يدك"
                        },
                        color = if (isMyTurn) MoroccanGoldLight else MutedSage,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Player HUD + Hand
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isMyTurn) EmeraldCardSurface else EmeraldNight.copy(alpha = 0.8f),
                    border = BorderStroke(if (isMyTurn) 2.dp else 1.dp, if (isMyTurn) MoroccanGold else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        "${me.name}  •  ${me.score} نقطة  •  ${me.capturedCards.size} ورقة  •  ${me.chkobaCount} شكوبا",
                        color = if (isMyTurn) MoroccanGoldLight else IvoryText,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    me.hand.forEach { card ->
                        val isSelected = selectedHandCardId == card.id
                        val hasCapture = isMyTurn && ChkobaEngine.findCaptureOptions(card, state.tableCards, state.rules).isNotEmpty()
                        PlayingCardView(
                            card = card,
                            width = 82.dp,
                            height = 122.dp,
                            selected = isSelected,
                            highlighted = hasCapture && !isSelected,
                            enabled = isMyTurn,
                            onClick = {
                                if (!isMyTurn) return@PlayingCardView
                                if (selectedHandCardId == card.id && !hasCapture) {
                                    selectedHandCardId = null
                                    selectedTableIds = emptySet()
                                    val next = ChkobaEngine.playCard(state, meIdx, card.id)
                                    if (isOnline) onOnlineMove?.invoke(next) else localState = next
                                } else {
                                    selectedHandCardId = card.id
                                    selectedTableIds = emptySet()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (state.phase == ChkobaPhase.DEAL_OVER) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            title = { Text("نتائج الجولة ${state.dealNumber}", color = MoroccanGoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.lastBreakdown?.summaryLinesAr?.forEach { line ->
                        Text("• $line", color = ForestSuccess, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("${me.name}: ${me.score} نقطة", color = IvoryText, fontWeight = FontWeight.Bold)
                    Text("${opp.name}: ${opp.score} نقطة", color = MutedSage)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = ChkobaEngine.startNextDeal(state)
                        if (isOnline) onOnlineMove?.invoke(next) else localState = next
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                ) { Text("الجولة التالية", fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (state.phase == ChkobaPhase.MATCH_OVER) {
        val iWon = state.winnerIndex == meIdx
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            icon = { Icon(Icons.Rounded.EmojiEvents, null, tint = if (iWon) MoroccanGoldLight else TerracottaRed, modifier = Modifier.size(44.dp)) },
            title = { Text(if (iWon) "مبروك! فزت بالشكوبا!" else "انتهت المباراة", color = MoroccanGoldLight, textAlign = TextAlign.Center) },
            text = { Text("${me.name}: ${me.score} - ${opp.score} :${opp.name}", color = IvoryText, textAlign = TextAlign.Center) },
            confirmButton = {
                if (!isOnline) {
                    Button(
                        onClick = {
                            recordedMatch = false
                            selectedHandCardId = null
                            selectedTableIds = emptySet()
                            localState = ChkobaEngine.startNewMatch(playerName, opponentName, rules)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعادة اللعب")
                    }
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
            text = { Text("هل تريد إنهاء مباراة الشكوبا الحالية؟", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = { showLeaveDialog = false; onExit() },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed, contentColor = IvoryText)
                ) { Text("مغادرة") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("إلغاء", color = MoroccanGoldLight) } }
        )
    }
}
