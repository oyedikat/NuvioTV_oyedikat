package com.nuvio.tv.ui.screens.collection

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.nuvio.tv.R
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.PosterCardStyle
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.accentFocusBorder
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

/** How a collection tab lays out its titles. */
internal enum class CollectionViewStyle { GRID, TOP10, MOSAIC, DECADES }

/** Remembers the last chosen collection view on this device. */
internal object CollectionViewPrefs {
    private const val PREFS = "collection_view"
    private const val KEY = "style"

    fun get(context: Context): CollectionViewStyle =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null)
            ?.let { name -> CollectionViewStyle.entries.firstOrNull { it.name == name } }
            ?: CollectionViewStyle.GRID

    fun set(context: Context, style: CollectionViewStyle) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, style.name).apply()
    }

    fun sortByDate(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SORT, false)

    fun setSortByDate(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_SORT, enabled).apply()
    }

    private const val KEY_SORT = "sort_by_date"
}

private val YEAR = Regex("""(19|20)\d{2}""")

internal fun MetaPreview.yearOrNull(): Int? =
    (releaseInfo?.let { YEAR.find(it)?.value } ?: released?.let { YEAR.find(it)?.value })?.toIntOrNull()

/** Chips that switch the collection view: grid, mosaic, decades. */
@Composable
internal fun CollectionViewSwitcher(
    current: CollectionViewStyle,
    onSelect: (CollectionViewStyle) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        CollectionViewStyle.entries.forEach { style ->
            val selected = style == current
            var focused by remember { mutableStateOf(false) }
            val shape = RoundedCornerShape(50)
            Card(
                onClick = { onSelect(style) },
                modifier = Modifier.onFocusChanged { focused = it.isFocused },
                shape = CardDefaults.shape(shape),
                scale = CardDefaults.scale(focusedScale = 1.04f),
                colors = CardDefaults.colors(
                    containerColor = if (selected) NuvioTheme.colors.Secondary else NuvioTheme.colors.BackgroundCard,
                    focusedContainerColor = if (selected) NuvioTheme.colors.Secondary else NuvioTheme.colors.BackgroundElevated
                ),
                border = CardDefaults.border(
                    focusedBorder = Border(accentFocusBorder(2.dp, focused), shape = shape)
                )
            ) {
                Text(
                    text = stringResource(
                        when (style) {
                            CollectionViewStyle.GRID -> R.string.collection_view_grid
                            CollectionViewStyle.TOP10 -> R.string.collection_view_top10
                            CollectionViewStyle.MOSAIC -> R.string.collection_view_mosaic
                            CollectionViewStyle.DECADES -> R.string.collection_view_decades
                        }
                    ),
                    color = if (selected) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/** Right-hand panel with the focused title: logo or name, facts, genres, rating, plot. */
@Composable
internal fun CollectionInfoPanel(meta: MetaPreview?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .width(320.dp)
            .fillMaxHeight()
            .padding(start = 8.dp, end = NuvioTheme.spacing.xxxl, top = NuvioTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (meta == null) return@Column
        var logoFailed by remember(meta.logo) { mutableStateOf(false) }
        if (!meta.logo.isNullOrBlank() && !logoFailed) {
            AsyncImage(
                model = meta.logo,
                contentDescription = meta.name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                onError = { logoFailed = true },
                modifier = Modifier.fillMaxWidth().height(72.dp)
            )
        } else {
            Text(
                text = meta.name,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        val facts = listOfNotNull(
            meta.yearOrNull()?.toString(),
            meta.runtime?.takeIf { it.isNotBlank() }
        ).joinToString(" · ")
        if (facts.isNotEmpty()) Text(facts, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp)
        if (meta.genres.isNotEmpty()) {
            Text(
                text = meta.genres.take(3).joinToString(" · "),
                color = NuvioTheme.colors.Secondary,
                fontSize = 14.sp,
                maxLines = 1
            )
        }
        meta.imdbRating?.takeIf { it > 0f }?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "IMDb",
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .background(Color(0xFFF5C518), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
                Text(String.format(Locale.getDefault(), "%.1f", rating), color = Color.White, fontSize = 15.sp)
            }
        }
        meta.description?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                lineHeight = 21.sp,
                maxLines = 9,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Calls [onLoadMore] when the grid gets close to its end. */
@Composable
private fun LoadMoreWhenNearEnd(state: androidx.compose.foundation.lazy.grid.LazyGridState, itemCount: Int, onLoadMore: () -> Unit) {
    LaunchedEffect(state, itemCount) {
        snapshotFlow {
            (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) to state.layoutInfo.totalItemsCount
        }.distinctUntilChanged().collect { (last, total) ->
            if (total > 0 && last >= total - 8) onLoadMore()
        }
    }
}

/**
 * Mosaic: landscape tiles of mixed size, every few titles a wide one, with the name
 * (or logo) over the artwork.
 */
@Composable
internal fun CollectionMosaicGrid(
    items: List<MetaPreview>,
    onOpen: (MetaPreview) -> Unit,
    onFocused: (MetaPreview) -> Unit,
    onLoadMore: () -> Unit
) {
    val state = rememberLazyGridState()
    LoadMoreWhenNearEnd(state, items.size, onLoadMore)
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = NuvioTheme.spacing.xxxl,
            end = NuvioTheme.spacing.md,
            top = NuvioTheme.spacing.lg,
            bottom = NuvioTheme.spacing.xxxl
        ),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        itemsIndexed(
            items = items,
            key = { index, item -> "${item.id}_$index" },
            span = { index, _ -> GridItemSpan(if (isWideMosaicTile(index)) 2 else 1) }
        ) { index, item ->
            MosaicTile(
                item = item,
                wide = isWideMosaicTile(index),
                onClick = { onOpen(item) },
                onFocused = { onFocused(item) }
            )
        }
    }
}

// In rows of three: a wide tile then a small one, then three small, then small + wide.
private fun isWideMosaicTile(index: Int): Boolean = when (index % 7) {
    0, 6 -> true
    else -> false
}

@Composable
private fun MosaicTile(
    item: MetaPreview,
    wide: Boolean,
    onClick: () -> Unit,
    onFocused: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            },
        shape = CardDefaults.shape(shape),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        colors = CardDefaults.colors(containerColor = NuvioTheme.colors.BackgroundCard),
        border = CardDefaults.border(focusedBorder = Border(accentFocusBorder(2.dp, focused), shape = shape))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = item.background ?: item.landscapePoster ?: item.poster,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawRect(
                            Brush.verticalGradient(
                                0.35f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    }
            )
            var logoFailed by remember(item.logo) { mutableStateOf(false) }
            if (wide && !item.logo.isNullOrBlank() && !logoFailed) {
                AsyncImage(
                    model = item.logo,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { logoFailed = true },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                        .fillMaxWidth(0.55f)
                        .height(52.dp)
                )
            } else {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = if (wide) 20.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                )
            }
        }
    }
}

private fun decadeLabel(decade: Int): String {
    if (Locale.getDefault().language != "tr") return "${decade}s"
    // Turkish suffix follows how the number is read: 2020 "yirmi"-ler, 2010 "on"-lar.
    val back = when (decade % 100) {
        10, 30, 40, 60, 90 -> true
        else -> false
    }
    return if (decade % 100 == 0) "$decade'ler" else "$decade'" + if (back) "lar" else "ler"
}

/** Titles grouped by decade, newest first, each under a heading with a count. */
@Composable
internal fun CollectionDecadeGrid(
    items: List<MetaPreview>,
    posterCardStyle: PosterCardStyle,
    isItemWatched: (MetaPreview) -> Boolean,
    onOpen: (MetaPreview) -> Unit,
    onFocused: (MetaPreview) -> Unit,
    onLongPress: (MetaPreview) -> Unit,
    onLoadMore: () -> Unit
) {
    val groups = remember(items) {
        items.groupBy { it.yearOrNull()?.let { year -> year / 10 * 10 } }
            .toList()
            .sortedWith(compareByDescending<Pair<Int?, List<MetaPreview>>> { it.first ?: Int.MIN_VALUE })
    }
    val otherLabel = stringResource(R.string.collection_decade_other)
    val state = rememberLazyGridState()
    LoadMoreWhenNearEnd(state, items.size, onLoadMore)
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = posterCardStyle.width),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = NuvioTheme.spacing.xxxl,
            end = NuvioTheme.spacing.md,
            top = NuvioTheme.spacing.sm,
            bottom = NuvioTheme.spacing.xxxl
        ),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)
    ) {
        groups.forEach { (decade, titles) ->
            item(key = "decade_$decade", span = { GridItemSpan(maxLineSpan) }) {
                DecadeHeader(
                    label = decade?.let(::decadeLabel) ?: otherLabel,
                    count = titles.size
                )
            }
            itemsIndexed(titles, key = { index, item -> "${decade}_${item.id}_$index" }) { _, item ->
                GridContentCard(
                    item = item,
                    posterCardStyle = posterCardStyle,
                    isWatched = isItemWatched(item),
                    showReleaseInfo = true,
                    onFocused = { onFocused(item) },
                    onClick = { onOpen(item) },
                    onLongPress = { onLongPress(item) }
                )
            }
        }
    }
}

