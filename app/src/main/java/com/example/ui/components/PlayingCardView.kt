package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.Card
import com.example.game.core.RamiSuit
import com.example.game.core.SpanishSuit
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldSalon
import com.example.ui.theme.IvoryCard
import com.example.ui.theme.IvoryWarm
import com.example.ui.theme.MoroccanGold
import com.example.ui.theme.MoroccanGoldLight
import com.example.ui.theme.SuitClubsColor
import com.example.ui.theme.SuitCoinsColor
import com.example.ui.theme.SuitCupsColor
import com.example.ui.theme.SuitSwordsColor
import com.example.ui.theme.TerracottaRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 68.dp,
    height: Dp = 100.dp,
    selected: Boolean = false,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val liftY by animateDpAsState(
        targetValue = if (selected) (-10).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "card_lift"
    )
    val borderColor = when {
        selected -> MoroccanGoldLight
        highlighted -> MoroccanGold
        else -> Color(0xFFD7CCB2)
    }
    val borderWidth = if (selected || highlighted) 2.5.dp else 1.dp
    val accentColor = suitColor(card)
    val shape = RoundedCornerShape(10.dp)

    Surface(
        modifier = modifier
            .offset(y = liftY)
            .size(width = width, height = height)
            .shadow(if (selected) 10.dp else 4.dp, shape)
            .clip(shape)
            .testTag("card_${card.id}")
            .semantics { contentDescription = card.shortDescription() }
            .then(
                if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = IvoryCard,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(IvoryCard, IvoryWarm))
                )
                .padding(4.dp)
        ) {
            // Top-left rank + miniature mark (always LTR inside card face)
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rankLabel,
                    color = accentColor,
                    fontSize = if (width < 58.dp) 12.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp
                )
                if (!card.isSpanish && !card.isJoker) {
                    Text(
                        text = card.ramiSuit.symbol,
                        color = accentColor,
                        fontSize = if (width < 58.dp) 10.sp else 12.sp,
                        lineHeight = 11.sp
                    )
                }
            }

            // Center emblem
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (width < 58.dp) 28.dp else 38.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    card.isJoker -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawMoroccanStar(MoroccanGold, TerracottaRed)
                        }
                    }
                    card.isSpanish -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawSpanishSuitEmblem(card.spanishSuit, accentColor)
                        }
                    }
                    else -> {
                        Text(
                            text = card.ramiSuit.symbol,
                            color = accentColor,
                            fontSize = if (width < 58.dp) 22.sp else 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom subtle Arabic/value tag for Spanish cards
            if (card.isSpanish && width >= 54.dp) {
                Text(
                    text = card.spanishSuit.arabicName,
                    color = accentColor.copy(alpha = 0.85f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else {
                Text(
                    text = card.rankLabel,
                    color = accentColor.copy(alpha = 0.85f),
                    fontSize = if (width < 58.dp) 10.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
    }
}

@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 44.dp,
    height: Dp = 64.dp
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(3.dp, shape)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(EmeraldSalon, EmeraldDeep))
            )
            .border(1.5.dp, MoroccanGold.copy(alpha = 0.78f), shape)
            .padding(4.dp)
            .border(0.75.dp, MoroccanGold.copy(alpha = 0.38f), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(width * 0.55f)) {
            drawMoroccanStar(MoroccanGold.copy(alpha = 0.85f), MoroccanGold.copy(alpha = 0.2f))
        }
    }
}

@Composable
fun MiniCardRow(cards: List<Card>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((-14).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cards.forEach { card ->
            PlayingCardView(card = card, width = 44.dp, height = 64.dp)
        }
    }
}

private fun suitColor(card: Card): Color = when {
    card.isJoker -> TerracottaRed
    card.isSpanish -> when (card.spanishSuit) {
        SpanishSuit.COINS -> SuitCoinsColor
        SpanishSuit.CUPS -> SuitCupsColor
        SpanishSuit.SWORDS -> SuitSwordsColor
        SpanishSuit.CLUBS -> SuitClubsColor
    }
    else -> when (card.ramiSuit) {
        RamiSuit.HEARTS, RamiSuit.DIAMONDS -> TerracottaRed
        RamiSuit.CLUBS, RamiSuit.SPADES -> CharcoalInk
        RamiSuit.JOKER -> TerracottaRed
    }
}

private fun DrawScope.drawSpanishSuitEmblem(suit: SpanishSuit, color: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    when (suit) {
        SpanishSuit.COINS -> {
            val r = w * 0.42f
            drawCircle(color = MoroccanGoldLight, radius = r, center = Offset(cx, cy))
            drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(width = w * 0.08f))
            // Sunburst rays
            val inner = r * 0.55f
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                drawLine(
                    color = color,
                    start = Offset(cx + (cos(angle) * inner * 0.4f).toFloat(), cy + (sin(angle) * inner * 0.4f).toFloat()),
                    end = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                    strokeWidth = w * 0.06f
                )
            }
        }
        SpanishSuit.CUPS -> {
            val cup = Path().apply {
                moveTo(w * 0.2f, h * 0.16f)
                lineTo(w * 0.8f, h * 0.16f)
                quadraticTo(w * 0.78f, h * 0.56f, w * 0.5f, h * 0.58f)
                quadraticTo(w * 0.22f, h * 0.56f, w * 0.2f, h * 0.16f)
                close()
            }
            drawPath(cup, color = color)
            drawRect(color = MoroccanGold, topLeft = Offset(w * 0.43f, h * 0.56f), size = Size(w * 0.14f, h * 0.22f))
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.24f, h * 0.76f),
                size = Size(w * 0.52f, h * 0.12f)
            )
        }
        SpanishSuit.SWORDS -> {
            val blade = Path().apply {
                moveTo(cx, h * 0.08f)
                lineTo(w * 0.64f, h * 0.58f)
                lineTo(w * 0.54f, h * 0.64f)
                lineTo(w * 0.46f, h * 0.64f)
                lineTo(w * 0.36f, h * 0.58f)
                close()
            }
            drawPath(blade, color = color)
            drawRect(color = MoroccanGold, topLeft = Offset(w * 0.2f, h * 0.62f), size = Size(w * 0.6f, h * 0.09f))
            drawRect(color = color, topLeft = Offset(w * 0.44f, h * 0.71f), size = Size(w * 0.12f, h * 0.18f))
            drawCircle(color = MoroccanGold, radius = w * 0.09f, center = Offset(cx, h * 0.9f))
        }
        SpanishSuit.CLUBS -> {
            val club = Path().apply {
                moveTo(w * 0.36f, h * 0.14f)
                quadraticTo(cx, h * 0.06f, w * 0.64f, h * 0.14f)
                lineTo(w * 0.58f, h * 0.88f)
                lineTo(w * 0.42f, h * 0.88f)
                close()
            }
            drawPath(club, color = color)
            drawCircle(color = MoroccanGold, radius = w * 0.09f, center = Offset(cx, h * 0.34f))
            drawCircle(color = color.copy(alpha = 0.7f), radius = w * 0.1f, center = Offset(w * 0.28f, h * 0.46f))
            drawCircle(color = color.copy(alpha = 0.7f), radius = w * 0.1f, center = Offset(w * 0.72f, h * 0.46f))
        }
    }
}

