package com.trades.app

import com.trades.app.domain.SeriesMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeriesMathTest {
    private val closes = listOf(1.0, 2.0, 3.0, 4.0, 5.0)

    @Test
    fun `sma computes rolling averages where window is complete`() {
        val result = SeriesMath.sma(closes, 3)
        assertNull(result[0])
        assertNull(result[1])
        assertEquals(2.0, result[2]!!, 1e-9) // (1+2+3)/3
        assertEquals(3.0, result[3]!!, 1e-9) // (2+3+4)/3
        assertEquals(4.0, result[4]!!, 1e-9) // (3+4+5)/3
    }

    @Test
    fun `sma returns all nulls when series shorter than period`() {
        val result = SeriesMath.sma(listOf(1.0, 2.0), 5)
        assertEquals(2, result.size)
        result.forEach { assertNull(it) }
    }

    @Test
    fun `ema is seeded with the first window average and follows the trend up`() {
        val result = SeriesMath.ema(closes, 3)
        assertNull(result[1])
        assertEquals(2.0, result[2]!!, 1e-9)
        assertEquals(3.0, result[3]!!, 1e-9)
        assertEquals(4.0, result[4]!!, 1e-9)
    }

    @Test
    fun `rsi rises to 100 on a monotonic advance`() {
        val rsi = SeriesMath.rsi((1..30).map { it.toDouble() }, 14)
        assertNull(rsi[13])
        assertEquals(100.0, rsi.last()!!, 1e-9)
    }

    @Test
    fun `projection follows the slope of a linear series`() {
        val line = (1..20).map { it * 2.0 }
        val projected = SeriesMath.project(line, steps = 3, window = 20)
        assertEquals(3, projected.size)
        assertEquals(42.0, projected[0], 1e-6)
        assertEquals(46.0, projected[2], 1e-6)
    }
}
