package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.MatchRecord
import com.example.data.MoroccanCities
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.game.core.GameType
import com.example.ui.components.GoldSectionTitle
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNight
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.ForestSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage
import com.example.ui.theme.RoyalSapphire
import com.example.ui.theme.TerracottaRed

@Composable
fun ProfileScreen(
    profileState: UiState<PlayerProfile?>,
    matchHistoryState: UiState<List<MatchRecord>>,
    busy: Boolean,
    onSaveProfile: (displayName: String, city: String) -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val profile = (profileState as? UiState.Success)?.data

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GoldSectionTitle(
                title = "حساب اللاعب والإحصائيات",
                subtitle = "سجلك التنافسي المحفوظ سحابياً في Firestore"
            )
        }

        // Player card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = EmeraldCardSurface,
                border = BorderStroke(1.5.dp, MoroccanGold.copy(alpha = 0.65f))
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(
                            modifier = Modifier.size(68.dp),
                            shape = CircleShape,
                            color = EmeraldSalon,
                            border = BorderStroke(2.dp, MoroccanGold)
                        ) {
                            if (!profile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile?.photoUrl,
                                    contentDescription = "صورة اللاعب",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Person, null, tint = MoroccanGoldLight, modifier = Modifier.size(34.dp))
                                }
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "لاعب مغربي",
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryText
                            )
                            Text(
                                text = profile?.preferredCity ?: "الدار البيضاء",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSage
                            )
                            Text(
                                text = "التصنيف: ${profile?.rating ?: 1000} نقطة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MoroccanGoldLight
                            )
                        }

                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            enabled = profile != null && !busy,
                            border = BorderStroke(1.dp, MoroccanGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp).testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, "تعديل", tint = MoroccanGoldLight, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ProfileStatBadge("${profile?.wins ?: 0}", "فوز", ForestSuccess)
                        ProfileStatBadge("${profile?.losses ?: 0}", "خسارة", TerracottaRed)
                        ProfileStatBadge("${profile?.winRatePercent ?: 0}%", "نسبة الفوز", MoroccanGoldLight)
                        ProfileStatBadge("${profile?.bestStreak ?: 0}", "أفضل سلسلة", AmberGlow)
                    }
                }
            }
        }

        // Game breakdown chart (Compose Canvas)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = EmeraldSalon,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("الانتصارات حسب اللعبة", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)
                    val rw = (profile?.rondaWins ?: 0L).toFloat()
                    val cw = (profile?.chkobaWins ?: 0L).toFloat()
                    val rm = (profile?.ramiWins ?: 0L).toFloat()
                    val maxVal = maxOf(1f, rw, cw, rm)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        BarStat("الروندا", rw.toInt(), rw / maxVal, MoroccanGold)
                        BarStat("الشكوبا", cw.toInt(), cw / maxVal, ForestSuccess)
                        BarStat("الرامي", rm.toInt(), rm / maxVal, RoyalSapphire)
                    }
                }
            }
        }

        // Recent Matches
        item {
            GoldSectionTitle(title = "سجل المباريات الأخيرة")
        }

        when (matchHistoryState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MoroccanGold)
                }
            }
            is UiState.Error -> item {
                Text(matchHistoryState.message, color = TerracottaRed)
            }
            is UiState.Success -> {
                val list = matchHistoryState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = EmeraldSalon.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.History, null, tint = MutedSage, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.height(6.dp))
                                Text("لا توجد مباريات مسجلة بعد", color = IvoryText)
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id.ifBlank { "${it.gameType}_${it.playerScore}_${it.opponentScore}_${it.createdAt}" } }) { rec ->
                        MatchRecordRow(rec)
                    }
                }
            }
        }

        // Sign Out button
        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, TerracottaRed.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = TerracottaRed)
                Spacer(Modifier.width(8.dp))
                Text("تسجيل الخروج", color = TerracottaRed, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showEditDialog && profile != null) {
        var nameInput by remember { mutableStateOf(profile.displayName) }
        var cityInput by remember { mutableStateOf(profile.preferredCity ?: MoroccanCities.list.first()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = EmeraldNight,
            title = { Text("تعديل الملف الشخصي", color = MoroccanGoldLight) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(40) },
                        label = { Text("اسم اللاعب") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MoroccanGold,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                    Text("المدينة", style = MaterialTheme.typography.labelLarge, color = MutedSage)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MoroccanCities.list) { city ->
                            FilterChip(
                                selected = cityInput == city,
                                onClick = { cityInput = city },
                                label = { Text(city) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoroccanGold,
                                    selectedLabelColor = EmeraldDeep,
                                    containerColor = EmeraldCardSurface,
                                    labelColor = IvoryText
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(nameInput, cityInput)
                        showEditDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = MoroccanGold, contentColor = EmeraldDeep)
                ) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("إلغاء", color = MutedSage) }
            }
        )
    }
}

@Composable
private fun ProfileStatBadge(value: String, label: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSage)
    }
}

@Composable
private fun BarStat(label: String, count: Int, ratio: Float, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(84.dp)) {
        Text("$count", style = MaterialTheme.typography.titleMedium, color = IvoryText)
        Spacer(Modifier.height(4.dp))
        Canvas(modifier = Modifier.width(38.dp).height(76.dp)) {
            drawRoundRect(
                color = EmeraldDeep,
                cornerRadius = CornerRadius(10f, 10f),
                size = size
            )
            val barH = (size.height * ratio.coerceIn(0.08f, 1f))
            drawRoundRect(
                color = color,
                topLeft = Offset(0f, size.height - barH),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MutedSage)
    }
}

@Composable
private fun MatchRecordRow(record: MatchRecord) {
    val game = GameType.fromString(record.gameType)
    val resultColor = when (record.result) {
        "WIN" -> ForestSuccess
        "LOSS" -> TerracottaRed
        else -> AmberGlow
    }
    val resultLabel = when (record.result) {
        "WIN" -> "فوز"
        "LOSS" -> "خسارة"
        else -> "تعادل"
    }
    val deltaPrefix = if (record.ratingDelta >= 0) "+" else ""
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EmeraldCardSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("${game.titleAr} ضد ${record.opponentName}", style = MaterialTheme.typography.titleMedium, color = IvoryText)
                Text("النتيجة: ${record.playerScore} - ${record.opponentScore}", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(shape = RoundedCornerShape(50.dp), color = resultColor.copy(alpha = 0.2f)) {
                    Text(
                        resultLabel,
                        color = resultColor,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    "$deltaPrefix${record.ratingDelta} تصنيف",
                    style = MaterialTheme.typography.labelSmall,
                    color = MoroccanGoldLight
                )
            }
        }
    }
}
