package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.core.Difficulty
import com.example.game.ronda.RondaAI
import com.example.game.ronda.RondaEngine
import com.example.game.ronda.RondaPhase
import com.example.game.ronda.RondaRulesConfig
import com.example.game.ronda.RondaState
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
fun RondaTableScreen(
    playerName: String,
    opponentName: String,
    difficulty: Difficulty,
    rules: RondaRulesConfig,
    // Non-null when driven by Firestore online multiplayer
    onlineState: RondaState? = null,
    localPlayerIndex: Int = 0,
    onOnlineMove: ((RondaState) -> Unit)? = null,
    onMatchFinished: (playerScore: Int, opponentScore: Int, result: String) -> Unit,
    onExit: () -> Unit
) {
    val isOnline = onlineState != null
    var localState by remember(rules, playerName, opponentName) {
        mutableStateOf(RondaEngine.startNewMatch(playerName, opponentName, rules))
    }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var recordedMatch by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val state = onlineState ?: localState
    val meIdx = if (isOnline) localPlayerIndex else 0
    val oppIdx = (meIdx + 1) % 2
    val me = state.players.getOrNull(meIdx) ?: return
    val opp = state.players.getOrNull(oppIdx) ?: return
    val isMyTurn = state.phase == RondaPhase.PLAYING && state.currentPlayerIndex == meIdx

    BackHandler { showLeaveDialog = true }

    // AI turn automation (only when local AI mode)
    LaunchedEffect(isOnline, state.currentPlayerIndex, state.phase, state.dealNumber, state.deck.size, opp.hand.size) {
        if (!isOnline && state.phase == RondaPhase.PLAYING && state.currentPlayerIndex == 1) {
            delay(650L)
            val chosen = RondaAI.chooseCard(localState, 1, difficulty)
            if (chosen != null) {
                localState = RondaEngine.playCard(localState, 1, chosen.id)
            }
        }
    }

    // Record match result once when match ends
    LaunchedEffect(state.phase) {
        if (state.phase == RondaPhase.MATCH_OVER && !recordedMatch) {
            recordedMatch = true
            val res = when {
                state.winnerIndex == meIdx -> "WIN"
                state.winnerIndex == oppIdx -> "LOSS"
                else -> "DRAW"
            }
            onMatchFinished(me.score, opp.score, res)
        }
    }

    val previewIds = remember(selectedCardId, state.tableCards) {
        val card = me.hand.firstOrNull { it.id == selectedCardId }
        if (card != null) RondaEngine.previewCaptures(card, state.tableCards, state.rules).map { it.id }.toSet()
        else emptySet()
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
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar + Opponent score
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showLeaveDialog = true }, modifier = Modifier.testTag("ronda_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = IvoryText)
                }

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = EmeraldNight.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("الروندا", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)
                        Text("•", color = MutedSage)
                        Text("الهدف ${state.rules.targetScore}", style = MaterialTheme.typography.labelMedium, color = IvoryText)
                        Text("•", color = MutedSage)
                        Text("جولة ${state.dealNumber}", style = MaterialTheme.typography.labelMedium, color = MutedSage)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldNight.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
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

            // Opponent area
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PlayerHudChip(
                    name = opp.name,
                    score = opp.score,
                    captured = opp.capturedCount,
                    isActive = state.currentPlayerIndex == oppIdx && state.phase == RondaPhase.PLAYING,
                    badges = buildList {
                        if (opp.rondaCount > 0) add("روندا ${opp.rondaCount}")
                        if (opp.missaCount > 0) add("ميسة ${opp.missaCount}")
                        if (opp.estiCount > 0) add("استي ${opp.estiCount}")
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(opp.hand.size) {
                        CardBackView(width = 46.dp, height = 66.dp)
                    }
                }
            }

            // Center Table Area + Announcement Banner
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedVisibility(
                    visible = state.banner != null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut()
                ) {
                    state.banner?.let { b ->
                        Surface(
                            modifier = Modifier.padding(bottom = 12.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MoroccanGold,
                            shadowElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(b.titleAr, style = MaterialTheme.typography.titleLarge, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                                Text(b.subtitleAr, style = MaterialTheme.typography.labelMedium, color = EmeraldDeep)
                            }
                        }
                    }
                }

                if (state.tableCards.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldNight.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "الطاولة فارغة",
                            color = MutedSage,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    ) {
                        state.tableCards.forEach { card ->
                            PlayingCardView(
                                card = card,
                                width = 62.dp,
                                height = 92.dp,
                                highlighted = card.id in previewIds
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = when {
                        state.phase != RondaPhase.PLAYING -> ""
                        isMyTurn && selectedCardId != null && previewIds.isNotEmpty() ->
                            "اضغط مجدداً لأخذ ${previewIds.size} ورقة من الطاولة!"
                        isMyTurn && selectedCardId != null ->
                            "اضغط مجدداً لوضع الورقة على الطاولة"
                        isMyTurn -> "دورك — اختر ورقة للعب"
                        else -> "دور ${opp.name}..."
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isMyTurn) MoroccanGoldLight else MutedSage,
                    textAlign = TextAlign.Center
                )
            }

            // Player HUD + Hand
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerHudChip(
                    name = me.name,
                    score = me.score,
                    captured = me.capturedCount,
                    isActive = isMyTurn,
                    badges = buildList {
                        if (me.rondaCount > 0) add("روندا ${me.rondaCount}")
                        if (me.missaCount > 0) add("ميسة ${me.missaCount}")
                        if (me.estiCount > 0) add("استي ${me.estiCount}")
                    }
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                ) {
                    me.hand.forEach { card ->
                        val isSelected = selectedCardId == card.id
                        val canCapture = isMyTurn && RondaEngine.previewCaptures(card, state.tableCards, state.rules).isNotEmpty()
                        PlayingCardView(
                            card = card,
                            width = 82.dp,
                            height = 122.dp,
                            selected = isSelected,
                            highlighted = canCapture && !isSelected,
                            enabled = isMyTurn,
                            onClick = {
                                if (!isMyTurn) return@PlayingCardView
                                if (selectedCardId == card.id) {
                                    selectedCardId = null
                                    val next = RondaEngine.playCard(state, meIdx, card.id)
                                    if (isOnline) onOnlineMove?.invoke(next) else localState = next
                                } else {
                                    selectedCardId = card.id
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Deal Over Dialog
    if (state.phase == RondaPhase.DEAL_OVER) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            title = { Text("انتهت الجولة ${state.dealNumber}", color = MoroccanGoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.banner?.let { Text(it.subtitleAr, color = IvoryText, fontWeight = FontWeight.Bold) }
                    Text("${me.name}: ${me.score} نقطة (${me.capturedCount} ورقة)", color = IvoryText)
                    Text("${opp.name}: ${opp.score} نقطة (${opp.capturedCount} ورقة)", color = MutedSage)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val next = RondaEngine.startNextDeal(state)
                        if (isOnline) onOnlineMove?.invoke(next) else localState = next
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep),
                    modifier = Modifier.testTag("ronda_next_deal_button")
                ) { Text("الجولة التالية", fontWeight = FontWeight.Bold) }
            }
        )
    }

    // Match Over Dialog
    if (state.phase == RondaPhase.MATCH_OVER) {
        val iWon = state.winnerIndex == meIdx
        AlertDialog(
            onDismissRequest = {},
            containerColor = EmeraldNight,
            icon = {
                Icon(
                    Icons.Rounded.EmojiEvents,
                    null,
                    tint = if (iWon) MoroccanGoldLight else TerracottaRed,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    if (iWon) "مبروك! فزت بالمباراة!" else "حظ أوفر في المرة القادمة",
                    color = if (iWon) MoroccanGoldLight else IvoryText,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${me.name}: ${me.score} - ${opp.score} :${opp.name}", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                    Text("تم تحديث تصنيفك وسجل مبارياتك تلقائياً.", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                }
            },
            confirmButton = {
                if (!isOnline) {
                    Button(
                        onClick = {
                            recordedMatch = false
                            selectedCardId = null
                            localState = RondaEngine.startNewMatch(playerName, opponentName, rules)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعادة اللعب")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onExit) { Text("العودة للرئيسية", color = MoroccanGoldLight) }
            }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            containerColor = EmeraldNight,
            title = { Text("مغادرة الطاولة؟", color = MoroccanGoldLight) },
            text = { Text("هل تريد إنهاء المباراة الحالية والعودة؟", color = IvoryText) },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TerracottaRed, contentColor = IvoryText)
                ) { Text("مغادرة") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("متابعة اللعب", color = MoroccanGoldLight) }
            }
        )
    }
}

@Composable
private fun PlayerHudChip(
    name: String,
    score: Int,
    captured: Int,
    isActive: Boolean,
    badges: List<String>
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) EmeraldCardSurface else EmeraldNight.copy(alpha = 0.85f),
        border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) MoroccanGold else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(name, style = MaterialTheme.typography.titleMedium, color = if (isActive) MoroccanGoldLight else IvoryText)
                if (badges.isNotEmpty()) {
                    Text(badges.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = ForestSuccess)
                }
            }
            Surface(shape = RoundedCornerShape(10.dp), color = MoroccanGold.copy(alpha = 0.2f)) {
                Text(
                    "$score نقطة",
                    style = MaterialTheme.typography.labelLarge,
                    color = MoroccanGoldLight,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Text("$captured ورقة", style = MaterialTheme.typography.labelMedium, color = MutedSage)
        }
    }
}
