package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

@Composable
fun NovaDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NovaTheme.colors
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = NovaDropdownMenuShape,
        containerColor = colors.cardElevated,
        border = BorderStroke(1.dp, colors.cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 8.dp else 10.dp,
        content = content,
    )
}

@Composable
fun <T> AppDropdownMenuItems(
    items: List<T>,
    labelRes: (T) -> Int,
    selectedItem: T? = null,
    onSelected: (T) -> Unit
) {
    val colors = NovaTheme.colors
    items.forEach { item ->
        val label = stringResource(labelRes(item))
        DropdownMenuItem(
            text = {
                Text(
                    text = label,
                    style = NovaTheme.optionTextStyle(
                        text = label,
                        selected = item == selectedItem,
                        baseStyle = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    ),
                )
            },
            onClick = { onSelected(item) }
        )
    }
}