@Composable
private fun DecadeHeader(label: String, count: Int) {
    val accent = NuvioTheme.colors.Secondary
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(4.dp).height(30.dp).background(accent, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(12.dp))
        Text(label, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.collection_decade_count, count),
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp
        )
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.15f))
        )
    }
}

/** Release date as a sortable key: the ISO date when known, else the year. */
private fun MetaPreview.dateKey(): String =
    released?.takeIf { it.length >= 10 }?.substring(0, 10)
        ?: yearOrNull()?.let { "$it-00-00" }
        ?: ""

/** Newest first; titles without a date go last. */
internal fun List<MetaPreview>.sortedByReleaseDesc(): List<MetaPreview> =
    sortedByDescending { it.dateKey() }

/** Toggle chip: sort the collection by release date, newest first. */
@Composable
internal fun CollectionSortChip(enabled: Boolean, onToggle: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    Card(
        onClick = onToggle,
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
        shape = CardDefaults.shape(shape),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        colors = CardDefaults.colors(
            containerColor = if (enabled) NuvioTheme.colors.Secondary else NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = if (enabled) NuvioTheme.colors.Secondary else NuvioTheme.colors.BackgroundElevated
        ),
        border = CardDefaults.border(focusedBorder = Border(accentFocusBorder(2.dp, focused), shape = shape))
    ) {
        Text(
            text = (if (enabled) "✓ " else "") + stringResource(R.string.collection_sort_by_date),
            color = if (enabled) NuvioTheme.colors.OnSecondary else NuvioTheme.colors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
        )
    }
}

