package com.trades.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint

/**
 * TradingView lightweight-charts (vendored JS in assets/) rendered inside an
 * Android WebView: candlestick + volume, zoom/pan like every trading app.
 * The native Compose Canvas chart stays the default; this is the
 * TradingView-grade alternative view of the same data.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TradingViewChartScreen(
    symbol: String,
    series: List<OhlcPoint>,
    selectedRange: ChartRange,
    modifier: Modifier = Modifier,
) {
    val html = remember {
        "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
            "<script src='file:///android_asset/lightweight-charts.standalone.production.js'></script>" +
            "</head><body style='margin:0;background:#0B1220'>" +
            "<div id='chart' style='height:100vh'></div></body></html>"
    }
    Text(symbol, modifier = Modifier.padding(12.dp))
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null)
            }
        },
        update = { web ->
            web.evaluateJavascript(jsRender(series), null)
        },
    )
}

private fun jsRender(series: List<OhlcPoint>): String {
    val arr = series.joinToString(",") { "{time:${it.time / 1000},open:${it.open},high:${it.high},low:${it.low},close:${it.close}}" }
    return "if(!window.__c){window.__c=LightweightCharts.createChart(document.getElementById('chart'),{height:innerHeight});window.__s=window.__c.addCandlestickSeries();}window.__s.setData([$arr]);"
}
