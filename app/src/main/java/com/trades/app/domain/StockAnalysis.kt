package com.trades.app.domain

import kotlin.math.abs

/**
 * Factual, rules-based position summaries — the app's "analysis".
 *
 * Compliance framing (India): these are objective observations about the
 * user's own holdings computed from their own data. They never recommend
 * buying/selling/holding, never give targets, and never predict prices —
 * that keeps the app clear of SEBI's investment-advice territory. Every
 * screen that shows analysis carries the standing disclaimer.
 */
object StockAnalysis {

    data class Insight(
        val symbol: String,
        val isLongTerm: Boolean,
        val headline: String,
        val facts: List<String>,
    ) {
        /** Standing compliance line shown under the facts. */
        val disclaimer: String =
            "Automated factual summary of your own data — not investment advice."
    }

    /**
     * Builds the short analysis for one position. [closes] is the chart's
     * close series when available (used for the simple trend observation).
     */
    fun forPosition(pos: PortfolioPosition, closes: List<Double> = emptyList()): Insight {
        val facts = ArrayList<String>(5)

        // Holding period
        facts.add(
            if (pos.isLongTerm) {
                "Held ${pos.ageDays} days — past the 1-year long-term mark."
            } else {
                "Held ${pos.ageDays} days — short-term so far (long-term from day 365)."
            }
        )

        // Multi-part buys: the 1-year boundary can split a position into two
        // tax categories — state the split factually.
        if (pos.isMixedLots) {
            facts.add(
                "Bought in parts: ${Money.qty(pos.longTermQty)} units are long-term " +
                    "(${Money.signedInr(pos.longTermPnl)} on them), " +
                    "${Money.qty(pos.shortTermQty)} units are still short-term " +
                    "(${Money.signedInr(pos.shortTermPnl)} on them)."
            )
        }

        // Overall return on the position
        pos.unrealizedPnl?.let { pnl ->
            val pct = pos.pnlPct
            val direction = if (pnl >= 0) "Up" else "Down"
            facts.add(
                "$direction ${abs(pct ?: 0.0).let { "%.1f%%".format(it) }} since purchase " +
                    "(${Money.signedInr(pnl)} on this position)."
            )
        }

        // Today's move
        pos.dayChangePct?.let {
            facts.add("Today: ${Money.signedPct(it)} vs previous close.")
        }

        // Price vs your own average cost
        pos.livePrice?.let { price ->
            val above = price >= pos.avgCostPerShare
            facts.add(
                "Market price ${Money.inr(price)} is " +
                    (if (above) "above" else "below") +
                    " your average buy cost ${Money.inr(pos.avgCostPerShare)}."
            )
        }

        // Simple trend observation from the loaded chart series
        if (closes.size >= 50) {
            val sma50 = SeriesMath.sma(closes, 50).lastOrNull()
            val last = closes.last()
            if (sma50 != null) {
                facts.add(
                    "Currently trading " +
                        (if (last >= sma50) "above" else "below") +
                        " its 50-session average (" + Money.inr(sma50) + ")."
                )
            }
        }

        // Long-term specific note — factual tax-category information only.
        if (pos.isLongTerm) {
            facts.add(
                "Gains on units held beyond 1 year fall under long-term capital gains " +
                    "treatment for listed equity — confirm current limits and rates with a tax professional."
            )
        }

        val headline = if (pos.isLongTerm) {
            "Long-term holding · ${pos.symbol} · ${pos.ageDays} days"
        } else {
            "Position snapshot · ${pos.symbol}"
        }
        return Insight(pos.symbol, pos.isLongTerm, headline, facts)
    }
}
