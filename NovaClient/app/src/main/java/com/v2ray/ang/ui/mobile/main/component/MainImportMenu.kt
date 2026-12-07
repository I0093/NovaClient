package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.ui.mobile.compose.AppDropdownMenuItems
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.main.MainAction

internal enum class ImportMenuAction(@StringRes val labelRes: Int, val action: MainAction) {
    QRCode(R.string.menu_item_import_config_qrcode, MainAction.ImportQRcode),
    Clipboard(R.string.menu_item_import_config_clipboard, MainAction.ImportClipboard),
    LocalFile(R.string.menu_item_import_config_local, MainAction.ImportConfigLocal),
    PolicyGroup(R.string.menu_item_import_config_policy_group, MainAction.ImportManually(EConfigType.POLICYGROUP.value)),
    ProxyChain(R.string.menu_item_import_config_proxy_chain, MainAction.ImportManually(EConfigType.PROXYCHAIN.value)),
    Vmess(R.string.menu_item_import_config_manually_vmess, MainAction.ImportManually(EConfigType.VMESS.value)),
    Vless(R.string.menu_item_import_config_manually_vless, MainAction.ImportManually(EConfigType.VLESS.value)),
    Shadowsocks(R.string.menu_item_import_config_manually_ss, MainAction.ImportManually(EConfigType.SHADOWSOCKS.value)),
    Socks(R.string.menu_item_import_config_manually_socks, MainAction.ImportManually(EConfigType.SOCKS.value)),
    Http(R.string.menu_item_import_config_manually_http, MainAction.ImportManually(EConfigType.HTTP.value)),
    Trojan(R.string.menu_item_import_config_manually_trojan, MainAction.ImportManually(EConfigType.TROJAN.value)),
    WireGuard(R.string.menu_item_import_config_manually_wireguard, MainAction.ImportManually(EConfigType.WIREGUARD.value)),
    Hysteria2(R.string.menu_item_import_config_manually_hysteria2, MainAction.ImportManually(EConfigType.HYSTERIA2.value)),
    Masque(R.string.menu_item_import_config_manually_masque, MainAction.ImportManually(EConfigType.MASQUE.value)),
    Aether(R.string.menu_item_import_config_manually_aether, MainAction.ImportManually(EConfigType.AETHER.value))
}

enum class MainMoreMenuAction(@StringRes val labelRes: Int) {
    RestartService(R.string.title_service_restart),
    DeleteAll(R.string.title_del_all_config),
    DeleteDuplicate(R.string.title_del_duplicate_config),
    DeleteInvalid(R.string.title_del_invalid_config),
    ExportAll(R.string.title_export_all),
    LocateSelected(R.string.title_locate_selected_config),
    SortByTestResults(R.string.title_sort_by_test_results),
    TestAll(R.string.title_ping_all_server),
    TestAllRealPing(R.string.title_real_ping_all_server),
    UpdateSubscriptions(R.string.title_sub_update)
}

internal enum class ServerMenuAction(
    @StringRes val labelRes: Int,
    val isShareAction: Boolean,
    val supportsComplexProfiles: Boolean,
) {
    ShareQRCode(R.string.share_method_qrcode, isShareAction = true, supportsComplexProfiles = false),
    ShareClipboard(R.string.share_method_clipboard, isShareAction = true, supportsComplexProfiles = false),
    ShareFullContent(R.string.share_method_full_content, isShareAction = true, supportsComplexProfiles = true),
    Edit(R.string.action_edit, isShareAction = false, supportsComplexProfiles = true),
    Delete(R.string.action_delete, isShareAction = false, supportsComplexProfiles = true),
}

internal fun serverMenuActions(
    isComplexProfile: Boolean,
    includeManagementActions: Boolean,
): List<ServerMenuAction> = ServerMenuAction.entries.filter { action ->
    (includeManagementActions || action.isShareAction) && (!isComplexProfile || action.supportsComplexProfiles)
}

@Composable
fun ImportMenuContent(onAction: (MainAction) -> Unit) = AppDropdownMenuItems(
    items = ImportMenuAction.entries,
    labelRes = { it.labelRes },
    onSelected = { onAction(it.action) }
)

