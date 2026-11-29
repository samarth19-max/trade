package com.trades.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** User-chosen appearance, independent of the OS setting. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark");

    companion object {
        fun from(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

private val Context.dataStore by preferencesDataStore(name = "settings")

/**
 * DataStore-backed app settings: appearance, price-alert preferences, and the
 * small dedupe keys the alert worker uses to avoid repeat notifications.
 *
 * Notifications are OFF by default — enabling them is explicit user consent
 * (aligned with DPDP 2023 consent expectations), and alerts are factual price
 * movements the user configures, not advice.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val ALERT_THRESHOLD = doublePreferencesKey("alert_threshold_pct")
        val ALERT_LAST_FIRED = stringPreferencesKey("alert_last_fired")
        val LONG_TERM_MILESTONES = stringPreferencesKey("lt_milestones_done")
        val FAVOURITES = stringPreferencesKey("favourite_symbols")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { ThemeMode.from(it[Keys.THEME]) }

    val alertsEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.ALERTS_ENABLED] ?: false }

    /** Day-change % that triggers a notification (default 2%). */
    val alertThreshold: Flow<Double> = context.dataStore.data.map { it[Keys.ALERT_THRESHOLD] ?: 2.0 }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERTS_ENABLED] = enabled }
    }

    suspend fun setAlertThreshold(pct: Double) {
        context.dataStore.edit { it[Keys.ALERT_THRESHOLD] = pct }
    }

    /** One-shot suspend read for the background worker. */
    suspend fun snapshot(): Snapshot = Snapshot(
        alertsEnabled = alertsEnabled.first(),
        alertThreshold = alertThreshold.first(),
    )

    data class Snapshot(val alertsEnabled: Boolean, val alertThreshold: Double)

    // ---- Alert dedupe ------------------------------------------------------

    /** map of symbol -> "yyyy-MM-dd|UP" / "yyyy-MM-dd|DOWN" last fired. */
    suspend fun lastPriceAlert(symbol: String): String? =
        context.dataStore.data.map { it[stringPreferencesKey("fired_price_$symbol")] }.first()

    suspend fun markPriceAlertFired(symbol: String, dayKey: String, direction: String) {
        context.dataStore.edit { it[stringPreferencesKey("fired_price_$symbol")] = "$dayKey|$direction" }
    }

    /** Set of symbols whose 1-year long-term milestone notification already fired. */
    suspend fun milestoneDone(symbol: String): Boolean =
        context.dataStore.data.map { prefs ->
            prefs[Keys.LONG_TERM_MILESTONES]?.split(",")?.contains(symbol) == true
        }.first()

    suspend fun markMilestoneDone(symbol: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LONG_TERM_MILESTONES]?.split(",")?.filter { it.isNotBlank() }?.toSet()
                ?: emptySet()
            prefs[Keys.LONG_TERM_MILESTONES] = (current + symbol).joinToString(",")
        }
    }

    // ---- Favourites (daily-summary watchlist) ------------------------------

    val favourites: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.FAVOURITES]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun favouritesOnce(): Set<String> = favourites.first()

    suspend fun setFavourites(symbols: Set<String>) {
        context.dataStore.edit { it[Keys.FAVOURITES] = symbols.joinToString(",") }
    }

    /** Seeds the starter favourites only when nothing was saved before. */
    suspend fun seedFavouritesIfEmpty(symbols: Set<String>) {
        if (favouritesOnce().isEmpty()) setFavourites(symbols)
    }
}
