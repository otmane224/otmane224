package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.chkoba.ChkobaCaptureMode
import com.example.game.chkoba.ChkobaRulesConfig
import com.example.game.core.Difficulty
import com.example.game.core.GameType
import com.example.game.rami.RamiRulesConfig
import com.example.game.ronda.RondaRulesConfig
import com.example.ui.theme.EmeraldCardSurface
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldNight
import com.example.ui.theme.ForestSuccess
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.MutedSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSetupSheet(
    gameType: GameType,
    difficulty: Difficulty,
    rondaRules: RondaRulesConfig,
    chkobaRules: ChkobaRulesConfig,
    ramiRules: RamiRulesConfig,
    onDifficultyChange: (Difficulty) -> Unit,
    onRondaRulesChange: (RondaRulesConfig) -> Unit,
    onChkobaRulesChange: (ChkobaRulesConfig) -> Unit,
    onRamiRulesChange: (RamiRulesConfig) -> Unit,
    onPlayAi: () -> Unit,
    onCreateOnlineRoom: (isPrivate: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldNight,
        contentColor = IvoryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "إعدادات طاولة ${gameType.titleAr}",
                style = MaterialTheme.typography.headlineMedium,
                color = MoroccanGoldLight
            )
            Text(
                text = "عدّل القواعد المحلية المغربية كما تحب، ثم العب ضد الذكاء الاصطناعي أو أنشئ غرفة أونلاين.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSage
            )

            // Difficulty selector
            Text("مستوى الذكاء الاصطناعي", style = MaterialTheme.typography.titleMedium, color = IvoryText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Difficulty.entries.forEach { diff ->
                    val selected = diff == difficulty
                    FilterChip(
                        selected = selected,
                        onClick = { onDifficultyChange(diff) },
                        label = { Text(diff.labelAr, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MoroccanGold,
                            selectedLabelColor = EmeraldDeep,
                            containerColor = EmeraldCardSurface,
                            labelColor = IvoryText
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("diff_chip_${diff.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            when (gameType) {
                GameType.RONDA -> RondaRulesEditor(rondaRules, onRondaRulesChange)
                GameType.CHKOBA -> ChkobaRulesEditor(chkobaRules, onChkobaRulesChange)
                GameType.RAMI -> RamiRulesEditor(ramiRules, onRamiRulesChange)
            }

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = onPlayAi,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoroccanGold,
                    contentColor = EmeraldDeep
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_ai_match_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(6.dp))
                Text("ابدأ ضد الذكاء (${difficulty.labelAr})", fontWeight = FontWeight.Bold)
            }

            if (gameType != GameType.RAMI) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCreateOnlineRoom(false) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ForestSuccess),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_public_room_button")
                    ) {
                        Icon(Icons.Rounded.Groups, null, tint = ForestSuccess)
                        Spacer(Modifier.width(6.dp))
                        Text("غرفة عامة", color = ForestSuccess)
                    }
                    OutlinedButton(
                        onClick = { onCreateOnlineRoom(true) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MoroccanGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_private_room_button")
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = MoroccanGoldLight)
                        Spacer(Modifier.width(6.dp))
                        Text("غرفة خاصة", color = MoroccanGoldLight)
                    }
                }
            } else {
                Text(
                    text = "ملاحظة: الرامي متاح حالياً ضد الذكاء الاصطناعي، واللعب الجماعي أونلاين متاح للروندا والشكوبا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSage
                )
            }
        }
    }
}

@Composable
private fun RondaRulesEditor(rules: RondaRulesConfig, onChange: (RondaRulesConfig) -> Unit) {
    Text("القواعد المغربية القابلة للتعديل (الروندا)", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)

    Text("نقاط الفوز بالمباراة", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(21, 41).forEach { target ->
            FilterChip(
                selected = rules.targetScore == target,
                onClick = { onChange(rules.copy(targetScore = target)) },
                label = { Text("$target نقطة") },
                colors = goldChipColors()
            )
        }
    }

    Text("نقاط الترينغا (3 أوراق متشابهة)", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5, 4).forEach { pts ->
            FilterChip(
                selected = rules.tringaPoints == pts,
                onClick = { onChange(rules.copy(tringaPoints = pts)) },
                label = { Text("$pts نقاط") },
                colors = goldChipColors()
            )
        }
    }

    RuleToggleRow("السماح بالتسلسل التصاعدي", "مثال: لعب 5 يأخذ 5 و 6 و 7 من الطاولة", rules.allowMesaChainCapture) {
        onChange(rules.copy(allowMesaChainCapture = it))
    }
    RuleToggleRow("احتساب الميسة (مسح الطاولة)", "نقطة إضافية عند إخلاء الطاولة قبل آخر ورقة", rules.enableMissa) {
        onChange(rules.copy(enableMissa = it))
    }
    RuleToggleRow("احتساب الاستي (الضرب المباشر)", "نقطة عند أخذ نفس الورقة التي وضعها الخصم للتو", rules.enableEsti) {
        onChange(rules.copy(enableEsti = it))
    }
    RuleToggleRow("منع تشابه الأوراق عند الافتتاح", "الأوراق الأربع الأولى على الطاولة كلها مختلفة", rules.strictNoPairTableStart) {
        onChange(rules.copy(strictNoPairTableStart = it))
    }
}

