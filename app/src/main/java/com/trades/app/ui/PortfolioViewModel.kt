package com.trades.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trades.app.data.AppDatabase
import com.trades.app.data.LotEntity
import com.trades.app.data.NewsEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioRepository
import com.trades.app.sync.HistoryFetcher
import com.trades.app.sync.MarketHours
import com.trades.app.sync.NewsFetcher
import com.trades.app.sync.PriceFetcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state of the per-stock chart. */
data class ChartUiState(
    val symbol: String = "",
    val name: String? = null,
    val range: ChartRange = ChartRange.R1M,
    val series: List<OhlcPoint> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

/** A transient message, optionally with an action such as Undo. */
data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null,
)

class PortfolioViewModel(private val db: AppDatabase) : ViewModel() {
    private val repo = PortfolioRepository(db)
    private val priceFetcher = PriceFetcher(db)
    private val historyFetcher = HistoryFetcher(db)
    private val newsFetcher = NewsFetcher(db)

    val filter = MutableStateFlow(PortfolioFilter())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _lastRefresh = MutableStateFlow<Long?>(null)
    val lastRefresh: StateFlow<Long?> = _lastRefresh.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    /** Whether the NSE session is currently open; drives the live loop and the UI badge. */
    private val _marketOpen = MutableStateFlow(MarketHours.isOpenNow())
    val marketOpen: StateFlow<Boolean> = _marketOpen.asStateFlow()

    val watchlists: StateFlow<List<WatchlistEntity>> =
        db.watchlistDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val positions: StateFlow<List<PortfolioPosition>> =
        repo.observePositions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Live quotes ────────────────────────────────────────────────────────

    private var refreshJob: Job? = null
    private var liveJob: Job? = null

