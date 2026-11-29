package com.trades.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.trades.app.BuildConfig
import com.trades.app.data.ThemeMode
import com.trades.app.ui.components.SectionLabel

/**
 * Settings UI: appearance (light/dark/system), opt-in price alerts with a
 * configurable threshold, and the compliance/about section. Pure state +
 * callbacks — persistence and worker scheduling live in the caller.
 */
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    alertsEnabled: Boolean,
    alertThreshold: Double,
    onThemeMode: (ThemeMode) -> Unit,
    onAlertsEnabled: (Boolean) -> Unit,
    onAlertThreshold: (Double) -> Unit,
) {
    val context = LocalContext.current
    val notificationsGranted = NotificationManagerCompat.from(context).areNotificationsEnabled()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onAlertsEnabled(true)
        } else {
            // Consent declined: honour it by keeping alerts off.
            onAlertsEnabled(false)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
        }

        // ---- Appearance ----------------------------------------------------
        item { SectionLabel("Appearance") }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Match the system, or force light / dark for the whole app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                }
            }
        }

        // ---- Price alerts ----------------------------------------------------
        item { SectionLabel("Price alerts") }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Notify me on big moves",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "Off by default. When on, factual price updates only — no advice, no spam (max 3 per check).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = alertsEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val needPermission = Build.VERSION.SDK_INT >= 33 &&
                                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                                        android.content.pm.PackageManager.PERMISSION_GRANTED
                                    if (needPermission) {
                                        // Launcher callback turns alerts on if consent is granted.
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onAlertsEnabled(true)
                                    }
                                } else {
                                    onAlertsEnabled(false)
                                }
                            },
                        )
                    }
                    if (alertsEnabled) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Alert when a holding moves more than " +
                                "%.1f%%".format(alertThreshold) + " in a day" +
                                (if (!notificationsGranted) " · notifications are OFF in system settings" else ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (notificationsGranted) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.error,
                        )
                        Slider(
                            value = alertThreshold.toFloat(),
                            onValueChange = { onAlertThreshold(it.toDouble()) },
                            valueRange = 0.5f..10f,
                            steps = 18,
                        )
                        Text(
                            "Also: a one-time note when a holding crosses the 1-year long-term mark. " +
                                "Checks run every ~15 minutes in the background during market hours; " +
                                "the app itself refreshes every 10 seconds while open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // ---- About & compliance ---------------------------------------------
        item { SectionLabel("About & compliance") }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Trades v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Market data is sourced from public feeds (Yahoo Finance) and may be delayed. " +
                            "Charts and notifications are factual observations of your own holdings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Trades is an informational tool only. It is NOT a SEBI-registered investment " +
                            "adviser, research analyst or broker, and nothing in this app — including " +
                            "automated summaries, alerts and colour highlights — is investment advice, " +
                            "a recommendation, or a solicitation to buy or sell any security. Market " +
                            "investments carry risk; consult a SEBI-registered professional before acting. " +
                            "Notification preferences are stored on your device only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
