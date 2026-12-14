package com.trades.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.trades.app.data.AppDatabase
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class PriceSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.get(applicationContext)
        val symbols = db.lotDao().observeAll().first().map { it.symbol }
        PriceFetcher(db).refresh(symbols)
        return Result.success()
    }

    companion object {
        const val UNIQUE_NAME = "price-sync"

        fun schedule(workManager: WorkManager) {
            val request = PeriodicWorkRequestBuilder<PriceSyncWorker>(
                15, TimeUnit.MINUTES,
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
