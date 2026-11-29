package com.trades.app

import com.trades.app.data.LotEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.GainFilter
import com.trades.app.domain.LotView
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioFilters
import com.trades.app.domain.PortfolioRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `lot age view`() {
        val view = LotView(1, "X", 1.0, 10.0, now - 400 * day)
        assertTrue(view.isLongTerm)
        assertEquals(400, LotView.ageDaysFrom(now - 400 * day, now))
    }
}
