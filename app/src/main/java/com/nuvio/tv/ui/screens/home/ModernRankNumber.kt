package com.nuvio.tv.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

/** Ranks get a number only up to this position, as in a "Top 25" row. */
internal const val MODERN_RANK_LIMIT = 25

/**
 * Lays a big solid rank number to the left of [card]. The number sits on the card's
 * bottom edge, about half as tall as the card, and runs slightly under the card,
 * which is drawn on top of it.
 */
@Composable
internal fun ModernRankedCard(
    rank: Int,
    cardHeight: Dp,
    card: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val fontSize = with(density) { (cardHeight * 0.66f).toSp() }
    // Room left for the digits beside the card; the rest runs under the card.
    val digitsWidth = cardHeight * if (rank >= 10) 0.5f else 0.25f
    val style = remember(fontSize) {
        TextStyle(
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.06).em,
            color = Color(0xFFDADADA),
            shadow = Shadow(color = Color.Black.copy(alpha = 0.55f), offset = Offset(0f, 6f), blurRadius = 18f)
        )
    }
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .width(digitsWidth)
                .height(cardHeight),
            contentAlignment = Alignment.BottomStart
        ) {
            Text(
                text = rank.toString(),
                style = style,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    // The line box leaves room under the digits; drop them onto the card's base.
                    .offset(y = cardHeight * 0.1f)
            )
        }
        card()
    }
}

private val TIMELINE_YEAR_REGEX = Regex("""(19|20)\d{2}""")

internal fun timelineYear(releaseInfo: String?, released: String?): String? =
    releaseInfo?.let { TIMELINE_YEAR_REGEX.find(it)?.value } ?: released?.let { TIMELINE_YEAR_REGEX.find(it)?.value }

/**
 * Puts [card] over a timeline: one line runs under the whole row with a dot under each
 * card. The focused card's dot turns accent-coloured and shows its year in a pill.
 */
@Composable
internal fun ModernTimelineCard(
    year: String?,
    itemSpacing: Dp,
    card: @Composable () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val accent = NuvioTheme.colors.Secondary
    val lineColor = Color.White.copy(alpha = 0.22f)
    val dotColor by animateColorAsState(
        targetValue = if (focused) accent else Color.White.copy(alpha = 0.55f),
        animationSpec = tween(220),
        label = "timelineDot"
    )
    val dotSize by animateDpAsState(if (focused) 12.dp else 7.dp, tween(220), label = "timelineDotSize")
    Column(
        modifier = Modifier
            .onFocusChanged { focused = it.hasFocus }
            .drawBehind {
                // The line runs across this card and half the gap on each side, so the
                // segments of neighbouring cards join into one line.
                val y = size.height - TIMELINE_STRIP_HEIGHT.toPx() + TIMELINE_LINE_Y.toPx()
                val extra = itemSpacing.toPx() / 2f + 1f
                drawLine(
                    color = lineColor,
                    start = Offset(-extra, y),
                    end = Offset(size.width + extra, y),
                    strokeWidth = 1.5.dp.toPx()
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        card()
        Box(
            modifier = Modifier.height(TIMELINE_STRIP_HEIGHT),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .padding(top = TIMELINE_LINE_Y - dotSize / 2)
                    .size(dotSize)
                    .background(dotColor, CircleShape)
            )
            if (focused && year != null) {
                Text(
                    text = year,
                    color = NuvioTheme.colors.OnSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(top = TIMELINE_LINE_Y + 10.dp)
                        .background(accent, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 1.dp)
                )
            }
        }
    }
}

private val TIMELINE_STRIP_HEIGHT = 46.dp
private val TIMELINE_LINE_Y = 14.dp