/** Top 10: the first ten titles with big rank numbers, as on the home screen. */
@Composable
internal fun CollectionTop10Grid(
    items: List<MetaPreview>,
    posterCardStyle: PosterCardStyle,
    isItemWatched: (MetaPreview) -> Boolean,
    onOpen: (MetaPreview) -> Unit,
    onFocused: (MetaPreview) -> Unit,
    onLongPress: (MetaPreview) -> Unit
) {
    val top = remember(items) { items.take(10) }
    LazyVerticalGrid(
        state = rememberLazyGridState(),
        columns = GridCells.Adaptive(minSize = posterCardStyle.width * 1.55f),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = NuvioTheme.spacing.xxxl,
            end = NuvioTheme.spacing.md,
            top = NuvioTheme.spacing.lg,
            bottom = NuvioTheme.spacing.xxxl
        ),
        horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg)
    ) {
        itemsIndexed(top, key = { index, item -> "top_${item.id}_$index" }) { index, item ->
            com.nuvio.tv.ui.screens.home.ModernRankedCard(
                rank = index + 1,
                cardHeight = posterCardStyle.height
            ) {
                GridContentCard(
                    item = item,
                    posterCardStyle = posterCardStyle,
                    isWatched = isItemWatched(item),
                    showReleaseInfo = true,
                    onFocused = { onFocused(item) },
                    onClick = { onOpen(item) },
                    onLongPress = { onLongPress(item) }
                )
            }
        }
    }
}
