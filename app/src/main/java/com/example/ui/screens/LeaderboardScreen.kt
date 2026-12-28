package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.UiState
import com.example.game.core.GameType
import com.example.ui.components.GoldSectionTitle
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.theme.TerracottaRed

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    busy: Boolean,
    onChallengePlayer: (LeaderboardEntry, GameType) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GoldSectionTitle(
                title = "لوحة التصنيف الوطنية",
                subtitle = "أفضل لاعبي الروندا والشكوبا والرامي في CARTA MAROC"
            )
        }

        when (leaderboardState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MoroccanGold)
                }
            }
            is UiState.Error -> item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = TerracottaRed.copy(alpha = 0.2f)
                ) {
                    Text(leaderboardState.message, color = IvoryText, modifier = Modifier.padding(14.dp))
                }
            }
            is UiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = EmeraldSalon,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = MoroccanGoldLight, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("كن أول المتصدرين!", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text("العب مباراة لرفع تصنيفك والظهور هنا.", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                            }
                        }
                    }
                } else {
                    itemsIndexed(entries, key = { _, e -> e.userId.ifBlank { e.id } }) { idx, entry ->
                        LeaderboardRow(
                            rank = idx + 1,
                            entry = entry,
                            isMe = entry.userId == currentUserId,
                            busy = busy,
                            onChallenge = { onChallengePlayer(entry, GameType.RONDA) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isMe: Boolean,
    busy: Boolean,
    onChallenge: () -> Unit
) {
    val badgeColor = when (rank) {
        1 -> MoroccanGold
        2 -> IvoryText
        3 -> AmberGlow
        else -> EmeraldSalon
    }
    val badgeTextColor = if (rank <= 3) EmeraldDeep else IvoryText

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isMe) EmeraldCardSurface else EmeraldSalon,
        border = BorderStroke(
            width = if (isMe || rank == 1) 1.5.dp else 1.dp,
            color = when {
                isMe -> MoroccanGold
                rank == 1 -> MoroccanGoldLight.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = badgeColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeTextColor
                    )
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.displayName + if (isMe) " (أنت)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isMe) MoroccanGoldLight else IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entry.city ?: "المغرب"} • فوز ${entry.wins} | خسارة ${entry.losses}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSage
                )
                Text(
                    text = "روندا ${entry.rondaWins} • شكوبا ${entry.chkobaWins} • رامي ${entry.ramiWins}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSage.copy(alpha = 0.85f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.rating}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MoroccanGoldLight
                )
                if (!isMe) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onChallenge,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoroccanGold,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحدي", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
