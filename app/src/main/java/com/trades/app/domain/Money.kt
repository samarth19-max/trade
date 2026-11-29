package com.trades.app.domain

import java.text.NumberFormat
import java.util.Locale

/**
 * Money helpers with Indian digit grouping (1,23,456.78) — the format every
 * Indian investing app, including Paytm Money, renders P&L and values in.
 */
object Money {

    private val inr: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    private val compact: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }

    /** ₹12,345.67 — plain absolute amount with the rupee sign. */
    fun inr(value: Double?): String = value?.let { "₹" + inr.format(it) } ?: "—"

    /** Signed with explicit + and the sign color decided by the caller. */
    fun signedInr(value: Double?): String = value?.let {
        (if (it >= 0) "+" else "-") + "₹" + inr.format(kotlin.math.abs(it))
    } ?: "—"

    /** Signed percentage, e.g. +12.4% */
    fun signedPct(value: Double?): String = value?.let {
        (if (it >= 0) "+" else "-") + "%.2f".format(kotlin.math.abs(it)) + "%"
    } ?: "—"

    /** 12.45 (quantity, no sign) */
    fun qty(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString() else "%.2f".format(value)

    /** Large-value shorthand like real finance apps: 1.2L / 3.4Cr / 89.5K */
    fun compactInr(value: Double?): String {
        val v = value ?: return "—"
        return when {
            kotlin.math.abs(v) >= 1_00_00_000.0 -> "₹" + "%.2f".format(v / 1_00_00_000.0) + "Cr"
            kotlin.math.abs(v) >= 1_00_000.0 -> "₹" + "%.2f".format(v / 1_00_000.0) + "L"
            kotlin.math.abs(v) >= 1_000.0 -> "₹" + "%.1f".format(v / 1_000.0) + "K"
            else -> "₹" + compact.format(v)
        }
    }
}

/**
 * Yahoo Finance symbol mapping: the app stores plain NSE symbols (RELIANCE),
 * Yahoo needs the exchange suffix (RELIANCE.NS). Symbols already carrying a
 * suffix or a ^ index prefix pass through untouched.
 */
fun String.toYahooSymbol(): String =
    if (startsWith("^") || contains(".")) this else "${this}.NS"