@Composable
fun MoreMenuContent(onSelected: (MainMoreMenuAction) -> Unit) = AppDropdownMenuItems(
    items = MainMoreMenuAction.entries,
    labelRes = { it.labelRes },
    onSelected = onSelected
)

@DrawableRes
private fun ServerMenuAction.iconRes(): Int = when (this) {
    ServerMenuAction.ShareQRCode -> R.drawable.ic_scan_24dp
    ServerMenuAction.ShareClipboard -> R.drawable.ic_copy
    ServerMenuAction.ShareFullContent -> R.drawable.ic_description_24dp
    ServerMenuAction.Edit -> R.drawable.ic_edit_24dp
    ServerMenuAction.Delete -> R.drawable.ic_delete_24dp
}

@Composable
fun ShareMethodDialog(
    guid: String,
    profile: ProfileItem,
    more: Boolean,
    isUnreadable: Boolean = false,
    onDismiss: () -> Unit,
    onAction: (MainAction) -> Unit,
    onRemove: (String, String) -> Unit,
) {
    val menuActions = if (isUnreadable) {
        emptyList()
    } else {
        serverMenuActions(
            isComplexProfile = profile.configType.isComplexType(),
            includeManagementActions = more,
        )
    }
    val unreadableTitle = stringResource(R.string.unreadable_profile_title)
    val dialogTitle = if (isUnreadable) unreadableTitle else profile.remarks
    val colors = NovaTheme.colors
    val panelShape = RoundedCornerShape(24.dp)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = panelShape,
                    ambientColor = colors.cardShadow,
                    spotColor = colors.cardShadow,
                ),
            shape = panelShape,
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                if (dialogTitle.isNotBlank()) {
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = NovaTheme.fontFamilyFor(dialogTitle),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isUnreadable) colors.errorRed else colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = colors.hairline,
                    )
                }

                if (isUnreadable) {
                    ShareMenuActionRow(
                        label = stringResource(R.string.action_export_raw_payload),
                        iconRes = R.drawable.ic_description_24dp,
                        isDestructive = false,
                        onClick = {
                            onDismiss()
                            onAction(MainAction.CopyRawPayload(guid))
                        },
                    )
                    ShareMenuActionRow(
                        label = stringResource(R.string.action_delete),
                        iconRes = R.drawable.ic_delete_24dp,
                        isDestructive = true,
                        onClick = {
                            onDismiss()
                            onRemove(guid, profile.remarks.ifBlank { guid })
                        },
                    )
                } else {
                    menuActions.forEach { action ->
                        ShareMenuActionRow(
                            label = stringResource(action.labelRes),
                            iconRes = action.iconRes(),
                            isDestructive = action == ServerMenuAction.Delete,
                            onClick = {
                                onDismiss()
                                action.dispatch(guid, profile, onAction, onRemove)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareMenuActionRow(
    label: String,
    @DrawableRes iconRes: Int,
    isDestructive: Boolean,
    onClick: () -> Unit,
) {
    val colors = NovaTheme.colors
    val tint = if (isDestructive) colors.errorRed else colors.textPrimary
    val chipBg = if (isDestructive) colors.errorRed.copy(alpha = 0.12f) else colors.accentChipBg
    val chipFg = if (isDestructive) colors.errorRed else colors.accentChipFg

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(chipBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = chipFg,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = NovaTheme.fontFamilyFor(label),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = tint,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

internal fun ServerMenuAction.dispatch(guid: String, profile: ProfileItem, onAction: (MainAction) -> Unit, onRemove: (String, String) -> Unit) {
    when (this) {
        ServerMenuAction.ShareQRCode -> onAction(MainAction.ShareQRCode(guid))
        ServerMenuAction.ShareClipboard -> onAction(MainAction.ShareClipboard(guid))
        ServerMenuAction.ShareFullContent -> onAction(MainAction.ShareFullContent(guid))
        ServerMenuAction.Edit -> onAction(MainAction.EditServer(guid, profile))
        ServerMenuAction.Delete -> onRemove(guid, profile.remarks.ifBlank { guid })
    }
}
