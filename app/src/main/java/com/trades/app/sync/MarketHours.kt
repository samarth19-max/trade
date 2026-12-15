package com.trades.app.sync

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/**
 * NSE trading session (Mon–Fri 09:15–15:30 IST). The quote loop skips HTTP
 * calls outside this window so an off-hours poll doesn't burn data.
 */
object MarketHours {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val open = LocalTime.of(9, 15)
    private val close = LocalTime.of(15, 30)

    fun isOpenNow(): Boolean {
        val now = java.time.ZonedDateTime.now(zone)
        val day = now.dayOfWeek
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) return false
        val t = now.toLocalTime()
        return t >= open && t <= close
    }

    fun statusLabel(): String {
        if (isOpenNow()) return "Market open"
        val now = java.time.ZonedDateTime.now(zone)
        val day = now.dayOfWeek
        val weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
        return when {
            weekend -> "Market closed · weekend"
            now.toLocalTime() < open -> "Pre-market"
            else -> "Market closed"
        }
    }
}

/** Shared number/date formatting (Indian currency conventions). */
object Fmt {
    private val inr: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
        maximumFractionDigits = 2
    }

    fun money(v: Double?): String = v?.let { inr.format(it) } ?: "--"

    /** Indian short scale: 1.2L (lakh), 34.5Cr (crore). */
    fun compactMoney(v: Double?): String {
        if (v == null) return "--"
        val abs = kotlin.math.abs(v)
        val sign = if (v < 0) "-" else ""
        return when {
            abs >= 10_000_000 -> sign + "₹" + String.format(Locale.US, "%.2f", abs / 10_000_000) + "Cr"
            abs >= 100_000 -> sign + "₹" + String.format(Locale.US, "%.2f", abs / 100_000) + "L"
            abs >= 1_000 -> sign + "₹" + String.format(Locale.US, "%.1f", abs / 1_000) + "K"
            else -> inr.format(v)
        }
    }

    fun signedMoney(v: Double?): String = v?.let { (if (it >= 0) "+" else "-") + inr.format(kotlin.math.abs(it)) } ?: "--"

    fun signedPercent(v: Double?): String =
        v?.let { (if (it >= 0) "+" else "-") + String.format(Locale.US, "%.2f", kotlin.math.abs(it)) + "%" } ?: "--"

    fun price(v: Double?): String =
        v?.let { String.format(Locale.US, "%,.2f", it) } ?: "--"

    /** Compact price for chart axis labels. */
    fun axisPrice(v: Double): String =
        if (v >= 1000) String.format(Locale.US, "%,.0f", v) else String.format(Locale.US, "%.2f", v)

    fun qty(v: Double): String =
        if (v == kotlin.math.floor(v)) v.toLong().toString() else String.format(Locale.US, "%.2f", v)

    fun shortDate(epochMillis: Long): String =
        SimpleDateFormat("d MMM", Locale.US).format(Date(epochMillis))

    fun dateTime(epochMillis: Long): String =
        SimpleDateFormat("d MMM yyyy, HH:mm", Locale.US).format(Date(epochMillis))

    fun timeAgo(epochMillis: Long): String {
        if (epochMillis <= 0) return ""
        val diff = System.currentTimeMillis() - epochMillis
        val mins = diff / 60_000
        return when {
            mins < 1 -> "just now"
            mins < 60 -> "${mins}m ago"
            mins < 60 * 24 -> "${mins / 60}h ago"
            else -> "${mins / (60 * 24)}d ago"
        }
    }

    fun axisTime(epochMillis: Long, rangeLabel: String): String =
        if (rangeLabel == "1D") SimpleDateFormat("HH:mm", Locale.US).format(Date(epochMillis))
        else SimpleDateFormat("d MMM", Locale.US).format(Date(epochMillis))
}

/** Instant helpers used by the news/quote freshness labels. */
val nowMillis: Long get() = Instant.now().toEpochMilli()
