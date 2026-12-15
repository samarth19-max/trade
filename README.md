# Trades

A native Android portfolio tracker for Indian equities: holdings, P&L, live
quotes, interactive charts and company news, built with Kotlin and Jetpack
Compose.

## Features

- **Holdings** – every position with quantity-weighted average cost, live
  price, unrealised P&L and long-term (>1 year) flags. Search, filter
  (gainers/losers/long-term) and sort. Pull down to refresh quotes.
- **Add holdings** – a bottom sheet with live stock search (type a company
  name, pick the NSE listing), quantity, buy price, buy date and list.
  Indian exchange suffixes are normalised so one stock is always one position.
- **Edit & undo** – edit any lot's quantity, price or buy date; deleting a lot
  offers Undo in the message bar.
- **Overview** – allocation donut with a per-holding breakdown, invested vs.
  current value, total and daily P&L, return, best/worst movers.
- **Stock detail** – interactive price chart (line/area or candles) with
  drag-to-inspect crosshair, price/time axis labels, volume bars, range
  selection (1D–ALL), SMA/EMA overlays and a dashed trend projection.
  Optional TradingView WebView engine using the vendored `lightweight-charts`
  bundle. Your position stats, purchase lots and company news below.
- **Lists** – group holdings into named lists; rename, delete or import a
  broker CSV.
- **Theme** – system, light or dark, remembered across launches.
- **Live quotes** – refreshed from Yahoo Finance on open and every minute while
  the NSE session (Mon–Fri 09:15–15:30 IST) is open. Outside market hours the
  app fetches once, then stops polling, and identical quotes are never
  rewritten, so nothing "moves" while the market is closed. Quotes are cached
  in Room so the app still shows your book offline.
- **Sample data** – a fresh install seeds a small example portfolio so the app
  is never an empty screen; delete it from the Lists tab.

## Architecture

```
app/src/main/java/com/trades/app/
├── MainActivity.kt            # entry point
├── data/                      # Room entities, DAOs, database (+ migrations, seed)
├── domain/                    # models, aggregation, filters, series math
├── sync/                      # Yahoo fetchers, host-validated HTTP, formatting
└── ui/
    ├── PortfolioViewModel.kt  # state + sync orchestration
    ├── RootHost.kt            # tab shell + detail navigation
    ├── components/            # design-system composables
    ├── screens/               # holdings, overview, detail, chart, lists, dialogs
    └── theme/                 # colour, type, Material 3 theme
```

Data flows one way: Room `Flow`s are aggregated in the repository, combined
with cached quotes, and exposed as `StateFlow`s the Compose UI collects.

## Networking & safety

All outbound requests go through `sync/Http.kt`, which only allows `http`/`https`
URLs to an allow-list of Yahoo Finance hosts and refuses hosts that resolve to
loopback, private, link-local or reserved addresses.

## Install

Download the signed release APK from the [latest release](https://github.com/samarth19-max/trade/releases/latest):

**https://github.com/samarth19-max/trade/releases/download/v0.7/app-release.apk**

Android 12+ (API 31). Enable "install unknown apps" for your browser or file
manager when prompted.

## Build

Requires JDK 17+ and the Android SDK (platform 36). Then:

```bash
./gradlew :app:assembleDebug      # APK at app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest  # unit tests
```

`local.properties` must point at your SDK (`sdk.dir=/path/to/Android/Sdk`) and is
git-ignored.
