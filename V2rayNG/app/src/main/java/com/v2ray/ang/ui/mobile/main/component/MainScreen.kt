package com.v2ray.ang.ui.mobile.main.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.ui.mobile.SettingsScreen
import com.v2ray.ang.ui.mobile.compose.NovaColors
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.vm.MainViewModel
import com.v2ray.ang.vm.SettingsViewModel

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()
    val confirmRemove = uiState.confirmRemove
    val shareQRCodeBitmap = uiState.shareQRCodeBitmap

    // PattNG: a move of a profile the storage refused is told once, each refusal by its number, so that one set again
    // right after the last was told is told too; the groups are shown anew, as stored.
    val context = LocalContext.current
    val failureText = stringResource(R.string.toast_failure)
    val moveRefusal = uiState.moveRefusal
    LaunchedEffect(moveRefusal) {
        if (moveRefusal != null) {
            context.toastError(failureText)
            onAction(MainAction.MoveRefusalShown(moveRefusal))
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(NovaMainTab.HOME) }
    var showAddConfig by rememberSaveable { mutableStateOf(false) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showDelAllConfirm by remember { mutableStateOf(false) }
    var showDelDuplicateConfirm by remember { mutableStateOf(false) }
    var showDelInvalidConfirm by remember { mutableStateOf(false) }
    var showRemoveConfirm by rememberSaveable(stateSaver = ServerDeleteTarget.Saver) {
        mutableStateOf<ServerDeleteTarget?>(null)
    }
    var showDonate by rememberSaveable { mutableStateOf(false) }
    var showUpdateSubDialog by remember { mutableStateOf(false) }

    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }
    val removeServer: (String, String) -> Unit = { guid, profileName ->
        if (confirmRemove) {
            showRemoveConfirm = ServerDeleteTarget(guid, profileName)
        } else {
            onAction(MainAction.RemoveServer(guid))
        }
    }

    val handleMoreMenuAction: (MainMoreMenuAction) -> Unit = { action ->
        when (action) {
            MainMoreMenuAction.RestartService -> onAction(MainAction.RestartService)
            MainMoreMenuAction.DeleteAll -> showDelAllConfirm = true
            MainMoreMenuAction.DeleteDuplicate -> showDelDuplicateConfirm = true
            MainMoreMenuAction.DeleteInvalid -> showDelInvalidConfirm = true
            MainMoreMenuAction.ExportAll -> onAction(MainAction.ExportAll)
            MainMoreMenuAction.LocateSelected -> onAction(MainAction.LocateSelectedServer)
            MainMoreMenuAction.SortByTestResults -> onAction(MainAction.SortByTestResults)
            MainMoreMenuAction.TestAll -> onAction(MainAction.TestAllServers)
            MainMoreMenuAction.TestAllRealPing -> onAction(MainAction.TestRealAllServers)
            MainMoreMenuAction.UpdateSubscriptions -> showUpdateSubDialog = true
        }
    }

    // Back from Settings/Configs tabs returns to Home before moving app to background.
    BackHandler(enabled = !showAddConfig && selectedTab != NovaMainTab.HOME) {
        if (showSearch) {
            onAction(MainAction.Search(""))
            showSearch = false
        } else {
            selectedTab = NovaMainTab.HOME
        }
    }

    MainDialogs(
        showDelAllConfirm = showDelAllConfirm,
        onDismissDelAll = { showDelAllConfirm = false },
        onConfirmDelAll = { showDelAllConfirm = false; onAction(MainAction.RemoveAllServers) },
        showDelDuplicateConfirm = showDelDuplicateConfirm,
        onDismissDelDuplicate = { showDelDuplicateConfirm = false },
        onConfirmDelDuplicate = { showDelDuplicateConfirm = false; onAction(MainAction.RemoveDuplicateServers) },
        showDelInvalidConfirm = showDelInvalidConfirm,
        onDismissDelInvalid = { showDelInvalidConfirm = false },
        onConfirmDelInvalid = { showDelInvalidConfirm = false; onAction(MainAction.RemoveInvalidServers) },
        showRemoveConfirm = showRemoveConfirm,
        onDismissRemove = { showRemoveConfirm = null },
        onConfirmRemove = { guid -> showRemoveConfirm = null; onAction(MainAction.RemoveServer(guid)) },
        showDonate = showDonate,
        onDismissDonate = { showDonate = false },
        onCopyDonationAddress = { address -> onAction(MainAction.CopyDonationAddress(address)) },
        onOpenAuthorTelegram = { onAction(MainAction.OpenAuthorTelegram) },
    )

    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }
    if (shareQRCodeBitmap != null) {
        QRCodeDialog(bitmap = shareQRCodeBitmap, onDismiss = { onAction(MainAction.DismissQRCodeDialog) })
    }

    if (showUpdateSubDialog) {
        SubscriptionUpdateDialog(
            subId = uiState.selectedGroupId,
            onLoadingStateChanged = { loading -> mainViewModel.setLoading(loading) },
            onUpdated = { onAction(MainAction.RefreshGroups) },
            onDismiss = { showUpdateSubDialog = false },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = NovaColors.Background,
            bottomBar = {
                NovaBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { newTab ->
                        if (selectedTab == NovaMainTab.SETTINGS && newTab != NovaMainTab.SETTINGS) {
                            applyPendingSettingsChanges(context, mainViewModel)
                        }
                        selectedTab = newTab
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (selectedTab) {
                    NovaMainTab.HOME -> {
                        NovaHomeScreen(
                            uiState = uiState,
                            onAction = onAction,
                            onNavigate = onNavigate,
                            onOpenAddConfig = { showAddConfig = true },
                            onOpenDonate = { showDonate = true },
                            onOpenConfigsTab = { selectedTab = NovaMainTab.CONFIGS },
                        )
                    }

                    NovaMainTab.CONFIGS -> {
                        NovaConfigsScreen(
                            mainViewModel = mainViewModel,
                            uiState = uiState,
                            isLoading = isLoading,
                            showSearch = showSearch,
                            onSearchToggle = { showSearch = it },
                            onOpenAddConfig = { showAddConfig = true },
                            onMoreMenuAction = handleMoreMenuAction,
                            onOpenSubscriptions = { onNavigate(MainDestination.Subscriptions) },
                            onShareOrMoreServer = { guid, profile ->
                                shareTarget = Triple(guid, profile, true)
                            },
                            onAction = onAction,
                        )
                    }

                    NovaMainTab.SETTINGS -> {
                        NovaSettingsTab(
                            mainViewModel = mainViewModel,
                            onNavigate = onNavigate,
                            onOpenDonate = { showDonate = true },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showAddConfig,
            enter = fadeIn() + slideInVertically { it / 6 },
            exit = fadeOut() + slideOutVertically { it / 6 },
        ) {
            NovaAddConfigSheet(
                onDismiss = { showAddConfig = false },
                onAction = onAction,
            )
        }
    }
}

private fun applyPendingSettingsChanges(
    context: android.content.Context,
    mainViewModel: MainViewModel,
) {
    val restartService = SettingsChangeManager.consumeRestartService()
    val refreshGroups = SettingsChangeManager.consumeSetupGroupTab()
    mainViewModel.refreshUiSettings()
    if (refreshGroups) mainViewModel.onAction(MainAction.RefreshGroups)
    if (restartService) LauncherManager.restartService(context)
}

@Composable
private fun NovaSettingsTab(
    mainViewModel: MainViewModel,
    onNavigate: (MainDestination) -> Unit,
    onOpenDonate: () -> Unit,
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel()

    LaunchedEffect(Unit) {
        settingsViewModel.refreshSystemVpnSettingsAvailability()
    }
    DisposableEffect(Unit) {
        onDispose {
            applyPendingSettingsChanges(context, mainViewModel)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NovaColors.Background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = NovaColors.NavyText,
                ),
            )
        }

        SettingsScreen(
            viewModel = settingsViewModel,
            onBackClick = {},
            onModeHelpClicked = { settingsViewModel.openModeHelp(context) },
            onSystemVpnSettingsClicked = { settingsViewModel.openSystemVpnSettings(context) },
            showTopBar = false,
            includeNavigationBarsSpacer = false,
            topSection = {
                NovaSettingsToolsCard(
                    onNavigate = onNavigate,
                    onOpenDonate = onOpenDonate,
                )
            },
        )
    }
}

@Composable
private fun NovaSettingsToolsCard(
    onNavigate: (MainDestination) -> Unit,
    onOpenDonate: () -> Unit,
) {
    val destinations = remember {
        listOf(
            MainDestination.Subscriptions,
            MainDestination.PerAppProxy,
            MainDestination.Routing,
            MainDestination.UserAssets,
            MainDestination.BackupRestore,
            MainDestination.Logcat,
            MainDestination.CheckUpdate,
            MainDestination.TelegramChannel,
            MainDestination.About,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Text(
            text = stringResource(R.string.nova_tools_section),
            style = MaterialTheme.typography.labelLarge.copy(
                color = NovaColors.BrandOrange,
                fontWeight = FontWeight.SemiBold,
            ),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = NovaColors.Card,
            border = BorderStroke(1.dp, NovaColors.CardBorder),
            shadowElevation = 2.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                destinations.forEach { dest ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(dest) }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(NovaColors.PeachSurface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(dest.iconRes),
                                contentDescription = null,
                                tint = NovaColors.BrandOrange,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(dest.labelRes),
                            modifier = Modifier.weight(1f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = NovaColors.NavyText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_end_24dp),
                            contentDescription = null,
                            tint = NovaColors.MutedText,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.8.dp,
                        color = NovaColors.CardBorder,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDonate() }
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NovaColors.PeachSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_donate_24dp),
                            contentDescription = null,
                            tint = NovaColors.BrandOrange,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.title_donate),
                        modifier = Modifier.weight(1f),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = NovaColors.NavyText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_end_24dp),
                        contentDescription = null,
                        tint = NovaColors.MutedText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
