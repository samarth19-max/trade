package com.trades.app.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.trades.app.MainActivity
import com.trades.app.R
import com.trades.app.data.AppDatabase
import com.trades.app.data.SettingsRepository
import com.trades.app.domain.Money
import com.trades.app.domain.PortfolioRepository
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Background price-watch: runs every 15 minutes when notifications are
 * enabled and posts FACTUAL alerts only:
 *   - a held stock moved more than the user's configured % in a day
 *   - a holding crossed the 1-year long-term mark (fires once ever)
 *
 * Compliance: text is a plain observation of the user's own data — no
 * advice, no targets, no "act now". Notifications are opt-in (Settings),
 * honour POST_NOTIFICATIONS (Android 13+), respect the Yahoo rate-limit
 * cooldown, and price-move alerts only fire during NSE market hours so
 * stale weekend comparisons never spam.
 */
class PriceSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settings = SettingsRepository(context)
        val snapshot = settings.snapshot()
        if (!snapshot.alertsEnabled) return Result.success()

        val db = AppDatabase.get(context)
        val symbols = db.lotDao().observeAll().first().map { it.symbol }
        PriceFetcher(db).refresh(symbols)

        val positions = PortfolioRepository.aggregate(
            db.watchlistDao().observeAll().first(),
            db.lotDao().observeAll().first(),
            db.priceDao().observeAll().first().associateBy { it.symbol },
        )

        val manager = NotificationManagerCompat.from(context)
        var sent = 0
        val threshold = snapshot.alertThreshold
        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        // Price-move alerts (market hours only)
        if (MarketHours.isOpenNow() && manager.areNotificationsEnabled()) {
            for (pos in positions) {
                if (sent >= MAX_PER_RUN) break
                val pct = pos.dayChangePct ?: continue
                if (kotlin.math.abs(pct) < threshold) continue
                val direction = if (pct >= 0) "UP" else "DOWN"
                val last = settings.lastPriceAlert(pos.symbol)
                if (last == "$dayKey|$direction") continue
                postNotification(
                    context = context,
                    title = "${pos.symbol} ${if (pct >= 0) "up" else "down"} ${"%.2f".format(kotlin.math.abs(pct))}% today",
                    text = "Factual price update: last price ${Money.inr(pos.livePrice)} " +
                        "(${Money.signedPct(pct)} vs previous close). Not investment advice.",
                    idBase = pos.symbol.hashCode(),
                )
                settings.markPriceAlertFired(pos.symbol, dayKey, direction)
                sent++
            }
        }

        // Long-term milestone alerts (once ever, per symbol)
        for (pos in positions) {
            if (sent >= MAX_PER_RUN) break
            if (!pos.isLongTerm) continue
            if (settings.milestoneDone(pos.symbol)) continue
            postNotification(
                context = context,
                title = "${pos.symbol} is now a long-term holding",
                text = "Factual note: your oldest lot has completed ${pos.ageDays} days " +
                    "(> 1 year). Not investment advice.",
                idBase = pos.symbol.hashCode() + 1_000,
            )
            settings.markMilestoneDone(pos.symbol)
            sent++
        }

        return Result.success()
    }

    private fun postNotification(context: Context, title: String, text: String, idBase: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Price alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Factual price-change updates for your own holdings"
            }
        )
        val intent = Intent(context, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(idBase, notification) }
    }

    companion object {
        const val UNIQUE_NAME = "price-sync"
        private const val CHANNEL_ID = "price_alerts"
        private const val MAX_PER_RUN = 3

        fun schedule(workManager: WorkManager) {
            val request = PeriodicWorkRequestBuilder<PriceSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun cancel(workManager: WorkManager) {
            workManager.cancelUniqueWork(UNIQUE_NAME)
        }
    }
}
