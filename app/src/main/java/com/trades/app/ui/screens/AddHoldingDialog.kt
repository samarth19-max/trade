package com.trades.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trades.app.data.WatchlistEntity
import com.trades.app.sync.Fmt
import com.trades.app.ui.theme.Teal

/** Dialog to record a buy: symbol, quantity, price, buy date and the list it belongs to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHoldingDialog(
    lists: List<WatchlistEntity>,
    onDismiss: () -> Unit,
    onConfirm: (listId: Long?, symbol: String, qty: Double, price: Double, buyDate: Long) -> Unit,
) {
    var symbol by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var buyDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var listId by remember { mutableStateOf<Long?>(lists.firstOrNull()?.id) }
    var dropdown by remember { mutableStateOf(false) }

    val qtyValue = qty.toDoubleOrNull()
    val priceValue = price.toDoubleOrNull()
    val valid = symbol.isNotBlank() && qtyValue != null && qtyValue > 0 && priceValue != null && priceValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add holding") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { symbol = it.uppercase().filter { c -> c.isLetterOrDigit() || c in ".-&^" } },
                    label = { Text("Stock symbol") },
                    supportingText = { Text("NSE ticker, e.g. RELIANCE") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        label = { Text("Buy price") },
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
                Text(
                    "Your ticker is looked up on the NSE automatically; a .NS suffix is optional.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(listId, symbol.trim(), qtyValue!!, priceValue!!, buyDate) },
                enabled = valid,
            ) { Text("Add", color = Teal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )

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
