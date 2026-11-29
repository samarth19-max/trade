package com.trades.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trades.app.data.AppDatabase
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioFilters
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioRepository
import com.trades.app.sync.PriceFetcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PortfolioViewModel(private val db: AppDatabase) : ViewModel() {
    private val repo = PortfolioRepository(db)

    val filter = MutableStateFlow(PortfolioFilter())

    val watchlists: StateFlow<List<WatchlistEntity>> =
        db.watchlistDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val positions: StateFlow<List<PortfolioPosition>> =
        repo.observePositions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Live refresh: one quote refresh per second while the app is visible
     * (driven by a lifecycle-aware loop in the UI). Outside NSE market hours
     * (MarketHours gate) a tick is a no-op so a Sunday poll doesn't burn data.
     * When the app is closed there is no background activity at all — the
     * loop lives only in the visible activity's lifecycle, swipe-kill ends it.
     */
    private val refresher = PriceFetcher(db)
    private val newsFetcher = com.trades.app.sync.NewsFetcher(db)

    /** One tick of the live loop: re-pull quotes for the tracked symbols. */
    suspend fun refreshTick() {
        if (!com.trades.app.sync.MarketHours.isOpenNow()) return
        val symbols = db.lotDao().observeAll().first().map { it.symbol }
        refresher.refresh(symbols)
    }

    fun createList(name: String) {
        viewModelScope.launch { db.watchlistDao().insert(WatchlistEntity(name = name)) }
    }

    /** Per-stock chart state: selected symbol + its loaded history. */
    val selectedSymbol = MutableStateFlow<String?>(null)
    val chartSeries = MutableStateFlow<List<com.trades.app.domain.OhlcPoint>>(emptyList())
    val newsFlow = selectedSymbol.flatMapLatest { sym ->
        db.newsDao().observeForSymbol(sym ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val history = com.trades.app.sync.HistoryFetcher(db)

    fun openChart(symbol: String) {
        selectedSymbol.value = symbol
        viewModelScope.launch {
            chartSeries.value = history.fetch(symbol, com.trades.app.domain.ChartRange.ALL)
        }
        viewModelScope.launch { newsFetcher.refresh(symbol) }
    }

    /** Re-pull history for a different time range when the range chip changes. */
    fun loadHistory(symbol: String, range: com.trades.app.domain.ChartRange) {
        viewModelScope.launch {
            chartSeries.value = history.fetch(symbol, range)
        }
    }

    fun renameList(id: Long, name: String) {
        viewModelScope.launch { db.watchlistDao().rename(id, name) }
    }

    /** Renameable list support: update() rewrites the name row. */
    fun addLot(listId: Long, symbol: String, quantity: Double, price: Double, buyDate: Long) {
        viewModelScope.launch {
            db.lotDao().insert(
                com.trades.app.data.LotEntity(
                    watchlistId = listId,
                    symbol = symbol,
                    quantity = quantity,
                    price = price,
                    buyDate = buyDate,
                )
            )
        }
    }
}
