package com.trades.app

import com.trades.app.sync.SymbolResolver
import org.junit.Assert.assertEquals
import org.junit.Test

class SymbolResolverTest {
    @Test
    fun `normalize strips Indian exchange suffixes so one stock is one position`() {
        assertEquals("RELIANCE", SymbolResolver.normalize("RELIANCE.NS"))
        assertEquals("RELIANCE", SymbolResolver.normalize("reliance.bo"))
        assertEquals("RELIANCE", SymbolResolver.normalize("  reliance  "))
        assertEquals("AAPL", SymbolResolver.normalize("AAPL"))
    }
}
