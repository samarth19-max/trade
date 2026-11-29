package com.trades.app.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.trades.app.sync.YahooMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Company logo with an on-disk cache, falling back to the monogram avatar
 * when a logo can't be fetched (offline, unknown company, non-raster image).
 *
 * Logos come from the free Clearbit logo endpoint mapped by company domain.
 * First successful fetch is written to filesDir/logo_cache/<SYMBOL>.png and
 * every later render — including offline sessions — reads from disk, which is
 * the "cache logos of companies" behaviour the user asked for.
 */
object LogoCache {
    private val http = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    /** Known domains for the mover basket + demo portfolio; others fall back. */
    private val DOMAINS = mapOf(
        "RELIANCE" to "ril.com",
        "TCS" to "tcs.com",
        "INFY" to "infosys.com",
        "HDFCBANK" to "hdfcbank.com",
        "ICICIBANK" to "icicibank.com",
        "SBIN" to "sbi.co.in",
        "ITC" to "itcportal.com",
        "LT" to "larsentoubro.com",
        "BHARTIARTL" to "airtel.in",
        "TATAMOTORS" to "tatamotors.com",
        "WIPRO" to "wipro.com",
        "AXISBANK" to "axisbank.com",
    )

    fun cachedFile(context: Context, symbol: String): File =
        File(context.filesDir, "logo_cache/${symbol.trim().uppercase()}.png")

    /** Cache file → (if missing) network download → disk. Null when unavailable. */
    suspend fun get(context: Context, symbol: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val file = cachedFile(context, symbol)
            decode(file) ?: download(context, symbol)?.let { downloaded ->
                runCatching {
                    file.parentFile?.mkdirs()
                    downloaded.copyTo(file, overwrite = true)
                }
                decode(file)
            }
        }

    private fun decode(file: File): ImageBitmap? = runCatching {
        if (!file.exists() || file.length() == 0L) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()

    private fun download(context: Context, symbol: String): File? = runCatching {
        val domain = DOMAINS[symbol.trim().uppercase()] ?: return null
        val url = "https://logo.clearbit.com/$domain?size=128"
        val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            // Clearbit may return SVG for some logos — only cache raster images.
            if (response.header("Content-Type")?.contains("svg") == true) return null
            val tmp = File.createTempFile("logo", ".bin", context.cacheDir)
            tmp.outputStream().use { response.body?.byteStream()?.copyTo(it) }
            // Validate it actually decodes as an image before keeping it.
            if (decode(tmp) == null) {
                tmp.delete()
                return null
            }
            tmp
        }
    }.getOrNull()
}

/** Rounded company logo with graceful monogram fallback. */
@Composable
fun CompanyLogo(symbol: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var logo by remember(symbol) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(symbol) {
        // Skip the network when Yahoo itself is in cooldown (offline-ish state).
        if (!YahooMeta.inCooldown() || LogoCache.cachedFile(context, symbol).exists()) {
            logo = LogoCache.get(context, symbol)
        }
    }
    val bitmap = logo
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        StockAvatar(symbol, size, modifier)
    }
}