@Composable
private fun ChkobaRulesEditor(rules: ChkobaRulesConfig, onChange: (ChkobaRulesConfig) -> Unit) {
    Text("القواعد القابلة للتعديل (الشكوبا)", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)

    Text("نظام الالتقاط", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ChkobaCaptureMode.entries.forEach { mode ->
            Surface(
                onClick = { onChange(rules.copy(captureMode = mode)) },
                shape = RoundedCornerShape(12.dp),
                color = if (rules.captureMode == mode) MoroccanGold.copy(alpha = 0.2f) else EmeraldCardSurface,
                border = BorderStroke(1.dp, if (rules.captureMode == mode) MoroccanGold else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(mode.labelAr, style = MaterialTheme.typography.labelLarge, color = IvoryText)
                    Text(mode.descAr, style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                }
            }
        }
    }

    Text("نقاط الفوز", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(11, 16, 21).forEach { target ->
            FilterChip(
                selected = rules.targetScore == target,
                onClick = { onChange(rules.copy(targetScore = target)) },
                label = { Text("$target نقطة") },
                colors = goldChipColors()
            )
        }
    }

    RuleToggleRow("حيا (7 دهب)", "نقطة للاعب الذي يحصل على سبعة الدهب", rules.enableSevenOfCoins) {
        onChange(rules.copy(enableSevenOfCoins = it))
    }
    RuleToggleRow("برميلة (أكثر سبعات / ستات)", "نقطة لمن يجمع أكبر عدد من السبعات", rules.enableBermila) {
        onChange(rules.copy(enableBermila = it))
    }
    RuleToggleRow("ديناري (أكثر أوراق دهب)", "نقطة لمن يجمع أكثر من 5 أوراق دهب", rules.enableDinari) {
        onChange(rules.copy(enableDinari = it))
    }
    RuleToggleRow("السماح بشكوبا على آخر ورقة", "حسب قواعد بعض المناطق", rules.allowLastCardChkoba) {
        onChange(rules.copy(allowLastCardChkoba = it))
    }
}

@Composable
private fun RamiRulesEditor(rules: RamiRulesConfig, onChange: (RamiRulesConfig) -> Unit) {
    Text("القواعد القابلة للتعديل (الرامي)", style = MaterialTheme.typography.titleMedium, color = MoroccanGoldLight)

    Text("عتبة النزول الأول", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(51 to "51 نقطة", 41 to "41 نقطة", 0 to "نزول حر").forEach { (pts, label) ->
            FilterChip(
                selected = rules.openingThreshold == pts,
                onClick = { onChange(rules.copy(openingThreshold = pts)) },
                label = { Text(label) },
                colors = goldChipColors()
            )
        }
    }

    Text("عدد الجولات", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1, 3, 5).forEach { rounds ->
            FilterChip(
                selected = rules.targetRounds == rounds,
                onClick = { onChange(rules.copy(targetRounds = rounds)) },
                label = { Text("$rounds جولات") },
                colors = goldChipColors()
            )
        }
    }

    RuleToggleRow("إدراج أوراق الجوكر (2 جوكر)", "تستخدم لإكمال التشكيلات والسلاسل", rules.jokersCount > 0) {
        onChange(rules.copy(jokersCount = if (it) 2 else 0))
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = IvoryText)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSage)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EmeraldDeep,
                checkedTrackColor = MoroccanGold,
                uncheckedThumbColor = MutedSage,
                uncheckedTrackColor = EmeraldCardSurface
            )
        )
    }
}

@Composable
private fun goldChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MoroccanGold,
    selectedLabelColor = EmeraldDeep,
    containerColor = EmeraldCardSurface,
    labelColor = IvoryText
)
