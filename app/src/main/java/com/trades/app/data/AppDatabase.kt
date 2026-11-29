package com.trades.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WatchlistEntity::class, LotEntity::class, PriceEntity::class,
        NewsEntity::class, ChartCacheEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun lotDao(): LotDao
    abstract fun priceDao(): PriceDao
    abstract fun newsDao(): NewsDao
    abstract fun chartCacheDao(): ChartCacheDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "trades.db")
                    // v2 added prices.prevClose; v3 added chart_cache. Both changes are
                    // additive/refetchable caches, so dropping and rebuilding is safe.
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
    }
}
