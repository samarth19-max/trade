package com.trades.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trades.app.data.WatchlistEntity
import com.trades.app.sync.Fmt
import com.trades.app.sync.StockSuggestion
import com.trades.app.sync.SymbolSearch
import kotlinx.coroutines.delay

/**
 * Bottom sheet to record a buy. The stock field searches Yahoo as you type so
 * you can pick a company by name; quantity, price, buy date and list follow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHoldingSheet(
    lists: List<WatchlistEntity>,
    onDismiss: () -> Unit,
    onConfirm: (listId: Long?, symbol: String, qty: Double, price: Double, buyDate: Long) -> Unit,
    initialSymbol: String? = null,
    initialListId: Long? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf(initialSymbol ?: "") }
    var selected by remember {
        mutableStateOf(initialSymbol?.let { StockSuggestion(it, "", "") })
    }
    var suggestions by remember { mutableStateOf<List<StockSuggestion>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var buyDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var listId by remember { mutableStateOf(initialListId ?: lists.firstOrNull()?.id) }
    var dropdown by remember { mutableStateOf(false) }

    LaunchedEffect(query, selected) {
        if (selected != null) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        val q = query.trim()
        if (q.length < 2) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(350)
        searching = true
        suggestions = SymbolSearch.search(q)
        searching = false
    }

    val symbol = selected?.symbol ?: query.trim().uppercase()
    val qtyValue = qty.toDoubleOrNull()
    val priceValue = price.toDoubleOrNull()
    val valid = symbol.isNotBlank() && qtyValue != null && qtyValue > 0 && priceValue != null && priceValue > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Add holding", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = if (selected != null) selected!!.symbol else query,
                onValueChange = {
                    query = it
                    selected = null
                },
                label = { Text("Search stock") },
                placeholder = { Text("e.g. Reliance, TCS, Infosys") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    when {
                        searching -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        selected != null -> Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (selected != null && selected!!.name.isNotBlank()) {
                Text(
                    selected!!.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (suggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        suggestions.take(5).forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = s
                                        query = s.symbol
                                        suggestions = emptyList()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.symbol, style = MaterialTheme.typography.titleSmall)
                                    if (s.name.isNotBlank()) {
                                        Text(
                                            s.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Text(
                                    exchangeLabel(s.exchange),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qty,
                    onValueChange = { qty = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Buy price (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = Fmt.dateTime(buyDate).substringBefore(','),
                onValueChange = {},
                readOnly = true,
                label = { Text("Buy date") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Rounded.DateRange, contentDescription = "Pick buy date")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            ExposedDropdownMenuBox(expanded = dropdown, onExpandedChange = { dropdown = it }) {
                OutlinedTextField(
                    value = lists.firstOrNull { it.id == listId }?.name ?: "New list (created automatically)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("List") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdown) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                androidx.compose.material3.DropdownMenu(expanded = dropdown, onDismissRequest = { dropdown = false }) {
                    lists.forEach { list ->
                        DropdownMenuItem(
                            text = { Text(list.name) },
                            onClick = { listId = list.id; dropdown = false },
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onConfirm(listId, symbol, qtyValue!!, priceValue!!, buyDate) },
                enabled = valid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Add to portfolio", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showDatePicker) {
        // Material's DatePicker works in UTC millis; convert from/to the
        // device's local date so IST users don't get an off-by-one day.
        val localDate = java.time.Instant.ofEpochMilli(buyDate)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val utcMillis = localDate.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { picked ->
                        val date = java.time.Instant.ofEpochMilli(picked)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDate()
                        buyDate = date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun exchangeLabel(exchange: String): String = when (exchange) {
    "NSI" -> "NSE"
    "BSE" -> "BSE"
    "NYQ" -> "NYSE"
    "NMS", "NGM", "NCM" -> "NASDAQ"
    else -> exchange
}
