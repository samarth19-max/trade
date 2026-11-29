package com.trades.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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

        /**
         * v1 -> v2: prices gained a prevClose column. Rebuilt via copy-table so
         * the resulting schema matches Room's expectation exactly (a plain
         * ALTER TABLE ADD COLUMN with DEFAULT would fail Room's validation).
         * Lots/watchlists are untouched — user data survives.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `prices_new` (" +
                        "`symbol` TEXT NOT NULL, `price` REAL NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `prevClose` REAL NOT NULL, " +
                        "PRIMARY KEY(`symbol`))"
                )
                db.execSQL(
                    "INSERT INTO prices_new (symbol, price, updatedAt, prevClose) " +
                        "SELECT symbol, price, updatedAt, 0.0 FROM prices"
                )
                db.execSQL("DROP TABLE prices")
                db.execSQL("ALTER TABLE prices_new RENAME TO prices")
            }
        }

        /** v2 -> v3: new chart_cache table (purely additive). */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chart_cache` (" +
                        "`symbol` TEXT NOT NULL, `range` TEXT NOT NULL, " +
                        "`points` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`symbol`, `range`))"
                )
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "trades.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    // Last-resort only: with the migrations above this never fires.
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
    }
}
