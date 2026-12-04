package com.v2ray.ang.ui.mobile.compose

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

@Composable
fun PreferenceGroupHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
) {
    val colors = NovaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = NovaTheme.fontFamilyFor(title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = colors.textPrimary,
        )
    }
}

data class NovaSettingsChipColors(
    val iconTint: Color,
    val chipBackground: Color,
)

fun novaSettingsChipColors(tone: Int, isDark: Boolean): NovaSettingsChipColors {
    val index = ((tone % 7) + 7) % 7
    return if (isDark) {
        when (index) {
            0 -> NovaSettingsChipColors(Color(0xFF60A5FA), Color(0xFF1B3256)) // Blue
            1 -> NovaSettingsChipColors(Color(0xFF4ADE80), Color(0xFF15382B)) // Green
            2 -> NovaSettingsChipColors(Color(0xFFA78BFA), Color(0xFF282047)) // Purple
            3 -> NovaSettingsChipColors(Color(0xFFFBBF24), Color(0xFF3A2914)) // Amber
            4 -> NovaSettingsChipColors(Color(0xFF22D3EE), Color(0xFF133344)) // Cyan
            5 -> NovaSettingsChipColors(Color(0xFF818CF8), Color(0xFF21264D)) // Indigo
            else -> NovaSettingsChipColors(Color(0xFFF472B6), Color(0xFF3E1C33)) // Rose
        }
    } else {
        when (index) {
            0 -> NovaSettingsChipColors(Color(0xFF2563EB), Color(0xFFE8F1FF)) // Blue
            1 -> NovaSettingsChipColors(Color(0xFF16A34A), Color(0xFFE6FAEE)) // Green
            2 -> NovaSettingsChipColors(Color(0xFF7B4DF2), Color(0xFFF0EBFE)) // Purple
            3 -> NovaSettingsChipColors(Color(0xFFD97706), Color(0xFFFEF3C7)) // Amber
            4 -> NovaSettingsChipColors(Color(0xFF0891B2), Color(0xFFE0F7FA)) // Cyan
            5 -> NovaSettingsChipColors(Color(0xFF4F46E5), Color(0xFFEEF2FF)) // Indigo
            else -> NovaSettingsChipColors(Color(0xFFDB2777), Color(0xFFFCE7F3)) // Rose
        }
    }
}

internal val LocalInsideGroupedSettingsCard = compositionLocalOf { false }

@Composable
fun SettingsSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NovaTheme.colors
    val cardShape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (colors.isDark) 4.dp else 5.dp,
                    shape = cardShape,
                    ambientColor = colors.cardShadow,
                    spotColor = colors.cardShadow,
                ),
            shape = cardShape,
            color = colors.cardTranslucent,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            CompositionLocalProvider(LocalInsideGroupedSettingsCard provides true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun SettingsCardDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 58.dp, end = 14.dp),
        thickness = 0.75.dp,
        color = NovaTheme.colors.hairline,
    )
}

@Composable
fun CollapsiblePreferenceGroupHeader(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    iconTint: Color? = null,
    iconChipColor: Color? = null,
) {
    val colors = NovaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onExpandedChange(!expanded) }
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            if (iconChipColor != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(iconChipColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = icon,
                        contentDescription = null,
                        tint = iconTint ?: colors.accentChipFg,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint ?: colors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = NovaTheme.fontFamilyFor(title),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            painter = painterResource(R.drawable.ic_expand_more_24dp),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier
                .size(22.dp)
                .rotate(if (expanded) 180f else 0f)
        )
    }
}

