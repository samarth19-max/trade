package com.trades.app.sync

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneId

/**
 * NSE trading session (Mon–Fri 09:15–15:30 IST). The 1-second quote loop skips
 * HTTP calls outside this window so a Sunday-3am poll doesn't burn data.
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
}
