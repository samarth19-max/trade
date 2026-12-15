package com.trades.app.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.trades.app.domain.OhlcPoint

/**
 * TradingView lightweight-charts (vendored JS in assets/) rendered inside an
 * Android WebView: candlestick chart with zoom/pan like every trading app.
 * The native Compose Canvas chart stays the default; this is the richer
 * alternative view of the same data.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TradingViewChart(
    series: List<OhlcPoint>,
    modifier: Modifier = Modifier,
) {
    // The WebView loads asynchronously, so remember the latest series and
    // re-render once the page is ready; otherwise the first update can race
    // the script load and leave the chart blank.
    val latest = remember { mutableStateOf(series) }
    latest.value = series

    val html = remember {
        """
        <!doctype html><html><head>
        <meta name='viewport' content='width=device-width,initial-scale=1,user-scalable=no'>
        <script src='lightweight-charts.standalone.production.js'></script>
        <style>
          html,body{margin:0;background:#0E1524;height:100%;overflow:hidden}
          #chart{height:100vh;width:100vw}
        </style>
        </head><body><div id='chart'></div>
        <script>
          const chart = LightweightCharts.createChart(document.getElementById('chart'), {
            layout: { background: { color: '#0E1524' }, textColor: '#8C9AB4' },
            grid: { vertLines: { color: '#1E2A41' }, horzLines: { color: '#1E2A41' } },
            rightPriceScale: { borderColor: '#1E2A41' },
            timeScale: { borderColor: '#1E2A41' },
            crosshair: { mode: LightweightCharts.CrosshairMode.Normal },
          });
          const candles = chart.addCandlestickSeries({
            upColor: '#16A34A', downColor: '#DC2626',
            borderUpColor: '#16A34A', borderDownColor: '#DC2626',
            wickUpColor: '#16A34A', wickDownColor: '#DC2626',
          });
          window.__render = (data) => { candles.setData(data); chart.timeScale().fitContent(); };
        </script></body></html>
        """.trimIndent()
    }
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        view?.evaluateJavascript(jsRender(latest.value), null)
                    }
                }
                loadDataWithBaseURL("file:///android_asset/", html, "text/html", "utf-8", null)
            }
        },
        update = { web ->
            web.evaluateJavascript(jsRender(series), null)
        },
    )
}

private fun jsRender(series: List<OhlcPoint>): String {
    val arr = series
        .filter { it.open.isFinite() && it.close.isFinite() }
        .joinToString(",") {
            "{time:${it.time / 1000},open:${it.open},high:${it.high},low:${it.low},close:${it.close}}"
        }
    return "if(window.__render){window.__render([$arr]);}"
}
