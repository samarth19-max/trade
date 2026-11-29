package com.trades.app.domain

/** Chart time-range filter options (labels map to Yahoo Finance range params). */
enum class ChartRange(val label: String, val interval: String) {
    R1D("1D", "1d"),
    R5D("5D", "5d"),
    R1M("1M", "1mo"),
    R3M("3M", "3mo"),
    R6M("6M", "6mo"),
    R1Y("1Y", "1y"),
    ALL("ALL", "max"),
}
