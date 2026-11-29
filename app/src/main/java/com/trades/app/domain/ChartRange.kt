package com.trades.app.domain

/**
 * Chart time-range filter options. Yahoo Finance wants lowercase range
 * strings (1d, not 1D) and each range has its own sensible interval.
 */
enum class ChartRange(val label: String, val interval: String, val yahooRange: String) {
    R1D("1D", "5m", "1d"),
    R5D("5D", "15m", "5d"),
    R1M("1M", "1d", "1mo"),
    R3M("3M", "1d", "3mo"),
    R6M("6M", "1d", "6mo"),
    R1Y("1Y", "1d", "1y"),
    ALL("ALL", "1wk", "max"),
}
