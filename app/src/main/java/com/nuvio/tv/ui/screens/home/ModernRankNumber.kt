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
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.collectAsState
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

/** Titled strip cards are this much larger than the row's landscape cards. */
internal const val MODERN_STRIP_SCALE = 1.45f

/**
 * "Detailed poster": when [card] keeps focus for a moment, a panel slides open beside
 * it with genres, title, year, runtime, rating and plot.
 */
@Composable
internal fun ModernDetailedCard(
    meta: com.nuvio.tv.domain.model.MetaPreview,
    cardHeight: Dp,
    panelWidth: Dp,
    card: @Composable () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    // A short wait keeps fast D-pad scrolling from opening and closing every panel.
    androidx.compose.runtime.LaunchedEffect(focused) {
        if (focused) {
            kotlinx.coroutines.delay(DETAILED_PANEL_DELAY_MS)
            expanded = true
        } else {
            expanded = false
        }
    }
    Row(
        modifier = Modifier.onFocusChanged { focused = it.hasFocus },
        verticalAlignment = Alignment.Top
    ) {
        card()
        val lightMode by com.nuvio.tv.ui.theme.UiEffects.lightMode.collectAsState()
        androidx.compose.animation.AnimatedVisibility(
            visible = expanded,
            enter = if (lightMode) androidx.compose.animation.EnterTransition.None else
                androidx.compose.animation.expandHorizontally(tween(240)) + androidx.compose.animation.fadeIn(tween(240)),
            exit = if (lightMode) androidx.compose.animation.ExitTransition.None else
                androidx.compose.animation.shrinkHorizontally(tween(180)) + androidx.compose.animation.fadeOut(tween(120))
        ) {
            DetailedPanel(meta = meta, width = panelWidth, height = cardHeight)
        }
    }
}

@Composable
private fun DetailedPanel(
    meta: com.nuvio.tv.domain.model.MetaPreview,
    width: Dp,
    height: Dp
) {
    val accent = NuvioTheme.colors.Secondary
    val year = timelineYear(meta.releaseInfo, meta.released)
    val facts = remember(meta) {
        listOfNotNull(
            year,
            meta.runtime?.takeIf { it.isNotBlank() },
            meta.imdbRating?.takeIf { it > 0f }?.let { "★ " + String.format(java.util.Locale.US, "%.1f", it) }
        ).joinToString("  ·  ")
    }
    Column(
        modifier = Modifier
            .width(width)
            .height(height)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        if (meta.genres.isNotEmpty()) {
            Text(
                text = meta.genres.take(3).joinToString("  ·  ").uppercase(),
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.em,
                maxLines = 1
            )
        }
        Text(
            text = meta.name,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        if (facts.isNotEmpty()) {
            Text(text = facts, color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, maxLines = 1)
        }
        meta.description?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 14.sp,
                lineHeight = 19.sp,
                maxLines = 6,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

private const val DETAILED_PANEL_DELAY_MS = 800L

/** "4 / 20" position counter with a short accent line, shown at the end of a row header while it has focus. */
@Composable
internal fun androidx.compose.foundation.layout.RowScope.ModernRowCounter(
    indexState: MutableIntState,
    total: Int,
    hasMore: Boolean,
    bottomPadding: Dp
) {
    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
    val index = indexState.intValue
    if (index < 0 || total <= 0) return
    val accent = NuvioTheme.colors.Secondary
    Row(
        modifier = Modifier.padding(end = 52.dp, bottom = bottomPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(3.dp)
                .background(accent, RoundedCornerShape(2.dp))
        )
        Text(
            text = "${index + 1} / $total${if (hasMore) "+" else ""}",
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}
