package com.v2ray.ang.ui.mobile.main.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.ui.mobile.SettingsScreen
import com.v2ray.ang.ui.mobile.compose.CollapsiblePreferenceGroupHeader
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SettingsCardDivider
import com.v2ray.ang.ui.mobile.compose.SettingsMenuItem
import com.v2ray.ang.ui.mobile.compose.SettingsSectionCard
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.compose.novaSettingsChipColors
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.rememberPersistedSectionExpanded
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

    // Nova: a move of a profile the storage refused is told once, each refusal by its number, so that one set again
    // right after the last was told is told too; the groups are shown anew, as stored.
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onAction(MainAction.RefreshServiceState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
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
    var showUpdateSubDialog by remember { mutableStateOf(false) }

    var shareTarget by remember { mutableStateOf<ShareDialogTarget?>(null) }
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

    val selectTab: (NovaMainTab) -> Unit = { newTab ->
        if (selectedTab == NovaMainTab.SETTINGS && newTab != NovaMainTab.SETTINGS) {
            applyPendingSettingsChanges(context, mainViewModel)
        }
        selectedTab = newTab
    }

    // Back from Settings/Configs tabs returns to Home before moving app to background.
    BackHandler(enabled = !showAddConfig && selectedTab != NovaMainTab.HOME) {
        if (showSearch) {
            onAction(MainAction.Search(""))
            showSearch = false
        } else {
            selectTab(NovaMainTab.HOME)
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
    )

    shareTarget?.let { target ->
        ShareMethodDialog(
            guid = target.guid,
            profile = target.profile,
            more = target.more,
            isUnreadable = target.isUnreadable,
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

    val colors = NovaTheme.colors
    var retainAllTabs by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        retainAllTabs = true
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = colors.background,
            bottomBar = {
                NovaBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = selectTab,
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                NovaMainTab.entries.forEach { tab ->
                    if (tab == selectedTab || retainAllTabs) {
                        key(tab) {
                            val isActive = tab == selectedTab
                            val alpha by animateFloatAsState(
                                targetValue = if (isActive) 1f else 0f,
                                animationSpec = tween(durationMillis = if (isActive) 180 else 140),
                                label = "NovaTabAlpha",
                            )
                            val slideFactor by animateFloatAsState(
                                targetValue = (tab.ordinal - selectedTab.ordinal).coerceIn(-1, 1).toFloat(),
                                animationSpec = tween(durationMillis = if (isActive) 180 else 140),
                                label = "NovaTabSlide",
                            )
                            val inactiveModifier = if (isActive) {
                                Modifier
                            } else {
                                Modifier
                                    .clearAndSetSemantics { }
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (isActive) 1f else 0f)
                                    .graphicsLayer {
                                        this.alpha = alpha
                                        translationX = slideFactor * (size.width / 16f)
                                    }
                                    .then(inactiveModifier),
                            ) {
                                when (tab) {
                                    NovaMainTab.HOME -> {
                                        NovaHomeScreen(
                                            mainViewModel = mainViewModel,
                                            uiState = uiState,
                                            onAction = onAction,
                                            onMoreMenuAction = handleMoreMenuAction,
                                            onNavigate = onNavigate,
                                            onOpenAddConfig = { showAddConfig = true },
                                            onOpenConfigsTab = { selectTab(NovaMainTab.CONFIGS) },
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
                                            onShareOrMoreServer = { guid, profile, isUnreadable ->
                                                shareTarget = ShareDialogTarget(guid, profile, more = true, isUnreadable = isUnreadable)
                                            },
                                            onAction = onAction,
                                        )
                                    }

                                    NovaMainTab.SETTINGS -> {
                                        NovaSettingsTab(
                                            mainViewModel = mainViewModel,
                                            isActive = isActive,
                                            onNavigate = onNavigate,
                                        )
                                    }
                                }
                            }
                        }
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
    isActive: Boolean,
    onNavigate: (MainDestination) -> Unit,
) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel()
    val colors = NovaTheme.colors

    LaunchedEffect(isActive) {
        if (isActive) {
            settingsViewModel.refreshSystemVpnSettingsAvailability()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            applyPendingSettingsChanges(context, mainViewModel)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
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
                    color = colors.textPrimary,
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
                )
            },
        )
    }
}

@Composable
private fun NovaSettingsToolsCard(
    onNavigate: (MainDestination) -> Unit,
) {
    val colors = NovaTheme.colors
    val headerChip = novaSettingsChipColors(0, colors.isDark)
    val destinations = remember {
        listOf(
            MainDestination.Subscriptions,
            MainDestination.PerAppProxy,
            MainDestination.Routing,
            MainDestination.UserAssets,
            MainDestination.BackupRestore,
            MainDestination.Logcat,
            MainDestination.CheckUpdate,
            MainDestination.About,
        )
    }

    var expanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_TOOLS_EXPANDED, true)

    Column(modifier = Modifier.fillMaxWidth()) {
        CollapsiblePreferenceGroupHeader(
            title = stringResource(R.string.nova_tools_section),
            expanded = expanded,
            onExpandedChange = { expanded = it },
            icon = painterResource(R.drawable.ic_tools_24dp),
            iconTint = headerChip.iconTint,
            iconChipColor = headerChip.chipBackground,
        )
        if (expanded) {
            SettingsSectionCard {
                destinations.forEachIndexed { index, dest ->
                    if (index > 0) {
                        SettingsCardDivider()
                    }
                    SettingsMenuItem(
                        icon = painterResource(dest.iconRes),
                        title = stringResource(dest.labelRes),
                        onClick = { onNavigate(dest) },
                        chipColors = novaSettingsChipColors(index, colors.isDark),
                    )
                }
            }
        }
    }
}

private data class ShareDialogTarget(
    val guid: String,
    val profile: ProfileItem,
    val more: Boolean,
    val isUnreadable: Boolean,
)