private fun DrawScope.drawMoroccanStar(strokeColor: Color, fillColor: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.42f
    val square1 = Path().apply {
        addRect(androidx.compose.ui.geometry.Rect(cx - r * 0.75f, cy - r * 0.75f, cx + r * 0.75f, cy + r * 0.75f))
    }
    val pts = (0 until 4).map { i ->
        val angle = i * (PI / 2.0)
        Offset(cx + (cos(angle) * r * 1.05f).toFloat(), cy + (sin(angle) * r * 1.05f).toFloat())
    }
    val square2 = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        lineTo(pts[1].x, pts[1].y)
        lineTo(pts[2].x, pts[2].y)
        lineTo(pts[3].x, pts[3].y)
        close()
    }
    drawPath(square1, color = fillColor)
    drawPath(square2, color = fillColor)
    drawPath(square1, color = strokeColor, style = Stroke(width = size.minDimension * 0.07f))
    drawPath(square2, color = strokeColor, style = Stroke(width = size.minDimension * 0.07f))
}

@Composable
fun MoroccanStarBadge(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawMoroccanStar(MoroccanGold, MoroccanGold.copy(alpha = 0.25f))
    }
}

@Composable
fun FeltTableSurface(
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF145843), EmeraldSalon, EmeraldDeep)
                )
            )
    ) {
        content()
    }
}

@Composable
fun GoldSectionTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MoroccanStarBadge(size = 18.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MoroccanGoldLight
            )
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
