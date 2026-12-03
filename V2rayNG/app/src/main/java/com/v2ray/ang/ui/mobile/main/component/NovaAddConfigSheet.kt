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
import androidx.compose.foundation.layout.defaultMinSize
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
        chipBackground = if (colors.isDark) Color(0xFF282047) else Color(0xFFF0EBFE),
        chipForeground = if (colors.isDark) Color(0xFFA78BFA) else Color(0xFF7B4DF2),
    )
    ImportMenuAction.Vless -> AddChipSpec(
        badgeText = "VL",
        chipBackground = colors.downloadBadgeBg,
        chipForeground = colors.downloadBlue,
    )
    ImportMenuAction.Shadowsocks -> AddChipSpec(
        badgeText = "SS",
        chipBackground = if (colors.isDark) Color(0xFF133344) else Color(0xFFE0F7FA),
        chipForeground = if (colors.isDark) Color(0xFF22D3EE) else Color(0xFF00838F),
    )
    ImportMenuAction.Socks -> AddChipSpec(
        badgeText = "S",
        chipBackground = colors.uploadBadgeBg,
        chipForeground = colors.uploadGreen,
    )
    ImportMenuAction.Http -> AddChipSpec(
        badgeText = "H",
        chipBackground = if (colors.isDark) Color(0xFF3A2914) else Color(0xFFFEF3C7),
        chipForeground = if (colors.isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
    )
    ImportMenuAction.Trojan -> AddChipSpec(
        badgeText = "TR",
        chipBackground = if (colors.isDark) Color(0xFF3E1C26) else Color(0xFFFEE2E2),
        chipForeground = colors.errorRed,
    )
    ImportMenuAction.WireGuard -> AddChipSpec(
        badgeText = "WG",
        chipBackground = if (colors.isDark) Color(0xFF183153) else Color(0xFFE3F2FD),
        chipForeground = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF1565C0),
    )
    ImportMenuAction.Hysteria2 -> AddChipSpec(
        badgeText = "H2",
        chipBackground = if (colors.isDark) Color(0xFF2C1F42) else Color(0xFFF3E8FF),
        chipForeground = if (colors.isDark) Color(0xFFC084FC) else Color(0xFF6B21A8),
    )
    ImportMenuAction.Masque -> AddChipSpec(
        badgeText = "MQ",
        chipBackground = if (colors.isDark) Color(0xFF3A2914) else Color(0xFFFFF4E5),
        chipForeground = colors.connectingAmber,
    )
    ImportMenuAction.Aether -> AddChipSpec(
        badgeText = "AT",
        chipBackground = if (colors.isDark) Color(0xFF123632) else Color(0xFFE0F2F1),
        chipForeground = if (colors.isDark) Color(0xFF2DD4BF) else Color(0xFF00796B),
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
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AddConfigGroupCard(
                    items = importSourceItems,
                    onSelect = { item ->
                        onDismiss()
                        onAction(item.action)
                    },
                )

                AddConfigGroupCard(
                    items = compositeConfigItems,
                    onSelect = { item ->
                        onDismiss()
                        onAction(item.action)
                    },
                )

                AddConfigGroupCard(
                    items = manualProtocolItems,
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
    onSelect: (ImportMenuAction) -> Unit,
) {
    val colors = NovaTheme.colors
    val cardShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        items.forEach { item ->
            val chip = item.chipSpec(colors)
            val label = stringResource(item.labelRes)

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onSelect(item) }
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(chip.chipBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chip.iconRes != null) {
                            Icon(
                                painter = painterResource(chip.iconRes),
                                contentDescription = null,
                                tint = chip.chipForeground,
                                modifier = Modifier.size(18.dp),
                            )
                        } else if (chip.badgeText != null) {
                            Text(
                                text = chip.badgeText,
                                color = chip.chipForeground,
                                fontFamily = NovaTheme.numericFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = NovaTheme.fontFamilyFor(label),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
