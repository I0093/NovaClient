package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String? = null,
    maxLines: Int = 5,
    isError: Boolean = false,
    supportingText: String? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = {
                Text(
                    text = label,
                    fontFamily = NovaTheme.fontFamilyFor(label),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        fontFamily = NovaTheme.fontFamilyFor(it),
                    )
                }
            },
            isError = isError,
            supportingText = supportingText?.let {
                {
                    Text(
                        text = it,
                        fontFamily = NovaTheme.fontFamilyFor(it),
                    )
                }
            },
            trailingIcon = trailingIcon,
            singleLine = false,
            maxLines = maxLines,
            enabled = enabled,
            textStyle = NovaTheme.fieldTextStyle(value, keyboardType),
            shape = NovaFieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = novaOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().then(LocalEditorFocus.current?.target() ?: Modifier)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormDropdownField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
    enabled: Boolean = true,
    placeholder: String? = null,
    supportingText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    defaultOption: String? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val menuScrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val visibleOptions = remember(value, options, editable) {
        if (editable) filterDropdownOptions(options, value) else options
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { newExpanded ->
            if (!enabled) return@ExposedDropdownMenuBox
            if (!editable && newExpanded) {
                keyboardController?.hide()
            }
            expanded = newExpanded && dropdownHasEntries(visibleOptions, defaultOption)
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                if (editable) {
                    onValueChange(it)
                    // Typing is the search: open the menu as soon as the text matches an option, so
                    // a name that is already filled in can be replaced without tapping the field
                    // again, and close it instead of showing an empty menu when nothing matches.
                    expanded = filterDropdownOptions(options, it).isNotEmpty()
                }
            },
            readOnly = !editable,
            enabled = enabled,
            label = {
                Text(
                    text = label,
                    fontFamily = NovaTheme.fontFamilyFor(label),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        fontFamily = NovaTheme.fontFamilyFor(it),
                    )
                }
            },
            supportingText = supportingText?.let {
                {
                    Text(
                        text = it,
                        fontFamily = NovaTheme.fontFamilyFor(it),
                    )
                }
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            textStyle = if (!editable || value in options) {
                NovaTheme.displayedValueStyle(
                    text = value,
                    isSelectedValue = true,
                    baseStyle = MaterialTheme.typography.bodyLarge,
                    color = NovaTheme.colors.textPrimary,
                )
            } else {
                NovaTheme.fieldTextStyle(value, keyboardType)
            },
            shape = NovaFieldShape,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = novaOutlinedTextFieldColors(),
            modifier = Modifier
                .then(LocalEditorFocus.current?.target() ?: Modifier)
                .menuAnchor(
                    type = if (editable) ExposedDropdownMenuAnchorType.PrimaryEditable
                    else ExposedDropdownMenuAnchorType.PrimaryNotEditable
                )
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (!editable && focusState.isFocused) {
                        keyboardController?.hide()
                    }
                }
        )
        val colors = NovaTheme.colors
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.verticalScrollbar(menuScrollState),
            scrollState = menuScrollState,
            shape = NovaDropdownMenuShape,
            containerColor = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
            tonalElevation = 0.dp,
            shadowElevation = 10.dp,
        ) {
            // A first entry, by its name, whose pick blanks the field, as the default of a preset field does.
            defaultOption?.let { name ->
                val isSelected = value.isBlank()
                DropdownMenuItem(
                    text = {
                        Text(
                            text = name,
                            style = NovaTheme.optionTextStyle(
                                text = name,
                                selected = isSelected,
                                baseStyle = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            ),
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.chipSurface.copy(alpha = 0.75f) else Color.Transparent),
                    onClick = {
                        onValueChange("")
                        expanded = false
                        focusManager.clearFocus()
                    }
                )
            }
            visibleOptions.forEach { option ->
                val isSelected = option == value
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = NovaTheme.optionTextStyle(
                                text = option,
                                selected = isSelected,
                                baseStyle = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                            ),
                        )
                    },
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.chipSurface.copy(alpha = 0.75f) else Color.Transparent),
                    onClick = {
                        onValueChange(option)
                        expanded = false
                        focusManager.clearFocus()
                    }
                )
            }
        }
    }
}

/**
 * Options an editable dropdown offers for the text the user has typed.
 *
 * A blank query, or one that already equals an option, keeps every option so the menu still works
 * as a plain picker. Any other query keeps the options containing it anywhere, ignoring case, so a
 * partly remembered or mid-string fragment still finds its entry.
 */
internal fun filterDropdownOptions(options: List<String>, query: String): List<String> {
    val trimmed = query.trim()
    return if (trimmed.isEmpty() || trimmed in options) {
        options
    } else {
        options.filter { it.contains(trimmed, ignoreCase = true) }
    }
}

/**
 * PattNG: whether a dropdown's menu has anything to list, its default entry or an option [visibleOptions] keeps. A tap
 * opens no empty menu, as typing never does.
 */
internal fun dropdownHasEntries(visibleOptions: List<String>, defaultOption: String?): Boolean =
    defaultOption != null || visibleOptions.isNotEmpty()
