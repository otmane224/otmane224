package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.game.core.Card
import com.example.game.core.GameRegistry
import com.example.game.core.GameType
import com.example.game.core.RamiSuit
import com.example.game.core.SpanishSuit
import com.example.ui.components.GoldSectionTitle
import com.example.ui.components.MiniCardRow
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.ForestSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage

@Composable
fun HomeScreen(
    profileState: UiState<PlayerProfile?>,
    pendingInvitesCount: Int,
    onQuickPlayAi: (GameType) -> Unit,
    onOpenRulesSetup: (GameType) -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_salon) else null
    val zelligePreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_zellige_banner) else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_salon,
                    contentDescription = "CARTA MAROC",
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    EmeraldDeep.copy(alpha = 0.6f),
                                    EmeraldDeep.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                // Top status badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    shape = RoundedCornerShape(50.dp),
                    color = EmeraldDeep.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MoroccanGoldLight, modifier = Modifier.size(14.dp))
                        Text("منصة الورق المغربية", style = MaterialTheme.typography.labelSmall, color = MoroccanGoldLight)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "مرحباً ${profile?.displayName ?: "بك"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryText
                    )
                    Text(
                        text = "اختر طاولتك وابدأ التحدي ضد الذكاء الاصطناعي أو أصدقائك",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSage
                    )
                }
            }
        }

        // Player Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.EmojiEvents,
                    iconTint = MoroccanGoldLight,
                    value = "${profile?.rating ?: 1000}",
                    label = "التصنيف"
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = AmberGlow,
                    value = "${profile?.winStreak ?: 0}",
                    label = "سلسلة الفوز"
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Groups,
                    iconTint = ForestSuccess,
                    value = "${profile?.wins ?: 0}/${profile?.totalMatches ?: 0}",
                    label = "الانتصارات"
                )
            }
        }

        // Pending challenge banner if any
        if (pendingInvitesCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenMultiplayer)
                        .testTag("pending_invites_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = MoroccanGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MoroccanGold)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "لديك $pendingInvitesCount تحدي مباشر جديد!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MoroccanGoldLight
                            )
                            Text(
                                text = "اضغط لقبول الدعوة والانضمام للطاولة الخاصة",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IvoryText
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MoroccanGold
                        ) {
                            Text(
                                text = "$pendingInvitesCount",
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Playable Games Section
        item {
            GoldSectionTitle(
                title = "الطاولات الجاهزة للعب",
                subtitle = "محركات مستقلة بقواعد مغربية حقيقية قابلة للتعديل"
            )
        }

        items(GameRegistry.playableGames, key = { it.name }) { game ->
            GameShowcaseCard(
                gameType = game,
                onPlayNow = { onQuickPlayAi(game) },
                onConfigure = { onOpenRulesSetup(game) }
            )
        }

        // Online & Leaderboard quick actions
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenMultiplayer)
            ) {
                AsyncImage(
                    model = R.drawable.img_zellige_banner,
                    contentDescription = "العب عبر الإنترنت",
                    placeholder = zelligePreview,
                    error = zelligePreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(EmeraldDeep.copy(alpha = 0.78f))
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("اللعب الجماعي والغرف الخاصة", style = MaterialTheme.typography.titleLarge, color = MoroccanGoldLight)
                            Text("أنشئ غرفة وشارك رمزها أو ادخل غرفة عامة فوراً", style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                        }
                        Surface(shape = CircleShape, color = MoroccanGold) {
                            Icon(Icons.Rounded.Groups, "أونلاين", tint = EmeraldDeep, modifier = Modifier.padding(10.dp).size(24.dp))
                        }
                    }
                }
            }
        }

        // Extensible Roadmap (Non-clickable informational cards)
        item {
            GoldSectionTitle(
                title = "قريباً على المنصة",
                subtitle = "بنية قابلة للتوسع لإضافة ألعاب ورق مغربية جديدة"
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(GameRegistry.roadmapGames) { item ->
                    Surface(
                        modifier = Modifier.width(190.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldSalon.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("قريباً", style = MaterialTheme.typography.labelSmall, color = MoroccanGoldLight)
                            Text(item.titleAr, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                            Text(item.subtitleAr, style = MaterialTheme.typography.bodyMedium, color = MutedSage, maxLines = 2)
                            Text(item.deckInfoAr, style = MaterialTheme.typography.labelSmall, color = MutedSage)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    value: String,
    label: String
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = EmeraldCardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, label, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = IvoryText)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSage)
        }
    }
}

@Composable
private fun GameShowcaseCard(
    gameType: GameType,
    onPlayNow: () -> Unit,
    onConfigure: () -> Unit
) {
    val previewCards = when (gameType) {
        GameType.RONDA -> listOf(
            Card("COINS_7", SpanishSuit.COINS.name, 7, true),
            Card("SWORDS_12", SpanishSuit.SWORDS.name, 12, true),
            Card("CUPS_1", SpanishSuit.CUPS.name, 1, true)
        )
        GameType.CHKOBA -> listOf(
            Card("COINS_7", SpanishSuit.COINS.name, 7, true),
            Card("COINS_6", SpanishSuit.COINS.name, 6, true),
            Card("CLUBS_10", SpanishSuit.CLUBS.name, 10, true)
        )
        GameType.RAMI -> listOf(
            Card("HEARTS_1", RamiSuit.HEARTS.name, 1, false),
            Card("SPADES_13", RamiSuit.SPADES.name, 13, false),
            Card("JOKER_1", RamiSuit.JOKER.name, 0, false, true)
        )
    }

    val isFeatured = gameType == GameType.RONDA

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${gameType.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        color = if (isFeatured) EmeraldCardSurface else EmeraldSalon,
        border = BorderStroke(
            width = if (isFeatured) 1.5.dp else 1.dp,
            color = if (isFeatured) MoroccanGold.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = if (isFeatured) 8.dp else 3.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = gameType.titleAr,
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (isFeatured) MoroccanGoldLight else IvoryText
                        )
                        if (isFeatured) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MoroccanGold.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "اللعبة الرئيسية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MoroccanGoldLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = gameType.subtitleAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSage
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${gameType.deckLabelAr} • ${gameType.playersLabelAr}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MoroccanGoldLight.copy(alpha = 0.9f)
                    )
                }
                Spacer(Modifier.width(10.dp))
                MiniCardRow(cards = previewCards)
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPlayNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFeatured) MoroccanGold else ForestSuccess,
                        contentColor = EmeraldDeep
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_now_${gameType.name.lowercase()}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("العب الآن", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onConfigure,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MoroccanGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("configure_${gameType.name.lowercase()}")
                ) {
                    Icon(Icons.Rounded.Tune, null, tint = MoroccanGoldLight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("القواعد والغرف", color = MoroccanGoldLight)
                }
            }
        }
    }
}
