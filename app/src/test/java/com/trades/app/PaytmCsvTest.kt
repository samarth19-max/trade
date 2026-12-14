package com.trades.app

import com.trades.app.sync.PaytmCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaytmCsvTest {
    @Test
    fun `parses a broker export into lots`() {
        val csv = """
            Symbol,Quantity,Average Cost,Buy Date
            RELIANCE,10,2450.5,2025-01-15
            TCS,5,3700,2025-03-02
        """.trimIndent()
        val lots = PaytmCsv.parse(csv, watchlistId = 7)
        assertEquals(2, lots.size)
        assertEquals("RELIANCE", lots[0].symbol)
        assertEquals(10.0, lots[0].quantity, 1e-9)
        assertEquals(2450.5, lots[0].price, 1e-9)
        assertEquals(7, lots[0].watchlistId)
        assertTrue("buy date parsed", lots[0].buyDate > 0)
    }

    @Test
    fun `is tolerant of header casing and alternative names`() {
        val csv = "stock,shares,price,date\nINFY,3,1500,2025-06-01"
        val lots = PaytmCsv.parse(csv, watchlistId = 1)
        assertEquals(1, lots.size)
        assertEquals("INFY", lots[0].symbol)
        assertEquals(3.0, lots[0].quantity, 1e-9)
        assertEquals(1500.0, lots[0].price, 1e-9)
    }

    @Test
    fun `skips rows without a symbol or quantity`() {
        val csv = "symbol,qty,avg\n,10,100\nABC,,50\nXYZ,2,10"
        val lots = PaytmCsv.parse(csv, watchlistId = 1)
        assertEquals(1, lots.size)
        assertEquals("XYZ", lots[0].symbol)
    }

    @Test
    fun `empty input yields no lots`() {
        assertTrue(PaytmCsv.parse("", 1).isEmpty())
        assertTrue(PaytmCsv.parse("header only\n", 1).isEmpty())
    }
}
