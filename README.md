# Trades — Paytm Money-style stock portfolio for Android

A native Android (Jetpack Compose) stock portfolio manager for Indian markets,
rebuilt with a Paytm Money-inspired interface: navy summary cards, index
spotlight with live sparklines, top movers, monogram holding rows, and a
Kronos-AI forecast overlay on charts.

**Requires Android 10 (API 29) or above.** Runs on all newer Android versions
(15/16+ edge-to-edge handled).

## Features

**Markets & data**
- 📊 **Markets home** — NIFTY 50 / SENSEX / BANK NIFTY cards with live value, day change and real 1-day sparklines; market-hours status; refresh button
- 🔥 **Top movers** — day gainers/losers from an NSE heavyweights basket, tappable into charts
- ⭐ **Favourites & daily summary** — star any stock; a Kite-inspired *Today's summary* page recaps the session for your favourites: advances/declines banner, best & worst performer, and per-stock **O/H/L/C columns with sparklines** (Zerodha Kite style)
- 📈 **Interactive charts** — drag sideways to slide into older data, pinch to zoom, auto-fitting Y-axis, gold dashed **average-cost line**, line & candlestick modes, SMA 20/50 overlays, 1D→ALL ranges
- 🤖 **Kronos AI forecast** — dashed gold projection of the next 30 closes (drift model by default; drop in `assets/models/kronos.onnx` for the real Kronos-mini via ONNX Runtime)
- 🔗 **TradingView charts** — vendored lightweight-charts in a WebView as an alternate engine
- 🗞 **Company news** — expandable headlines, open-in-browser

**Portfolio & analysis**
- 💼 **Portfolio** — navy summary card (current value / invested / returns), multiple named lists, search, filters & sorting, monogram holding rows
- 🟡 **Long-term highlighting** — holdings ≥1 year get a gold edge + green tint everywhere, plus dedicated factual analysis cards (period, return, price-vs-cost, 50-session trend, LTCG note)
- 🧮 **Insights** — allocation donut, weight bars, invested/returns stats, best & worst performers
- 🧾 **Lots** — per-lot rows with holding age, per-lot P&L and delete; avg-cost weighting across lots
- 📥 **Paytm Money CSV import** + add-stock sheet with date picker and live-price prefill

**Alerts, settings & compliance**
- 🔔 **Price-change notifications** — opt-in, configurable % threshold, factual text only ("RELIANCE up 2.4% today… Not investment advice"), deduped, max 3/check, NSE-hours gated, plus a one-time 1-year long-term milestone alert
- ⚙️ **Settings** — System/Light/Dark theme switcher (persisted), alert threshold slider, compliance section
- 🇮🇳 **India-compliant framing** — factual observations only; the app states it is not a SEBI-registered adviser and nothing is investment advice; Indian ₹ formatting (1,23,456.78) throughout
- 🛜 **Resilient data** — Yahoo v8 quotes with day change, NSE `.NS` symbol mapping, 60s rate-limit back-off, chart history cached in Room (network → cache → sample chain), 10s in-app refresh, 15-min background checks
- 🎨 Paytm Money-style design system (Inter typography, navy/cyan palette), adaptive launcher icon, branded splash, edge-to-edge, persistent hamburger drawer on every screen
- 🖤 **AMOLED black dark mode** — true-black surfaces in dark theme (Settings → Theme → Dark)
- 🔒 **Security** — HTTPS-only network config, cloud backup disabled, hardened WebView (no file/content access, no popups), no secrets or tokens shipped
- 🕐 **Live freshness badge** — "LIVE · quotes updated Ns ago" on Markets (in-app refresh every 10s during NSE hours)

## Screens

### Pages (bottom navigation)

| Markets | Portfolio | Insights |
| --- | --- | --- |
| ![Markets](docs/screenshots/app_markets.png) | ![Portfolio](docs/screenshots/app_portfolio.png) | ![Insights](docs/screenshots/app_insights.png) |

### Stock page

| Chart + lots + news | 1M range view |
| --- | --- |
| ![Stock detail](docs/screenshots/stock_detail.png) | ![Stock detail 1M](docs/screenshots/stock_detail_candles.png) |

### Menus & dialogs

| Add-stock sheet (+ Import CSV) | Date picker | Filters ("In profit" selected) |
| --- | --- | --- |
| ![Add stock sheet](docs/screenshots/menu_add_stock_sheet.png) | ![Date picker](docs/screenshots/menu_date_picker.png) | ![Filters](docs/screenshots/portfolio_filters.png) |

| Drawer menu | Settings (theme + alerts) | Daily summary (Kite-style) | Stock info + 52w range |
| --- | --- | --- | --- |
| ![Drawer](docs/screenshots/menu_drawer.png) | ![Settings](docs/screenshots/menu_settings.png) | ![Daily summary](docs/screenshots/day_summary.png) | ![Stock detail](docs/screenshots/stock_detail.png) |

