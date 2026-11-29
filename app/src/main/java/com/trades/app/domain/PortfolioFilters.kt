package com.trades.app.domain

/** Filter/sort dimensions offered on the holdings screen. */
enum class SortBy { NAME, DATE, QTY, COST, PNL, AGE }

/**
 * Gain filters. LONG_TERM_GAINERS/LOSERS isolate stocks held ≥1 year that
 * are in profit/loss — the user's "separate long-term gain stocks" ask.
 */
enum class GainFilter { ALL, LONG_TERM_ONLY, SHORT_TERM_ONLY, GAINERS, LOSERS, LONG_TERM_GAINERS, LONG_TERM_LOSERS }

data class PortfolioFilter(
    val text: String = "",
    val listId: Long? = null,
    val sortBy: SortBy = SortBy.NAME,
    val gain: GainFilter = GainFilter.ALL,
)

object PortfolioFilters {
    fun apply(positions: List<PortfolioPosition>, filter: PortfolioFilter): List<PortfolioPosition> {
        val filtered = positions
            .filter { filter.listId == null || it.listId == filter.listId }
            .filter { filter.text.isBlank() || it.symbol.contains(filter.text, ignoreCase = true) }
            .filter {
                when (filter.gain) {
                    GainFilter.LONG_TERM_ONLY -> it.isLongTerm
                    GainFilter.SHORT_TERM_ONLY -> !it.isLongTerm
                    GainFilter.GAINERS -> (it.unrealizedPnl ?: 0.0) > 0
                    GainFilter.LOSERS -> (it.unrealizedPnl ?: 0.0) < 0
                    // Lot-aware: a position built from several buys is judged by its
                    // ≥1-year PORTION (units and their P&L), not just the whole row.
                    GainFilter.LONG_TERM_ONLY -> it.longTermLots.isNotEmpty()
                    GainFilter.LONG_TERM_GAINERS ->
                        it.longTermLots.isNotEmpty() && (it.longTermPnl ?: 0.0) > 0
                    GainFilter.LONG_TERM_LOSERS ->
                        it.longTermLots.isNotEmpty() && (it.longTermPnl ?: 0.0) < 0
                    else -> true
                }
            }
        return when (filter.sortBy) {
            SortBy.NAME -> filtered.sortedBy { it.symbol }
            SortBy.DATE -> filtered.sortedBy { it.ageDays }
            SortBy.QTY -> filtered.sortedByDescending { it.quantity }
            SortBy.COST -> filtered.sortedByDescending { it.costBasis }
            SortBy.PNL -> filtered.sortedByDescending { it.unrealizedPnl ?: 0.0 }
            SortBy.AGE -> filtered.sortedByDescending { it.ageDays }
        }
    }
}
