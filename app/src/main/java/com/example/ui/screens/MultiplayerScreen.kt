package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameRoom
import com.example.data.Invitation
import com.example.data.UiState
import com.example.game.core.GameType
import com.example.ui.components.GoldSectionTitle
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.ForestSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.theme.TerracottaRed

@Composable
fun MultiplayerScreen(
    currentUserId: String,
    publicRoomsState: UiState<List<GameRoom>>,
    myRoomsState: UiState<List<GameRoom>>,
    invitationsState: UiState<List<Invitation>>,
    busy: Boolean,
    onCreateRoom: (GameType, isPrivate: Boolean) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onRespondInvitation: (Invitation, accept: Boolean) -> Unit
) {
    val context = LocalContext.current
    var roomCodeInput by remember { mutableStateOf("") }
    var selectedGameForCreate by remember { mutableStateOf(GameType.RONDA) }

    val pendingInvites = ((invitationsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.status == "PENDING" }
    val activeMyRooms = ((myRoomsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.status == "WAITING" || it.status == "PLAYING" }
    val publicRooms = ((publicRoomsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.hostId != currentUserId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GoldSectionTitle(
                title = "اللعب الجماعي عبر الإنترنت",
                subtitle = "أنشئ غرفتك الخاصة، ادعُ أصدقاءك أو انضم لطاولة مفتوحة"
            )
        }

        // Join private room by code
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = EmeraldCardSurface,
                border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.5f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الانضمام برمز غرفة خاصة", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { roomCodeInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(8) },
                            placeholder = { Text("مثال: RM4K9A", color = MutedSage) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MoroccanGold,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_code_input")
                        )
                        Button(
                            onClick = { if (roomCodeInput.length >= 4) onJoinByCode(roomCodeInput) },
                            enabled = !busy && roomCodeInput.length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("join_by_code_button")
                        ) {
                            Text("دخول", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Create room card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = EmeraldSalon,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("إنشاء طاولة جديدة", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(GameType.RONDA, GameType.CHKOBA).forEach { gt ->
                            FilterChip(
                                selected = selectedGameForCreate == gt,
                                onClick = { selectedGameForCreate = gt },
                                label = { Text(gt.titleAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoroccanGold,
                                    selectedLabelColor = EmeraldDeep,
                                    containerColor = EmeraldCardSurface,
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onCreateRoom(selectedGameForCreate, false) },
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = ForestSuccess, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hub_create_public_room")
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("غرفة عامة", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onCreateRoom(selectedGameForCreate, true) },
                            enabled = !busy,
                            border = BorderStroke(1.dp, MoroccanGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hub_create_private_room")
                        ) {
                            Icon(Icons.Rounded.Lock, null, tint = MoroccanGoldLight, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("غرفة خاصة", color = MoroccanGoldLight)
                        }
                    }
                }
            }
        }

        // Incoming Direct Challenges
        if (pendingInvites.isNotEmpty()) {
            item { GoldSectionTitle(title = "التحديات المباشرة الواردة") }
            items(pendingInvites, key = { it.id }) { invite ->
                val game = GameType.fromString(invite.gameType)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MoroccanGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MoroccanGold)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${invite.senderName} يتحداك في ${game.titleAr}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MoroccanGoldLight
                        )
                        Text(
                            text = "رمز الغرفة: ${invite.roomCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onRespondInvitation(invite, true) },
                                enabled = !busy,
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSuccess, contentColor = EmeraldDeep),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Check, null)
                                Spacer(Modifier.width(4.dp))
                                Text("قبول التحدي", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onRespondInvitation(invite, false) },
                                enabled = !busy,
                                border = BorderStroke(1.dp, TerracottaRed),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, null, tint = TerracottaRed)
                                Spacer(Modifier.width(4.dp))
                                Text("رفض", color = TerracottaRed)
                            }
                        }
                    }
                }
            }
        }

        // My active / waiting rooms
        if (activeMyRooms.isNotEmpty()) {
            item { GoldSectionTitle(title = "غرفي النشطة") }
            items(activeMyRooms, key = { "my_${it.roomCode}" }) { room ->
                RoomRowCard(
                    room = room,
                    isMine = true,
                    onAction = { onOpenRoom(room.roomCode) },
                    onShare = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "انضم إليّ في لعبة ${GameType.fromString(room.gameType).titleAr} على CARTA MAROC! رمز الغرفة: ${room.roomCode}"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "مشاركة رمز الغرفة"))
                    }
                )
            }
        }

        // Public lobby rooms
        item {
            GoldSectionTitle(
                title = "الطاولات العامة المفتوحة",
                subtitle = "تحديث فوري مباشر عبر خادم Firestore"
            )
        }

        when (publicRoomsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MoroccanGold)
                }
            }
            is UiState.Error -> item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TerracottaRed.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(publicRoomsState.message, color = IvoryText, modifier = Modifier.padding(14.dp))
                }
            }
            is UiState.Success -> {
                if (publicRooms.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = EmeraldSalon.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, null, tint = MutedSage, modifier = Modifier.size(36.dp))
                                Text("لا توجد طاولات عامة بالانتظار حالياً", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text("أنشئ غرفة عامة وسيظهر اسمك هنا للاعبين الآخرين فوراً", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                            }
                        }
                    }
                } else {
                    items(publicRooms, key = { it.roomCode }) { room ->
                        RoomRowCard(
                            room = room,
                            isMine = false,
                            onAction = { onJoinByCode(room.roomCode) },
                            onShare = null
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomRowCard(
    room: GameRoom,
    isMine: Boolean,
    onAction: () -> Unit,
    onShare: (() -> Unit)?
) {
    val game = GameType.fromString(room.gameType)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EmeraldCardSurface,
        border = BorderStroke(1.dp, if (room.status == "PLAYING") ForestSuccess else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (room.visibility == "PRIVATE") Icons.Rounded.Lock else Icons.Rounded.MeetingRoom,
                        contentDescription = null,
                        tint = MoroccanGoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${game.titleAr} • ${room.roomCode}",
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.5.sp),
                        color = MoroccanGoldLight
                    )
                }
                Text("المضيف: ${room.hostName}", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                Text(room.rulesSummary, style = MaterialTheme.typography.labelSmall, color = MutedSage)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onShare != null) {
                    OutlinedButton(
                        onClick = onShare,
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, "مشاركة", tint = MoroccanGoldLight, modifier = Modifier.size(18.dp))
                    }
                }
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isMine) MoroccanGold else ForestSuccess,
                        contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = if (isMine && room.status == "PLAYING") "متابعة" else if (isMine) "فتح" else "انضمام",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
