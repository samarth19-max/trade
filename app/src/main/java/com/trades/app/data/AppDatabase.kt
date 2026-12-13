package com.trades.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WatchlistEntity::class,
        LotEntity::class,
        PriceEntity::class,
        NewsEntity::class,
        CandleEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun lotDao(): LotDao
    abstract fun priceDao(): PriceDao
    abstract fun newsDao(): NewsDao
    abstract fun candleDao(): CandleDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "trades.db")
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SampleDataCallback)
                    .build()
                    .also { instance = it }
            }

        /**
         * v1 -> v2: day-change column on quotes, news source + symbol index,
         * and the on-device OHLC history cache.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prices ADD COLUMN prevClose REAL")
                db.execSQL("ALTER TABLE news ADD COLUMN source TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_news_symbol ON news (symbol)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `candles` (" +
                        "`symbol` TEXT NOT NULL, `time` INTEGER NOT NULL, `open` REAL NOT NULL, " +
                        "`high` REAL NOT NULL, `low` REAL NOT NULL, `close` REAL NOT NULL, " +
                        "`volume` INTEGER NOT NULL, PRIMARY KEY(`symbol`, `time`))"
                )
            }
        }

        /**
         * A brand-new install has no holdings (and therefore nothing to fetch),
         * which reads as a broken app. Seed a small sample book on first create;
         * it can be deleted from the Watchlists screen.
         */
        private object SampleDataCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                val now = System.currentTimeMillis()
                val day = 24L * 60 * 60 * 1000

                fun list(id: Long, name: String) = db.execSQL(
                    "INSERT INTO watchlists (id, name, createdAt) VALUES (?, ?, ?)",
                    arrayOf<Any?>(id, name, now),
                )
                fun lot(listId: Long, symbol: String, qty: Double, price: Double, ageDays: Long) =
                    db.execSQL(
                        "INSERT INTO lots (watchlistId, symbol, quantity, price, buyDate, brokerRef) " +
                            "VALUES (?, ?, ?, ?, ?, NULL)",
                        arrayOf<Any?>(listId, symbol, qty, price, now - ageDays * day),
                    )

                list(1, "Long Term")
                list(2, "Swing Trades")
                lot(1, "RELIANCE", 12.0, 2450.50, 420)
                lot(1, "HDFCBANK", 20.0, 1520.25, 380)
                lot(1, "INFY", 15.0, 1580.00, 200)
                lot(2, "TCS", 8.0, 3720.75, 40)
                lot(2, "TATAMOTORS", 30.0, 810.10, 15)
                lot(2, "ZOMATO", 100.0, 142.30, 5)
            }
        }
    }
}
