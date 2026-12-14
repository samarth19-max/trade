package com.trades.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.trades.app.data.WatchlistEntity
import com.trades.app.ui.theme.Teal

/** Dialog to record a buy: symbol, quantity, price and the list it belongs to. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHoldingDialog(
    lists: List<WatchlistEntity>,
    onDismiss: () -> Unit,
    onConfirm: (listId: Long?, symbol: String, qty: Double, price: Double) -> Unit,
) {
    var symbol by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var listId by remember { mutableStateOf<Long?>(lists.firstOrNull()?.id) }
    var dropdown by remember { mutableStateOf(false) }

    val qtyValue = qty.toDoubleOrNull()
    val priceValue = price.toDoubleOrNull()
    val valid = symbol.isNotBlank() && qtyValue != null && qtyValue > 0 && priceValue != null && priceValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add holding") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = symbol,
                    onValueChange = { symbol = it.uppercase().filter { c -> c.isLetterOrDigit() || c in ".-&^" } },
                    label = { Text("Symbol (e.g. RELIANCE.NS)") },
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
                ExposedDropdownMenuBox(expanded = dropdown, onExpandedChange = { dropdown = it }) {
                    OutlinedTextField(
                        value = lists.firstOrNull { it.id == listId }?.name ?: "New list",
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
                    "Tip: Indian tickers need a suffix on Yahoo, e.g. RELIANCE.NS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(listId, symbol.trim(), qtyValue!!, priceValue!!) },
                enabled = valid,
            ) { Text("Add", color = Teal) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
