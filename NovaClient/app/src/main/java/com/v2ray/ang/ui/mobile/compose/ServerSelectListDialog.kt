package com.v2ray.ang.ui.mobile.compose

import android.view.ViewTreeObserver.OnGlobalLayoutListener
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.v2ray.ang.R

/**
 * Dialog for selecting a server/profile remark with search filter functionality.
 */
@Composable
fun ServerSelectListDialog(
    options: List<String>,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
    selectedOption: String? = null,
    showRadio: Boolean = true,
) {
    var search by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val searchQuery = search.text
    var resumeSearch by rememberSaveable { mutableStateOf(false) }
    val restoreSearch = remember { resumeSearch }
    val filteredOptions = remember(options, searchQuery) {
        if (searchQuery.isBlank()) {
            options
        } else {
            val query = searchQuery.trim()
            options.filter { it.contains(query, ignoreCase = true) }
        }
    }

    val colors = NovaTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = title?.let { { Text(it) } },
        text = {
            val searchFocus = remember { FocusRequester() }
            val view = LocalView.current
            val keyboard = LocalSoftwareKeyboardController.current
            var searchFocused by remember { mutableStateOf(false) }
            DisposableEffect(view, searchFocused) {
                val observer = view.viewTreeObserver
                fun updateSearchState() {
                    resumeSearch = searchFocused &&
                        ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true
                }
                // Read the dialog window's insets; the Compose IME inset can be zero in this dialog.
                val listener = OnGlobalLayoutListener { updateSearchState() }
                updateSearchState()
                if (searchFocused) observer.addOnGlobalLayoutListener(listener)
                onDispose { if (searchFocused && observer.isAlive) observer.removeOnGlobalLayoutListener(listener) }
            }
            LaunchedEffect(Unit) {
                if (restoreSearch) {
                    withFrameNanos { }
                    if (searchFocus.requestFocus()) keyboard?.show()
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val searchPlaceholder = stringResource(R.string.menu_item_search)
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = {
                        Text(
                            text = searchPlaceholder,
                            fontFamily = NovaTheme.fontFamilyFor(searchPlaceholder),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search_24dp),
                            contentDescription = stringResource(R.string.acc_search)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { search = TextFieldValue() }) {
                                Icon(
                                    painter = painterResource(android.R.drawable.ic_menu_close_clear_cancel),
                                    contentDescription = null
                                )
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = NovaTheme.fieldTextStyle(search.text, KeyboardType.Text),
                    shape = NovaFieldShape,
                    colors = novaOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus)
                        .onFocusChanged { searchFocused = it.isFocused }
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(filteredOptions) { _, option ->
                        val isSelected = showRadio && option == selectedOption
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) colors.chipSurface.copy(alpha = 0.75f) else Color.Transparent)
                                .then(
                                    if (showRadio) Modifier.selectable(
                                        selected = isSelected,
                                        onClick = { onSelected(option) },
                                        role = Role.RadioButton
                                    ) else Modifier.clickable { onSelected(option) }
                                )
                                .padding(vertical = 11.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showRadio) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = colors.selectedCardBorder,
                                        unselectedColor = colors.textSecondary,
                                    ),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = option,
                                style = NovaTheme.optionTextStyle(
                                    text = option,
                                    selected = isSelected,
                                    color = colors.textPrimary,
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = colors.cardElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        shape = RoundedCornerShape(24.dp),
    )
}
