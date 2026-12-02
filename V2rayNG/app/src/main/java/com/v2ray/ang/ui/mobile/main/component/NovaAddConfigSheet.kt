package com.v2ray.ang.ui.mobile.main.component

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.compose.NovaColorPalette
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction

private data class AddChipSpec(
    val badgeText: String? = null,
    @DrawableRes val iconRes: Int? = null,
    val chipBackground: Color,
    val chipForeground: Color,
)

private fun ImportMenuAction.chipSpec(colors: NovaColorPalette): AddChipSpec = when (this) {
    ImportMenuAction.QRCode -> AddChipSpec(
        iconRes = R.drawable.ic_scan_24dp,
        chipBackground = colors.navActivePill,
        chipForeground = colors.navActiveContent,
    )
    ImportMenuAction.Clipboard -> AddChipSpec(
        iconRes = R.drawable.ic_copy,
        chipBackground = colors.downloadBadgeBg,
        chipForeground = colors.downloadBlue,
    )
    ImportMenuAction.LocalFile -> AddChipSpec(
        iconRes = R.drawable.ic_file_24dp,
        chipBackground = colors.uploadBadgeBg,
        chipForeground = colors.uploadGreen,
    )
    ImportMenuAction.PolicyGroup -> AddChipSpec(
        iconRes = R.drawable.ic_layers_24dp,
        chipBackground = Color(0xFFF0EBFE),
        chipForeground = Color(0xFF7B4DF2),
    )
    ImportMenuAction.ProxyChain -> AddChipSpec(
        iconRes = R.drawable.ic_proxy_chain_24dp,
        chipBackground = Color(0xFFEBEFFE),
        chipForeground = Color(0xFF5A6EE0),
    )
    ImportMenuAction.Vmess -> AddChipSpec(
        badgeText = "VM",
        chipBackground = Color(0xFF7E57C2),
        chipForeground = Color.White,
    )
    ImportMenuAction.Vless -> AddChipSpec(
        badgeText = "VL",
        chipBackground = colors.downloadBlue,
        chipForeground = Color.White,
    )
    ImportMenuAction.Shadowsocks -> AddChipSpec(
        badgeText = "SS",
        chipBackground = Color(0xFF00ACC1),
        chipForeground = Color.White,
    )
    ImportMenuAction.Socks -> AddChipSpec(
        badgeText = "S",
        chipBackground = Color(0xFF43A047),
        chipForeground = Color.White,
    )
    ImportMenuAction.Http -> AddChipSpec(
        badgeText = "H",
        chipBackground = Color(0xFFF59E0B),
        chipForeground = Color.White,
    )
    ImportMenuAction.Trojan -> AddChipSpec(
        badgeText = "TR",
        chipBackground = colors.errorRed,
        chipForeground = Color.White,
    )
    ImportMenuAction.WireGuard -> AddChipSpec(
        badgeText = "WG",
        chipBackground = Color(0xFF1E88E5),
        chipForeground = Color.White,
    )
    ImportMenuAction.Hysteria2 -> AddChipSpec(
        badgeText = "H2",
        chipBackground = Color(0xFF6B4C9A),
        chipForeground = Color.White,
    )
    ImportMenuAction.Masque -> AddChipSpec(
        badgeText = "MQ",
        chipBackground = colors.connectingAmber,
        chipForeground = Color.White,
    )
    ImportMenuAction.Aether -> AddChipSpec(
        iconRes = R.drawable.ic_layers_24dp,
        chipBackground = colors.accentChipBg,
        chipForeground = colors.accentChipFg,
    )
}

private val importSourceItems = listOf(
    ImportMenuAction.QRCode,
    ImportMenuAction.Clipboard,
    ImportMenuAction.LocalFile,
)

private val compositeConfigItems = listOf(
    ImportMenuAction.PolicyGroup,
    ImportMenuAction.ProxyChain,
)

private val manualProtocolItems = ImportMenuAction.entries - importSourceItems.toSet() - compositeConfigItems.toSet()

/**
 * Full-screen Add Config sheet matching the Nova design system while preserving every
 * existing [ImportMenuAction] flow unchanged.
 */
@Composable
fun NovaAddConfigSheet(
    onDismiss: () -> Unit,
    onAction: (MainAction) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val scrollState = rememberScrollState()
    val colors = NovaTheme.colors

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back_24dp),
                        contentDescription = stringResource(R.string.acc_back),
                        tint = colors.textPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.nova_add_config_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AddConfigGroupCard(
                    items = importSourceItems,
                    highlightFirstRow = true,
                    onSelect = { item ->
                        onDismiss()
                        onAction(item.action)
                    },
                )

                AddConfigGroupCard(
                    items = compositeConfigItems,
                    highlightFirstRow = false,
                    onSelect = { item ->
                        onDismiss()
                        onAction(item.action)
                    },
                )

                AddConfigGroupCard(
                    items = manualProtocolItems,
                    highlightFirstRow = false,
                    onSelect = { item ->
                        onDismiss()
                        onAction(item.action)
                    },
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AddConfigGroupCard(
    items: List<ImportMenuAction>,
    highlightFirstRow: Boolean,
    onSelect: (ImportMenuAction) -> Unit,
) {
    val colors = NovaTheme.colors
    val cardShape = RoundedCornerShape(26.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 10.dp else 12.dp,
                shape = cardShape,
                ambientColor = colors.cardShadow,
                spotColor = colors.cardShadow,
            ),
        shape = cardShape,
        color = colors.cardTranslucent,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { index, item ->
                val chip = item.chipSpec(colors)
                val rowModifier = if (highlightFirstRow && index == 0) {
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    colors.navActivePill.copy(alpha = 0.42f),
                                    Color.Transparent,
                                )
                            )
                        )
                } else {
                    Modifier.fillMaxWidth()
                }
                val label = stringResource(item.labelRes)

                Row(
                    modifier = rowModifier
                        .clickable { onSelect(item) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(chip.chipBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chip.iconRes != null) {
                            Icon(
                                painter = painterResource(chip.iconRes),
                                contentDescription = null,
                                tint = chip.chipForeground,
                                modifier = Modifier.size(20.dp),
                            )
                        } else if (chip.badgeText != null) {
                            Text(
                                text = chip.badgeText,
                                color = chip.chipForeground,
                                fontFamily = NovaTheme.numericFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = NovaTheme.fontFamilyFor(label),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_end_24dp),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (index < items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = colors.hairline,
                    )
                }
            }
        }
    }
}
