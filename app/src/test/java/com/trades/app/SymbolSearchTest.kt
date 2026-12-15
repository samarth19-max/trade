package com.trades.app

import com.trades.app.sync.SymbolSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SymbolSearchTest {
    @Test
    fun `parses equities and puts Indian listings first`() {
        val body = """
            {"quotes":[
              {"symbol":"INFY","exchange":"NYQ","quoteType":"EQUITY","shortname":"Infosys ADR"},
              {"symbol":"INFY.NS","exchange":"NSI","quoteType":"EQUITY","longname":"Infosys Limited"},
              {"symbol":"INFY.BO","exchange":"BSE","quoteType":"EQUITY","longname":"Infosys Ltd"},
              {"symbol":"INFY270115P00015000","exchange":"OPR","quoteType":"OPTION","shortname":"Option"}
            ]}
        """.trimIndent()
        val out = SymbolSearch.parse(body)
        assertEquals(3, out.size)
        assertEquals("INFY.NS", out[0].symbol)
        assertEquals("Infosys Limited", out[0].name)
        assertEquals("NSI", out[0].exchange)
        assertEquals("INFY.BO", out[1].symbol)
        assertEquals("INFY", out[2].symbol)
    }

    @Test
    fun `skips entries without a symbol and handles empty input`() {
        val body = """{"quotes":[{"symbol":"","exchange":"NSI","quoteType":"EQUITY"},{"symbol":"TCS.NS","exchange":"NSI","quoteType":"EQUITY","shortname":"TCS"}]}"""
        val out = SymbolSearch.parse(body)
        assertEquals(1, out.size)
        assertEquals("TCS.NS", out[0].symbol)
        assertTrue(SymbolSearch.parse("{}").isEmpty())
        assertTrue(SymbolSearch.parse("not json").isEmpty())
    }
}
