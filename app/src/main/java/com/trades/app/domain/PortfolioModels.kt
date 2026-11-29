package com.trades.app.domain

/** Age threshold for long-term classification: 365 days. */
const val LT_THRESHOLD_DAYS = 365L
const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * A per-symbol aggregated position: qty-weighted average cost, total qty,
 * live price, unrealized P&L, and the age of the oldest lot.
 *
 * "Average available at a glance" = [avgCostPerShare] on this row; the UI
 * renders it in a highlighted panel, and rows with [isLongTerm] = true get a
 * light-green background.
 */
data class PortfolioPosition(
    val symbol: String,
    val listId: Long,
    val listName: String,
    val quantity: Double,
    val avgCostPerShare: Double,
    val livePrice: Double?,
    val ageDays: Long,
    val lots: List<LotView>,
    val prevClose: Double? = null,
) {
    val costBasis: Double get() = quantity * avgCostPerShare
    val marketValue: Double? get() = livePrice?.let { quantity * it }
    val unrealizedPnl: Double? get() = marketValue?.minus(costBasis)
    /** Unrealized return as a fraction of invested cost, e.g. 0.124 for +12.4%. */
    val pnlPct: Double? get() = unrealizedPnl?.let { if (costBasis > 0) it / costBasis * 100.0 else null }
    /** Day change % of the live price vs previous close (Paytm Money-style pill). */
    val dayChangePct: Double?
        get() = prevClose?.takeIf { it > 0 }?.let { pc ->
            livePrice?.let { (it - pc) / pc * 100.0 }
        }
    /** Age of the oldest lot: true only if >= 365 days. */
    val isLongTerm: Boolean get() = ageDays >= LT_THRESHOLD_DAYS
}

/** A single buy lot view (one purchase event). */
data class LotView(
    val id: Long,
    val symbol: String,
    val quantity: Double,
    val price: Double,
    val buyDate: Long,
) {
    val ageDays: Long get() = ageDaysFrom(buyDate)
    val isLongTerm: Boolean get() = ageDays >= LT_THRESHOLD_DAYS

    companion object {
        fun ageDaysFrom(buyDate: Long, now: Long = System.currentTimeMillis()): Long =
            (now - buyDate) / DAY_MS
    }
}
