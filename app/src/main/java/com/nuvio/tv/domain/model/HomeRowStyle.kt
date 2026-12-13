package com.nuvio.tv.domain.model

/** Extra decoration drawn around the cards of a Modern home row. */
enum class HomeRowDecoration {
    NONE,
    /** Big rank numbers beside the first cards (Top 25). */
    RANK,
    /** A line under the cards with a dot per title and the focused title's year. */
    TIMELINE,
    /** Large landscape cards with logo and genres inside ("titled strip"). */
    STRIP,
    /** The focused poster opens a panel beside it with genres, year, rating and plot. */
    DETAILED
}

/**
 * Card style a single Modern home row can be set to from the poster long-press menu.
 * Rows without a choice follow the global landscape poster setting.
 * Names are stored in preferences: never rename an entry.
 */
enum class HomeRowStyle(val isLandscape: Boolean, val decoration: HomeRowDecoration) {
    PORTRAIT(isLandscape = false, decoration = HomeRowDecoration.NONE),
    LANDSCAPE(isLandscape = true, decoration = HomeRowDecoration.NONE),
    TOP10_PORTRAIT(isLandscape = false, decoration = HomeRowDecoration.RANK),
    TOP10_LANDSCAPE(isLandscape = true, decoration = HomeRowDecoration.RANK),
    TIMELINE(isLandscape = false, decoration = HomeRowDecoration.TIMELINE),
    TIMELINE_LANDSCAPE(isLandscape = true, decoration = HomeRowDecoration.TIMELINE),
    TITLED_STRIP(isLandscape = true, decoration = HomeRowDecoration.STRIP),
    DETAILED_POSTER(isLandscape = false, decoration = HomeRowDecoration.DETAILED);

    companion object {
        fun fromName(name: String?): HomeRowStyle? = entries.firstOrNull { it.name == name }
    }
}
