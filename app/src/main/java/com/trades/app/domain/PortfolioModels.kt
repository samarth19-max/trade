package com.trades.app.domain

/** Age threshold for long-term classification: 365 days. */
const val LT_THRESHOLD_DAYS = 365L
const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * A per-symbol aggregated position: quantity-weighted average cost, total qty,
 * live quote, unrealized P&L and the age of the oldest lot.
 */
data class PortfolioPosition(
    val symbol: String,
    val listId: Long,
    val listName: String,
    val quantity: Double,
    val avgCostPerShare: Double,
    val livePrice: Double?,
    val prevClose: Double?,
    val priceUpdatedAt: Long?,
    val ageDays: Long,
    val lots: List<LotView>,
) {
    val costBasis: Double get() = quantity * avgCostPerShare
    val marketValue: Double? get() = livePrice?.let { quantity * it }
    val unrealizedPnl: Double? get() = marketValue?.minus(costBasis)
    val unrealizedPnlPercent: Double? get() = unrealizedPnl?.takeIf { costBasis > 0 }?.let { it / costBasis * 100.0 }
    val dayChange: Double? get() = prevClose?.takeIf { it > 0 }?.let { (livePrice ?: return@let null) - it }
    val dayChangePercent: Double? get() = prevClose?.takeIf { it > 0 }?.let {
        ((livePrice ?: return@let null) - it) / it * 100.0
    }
    val hasLivePrice: Boolean get() = livePrice != null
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
    val cost: Double get() = quantity * price

    companion object {
        fun ageDaysFrom(buyDate: Long, now: Long = System.currentTimeMillis()): Long =
            ((now - buyDate) / DAY_MS).coerceAtLeast(0)
    }
}

/** Whole-book totals shown on the dashboard header. */
data class PortfolioSummary(
    val currentValue: Double,
    val invested: Double,
    val dayChange: Double,
    val positions: Int,
) {
    val totalPnl: Double get() = currentValue - invested
    val totalPnlPercent: Double get() = if (invested > 0) totalPnl / invested * 100.0 else 0.0
    val dayChangePercent: Double get() =
        if (currentValue - dayChange > 0) dayChange / (currentValue - dayChange) * 100.0 else 0.0
}

object PortfolioMath {
    fun summarize(positions: List<PortfolioPosition>): PortfolioSummary {
        val current = positions.sumOf { it.marketValue ?: it.costBasis }
        val invested = positions.sumOf { it.costBasis }
        val day = positions.sumOf { it.dayChange ?: 0.0 }
        return PortfolioSummary(current, invested, day, positions.size)
    }
}
