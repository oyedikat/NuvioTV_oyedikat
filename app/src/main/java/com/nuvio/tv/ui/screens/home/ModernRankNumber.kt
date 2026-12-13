package com.nuvio.tv.ui.screens.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

/** Ranks get a number only up to this position, as in a "Top 10" row. */
internal const val MODERN_RANK_LIMIT = 10

/**
 * Lays a large outlined rank number to the left of [card], Top 10 style. The number is
 * as tall as the card, drawn in the current accent, and tucked slightly under the card.
 */
@Composable
internal fun ModernRankedCard(
    rank: Int,
    cardHeight: Dp,
    card: @Composable () -> Unit
) {
    val accent = NuvioTheme.colors.Secondary
    val background = NuvioTheme.colors.Background
    val density = LocalDensity.current
    // Two digits need about twice the room of one, or "10" spills onto the previous card.
    val digitWidth = cardHeight * if (rank >= 10) 0.9f else 0.42f
    val fontSize = with(density) { (cardHeight * 1.02f).toSp() }
    val strokePx = with(density) { (cardHeight * 0.018f).toPx() }.coerceAtLeast(2f)
    val outline = remember(fontSize, strokePx, accent) {
        TextStyle(
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.08).em,
            lineHeight = fontSize,
            brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.35f))),
            drawStyle = Stroke(width = strokePx)
        )
    }
    val fill = remember(fontSize, background) {
        TextStyle(
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.08).em,
            lineHeight = fontSize,
            color = background.copy(alpha = 0.85f)
        )
    }
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .width(digitWidth)
                .height(cardHeight),
            contentAlignment = Alignment.BottomEnd
        ) {
            val numberModifier = Modifier.wrapContentWidth(align = Alignment.End, unbounded = true)
            Text(text = rank.toString(), style = fill, maxLines = 1, softWrap = false, modifier = numberModifier)
            Text(text = rank.toString(), style = outline, maxLines = 1, softWrap = false, modifier = numberModifier)
        }
        card()
    }
}
