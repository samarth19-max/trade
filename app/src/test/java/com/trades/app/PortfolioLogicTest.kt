package com.trades.app

import com.trades.app.data.LotEntity
import com.trades.app.data.PriceEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.GainFilter
import com.trades.app.domain.LotView
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioFilters
import com.trades.app.domain.PortfolioMath
import com.trades.app.domain.PortfolioRepository
import com.trades.app.domain.SortBy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioLogicTest {
    private val now = 1_700_000_000_000L
    private val day = 24L * 60 * 60 * 1000

    private fun list(id: Long, name: String) = WatchlistEntity(id, name, now)
    private fun lot(listId: Long, symbol: String, qty: Double, price: Double, ageDays: Long) =
        LotEntity(0, listId, symbol, qty, price, now - ageDays * day)

    @Test
    fun `aggregate computes qty weighted average cost and age`() {
        val lists = listOf(list(1, "A"))
        val lots = listOf(
            lot(1, "RELIANCE", 10.0, 100.0, 400),
            lot(1, "RELIANCE", 10.0, 200.0, 10),
        )
        val positions = PortfolioRepository.aggregate(lists, lots, emptyMap(), now)
        assertEquals(1, positions.size)
        val pos = positions[0]
        assertEquals(20.0, pos.quantity, 1e-9)
        assertEquals(150.0, pos.avgCostPerShare, 1e-9)
        assertTrue("oldest lot is 400d old so position is long-term", pos.isLongTerm)
        assertNull("no quote yet -> no market value", pos.marketValue)
        assertEquals(3000.0, pos.costBasis, 1e-9)
    }

    @Test
    fun `aggregate joins live price and computes pnl`() {
        val lists = listOf(list(1, "A"))
        val lots = listOf(lot(1, "TCS", 5.0, 100.0, 30))
        val prices = mapOf("TCS" to PriceEntity("TCS", 130.0, now, prevClose = 128.0))
        val pos = PortfolioRepository.aggregate(lists, lots, prices, now).single()
        assertEquals(650.0, pos.marketValue!!, 1e-9)
        assertEquals(150.0, pos.unrealizedPnl!!, 1e-9)
        assertEquals(30.0, pos.unrealizedPnlPercent!!, 1e-9)
        assertEquals(2.0, pos.dayChange!!, 1e-9)
        assertTrue(pos.hasLivePrice)
    }

    @Test
    fun `filter separates long term from short term`() {
        val lists = listOf(list(1, "A"))
        val lots = listOf(
            lot(1, "OLD", 1.0, 10.0, 500),
            lot(1, "NEW", 1.0, 10.0, 10),
        )
        val positions = PortfolioRepository.aggregate(lists, lots, emptyMap(), now)
        val lt = PortfolioFilters.apply(positions, PortfolioFilter(gain = GainFilter.LONG_TERM_ONLY))
        assertEquals(1, lt.size)
        assertEquals("OLD", lt[0].symbol)
        val st = PortfolioFilters.apply(positions, PortfolioFilter(gain = GainFilter.SHORT_TERM_ONLY))
        assertEquals(1, st.size)
        assertEquals("NEW", st[0].symbol)
    }

    @Test
    fun `filter by text and sort by cost`() {
        val lists = listOf(list(1, "A"))
        val lots = listOf(
            lot(1, "INFY", 10.0, 10.0, 1),
            lot(1, "HDFC", 1.0, 1000.0, 1),
        )
        val positions = PortfolioRepository.aggregate(lists, lots, emptyMap(), now)
        val filtered = PortfolioFilters.apply(positions, PortfolioFilter(text = "hd", sortBy = SortBy.COST))
        assertEquals(listOf("HDFC"), filtered.map { it.symbol })
    }

    @Test
    fun `summary totals market value and day change`() {
        val lists = listOf(list(1, "A"))
        val lots = listOf(lot(1, "X", 2.0, 100.0, 5), lot(1, "Y", 1.0, 50.0, 5))
        val prices = mapOf(
            "X" to PriceEntity("X", 110.0, now, prevClose = 100.0),
            "Y" to PriceEntity("Y", 40.0, now, prevClose = 45.0),
        )
        val summary = PortfolioMath.summarize(PortfolioRepository.aggregate(lists, lots, prices, now))
        assertEquals(260.0, summary.currentValue, 1e-9)
        assertEquals(250.0, summary.invested, 1e-9)
        assertEquals(5.0, summary.dayChange, 1e-9) // X +20, Y -5
        assertEquals(10.0, summary.totalPnl, 1e-9)
        assertEquals(2, summary.positions)
    }

    @Test
    fun `lot age view`() {
        val realNow = System.currentTimeMillis()
        val view = LotView(1, "X", 1.0, 10.0, realNow - 400 * day)
        assertTrue(view.isLongTerm)
        assertFalse(LotView(2, "Y", 1.0, 10.0, realNow - 10 * day).isLongTerm)
        assertEquals(400, LotView.ageDaysFrom(now - 400 * day, now))
    }
}