| New list | Delete-lot confirm | Date picker | Filters |
| --- | --- | --- | --- |
| ![New list](docs/screenshots/menu_new_list_dialog.png) | ![Delete lot](docs/screenshots/menu_delete_lot_dialog.png) | ![Date picker](docs/screenshots/menu_date_picker.png) | ![Filters](docs/screenshots/portfolio_filters.png) |
| --- | --- | --- | --- |
| ![Settings](docs/screenshots/menu_settings.png) | ![Daily summary](docs/screenshots/day_summary.png) | ![New list dialog](docs/screenshots/menu_new_list_dialog.png) | ![Delete lot dialog](docs/screenshots/menu_delete_lot_dialog.png) |

### What each tab shows

| Tab | Contents |
| --- | --- |
| **Markets** | NIFTY 50 / SENSEX / BANK NIFTY cards with live value, day change and a real 1-day sparkline; Top movers grid from an NSE heavyweights basket; market-hours status; refresh button; tappable index cards |
| **Portfolio** | Navy gradient summary card (current value, invested, total returns), list chips + New list, search, gain/sort filter chips, holding rows with monogram avatars, day-change pills and per-row P&L; FAB opens the add-stock sheet |
| **Insights** | Allocation donut with current value in the center, weight bars per holding, invested/returns/best/worst performer stats |
| **Stock detail** | Price header with day change + your-position P&L, Your-lots rows with per-lot delete, 1D…ALL ranges, line/candle charts, SMA 20/50 overlays, **Kronos AI forecast** (dashed gold projection), TradingView WebView toggle, company news |

Plus: branded splash screen, adaptive launcher icon, bottom navigation,
edge-to-edge layout, and Paytm Money holdings CSV import.

### v1.3 highlights

- **Settings tab** — System/Light/Dark theme switcher (DataStore-persisted), opt-in
  price-change notifications with a configurable threshold (max 3 per check,
  factual text only), and a SEBI-compliance section. `POST_NOTIFICATIONS` is
  runtime-requested on Android 13+; alerts are OFF by default.
- **Interactive charts** — drag sideways to slide into older sessions, pinch to
  zoom; Y-axis auto-fits the visible window; your average cost is drawn as a
  gold dashed line; Kronos forecast renders when viewing the latest edge.
- **Long-term analysis** — holdings ≥1 year get a gold edge + green tint on the
  portfolio list and a dedicated factual analysis card on the stock page
  (holding period, total return, price-vs-cost, 50-session trend, LTCG note —
  observations only, never advice).
- **Filters** — new "LT gains" / "LT losses" chips isolate long-term holdings
  in profit/loss.
- **Expandable news** — tap a headline bar to expand the full text; the ↗ button
  opens the article in the browser.

## Build

```bash
# JDK 17 + Android SDK (compileSdk 36) required
./gradlew assembleDebug
```

If the wrapper isn't generated yet: `gradle wrapper --gradle-version 8.13`.

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

## Design system

Built following the ui-ux-pro-max-skill dataset rules (from the curated
AI/developer repos list):

- **Typography** — Inter (typography.csv row 60, the fintech/trading pick):
  700/800 for headline numbers, 400 body, 500 uppercase tracked labels.
- **Chart semantics** — bullish `#26A69A` / bearish `#EF5350` (charts.csv,
  TradingView standard), forecast overlay in gold.
- **Brand** — Paytm Money-style deep navy `#00326D` + cyan `#00B9F1`, white
  paper cards, `F5F7FA` background, green/red P&L with container tints.
- **Indian number format** — `₹1,23,456.78` lakh/crore grouping everywhere.

## Technical notes

- **Quotes** — Yahoo v8 chart `meta.regularMarketPrice` + `chartPreviousClose`
  (the older v7 spark endpoint now returns 401). Symbols are transparently
  mapped to NSE (`RELIANCE` → `RELIANCE.NS`).
- **Live loop** — quotes every 2 s only while the app is visible and NSE is
  open (Mon–Fri 09:15–15:30 IST); no background work when closed.
- **Offline** — charts fall back to deterministic sample series (clearly
  labelled in the UI) when a fetch fails; quotes fall back to last cached.
- **Kronos** — `KronosForecaster` drift projection runs by default; drop an
  ONNX export at `assets/models/kronos.onnx` to use the real Kronos-mini model
  via `KronosOnnxModel` (onnxruntime-android).
- **First run** — an empty database is seeded with a clearly-labelled
  "Demo Portfolio" so the UI is populated immediately; add your own lots or
  import a CSV to replace it.

## Testing

```bash
./gradlew test            # portfolio logic + series math + screenshot renders
```

Screenshot tests render the real screens on the JVM via Robolectric native
graphics and write PNGs to `app/build/test-screenshots/` — visual regression
checking without a device.
