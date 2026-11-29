package com.trades.app.domain

import com.trades.app.data.AppDatabase
import com.trades.app.data.LotEntity
import com.trades.app.data.PriceEntity
import com.trades.app.data.WatchlistEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class PortfolioRepository(private val db: AppDatabase) {

    /** All positions across all lists, joined with cached live prices. */
    fun observePositions(): Flow<List<PortfolioPosition>> =
        combine(
            db.watchlistDao().observeAll(),
            db.lotDao().observeAll(),
            db.priceDao().observeAll(),
        ) { lists, lots, prices ->
            aggregate(lists, lots, prices.associateBy { it.symbol })
        }

    fun observePositionsFor(listId: Long): Flow<List<PortfolioPosition>> =
        observePositions().map { all -> all.filter { it.listId == listId } }

    companion object {
        fun aggregate(
            lists: List<WatchlistEntity>,
            lots: List<LotEntity>,
            pricesBySymbol: Map<String, PriceEntity>,
            now: Long = System.currentTimeMillis(),
        ): List<PortfolioPosition> {
            val nameById = lists.associateBy({ it.id }, { it.name })
            return lots
                .groupBy { it.symbol }
                .mapNotNull { (symbol, symbolLots) ->
                    // Grouping lots of the same symbol is the aggregation.
                    // (Same-symbol lots may sit in different lists; take the primary list as the one with the most lots.)
                    val primaryListId = symbolLots.groupingBy { it.watchlistId }
                        .eachCount().maxByOrNull { it.value }!!.key
                    val totalQty = symbolLots.sumOf { it.quantity }
                    if (totalQty <= 0.0) return@mapNotNull null
                    val avg = symbolLots.sumOf { it.price * it.quantity } / totalQty
                    val ageDays = symbolLots.maxOf { LotView.ageDaysFrom(it.buyDate, now) }
                    PortfolioPosition(
                        symbol = symbol,
                        listId = primaryListId,
                        listName = nameById[primaryListId] ?: "",
                        quantity = totalQty,
                        avgCostPerShare = avg,
                        livePrice = pricesBySymbol[symbol]?.let { it.price },
                        prevClose = pricesBySymbol[symbol]?.prevClose?.takeIf { it > 0 },
                        ageDays = ageDays,
                        lots = symbolLots.map { LotView(it.id, it.symbol, it.quantity, it.price, it.buyDate) },
                    )
                }
        }
    }
}
