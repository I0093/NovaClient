package com.v2ray.ang.ui.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.v2ray.ang.R
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.DeleteConfirmDialog
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.ReorderableListItem
import com.v2ray.ang.ui.mobile.compose.SelectListDialog
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.compose.novaSwitchColors
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.SubscriptionsViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import com.v2ray.ang.vm.SubEditRepository

private enum class SubscriptionShareAction(@StringRes val labelRes: Int) {
    QRCode(R.string.share_subscription_qrcode),
    Clipboard(R.string.share_subscription_clipboard)
}

private data class SubscriptionDeleteTarget(val guid: String, val name: String)

class SubSettingActivity : BaseComponentActivity() {
    /** PattNG: the list, read and changed off the main thread, see [SubscriptionsViewModel]. */
    private val viewModel: SubscriptionsViewModel by viewModels {
        viewModelFactory {
            initializer { SubscriptionsViewModel(application, SubEditRepository()) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    @Composable
    override fun ScreenContent() {
        val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
        // PattNG: a change the storage refused is told once, each refusal by its number, so that one set again right
        // after the last was told is told too; the list shows the subscriptions as stored.
        val refusal = viewModel.refused.collectAsStateWithLifecycle().value
        val failureText = stringResource(R.string.toast_failure)
        LaunchedEffect(refusal) {
            if (refusal != null) {
                toastError(failureText)
                viewModel.onRefusalShown(refusal)
            }
        }
        SubSettingScreen(
            viewModel = viewModel,
            isLoading = isLoading,
            onBackClick = { finish() },
            onAddClick = { startActivity(Intent(this, SubEditActivity::class.java)) },
            onSubUpdate = { viewModel.updateSubscriptions() },
            onSingleSubUpdate = { subId -> viewModel.updateSubscriptions(subId) },
            onEditSub = { subId ->
                startActivity(Intent(this, SubEditActivity::class.java).putExtra("subId", subId))
            },
            onRemoveSub = { subId -> removeSub(subId) },
            onShareQRCode = viewModel::shareQRCode,
            onShareClipboard = { url -> viewModel.shareClipboard(url) }
        )
    }

    override fun onResume() {
        super.onResume()
        viewModel.onScreenShown()
        viewModel.reload()
    }

    /**
     * PattNG: what the list stores while out of sight is told to the main screen, see
     * [SubscriptionsViewModel.onScreenHidden]: this runs before the main screen gets the list's result, whether the list
     * finishes itself or the system closes it, as when the notification brings the main screen up.
     */
    override fun onPause() {
        viewModel.onScreenHidden()
        super.onPause()
    }

    private fun removeSub(subId: String) {
        viewModel.remove(subId)
    }
}

@Composable
fun SubSettingScreen(
    viewModel: SubscriptionsViewModel,
    isLoading: Boolean,
    onBackClick: () -> Unit,
    onAddClick: () -> Unit,
    onSubUpdate: () -> Unit,
    onSingleSubUpdate: (String) -> Unit,
    onEditSub: (String) -> Unit,
    onRemoveSub: (String) -> Unit,
    onShareQRCode: (String) -> Unit,
    onShareClipboard: (String) -> Unit
) {
    val subscriptions by viewModel.subsFlow.collectAsStateWithLifecycle()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var pendingUpdateSubId by remember { mutableStateOf<String?>(null) }
    var removeTarget by remember { mutableStateOf<SubscriptionDeleteTarget?>(null) }
    // PattNG: read off the main thread with the subscriptions, see SubscriptionsViewModel.reload.
    val confirmRemove by viewModel.confirmRemove.collectAsStateWithLifecycle()

    var shareTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    val qrCodeBitmap by viewModel.qrCode.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // PattNG: by the keys of the subscriptions, which the rows are keyed by, not by their positions.
        viewModel.move(from.key as? String ?: return@rememberReorderableLazyListState, to.key as? String ?: return@rememberReorderableLazyListState)
    }
    val colors = NovaTheme.colors
    val bottomBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.title_sub_setting),
                onBackClick = onBackClick,
                isLoading = isLoading,
                actions = {
                    IconButton(onClick = onAddClick) {
                        Icon(painterResource(R.drawable.ic_add_24dp), contentDescription = stringResource(R.string.acc_add_subscription))
                    }
                    IconButton(onClick = {
                        pendingUpdateSubId = null
                        showUpdateDialog = true
                    }) {
                        Icon(painterResource(R.drawable.ic_restore_24dp), contentDescription = stringResource(R.string.acc_update_subscriptions))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(lazyListState),
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomBarPadding + 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(
                items = subscriptions,
                key = { _, item -> item.guid }
            ) { _, subCache ->
                ReorderableItem(reorderableState, key = subCache.guid) { isDragging ->
                    ReorderableListItem(
                        scope = this,
                        isDragging = isDragging
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                        val colors = NovaTheme.colors
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = subCache.subscription.remarks,
                                    modifier = Modifier.weight(1f),
                                    style = NovaTheme.displayedValueStyle(
                                        text = subCache.subscription.remarks,
                                        isSelectedValue = true,
                                        baseStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                        color = colors.textPrimary,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (subCache.subscription.url.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            pendingUpdateSubId = subCache.guid
                                            showUpdateDialog = true
                                        },
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_refresh_24dp),
                                            contentDescription = stringResource(R.string.title_sub_update),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            shareTarget = Pair(subCache.guid, subCache.subscription.url)
                                        },
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_share_24dp),
                                            contentDescription = stringResource(R.string.acc_share_subscription),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onEditSub(subCache.guid) },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_edit_24dp),
                                        contentDescription = stringResource(R.string.acc_edit),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (confirmRemove) removeTarget = SubscriptionDeleteTarget(subCache.guid, subCache.subscription.remarks)
                                        else onRemoveSub(subCache.guid)
                                    },
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_delete_24dp),
                                        contentDescription = stringResource(R.string.acc_delete),
                                        tint = colors.errorRed,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = subCache.subscription.url,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.fontFamilyFor(subCache.subscription.url),
                                        fontSize = 12.sp,
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = subCache.subscription.enabled,
                                    onCheckedChange = { checked -> viewModel.setEnabled(subCache.guid, checked) },
                                    modifier = Modifier.scale(0.80f),
                                    colors = novaSwitchColors(),
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val usageInfo = subCache.subscription.usageInfo
                                if (usageInfo != null) {
                                    val totalText = if (usageInfo.total > 0L) {
                                        usageInfo.total.toTrafficString()
                                    } else {
                                        stringResource(R.string.sub_info_unlimited)
                                    }
                                    val trafficText = stringResource(R.string.sub_info_traffic, usageInfo.used.toTrafficString(), totalText)
                                    Text(
                                        text = trafficText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = NovaTheme.fontFamilyFor(trafficText),
                                            fontSize = 11.sp,
                                        ),
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                val dateText = Utils.formatTimestamp(subCache.subscription.lastUpdated)
                                Text(
                                    text = dateText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = NovaTheme.numericFontFamily,
                                        fontSize = 11.sp,
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    if (shareTarget != null) {
        val (_, url) = shareTarget!!
        SelectListDialog(
            options = SubscriptionShareAction.entries,
            optionText = { stringResource(it.labelRes) },
            onSelected = { action ->
                shareTarget = null
                when (action) {
                    SubscriptionShareAction.QRCode -> onShareQRCode(url)
                    SubscriptionShareAction.Clipboard -> onShareClipboard(url)
                }
            },
            onDismiss = { shareTarget = null }
        )
    }

    // QR Code Dialog
    if (qrCodeBitmap != null) {
        QRCodeDialog(
            bitmap = qrCodeBitmap,
            onDismiss = viewModel::dismissQRCode
        )
    }

    removeTarget?.let { target ->
        DeleteConfirmDialog(
            message = stringResource(R.string.confirm_delete_subscription_group),
            itemName = target.name,
            onConfirm = {
                removeTarget = null
                onRemoveSub(target.guid)
            },
            onDismiss = { removeTarget = null }
        )
    }

    if (showUpdateDialog) {
        SubscriptionUpdateDialog(
            subId = pendingUpdateSubId,
            onLoadingStateChanged = { loading -> viewModel.setLoading(loading) },
            onUpdated = { viewModel.reload() },
            storedSubscriptions = viewModel::storedSubscriptions,
            onDismiss = { showUpdateDialog = false }
        )
    }
}
