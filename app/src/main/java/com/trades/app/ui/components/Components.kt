package com.trades.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trades.app.ui.theme.AvatarPalette
import com.trades.app.ui.theme.Loss
import com.trades.app.ui.theme.LossContainer
import com.trades.app.ui.theme.Profit
import com.trades.app.ui.theme.ProfitContainer
import kotlin.math.abs

/** Monogram avatar like Paytm Money's stock logos: colored roundel + initials. */
@Composable
fun StockAvatar(symbol: String, size: Dp, modifier: Modifier = Modifier) {
    val initials = symbol.take(2).uppercase()
    val color = remember(symbol) {
        AvatarPalette[abs(symbol.hashCode()) % AvatarPalette.size]
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}

/** Percentage pill used on rows and cards (+1.24% in green, -0.8% in red). */
@Composable
fun ChangePill(pct: Double?, modifier: Modifier = Modifier, big: Boolean = false) {
    val positive = (pct ?: 0.0) >= 0
    val bg = if (pct == null) MaterialTheme.colorScheme.surfaceVariant
    else if (positive) ProfitContainer else LossContainer
    val fg = if (pct == null) MaterialTheme.colorScheme.onSurfaceVariant
    else if (positive) Profit else Loss
    Text(
        text = pct?.let { (if (positive) "+" else "-") + "%.2f".format(kotlin.math.abs(it)) + "%" } ?: "—",
        style = if (big) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
        color = fg,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = if (big) 10.dp else 6.dp, vertical = if (big) 5.dp else 3.dp),
    )
}

/** Uppercase tracked section label (ui-ux-pro-max label pattern). */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Tiny inline line chart for index cards (real 1-day close series). */
@Composable
fun Sparkline(
    closes: List<Double>,
    up: Boolean,
    modifier: Modifier = Modifier,
    color: Color = if (up) Profit else Loss,
) {
    Canvas(modifier = modifier) {
        if (closes.size < 2) return@Canvas
        val lo = closes.min(); val hi = closes.max()
        val span = (hi - lo).coerceAtLeast(1e-9)
        val stepX = size.width / (closes.size - 1)
        val path = Path()
        closes.forEachIndexed { i, c ->
            val x = i * stepX
            val y = size.height - ((c - lo) / span * size.height)
            if (i == 0) path.moveTo(x, y.toFloat()) else path.lineTo(x, y.toFloat())
        }
        drawPath(path, color, style = Stroke(2.5f, cap = StrokeCap.Round))
    }
}

/** Green/gray market-status dot + label pair. */
@Composable
fun MarketStatusDot(open: Boolean, label: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (open) Profit else MaterialTheme.colorScheme.outline)
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

/**
 * Single-text-field dialog used for creating/renaming lists, with an optional
 * destructive extra action (e.g. "Delete list") and an optional note line.
 */
@Composable
fun TextEntryDialog(
    title: String,
    placeholder: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialText: String = "",
    extraText: String = "",
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
) {
    var text by remember { mutableStateOf(initialText) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (extraText.isNotEmpty()) {
                    Text(
                        extraText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            Row {
                extraActionLabel?.let { label ->
                    androidx.compose.material3.TextButton(
                        onClick = { onExtraAction?.invoke() },
                    ) { Text(label, color = MaterialTheme.colorScheme.error) }
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
