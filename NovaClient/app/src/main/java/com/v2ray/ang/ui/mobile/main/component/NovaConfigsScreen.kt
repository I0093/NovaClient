package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.LocateTarget
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.reorderableDragHandle
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainUiState
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun NovaConfigsScreen(
    mainViewModel: MainViewModel,
    uiState: MainUiState,
    isLoading: Boolean,
    showSearch: Boolean,
    onSearchToggle: (Boolean) -> Unit,
    onOpenAddConfig: () -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    onOpenSubscriptions: () -> Unit,
    onShareOrMoreServer: (String, ProfileItem, Boolean) -> Unit,
    onAction: (MainAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    val groups = uiState.groups
    val scope = rememberCoroutineScope()
    val latestGroups by rememberUpdatedState(groups)

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { groups.size.coerceAtLeast(1) },
    )

    LaunchedEffect(groups, uiState.selectedGroupId) {
        if (groups.isEmpty()) return@LaunchedEffect
        val selectedIndex = groups.indexOfFirst { it.id == uiState.selectedGroupId }
            .takeIf { it >= 0 } ?: 0
        if (!pagerState.isScrollInProgress && pagerState.settledPage != selectedIndex) {
            pagerState.scrollToPage(selectedIndex)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val currentGroups = latestGroups
                if (page in currentGroups.indices) {
                    onAction(MainAction.SelectGroup(currentGroups[page].id))
                }
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        NovaConfigsTopBar(
            isLoading = isLoading,
            showSearch = showSearch,
            searchQuery = uiState.searchQuery,
            onSearchQueryChange = { onAction(MainAction.Search(it)) },
            onSearchClose = {
                onAction(MainAction.Search(""))
                onSearchToggle(false)
            },
            onSearchOpen = { onSearchToggle(true) },
            onOpenAddConfig = onOpenAddConfig,
            onMoreMenuAction = onMoreMenuAction,
            onOpenSubscriptions = onOpenSubscriptions,
        )

        AnimatedVisibility(visible = uiState.isTesting) {
            val statusText = toLatinDigits(mainViewModel.formatStatus(uiState.status))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { onAction(MainAction.CancelTesting) }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = colors.errorRed,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        if (groups.size > 1) {
            GroupTabBar(
                groups = groups,
                selectedTabIndex = pagerState.currentPage.coerceIn(0, groups.lastIndex),
                mainViewModel = mainViewModel,
                onTabClick = { targetIndex ->
                    scope.launch {
                        pagerState.navigateToPageOptimized(
                            targetPage = targetIndex,
                            animateAdjacentPage = true,
                        )
                    }
                },
            )
        }

        if (groups.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                userScrollEnabled = true,
                beyondViewportPageCount = 1,
                key = { page -> groups.getOrNull(page)?.id ?: "group-page-$page" },
            ) { page ->
                val group = groups.getOrNull(page) ?: return@HorizontalPager
                NovaConfigsPage(
                    groupId = group.id,
                    mainViewModel = mainViewModel,
                    selectedGuid = uiState.selectedGuid,
                    locateTarget = uiState.locateTarget,
                    doubleColumnDisplay = uiState.doubleColumnDisplay,
                    searchQuery = uiState.searchQuery,
                    onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                    onMoreServer = onShareOrMoreServer,
                    onLocateHandled = { target -> onAction(MainAction.LocateHandled(target)) },
                    onMoveServer = { from, to ->
                        onAction(MainAction.MoveServer(group.id, from, to))
                    },
                )
            }
        }
    }
}

@Composable
private fun NovaConfigsTopBar(
    isLoading: Boolean,
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClose: () -> Unit,
    onSearchOpen: () -> Unit,
    onOpenAddConfig: () -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    onOpenSubscriptions: () -> Unit,
) {
    val colors = NovaTheme.colors
    var showMenu by remember { mutableStateOf(false) }
    val moreMenuScrollState = rememberScrollState()

    if (showSearch) {
        AppTopBar(
            title = stringResource(R.string.nav_configs),
            onBackClick = onSearchClose,
            isLoading = isLoading,
            isSearchActive = true,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            onSearchClose = onSearchClose,
            searchPlaceholder = stringResource(R.string.menu_item_search),
        )
        return
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_configs),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConfigsHeaderButton(
                    iconRes = R.drawable.ic_search_24dp,
                    contentDescription = stringResource(R.string.acc_search),
                    onClick = onSearchOpen,
                )
                ConfigsHeaderButton(
                    iconRes = R.drawable.ic_add_24dp,
                    contentDescription = stringResource(R.string.acc_add),
                    onClick = onOpenAddConfig,
                )
                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    ConfigsHeaderButton(
                        iconRes = R.drawable.ic_more_vert_24dp,
                        contentDescription = stringResource(R.string.acc_more),
                        onClick = { showMenu = true },
                    )
                    NovaOverflowDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        scrollState = moreMenuScrollState,
                    ) {
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_subscriptions_24dp,
                            label = stringResource(R.string.title_sub_setting),
                            onClick = {
                                showMenu = false
                                onOpenSubscriptions()
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_cloud_download_24dp,
                            label = stringResource(MainMoreMenuAction.UpdateSubscriptions.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.UpdateSubscriptions)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_swap_24dp,
                            label = stringResource(MainMoreMenuAction.TestAll.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.TestAll)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_play_24dp,
                            label = stringResource(MainMoreMenuAction.TestAllRealPing.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.TestAllRealPing)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_outline_filter_alt_24,
                            label = stringResource(MainMoreMenuAction.SortByTestResults.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.SortByTestResults)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_globe_24dp,
                            label = stringResource(MainMoreMenuAction.LocateSelected.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.LocateSelected)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_share_24dp,
                            label = stringResource(MainMoreMenuAction.ExportAll.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.ExportAll)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_refresh_24dp,
                            label = stringResource(MainMoreMenuAction.RestartService.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.RestartService)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_delete_24dp,
                            label = stringResource(MainMoreMenuAction.DeleteDuplicate.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.DeleteDuplicate)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_delete_24dp,
                            label = stringResource(MainMoreMenuAction.DeleteInvalid.labelRes),
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.DeleteInvalid)
                            },
                        )
                        NovaOverflowMenuItem(
                            iconRes = R.drawable.ic_delete_24dp,
                            label = stringResource(MainMoreMenuAction.DeleteAll.labelRes),
                            tint = colors.errorRed,
                            onClick = {
                                showMenu = false
                                onMoreMenuAction(MainMoreMenuAction.DeleteAll)
                            },
                        )
                    }
                }
            }
        }
        AnimatedVisibility(visible = isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun ConfigsHeaderButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = NovaTheme.colors
    Surface(
        onClick = onClick,
        modifier = Modifier.size(38.dp),
        shape = CircleShape,
        color = colors.cardTranslucent,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun NovaConfigsPage(
    groupId: String,
    mainViewModel: MainViewModel,
    selectedGuid: String?,
    locateTarget: LocateTarget?,
    doubleColumnDisplay: Boolean,
    searchQuery: String,
    onSelectServer: (String) -> Unit,
    onMoreServer: (String, ProfileItem, Boolean) -> Unit,
    onLocateHandled: (LocateTarget) -> Unit,
    onMoveServer: (String, String) -> Unit,
) {
    val colors = NovaTheme.colors
    val groupStateFlow = remember(groupId) { mainViewModel.serverGroupState(groupId) }
    val groupState by groupStateFlow.collectAsStateWithLifecycle()
    val rows = groupState.rows
    val canReorder = groupState.canReorder(groupId, searchQuery)
    val groupLocateTarget = locateTarget?.takeIf { it.groupId == groupId }

    if (rows.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.cardBorder),
            ) {
                Text(
                    text = stringResource(R.string.nova_empty_configs),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        return
    }

    if (doubleColumnDisplay) {
        val gridState = rememberLazyGridState()
        val reorderableGridState = if (canReorder) {
            rememberReorderableLazyGridState(gridState) { from, to ->
                val fromKey = from.key
                val toKey = to.key
                if (fromKey is String && toKey is String) {
                    onMoveServer(fromKey, toKey)
                }
            }
        } else {
            null
        }

        GridLocateEffect(groupLocateTarget, rows, gridState) {
            groupLocateTarget?.let(onLocateHandled)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(gridState),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                if (canReorder && reorderableGridState != null) {
                    ReorderableItem(reorderableGridState, key = row.guid) { isDragging ->
                        NovaConfigCard(
                            row = row,
                            isSelected = row.guid == selectedGuid,
                            isDragging = isDragging,
                            singleColumn = false,
                            dragModifier = with(this) { reorderableDragHandle() },
                            onSelect = { onSelectServer(row.guid) },
                            onMore = { onMoreServer(row.guid, row.profile, row.isUnreadable) },
                        )
                    }
                } else {
                    NovaConfigCard(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        isDragging = false,
                        singleColumn = false,
                        onSelect = { onSelectServer(row.guid) },
                        onMore = { onMoreServer(row.guid, row.profile, row.isUnreadable) },
                    )
                }
            }
        }
    } else {
        val listState = rememberLazyListState()
        val reorderableListState = if (canReorder) {
            rememberReorderableLazyListState(listState) { from, to ->
                val fromKey = from.key
                val toKey = to.key
                if (fromKey is String && toKey is String) {
                    onMoveServer(fromKey, toKey)
                }
            }
        } else {
            null
        }

        ListLocateEffect(groupLocateTarget, rows, listState) {
            groupLocateTarget?.let(onLocateHandled)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(listState),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                if (canReorder && reorderableListState != null) {
                    ReorderableItem(reorderableListState, key = row.guid) { isDragging ->
                        NovaConfigCard(
                            row = row,
                            isSelected = row.guid == selectedGuid,
                            isDragging = isDragging,
                            singleColumn = true,
                            dragModifier = with(this) { reorderableDragHandle() },
                            onSelect = { onSelectServer(row.guid) },
                            onMore = { onMoreServer(row.guid, row.profile, row.isUnreadable) },
                        )
                    }
                } else {
                    NovaConfigCard(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        isDragging = false,
                        singleColumn = true,
                        onSelect = { onSelectServer(row.guid) },
                        onMore = { onMoreServer(row.guid, row.profile, row.isUnreadable) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GridLocateEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyGridState,
    onHandled: () -> Unit,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val index = rows.indexOfFirst { it.guid == target.serverGuid }
        if (index < 0) return@LaunchedEffect
        val offset = if (index == 0) 0 else -state.layoutInfo.viewportSize.height / 3
        state.scrollToItem(index, offset)
        onHandled()
    }
}

@Composable
private fun ListLocateEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyListState,
    onHandled: () -> Unit,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val index = rows.indexOfFirst { it.guid == target.serverGuid }
        if (index < 0) return@LaunchedEffect
        val offset = if (index == 0) 0 else -state.layoutInfo.viewportSize.height / 3
        state.scrollToItem(index, offset)
        onHandled()
    }
}

@Composable
private fun NovaConfigCard(
    row: ServerRowUiModel,
    isSelected: Boolean,
    isDragging: Boolean,
    singleColumn: Boolean,
    dragModifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onMore: () -> Unit,
) {
    val colors = NovaTheme.colors
    val flag = remember(row.profile.remarks, row.isUnreadable) {
        if (row.isUnreadable) null else extractReliableFlagEmoji(row.profile.remarks)
    }
    val displayRemarks = if (row.isUnreadable) stringResource(R.string.unreadable_profile_title) else row.remarks
    val displayType = if (row.isUnreadable) stringResource(R.string.unreadable_profile_badge) else row.typeDescription
    val displaySummary = if (row.isUnreadable) stringResource(R.string.unreadable_profile_summary) else row.statistics
    val selectedStateDescription = if (isSelected) stringResource(R.string.acc_selected_server) else null
    val testResult = if (row.isUnreadable || row.testDelayMillis == 0L) {
        ""
    } else {
        toLatinDigits(stringResource(R.string.server_test_delay_value, row.testDelayMillis))
    }
    val shape = RoundedCornerShape(24.dp)
    val shadowElevation by animateDpAsState(
        targetValue = when {
            isDragging -> 12.dp
            isSelected -> 8.dp
            colors.isDark -> 4.dp
            else -> 5.dp
        },
        label = "ConfigCardElevation",
    )

    // Single Surface owns shape, background tint, single border, and click ripple:
    // no wrapper Surface behind rounded corners and no double-frame artifact.
    Surface(
        onClick = if (row.isUnreadable) onMore else onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .then(dragModifier)
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = if (isSelected) colors.selectedCardBorder else colors.cardShadow,
                spotColor = if (isSelected) colors.selectedCardBorder else colors.cardShadow,
            )
            .semantics {
                if (selectedStateDescription != null) {
                    stateDescription = selectedStateDescription
                }
            },
        shape = shape,
        color = if (isSelected) colors.selectedCardSurface else colors.cardTranslucent,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) colors.selectedCardBorder else colors.cardBorder,
        ),
    ) {
        if (singleColumn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 80.dp)
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (flag != null) {
                            Text(text = flag, fontSize = 15.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = displayRemarks,
                            modifier = Modifier.weight(1f),
                            style = NovaTheme.displayedValueStyle(
                                text = displayRemarks,
                                isSelectedValue = true,
                                baseStyle = MaterialTheme.typography.titleSmall.copy(fontSize = 14.5.sp),
                                color = if (row.isUnreadable) colors.errorRed else colors.textPrimary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (row.isUnreadable) colors.errorRed.copy(alpha = 0.14f) else colors.accentChipBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = displayType,
                            fontFamily = NovaTheme.fontFamilyFor(displayType),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (row.isUnreadable) colors.errorRed else colors.accentChipFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .height(44.dp),
                    thickness = 0.75.dp,
                    color = colors.hairline,
                )

                Column(
                    modifier = Modifier.weight(0.55f),
                ) {
                    val hasAddress = displaySummary.isNotBlank()
                    val addressText = if (row.isUnreadable) displaySummary else if (hasAddress) toLatinDigits(displaySummary) else "-"
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = addressText,
                            fontFamily = if (!row.isUnreadable && hasAddress) NovaTheme.numericFontFamily else NovaTheme.uiFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (hasAddress) FontWeight.Medium else FontWeight.Normal,
                            color = if (hasAddress) colors.textPrimary else colors.textSecondary.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (hasAddress && testResult.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(5.dp))
                        val pingColor = when (resolvePingTier(row.testDelayMillis, isTesting = false)) {
                            PingTier.GOOD -> colors.connectedGreen
                            PingTier.FAIR -> colors.pingFairOrange
                            PingTier.POOR -> colors.errorRed
                            PingTier.NONE -> colors.textSecondary
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = testResult,
                                fontFamily = NovaTheme.numericFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pingColor,
                                maxLines = 1,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onMore,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_more_vert_24dp),
                        contentDescription = stringResource(R.string.acc_more),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (flag != null) {
                        Text(text = flag, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = displayRemarks,
                        modifier = Modifier.weight(1f),
                        style = NovaTheme.displayedValueStyle(
                            text = displayRemarks,
                            isSelectedValue = true,
                            baseStyle = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = if (row.isUnreadable) colors.errorRed else colors.textPrimary,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(
                        onClick = onMore,
                        modifier = Modifier.size(30.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert_24dp),
                            contentDescription = stringResource(R.string.acc_more),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (row.subscriptionBadge.isNotBlank() || displaySummary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (row.subscriptionBadge.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentChipBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = row.subscriptionBadge.uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accentChipFg,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (displaySummary.isNotBlank()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = if (row.isUnreadable) displaySummary else toLatinDigits(displaySummary),
                                    modifier = Modifier.weight(1f),
                                    fontFamily = if (row.isUnreadable) NovaTheme.uiFontFamily else NovaTheme.numericFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (row.isUnreadable) colors.errorRed.copy(alpha = 0.14f) else colors.chipSurface)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = displayType,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (row.isUnreadable) colors.errorRed else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (testResult.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = testResult,
                                fontFamily = NovaTheme.numericFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (row.testDelayMillis < 0L) colors.errorRed else colors.connectedGreen,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