@Composable
private fun SettingsItemRow(
    icon: Painter?,
    title: String,
    description: String?,
    enabled: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isValueDescription: Boolean = false,
    chipColors: NovaSettingsChipColors? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = NovaTheme.colors
    val titleColor = if (enabled) colors.textPrimary else colors.textPrimary.copy(alpha = 0.42f)
    val descriptionColor = if (enabled) colors.textSecondary else colors.textSecondary.copy(alpha = 0.42f)
    val baseIconTint = chipColors?.iconTint ?: colors.accentChipFg
    val iconTint = if (enabled) baseIconTint else baseIconTint.copy(alpha = 0.42f)
    val chipBackground = chipColors?.chipBackground ?: colors.accentChipBg
    val resolvedIcon = icon ?: painterResource(R.drawable.ic_settings_24dp)

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled, onClick = onClick)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(chipBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = resolvedIcon,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = iconTint,
                )
            }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = NovaTheme.fontFamilyFor(title),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        ),
                        color = titleColor
                    )
                    if (!description.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = description,
                            style = NovaTheme.displayedValueStyle(
                                text = description,
                                isSelectedValue = isValueDescription,
                                baseStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                ),
                                color = descriptionColor,
                            ),
                        )
                    }
                }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(10.dp))
                trailing()
            }
        }
    }

    if (LocalInsideGroupedSettingsCard.current) {
        Box(modifier = modifier.fillMaxWidth()) {
            rowContent()
        }
    } else {
        val cardShape = RoundedCornerShape(22.dp)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (colors.isDark) 4.dp else 5.dp,
                        shape = cardShape,
                        ambientColor = colors.cardShadow,
                        spotColor = colors.cardShadow,
                    ),
                shape = cardShape,
                color = colors.cardTranslucent,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                rowContent()
            }
        }
    }
}

@Composable
fun SettingsEditItem(
    icon: Painter? = null,
    title: String,
    value: String,
    onValueChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    keyboardNumber: Boolean = false,
    chipColors: NovaSettingsChipColors? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    val description = if (isPassword) {
        if (value.isEmpty()) null else "******"
    } else {
        value.ifEmpty { null }
    }

    SettingsItemRow(
        icon = icon,
        title = title,
        description = description,
        enabled = enabled,
        onClick = if (enabled) {
            { showDialog = true }
        } else null,
        modifier = modifier,
        isValueDescription = true,
        chipColors = chipColors,
    )

    if (showDialog) {
        var text by remember { mutableStateOf(value) }
        InputDialog(
            title = title,
            fields = listOf(
                InputField(
                    label = title,
                    value = text,
                    visualTransformation = VisualTransformation.None,
                    keyboardType = if (keyboardNumber) KeyboardType.Number else KeyboardType.Text,
                )
            ),
            onFieldChange = { _, v -> text = v },
            confirmText = stringResource(R.string.action_ok),
            dismissText = stringResource(R.string.action_cancel),
            onConfirm = { showDialog = false; onValueChanged(text) },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
fun SettingsListItem(
    icon: Painter? = null,
    title: String,
    entries: List<String>,
    values: List<String>,
    selectedValue: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    chipColors: NovaSettingsChipColors? = null,
) {
    var showDialog by remember { mutableStateOf(false) }
    val options = entries.zip(values)
    val selectedOption = options.find { it.second == selectedValue } ?: options.firstOrNull()
    val summary = selectedOption?.first?.let(::formatOptionDisplayLabel).orEmpty()

    SettingsItemRow(
        icon = icon,
        title = title,
        description = summary.ifEmpty { null },
        enabled = enabled,
        onClick = if (enabled) {
            { showDialog = true }
        } else null,
        modifier = modifier,
        isValueDescription = true,
        chipColors = chipColors,
    )

    if (showDialog) {
        SelectListDialog(
            title = title,
            options = options,
            optionText = { formatOptionDisplayLabel(it.first) },
            selectedOption = selectedOption,
            onSelected = { option ->
                showDialog = false
                onSelected(option.second)
            },
            onDismiss = { showDialog = false },
            showRadio = true
        )
    }
}

@Composable
fun SettingsMenuItem(
    icon: Painter? = null,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    chipColors: NovaSettingsChipColors? = null,
) {
    SettingsItemRow(
        icon = icon,
        title = title,
        description = subtitle,
        enabled = true,
        onClick = onClick,
        modifier = modifier,
        chipColors = chipColors,
    )
}

@Composable
fun SettingsSwitchItem(
    icon: Painter? = null,
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    chipColors: NovaSettingsChipColors? = null,
) {
    SettingsItemRow(
        icon = icon,
        title = title,
        description = summary,
        enabled = enabled,
        onClick = if (enabled) {
            { onCheckedChange(!checked) }
        } else null,
        modifier = modifier.then(LocalEditorFocus.current?.target() ?: Modifier),
        chipColors = chipColors,
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                modifier = Modifier.scale(0.84f).then(LocalEditorFocus.current?.target() ?: Modifier),
                colors = novaSwitchColors(),
                enabled = enabled
            )
        }
    )
}
