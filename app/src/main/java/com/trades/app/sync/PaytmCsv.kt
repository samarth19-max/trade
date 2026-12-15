package com.trades.app.sync

import com.trades.app.data.LotEntity
import com.trades.app.data.WatchlistEntity

/**
 * Parses a Paytm Money holdings CSV export into buy-lot rows so imported
 * positions land in the right list. Expected Paytm columns: symbol, quantity,
 * average cost, buy date — tolerant of header-case differences, but a real
 * export may need column-name adaptation.
 */
object PaytmCsv {
    fun parse(csv: String, watchlistId: Long): List<LotEntity> {
        val lines = csv.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val header = lines.first().split(',').map { it.trim().lowercase() }
        val symIdx = header.indexOfFirst { it in setOf("symbol", "stock", "scrip", "company", "name") }
        val qtyIdx = header.indexOfFirst { it in setOf("qty", "quantity", "shares") }
        val priceIdx = header.indexOfFirst {
            it.contains("avg") || it.contains("average") || it.contains("cost") || it.contains("price")
        }
        val dateIdx = header.indexOfFirst { it.contains("date") || it in setOf("bought", "purchase") }
        if (symIdx < 0 || qtyIdx < 0) return emptyList()
        return lines.drop(1).mapNotNull { line ->
            val cols = line.split(',')
            val sym = cols.getOrNull(symIdx)?.trim().orEmpty()
            if (sym.isEmpty()) return@mapNotNull null
            val qty = cols.getOrNull(qtyIdx)?.trim()?.toDoubleOrNull() ?: return@mapNotNull null
            if (qty <= 0) return@mapNotNull null
            val price = if (priceIdx >= 0) cols.getOrNull(priceIdx)?.trim()?.toDoubleOrNull() ?: 0.0 else 0.0
            val date = if (dateIdx >= 0) parseDate(cols.getOrNull(dateIdx)?.trim()) else 0L
            LotEntity(
                watchlistId = watchlistId,
                symbol = SymbolResolver.normalize(sym),
                quantity = qty,
                price = price,
                buyDate = date,
            )
        }
    }

    private fun parseDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return runCatching {
            java.time.LocalDate.parse(raw).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrDefault(System.currentTimeMillis())
    }
}
