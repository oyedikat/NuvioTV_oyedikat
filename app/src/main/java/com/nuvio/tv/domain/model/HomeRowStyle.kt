package com.nuvio.tv.domain.model

/**
 * Card style a single Modern home row can be set to from the poster long-press menu.
 * Rows without a choice follow the global landscape poster setting.
 */
enum class HomeRowStyle(val isLandscape: Boolean, val showsRank: Boolean) {
    PORTRAIT(isLandscape = false, showsRank = false),
    LANDSCAPE(isLandscape = true, showsRank = false),
    TOP10_PORTRAIT(isLandscape = false, showsRank = true),
    TOP10_LANDSCAPE(isLandscape = true, showsRank = true);

    companion object {
        fun fromName(name: String?): HomeRowStyle? = entries.firstOrNull { it.name == name }
    }
}
