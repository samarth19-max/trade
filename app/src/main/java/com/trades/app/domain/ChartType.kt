package com.trades.app.domain

/** Chart rendering type filter. */
enum class ChartType { LINE, CANDLE }

/** Overlay-indicator filter for the price chart. */
enum class IndicatorFilter(val label: String) {
    NONE("None"),
    SMA20("SMA 20"),
    SMA50("SMA 50"),
    EMA20("EMA 20"),
}
