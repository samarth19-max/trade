package com.trades.app.domain

/**
 * Chart time ranges. [interval] / [period1] are the Yahoo Finance chart
 * parameters; [label] is what the range chip shows.
 */
enum class ChartRange(
    val label: String,
    val interval: String,
    val period1: String,
) {
    R1D("1D", "5m", "1d"),
    R5D("5D", "15m", "5d"),
    R1M("1M", "1d", "1mo"),
    R3M("3M", "1d", "3mo"),
    R6M("6M", "1d", "6mo"),
    R1Y("1Y", "1wk", "1y"),
    ALL("ALL", "1mo", "max"),
}
