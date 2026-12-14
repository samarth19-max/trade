package com.trades.app.domain

import com.trades.app.data.AppDatabase
import com.trades.app.data.LotEntity
import com.trades.app.data.PriceEntity
import com.trades.app.data.WatchlistEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class PortfolioRepository(private val db: AppDatabase) {

    /** All positions across all lists, joined with cached live quotes. */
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
                    // Same-symbol lots may sit in different lists; the position
                    // belongs to the list holding the most of them.
                    val primaryListId = symbolLots.groupingBy { it.watchlistId }
                        .eachCount().maxByOrNull { it.value }!!.key
                    val totalQty = symbolLots.sumOf { it.quantity }
                    if (totalQty <= 0.0) return@mapNotNull null
                    val avg = symbolLots.sumOf { it.price * it.quantity } / totalQty
                    val ageDays = symbolLots.maxOf { LotView.ageDaysFrom(it.buyDate, now) }
                    val price = pricesBySymbol[symbol]
                    PortfolioPosition(
                        symbol = symbol,
                        listId = primaryListId,
                        listName = nameById[primaryListId] ?: "",
                        quantity = totalQty,
                        avgCostPerShare = avg,
                        livePrice = price?.price,
                        prevClose = price?.prevClose,
                        priceUpdatedAt = price?.updatedAt,
                        ageDays = ageDays,
                        lots = symbolLots.map { LotView(it.id, it.symbol, it.quantity, it.price, it.buyDate) },
                    )
                }
                .sortedBy { it.symbol }
        }
    }
}
