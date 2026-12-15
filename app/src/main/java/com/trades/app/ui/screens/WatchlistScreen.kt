package com.trades.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.PortfolioPosition
import com.trades.app.sync.Fmt
import com.trades.app.ui.components.EmptyState
import com.trades.app.ui.components.GlowCard
import com.trades.app.ui.components.pnlColor
import com.trades.app.ui.theme.NumeralStyle

/**
 * Lists management: rename, delete, and a glance at each list's value and
 * P&L. Imported and manually added lots live in these lists.
 */
@Composable
fun WatchlistScreen(
    lists: List<WatchlistEntity>,
    positions: List<PortfolioPosition>,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onImportCsv: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<WatchlistEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<WatchlistEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
            Text("Lists", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Group your holdings into named lists",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.size(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Import CSV")
                }
                OutlinedButton(onClick = { creating = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("New list")
                }
            }
        }
        if (lists.isEmpty()) {
            EmptyState(
                title = "No lists yet",
                message = "Create a list, or add a holding and one is made for you.",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(lists, key = { it.id }) { list ->
                    val inList = positions.filter { it.listId == list.id }
                    val value = inList.sumOf { it.marketValue ?: it.costBasis }
                    val pnl = inList.sumOf { it.unrealizedPnl ?: 0.0 }
                    GlowCard(contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(list.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${inList.size} holdings · ${Fmt.compactMoney(value)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (inList.isNotEmpty()) {
                                    Text(
                                        Fmt.signedMoney(pnl),
                                        style = MaterialTheme.typography.bodySmall.merge(NumeralStyle),
                                        color = pnlColor(pnl),
                                    )
                                }
                            }
                            IconButton(onClick = { editing = list }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Rename list",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { deleting = list }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete list",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        NameDialog(
            title = "New list",
            initial = "",
            onDismiss = { creating = false },
            onConfirm = { name ->
                onCreate(name)
                creating = false
            },
        )
    }
    editing?.let { list ->
        NameDialog(
            title = "Rename list",
            initial = list.name,
            onDismiss = { editing = null },
            onConfirm = { name ->
                onRename(list.id, name)
                editing = null
            },
        )
    }
    deleting?.let { list ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${list.name}”?") },
            text = { Text("Its holdings will be removed too. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { onDelete(list.id); deleting = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("List name") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
