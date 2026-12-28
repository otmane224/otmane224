package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameRoom
import com.example.game.chkoba.ChkobaPhase
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.chkoba.ChkobaState
import com.example.game.core.Difficulty
import com.example.game.core.GameType
import com.example.game.ronda.RondaPhase
import com.example.game.ronda.RondaRulesConfig
import com.example.game.ronda.RondaState
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.theme.TerracottaRed
import com.example.ui.viewmodel.CartaMainViewModel
import kotlinx.coroutines.launch

@Composable
fun OnlineRoomScreen(
    roomCode: String,
    viewModel: CartaMainViewModel,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val room by viewModel.observeRoom(roomCode).collectAsStateWithLifecycle(initialValue = null)
    val currentRoom = room

    BackHandler { onExit() }

    if (currentRoom == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EmeraldDeep)
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(color = MoroccanGold)
                Text("جارٍ الاتصال بالغرفة $roomCode...", color = IvoryText)
                TextButtonBack(onExit)
            }
        }
        return
    }

    val isHost = currentRoom.hostId == viewModel.currentUserId
    val myIndex = if (isHost) 0 else 1
    val opponentName = if (isHost) (currentRoom.guestName ?: "ضيف") else currentRoom.hostName
    val myName = if (isHost) currentRoom.hostName else (currentRoom.guestName ?: "لاعب")
    val opponentUid = if (isHost) (currentRoom.guestId ?: currentRoom.hostId) else currentRoom.hostId

    when (currentRoom.status) {
        "WAITING" -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EmeraldDeep)
                    .safeDrawingPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "رجوع", tint = IvoryText)
                    }
                    Text("غرفة الانتظار", style = MaterialTheme.typography.titleLarge, color = MoroccanGoldLight)
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = EmeraldCardSurface,
                    border = BorderStroke(1.5.dp, MoroccanGold)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            GameType.fromString(currentRoom.gameType).titleAr,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MoroccanGoldLight
                        )
                        Text(
                            if (currentRoom.visibility == "PRIVATE") "غرفة خاصة — شارك الرمز مع صديقك" else "غرفة عامة — في انتظار منافس",
                            color = MutedSage,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EmeraldDeep,
                            border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = currentRoom.roomCode,
                                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 4.sp),
                                color = MoroccanGoldLight,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                        Text(currentRoom.rulesSummary, style = MaterialTheme.typography.bodyMedium, color = IvoryText, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        CircularProgressIndicator(color = MoroccanGold, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        Text("في انتظار دخول اللاعب الثاني...", color = MutedSage)

                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "تحداني في لعبة ${GameType.fromString(currentRoom.gameType).titleAr} على CARTA MAROC! رمز الغرفة: ${currentRoom.roomCode}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة رمز الغرفة"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة الدعوة", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedButton(
                    onClick = { viewModel.cancelOrForfeitRoom(currentRoom) { onExit() } },
                    border = BorderStroke(1.dp, TerracottaRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Close, null, tint = TerracottaRed)
                    Spacer(Modifier.width(6.dp))
                    Text("إلغاء الغرفة", color = TerracottaRed)
                }
            }
        }
        "PLAYING", "FINISHED" -> {
            val gameType = GameType.fromString(currentRoom.gameType)
            val rawMap = currentRoom.gameStateMap
            if (rawMap == null) {
                Box(Modifier.fillMaxSize().background(EmeraldDeep), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MoroccanGold)
                }
                return
            }
            when (gameType) {
                GameType.RONDA -> {
                    val rondaState = RondaState.fromMap(rawMap)
                    RondaTableScreen(
                        playerName = myName,
                        opponentName = opponentName,
                        difficulty = Difficulty.HARD,
                        rules = RondaRulesConfig.fromMap(currentRoom.rulesConfig),
                        onlineState = rondaState,
                        localPlayerIndex = myIndex,
                        onOnlineMove = { next ->
                            scope.launch {
                                val nextTurnUid = if (next.currentPlayerIndex == 0) currentRoom.hostId else (currentRoom.guestId ?: currentRoom.hostId)
                                val winnerUid = next.winnerIndex?.let { if (it == 0) currentRoom.hostId else currentRoom.guestId }
                                viewModel.submitOnlineMove(
                                    room = currentRoom,
                                    stateMap = next.toMap(),
                                    nextTurnUserId = nextTurnUid,
                                    hostScore = next.players[0].score,
                                    guestScore = next.players[1].score,
                                    isFinished = next.phase == RondaPhase.MATCH_OVER,
                                    winnerUserId = winnerUid
                                )
                            }
                        },
                        onMatchFinished = { pScore, oScore, result ->
                            viewModel.recordOnlineMatch(GameType.RONDA, opponentName, pScore, oScore, result, currentRoom.roomCode)
                        },
                        onExit = {
                            if (currentRoom.status == "PLAYING") viewModel.cancelOrForfeitRoom(currentRoom) { onExit() }
                            else onExit()
                        }
                    )
                }
                GameType.CHKOBA -> {
                    val chkobaState = ChkobaState.fromMap(rawMap)
                    ChkobaTableScreen(
                        playerName = myName,
                        opponentName = opponentName,
                        difficulty = Difficulty.HARD,
                        rules = ChkobaRulesConfig.fromMap(currentRoom.rulesConfig),
                        onlineState = chkobaState,
                        localPlayerIndex = myIndex,
                        onOnlineMove = { next ->
                            scope.launch {
                                val nextTurnUid = if (next.currentPlayerIndex == 0) currentRoom.hostId else (currentRoom.guestId ?: currentRoom.hostId)
                                val winnerUid = next.winnerIndex?.let { if (it == 0) currentRoom.hostId else currentRoom.guestId }
                                viewModel.submitOnlineMove(
                                    room = currentRoom,
                                    stateMap = next.toMap(),
                                    nextTurnUserId = nextTurnUid,
                                    hostScore = next.players[0].score,
                                    guestScore = next.players[1].score,
                                    isFinished = next.phase == ChkobaPhase.MATCH_OVER,
                                    winnerUserId = winnerUid
                                )
                            }
                        },
                        onMatchFinished = { pScore, oScore, result ->
                            viewModel.recordOnlineMatch(GameType.CHKOBA, opponentName, pScore, oScore, result, currentRoom.roomCode)
                        },
                        onExit = {
                            if (currentRoom.status == "PLAYING") viewModel.cancelOrForfeitRoom(currentRoom) { onExit() }
                            else onExit()
                        }
                    )
                }
                GameType.RAMI -> {
                    Box(Modifier.fillMaxSize().background(EmeraldDeep), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("اللعب الجماعي للرامي قيد التجهيز في التحديث القادم", color = IvoryText)
                            TextButtonBack(onExit)
                        }
                    }
                }
            }
        }
        else -> {
            Box(Modifier.fillMaxSize().background(EmeraldDeep).safeDrawingPadding(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("تم إغلاق هذه الغرفة", style = MaterialTheme.typography.titleLarge, color = IvoryText)
                    TextButtonBack(onExit)
                }
            }
        }
    }
}

@Composable
private fun TextButtonBack(onExit: () -> Unit) {
    Button(
        onClick = onExit,
        colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
    ) { Text("العودة", fontWeight = FontWeight.Bold) }
}
