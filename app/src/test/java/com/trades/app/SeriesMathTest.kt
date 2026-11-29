package com.trades.app

import com.trades.app.domain.SeriesMath
import org.junit.Assert.assertEquals
import org.junit.Test

class SeriesMathTest {
    @Test
    fun `sma computes rolling averages where window is complete`() {
        val closes = listOf(1.0, 2.0, 3.0, 4.0, 5.0)
        val result = SeriesMath.sma(closes, 3)
        assertEquals(null, result[0])
        assertEquals(null, result[1])
        assertEquals(2.0, result[2]!!, 1e-9)  // (1+2+3)/3
        assertEquals(3.0, result[3]!!, 1e-9)  // (2+3+4)/3
        assertEquals(4.0, result[4]!!, 1e-9)  // (3+4+5)/3
    }
}