    /**
     * One quote refresh for every tracked symbol, at most once per
     * [minGapMillis]. Runs even outside NSE hours (Yahoo serves last close),
     * so the book is never empty on a weekend.
     */
    fun refreshQuotes(force: Boolean = false, minGapMillis: Long = 15_000) {
        if (_refreshing.value) return
        val last = _lastRefresh.value
        if (!force && last != null && System.currentTimeMillis() - last < minGapMillis) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                val symbols = db.lotDao().symbols()
                if (symbols.isNotEmpty()) {
                    val fetched = priceFetcher.refresh(symbols)
                    if (fetched > 0) {
                        _lastRefresh.value = System.currentTimeMillis()
                    } else {
                        _message.value = UiMessage("Couldn't reach the market feed. Showing last known prices.")
                    }
                }
            } finally {
                _refreshing.value = false
            }
        }
    }

    /**
     * Keeps quotes fresh while the app is visible. One refresh on open (so the
     * book shows the last close even on a weekend), then polls only while the
     * NSE session is open. When the market is closed nothing moves: no HTTP
     * calls and no database writes until it reopens.
     */
    fun startLiveQuotes(intervalMillis: Long = 60_000) {
        if (liveJob?.isActive == true) return
        liveJob = viewModelScope.launch {
            refreshQuotes(force = true)
            while (true) {
                _marketOpen.value = MarketHours.isOpenNow()
                delay(intervalMillis)
                _marketOpen.value = MarketHours.isOpenNow()
                if (_marketOpen.value) refreshQuotes()
            }
        }
    }

    fun marketStatus(): String = MarketHours.statusLabel()

    fun consumeMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = UiMessage(text)
    }

    // ── Lists & lots ──────────────────────────────────────────────────────

    /** A list is created on demand for imported lots that have no home. */
    private suspend fun ensureList(): Long {
        db.watchlistDao().observeAll().first().firstOrNull()?.let { return it.id }
        return db.watchlistDao().insert(WatchlistEntity(name = "My Holdings"))
    }

    fun createList(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { db.watchlistDao().insert(WatchlistEntity(name = name.trim())) }
    }

    fun renameList(id: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { db.watchlistDao().rename(id, name.trim()) }
    }

    fun deleteList(id: Long) {
        viewModelScope.launch {
            db.lotDao().deleteForList(id)
            db.watchlistDao().deleteById(id)
        }
    }

    fun addLot(listId: Long?, symbol: String, quantity: Double, price: Double, buyDate: Long) {
        if (symbol.isBlank() || quantity <= 0 || price <= 0) return
        val normalized = com.trades.app.sync.SymbolResolver.normalize(symbol)
        viewModelScope.launch {
            val targetList = listId ?: ensureList()
            db.lotDao().insert(
                LotEntity(
                    watchlistId = targetList,
                    symbol = normalized,
                    quantity = quantity,
                    price = price,
                    buyDate = buyDate,
                )
            )
            _message.value = UiMessage("Added $normalized to your holdings")
            refreshQuotes(force = true)
        }
    }

    /** Deletes a lot and offers an Undo action in the message bar. */
    fun deleteLot(lotId: Long) {
        viewModelScope.launch {
            val lot = db.lotDao().getById(lotId) ?: return@launch
            db.lotDao().deleteById(lotId)
            _message.value = UiMessage(
                text = "Deleted ${lot.symbol} lot",
                actionLabel = "Undo",
                action = {
                    viewModelScope.launch {
                        db.lotDao().insert(lot)
                        refreshQuotes(force = true)
                    }
                },
            )
        }
    }

    /** Edits an existing lot's quantity, price and buy date. */
    fun updateLot(lotId: Long, quantity: Double, price: Double, buyDate: Long) {
        if (quantity <= 0 || price <= 0) return
        viewModelScope.launch {
            val lot = db.lotDao().getById(lotId) ?: return@launch
            db.lotDao().update(lot.copy(quantity = quantity, price = price, buyDate = buyDate))
            _message.value = UiMessage("Lot updated")
        }
    }

    /** Imports parsed CSV lots into [listId] (or a new list). */
    fun importLots(lots: List<LotEntity>, listId: Long?) {
        if (lots.isEmpty()) return
        viewModelScope.launch {
            val target = listId ?: ensureList()
            db.lotDao().insertAll(
                lots.map {
                    it.copy(
                        watchlistId = target,
                        symbol = com.trades.app.sync.SymbolResolver.normalize(it.symbol),
                    )
                }
            )
            _message.value = UiMessage("Imported ${lots.size} lots")
            refreshQuotes(force = true)
        }
    }

    // ── Per-stock chart ──────────────────────────────────────────────────

    val selectedSymbol = MutableStateFlow<String?>(null)

    private val _chart = MutableStateFlow(ChartUiState())
    val chart: StateFlow<ChartUiState> = _chart.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val newsFlow: StateFlow<List<NewsEntity>> = selectedSymbol
        .flatMapLatest { sym -> db.newsDao().observeForSymbol(sym ?: "") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The live position for the selected symbol (price, P&L), if held. */
    val selectedPosition: StateFlow<PortfolioPosition?> =
        combine(selectedSymbol, positions) { sym, list -> list.firstOrNull { it.symbol == sym } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun openChart(symbol: String, range: ChartRange = ChartRange.R1M) {
        selectedSymbol.value = symbol
        loadChart(symbol, range)
        viewModelScope.launch { newsFetcher.refresh(symbol) }
    }

    fun loadChart(symbol: String, range: ChartRange) {
        _chart.update { it.copy(symbol = symbol, range = range, loading = true, error = null) }
        viewModelScope.launch {
            val result = historyFetcher.fetch(symbol, range)
            _chart.update {
                if (it.symbol != symbol || it.range != range) it
                else it.copy(
                    series = result.points,
                    name = result.name ?: it.name,
                    loading = false,
                    error = if (result.points.isEmpty()) "No price history available for $symbol" else null,
                )
            }
        }
    }

    fun clearChartSelection() {
        selectedSymbol.value = null
        _chart.value = ChartUiState()
    }
}
