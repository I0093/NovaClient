package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toastSuccess
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.MainUiState
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.delay

private val CardCornerRadius = 28.dp

@Composable
fun NovaHomeScreen(
    mainViewModel: MainViewModel,
    uiState: MainUiState,
    onAction: (MainAction) -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onOpenAddConfig: () -> Unit,
    onOpenConfigsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = NovaTheme.colors
    val scrollState = rememberScrollState()
    val connectState = resolveConnectVisualState(uiState.isRunning, uiState.status)
    val selectedProfile = uiState.selectedProfile
    val specs = remember(selectedProfile) { extractProfileSpecs(selectedProfile) }

    val activeCountryCodeOrName = uiState.endpoint.country
    val activeFlag = remember(activeCountryCodeOrName, selectedProfile?.remarks) {
        countryCodeToFlagEmoji(activeCountryCodeOrName)
            ?: extractReliableFlagEmoji(selectedProfile?.remarks)
    }
    val activeCountryDisplay = remember(activeCountryCodeOrName) {
        resolveCountryDisplayName(activeCountryCodeOrName)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(connectState, uiState.connectedAtMillis) {
        if (connectState == ConnectVisualState.CONNECTED && uiState.connectedAtMillis > 0L) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                val remainder = ((nowMillis - uiState.connectedAtMillis).coerceAtLeast(0L)) % 1000L
                delay((1000L - remainder).coerceIn(100L, 1000L))
            }
        }
    }
    val elapsedMillis = when {
        connectState == ConnectVisualState.CONNECTED && uiState.connectedAtMillis > 0L ->
            (nowMillis - uiState.connectedAtMillis).coerceAtLeast(0L)
        connectState == ConnectVisualState.DISCONNECTING && uiState.connectedAtMillis > 0L ->
            (nowMillis - uiState.connectedAtMillis).coerceAtLeast(0L)
        else -> 0L
    }

    val ipCopiedMsg = stringResource(R.string.nova_ip_copied)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        NovaHomeHeader(
            onOpenAddConfig = onOpenAddConfig,
            onMoreMenuAction = onMoreMenuAction,
            onNavigate = onNavigate,
            onExit = { onAction(MainAction.Exit) },
        )

        AnimatedVisibility(
            visible = uiState.isTesting &&
                (uiState.status is MainStatus.TestProgress ||
                    (uiState.status is MainStatus.Testing && !uiState.isRunning)),
        ) {
            val statusText = toLatinDigits(mainViewModel.formatStatus(uiState.status))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardTranslucent,
                border = BorderStroke(1.dp, colors.cardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = statusText,
                        modifier = Modifier.weight(1f),
                        fontFamily = NovaTheme.fontFamilyFor(statusText),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { onAction(MainAction.CancelTesting) }) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = colors.errorRed,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val fitsScreen = maxHeight >= 550.dp
            val containerModifier = if (fitsScreen) {
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            } else {
                Modifier
                    .fillMaxSize()
                    .verticalScrollbar(scrollState)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            }

            Column(
                modifier = containerModifier,
                verticalArrangement = if (fitsScreen) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp),
            ) {
                ProfileSpecsRowCard(specs = specs)

                NovaServerCard(
                    profile = selectedProfile,
                    connectState = connectState,
                    flagEmoji = activeFlag,
                    countryName = activeCountryDisplay,
                    cityName = uiState.endpoint.city,
                    exitIp = uiState.endpoint.ipAddress,
                    pingMillis = uiState.lastPingMillis,
                    isTestingPing = uiState.isTesting && uiState.status is MainStatus.Testing,
                    onClick = onOpenConfigsTab,
                    onCopyIp = { ip ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        Utils.setClipboard(context, ip)
                        context.toastSuccess(ipCopiedMsg)
                    },
                    onTestPing = { onAction(MainAction.TestCurrentServer) },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TrafficSpeedTile(
                        title = stringResource(R.string.nova_label_download),
                        speedText = formatSpeedLatin(uiState.traffic.downloadBps),
                        history = uiState.traffic.downloadHistory,
                        accentColor = colors.downloadBlue,
                        badgeBackground = colors.downloadBadgeBg,
                        iconRes = R.drawable.ic_arrow_down_24dp,
                        modifier = Modifier.weight(1f),
                    )
                    TrafficSpeedTile(
                        title = stringResource(R.string.nova_label_upload),
                        speedText = formatSpeedLatin(uiState.traffic.uploadBps),
                        history = uiState.traffic.uploadHistory,
                        accentColor = colors.uploadGreen,
                        badgeBackground = colors.uploadBadgeBg,
                        iconRes = R.drawable.ic_arrow_up_24dp,
                        modifier = Modifier.weight(1f),
                    )
                }

                TotalSessionUsageCard(
                    downloadedText = formatTrafficLatin(uiState.traffic.totalDownloadBytes),
                    uploadedText = formatTrafficLatin(uiState.traffic.totalUploadBytes),
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    NovaConnectButtonCard(
                        connectState = connectState,
                        connectingMessage = (uiState.status as? MainStatus.Connecting)?.message,
                        durationText = formatDurationLatin(elapsedMillis),
                        onClick = { onAction(MainAction.ToggleService) },
                        modifier = Modifier
                            .widthIn(max = 480.dp)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NovaCardContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardCornerRadius,
    elevation: Dp? = null,
    shadowColor: Color? = null,
    containerColor: Color = NovaTheme.colors.cardTranslucent,
    borderColor: Color = NovaTheme.colors.cardBorder,
    content: @Composable () -> Unit,
) {
    val colors = NovaTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedElevation = elevation ?: if (colors.isDark) 6.dp else 10.dp
    val resolvedShadow = shadowColor ?: colors.cardShadow.copy(alpha = if (colors.isDark) 0.55f else 0.18f)

    Surface(
        modifier = modifier.shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = resolvedShadow,
            spotColor = resolvedShadow,
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        content()
    }
}

@Composable
private fun NovaHomeHeader(
    onOpenAddConfig: () -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onExit: () -> Unit,
) {
    val colors = NovaTheme.colors
    var showOverflow by remember { mutableStateOf(false) }
    val overflowScroll = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = NovaTheme.uiFontFamily,
                fontSize = 23.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                letterSpacing = (-0.4).sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderIconPill(
                iconRes = R.drawable.ic_add_24dp,
                contentDescription = stringResource(R.string.acc_add),
                onClick = onOpenAddConfig,
            )
            Box {
                HeaderIconPill(
                    iconRes = R.drawable.ic_more_vert_24dp,
                    contentDescription = stringResource(R.string.acc_more),
                    onClick = { showOverflow = true },
                )
                NovaOverflowDropdownMenu(
                    expanded = showOverflow,
                    onDismissRequest = { showOverflow = false },
                    scrollState = overflowScroll,
                ) {
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.Subscriptions.iconRes,
                        label = stringResource(MainDestination.Subscriptions.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.Subscriptions)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = R.drawable.ic_cloud_download_24dp,
                        label = stringResource(MainMoreMenuAction.UpdateSubscriptions.labelRes),
                        onClick = {
                            showOverflow = false
                            onMoreMenuAction(MainMoreMenuAction.UpdateSubscriptions)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.PerAppProxy.iconRes,
                        label = stringResource(MainDestination.PerAppProxy.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.PerAppProxy)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.Routing.iconRes,
                        label = stringResource(MainDestination.Routing.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.Routing)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.UserAssets.iconRes,
                        label = stringResource(MainDestination.UserAssets.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.UserAssets)
                        },
                    )

                    NovaOverflowDivider()

                    NovaOverflowMenuItem(
                        iconRes = R.drawable.ic_swap_24dp,
                        label = stringResource(MainMoreMenuAction.TestAll.labelRes),
                        onClick = {
                            showOverflow = false
                            onMoreMenuAction(MainMoreMenuAction.TestAll)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = R.drawable.ic_play_24dp,
                        label = stringResource(MainMoreMenuAction.TestAllRealPing.labelRes),
                        onClick = {
                            showOverflow = false
                            onMoreMenuAction(MainMoreMenuAction.TestAllRealPing)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.Logcat.iconRes,
                        label = stringResource(MainDestination.Logcat.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.Logcat)
                        },
                    )

                    NovaOverflowDivider()

                    NovaOverflowMenuItem(
                        iconRes = R.drawable.ic_refresh_24dp,
                        label = stringResource(MainMoreMenuAction.RestartService.labelRes),
                        onClick = {
                            showOverflow = false
                            onMoreMenuAction(MainMoreMenuAction.RestartService)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.BackupRestore.iconRes,
                        label = stringResource(MainDestination.BackupRestore.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.BackupRestore)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.CheckUpdate.iconRes,
                        label = stringResource(MainDestination.CheckUpdate.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.CheckUpdate)
                        },
                    )
                    NovaOverflowMenuItem(
                        iconRes = MainDestination.About.iconRes,
                        label = stringResource(MainDestination.About.labelRes),
                        trailingChevron = true,
                        onClick = {
                            showOverflow = false
                            onNavigate(MainDestination.About)
                        },
                    )

                    NovaOverflowDivider()

                    NovaOverflowMenuItem(
                        iconRes = R.drawable.ic_power_24dp,
                        label = stringResource(R.string.action_exit),
                        tint = colors.errorRed,
                        onClick = {
                            showOverflow = false
                            onExit()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderIconPill(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = NovaTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.92f else 1f, label = "HeaderPillScale")
    val shadowTint = colors.cardShadow.copy(alpha = if (colors.isDark) 0.5f else 0.2f)

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = shadowTint, spotColor = shadowTint),
        shape = CircleShape,
        color = colors.cardElevated,
        border = BorderStroke(1.dp, colors.cardBorder),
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
private fun ProfileSpecsRowCard(specs: ProfileSpecsUi) {
    val colors = NovaTheme.colors
    NovaCardContainer(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpecColumnItem(
                label = stringResource(R.string.nova_label_protocol),
                iconRes = R.drawable.ic_link_24dp,
                value = specs.protocol,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(38.dp),
                thickness = 0.8.dp,
                color = colors.hairline,
            )
            SpecColumnItem(
                label = stringResource(R.string.nova_label_transport),
                iconRes = R.drawable.ic_swap_24dp,
                value = specs.transport,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(38.dp),
                thickness = 0.8.dp,
                color = colors.hairline,
            )
            SpecColumnItem(
                label = stringResource(R.string.nova_label_security),
                iconRes = R.drawable.ic_shield_24dp,
                value = specs.security,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(38.dp),
                thickness = 0.8.dp,
                color = colors.hairline,
            )
            SpecColumnItem(
                label = stringResource(R.string.nova_label_core),
                iconRes = R.drawable.ic_layers_24dp,
                value = when (specs.core) {
                    CoreKind.AETHER -> stringResource(R.string.nova_core_aether_short)
                    CoreKind.XRAY -> stringResource(R.string.nova_core_xray_short)
                    null -> "—"
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SpecColumnItem(
    label: String,
    iconRes: Int,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = NovaTheme.uiFontFamily,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = value,
            fontFamily = NovaTheme.uiFontFamily,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NovaServerCard(
    profile: ProfileItem?,
    connectState: ConnectVisualState,
    flagEmoji: String?,
    countryName: String?,
    cityName: String?,
    exitIp: String?,
    pingMillis: Long?,
    isTestingPing: Boolean,
    onClick: () -> Unit,
    onCopyIp: (String) -> Unit,
    onTestPing: () -> Unit,
) {
    val colors = NovaTheme.colors
    val cardInteraction = remember { MutableInteractionSource() }
    val pressed by cardInteraction.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.988f else 1f, label = "ServerCardScale")

    val locationSubtitle = remember(profile, countryName, cityName) {
        when {
            profile == null -> null
            !countryName.isNullOrBlank() && !cityName.isNullOrBlank() -> "$countryName ($cityName)"
            !countryName.isNullOrBlank() -> countryName
            !cityName.isNullOrBlank() -> cityName
            !profile.server.isNullOrBlank() -> toLatinDigits(profile.server!!)
            else -> null
        }
    }
    val validExitIp = exitIp?.takeIf { it.isNotBlank() }
    val showPingChip = pingMillis != null || isTestingPing || connectState == ConnectVisualState.CONNECTED
    val showMetaRow = validExitIp != null || showPingChip
    val titleText = profile?.remarks?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.nova_no_config_selected)
    val subtitleText = if (profile == null) {
        stringResource(R.string.nova_tap_to_select_config)
    } else {
        locationSubtitle
    }

    val shape = RoundedCornerShape(CardCornerRadius)
    val shadowTint = colors.cardShadow.copy(alpha = if (colors.isDark) 0.55f else 0.2f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .shadow(
                elevation = if (colors.isDark) 8.dp else 12.dp,
                shape = shape,
                ambientColor = shadowTint,
                spotColor = shadowTint,
            )
            .clip(shape)
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        color = colors.cardTranslucent,
        border = BorderStroke(1.dp, colors.cardBorder),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.Transparent,
                            colors.waveSecondary.copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                        )
                    )
                ),
        ) {
            // Subtle restrained decorative wave gradient (static Canvas, GPU-safe)
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val wave1 = Path().apply {
                    moveTo(w * 0.16f, h)
                    cubicTo(w * 0.42f, h * 0.68f, w * 0.72f, h * 0.88f, w, h * 0.34f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = wave1,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            colors.waveSecondary,
                            colors.wavePrimary,
                        )
                    ),
                )

                val wave2 = Path().apply {
                    moveTo(w * 0.36f, h)
                    cubicTo(w * 0.60f, h * 0.56f, w * 0.84f, h * 0.80f, w, h * 0.54f)
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = wave2,
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            colors.wavePrimary,
                        )
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = CircleShape,
                        color = colors.chipSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (flagEmoji != null) {
                                Text(
                                    text = flagEmoji,
                                    fontSize = 25.sp,
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_globe_24dp),
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            fontFamily = NovaTheme.fontFamilyFor(titleText),
                            fontSize = 18.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitleText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = subtitleText,
                                fontFamily = NovaTheme.fontFamilyFor(subtitleText),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_end_24dp),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (showMetaRow) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (validExitIp != null) {
                            val copyDesc = stringResource(R.string.nova_acc_copy_ip)
                            Surface(
                                modifier = Modifier
                                    .height(30.dp)
                                    .weight(1f, fill = false)
                                    .padding(end = 8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = { onCopyIp(validExitIp) },
                                        onLongClick = { onCopyIp(validExitIp) },
                                        onLongClickLabel = copyDesc,
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                color = colors.chipSurface.copy(alpha = 0.94f),
                                border = BorderStroke(0.8.dp, colors.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.nova_label_ip),
                                        fontFamily = NovaTheme.uiFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textSecondary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = toLatinDigits(validExitIp),
                                            style = TextStyle(
                                                fontFamily = NovaTheme.numericFontFamily,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum",
                                                color = colors.textPrimary,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (showPingChip) {
                            val pingTier = resolvePingTier(pingMillis = pingMillis, isTesting = isTestingPing)
                            val pingColor = when (pingTier) {
                                PingTier.GOOD -> colors.connectedGreen
                                PingTier.FAIR -> colors.connectingAmber
                                PingTier.POOR -> colors.errorRed
                                PingTier.NONE -> colors.textSecondary
                            }
                            val pingBg = when (pingTier) {
                                PingTier.NONE -> colors.chipSurface.copy(alpha = 0.94f)
                                else -> pingColor.copy(alpha = if (colors.isDark) 0.19f else 0.12f)
                            }
                            val pingBorder = when (pingTier) {
                                PingTier.NONE -> colors.cardBorder
                                else -> pingColor.copy(alpha = if (colors.isDark) 0.42f else 0.34f)
                            }
                            val pingText = when {
                                isTestingPing -> stringResource(R.string.nova_ping_testing)
                                pingMillis != null && pingMillis >= 0L ->
                                    toLatinDigits(stringResource(R.string.nova_ping_ms, pingMillis.toInt()))
                                else -> stringResource(R.string.nova_label_ping)
                            }
                            Surface(
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        enabled = connectState == ConnectVisualState.CONNECTED,
                                        role = Role.Button,
                                        onClick = onTestPing,
                                    ),
                                shape = RoundedCornerShape(12.dp),
                                color = pingBg,
                                border = BorderStroke(0.8.dp, pingBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SignalStrengthBars(
                                        activeBars = when {
                                            pingMillis == null || pingMillis < 0L -> 0
                                            pingMillis < 120L -> 4
                                            pingMillis < 250L -> 3
                                            pingMillis < 450L -> 2
                                            else -> 1
                                        },
                                        activeColor = pingColor,
                                        inactiveColor = colors.textSecondary.copy(alpha = 0.28f),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = pingText,
                                            style = TextStyle(
                                                fontFamily = if (pingMillis != null && pingMillis >= 0L && !isTestingPing) {
                                                    NovaTheme.numericFontFamily
                                                } else {
                                                    NovaTheme.uiFontFamily
                                                },
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum",
                                                color = pingColor,
                                            ),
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
    }
}

internal enum class PingTier {
    NONE,
    GOOD,
    FAIR,
    POOR,
}

internal fun resolvePingTier(pingMillis: Long?, isTesting: Boolean): PingTier = when {
    isTesting || pingMillis == null -> PingTier.NONE
    pingMillis < 0L -> PingTier.POOR
    pingMillis <= 150L -> PingTier.GOOD
    pingMillis <= 300L -> PingTier.FAIR
    else -> PingTier.POOR
}

@Composable
private fun SignalStrengthBars(
    activeBars: Int,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(14.dp, 12.dp)) {
        val barWidth = size.width / 5.5f
        val gap = (size.width - barWidth * 4) / 3f
        val heights = listOf(0.32f, 0.54f, 0.76f, 1.0f)
        heights.forEachIndexed { index, ratio ->
            val h = size.height * ratio
            val x = index * (barWidth + gap)
            val color = if (index < activeBars) activeColor else inactiveColor
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
private fun TrafficSpeedTile(
    title: String,
    speedText: String,
    history: List<Long>,
    accentColor: Color,
    badgeBackground: Color,
    iconRes: Int,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    NovaCardContainer(
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            accentColor.copy(alpha = if (colors.isDark) 0.06f else 0.03f),
                        )
                    )
                )
                .padding(top = 14.dp, start = 14.dp, end = 14.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontFamily = NovaTheme.uiFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = speedText,
                    style = TextStyle(
                        fontFamily = NovaTheme.numericFontFamily,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        color = colors.textPrimary,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SparklineCanvas(
                samples = history,
                color = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            )
        }
    }
}

@Composable
private fun SparklineCanvas(
    samples: List<Long>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (samples.size < 2) {
            val y = h * 0.82f
            drawLine(
                color = color.copy(alpha = 0.28f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            return@Canvas
        }

        val maxVal = (samples.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        val topPad = 4.dp.toPx()
        val usableH = (h - topPad * 2f).coerceAtLeast(1f)

        val points = samples.mapIndexed { index, value ->
            val x = index * stepX
            val normalized = (value.coerceAtLeast(0L).toFloat() / maxVal).coerceIn(0f, 1f)
            val y = h - topPad - (normalized * usableH)
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    color.copy(alpha = 0.30f),
                    color.copy(alpha = 0.02f),
                )
            ),
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

@Composable
private fun TotalSessionUsageCard(
    downloadedText: String,
    uploadedText: String,
) {
    val colors = NovaTheme.colors
    NovaCardContainer(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_storage_24dp),
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nova_label_total_usage),
                    fontFamily = NovaTheme.uiFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UsageColumnItem(
                    label = stringResource(R.string.nova_label_downloaded),
                    value = downloadedText,
                    dotColor = colors.downloadBlue,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(
                    modifier = Modifier.height(34.dp),
                    thickness = 0.8.dp,
                    color = colors.hairline,
                )
                UsageColumnItem(
                    label = stringResource(R.string.nova_label_uploaded),
                    value = uploadedText,
                    dotColor = colors.uploadGreen,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun UsageColumnItem(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = NovaTheme.uiFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = NovaTheme.numericFontFamily,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        color = colors.textPrimary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun NovaConnectButtonCard(
    connectState: ConnectVisualState,
    connectingMessage: String?,
    durationText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NovaTheme.colors
    val enabled = connectState == ConnectVisualState.DISCONNECTED ||
        connectState == ConnectVisualState.CONNECTED
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.985f else 1f,
        label = "ConnectButtonScale",
    )

    val statusText = when (connectState) {
        ConnectVisualState.CONNECTED -> stringResource(R.string.connection_status_connected)
        ConnectVisualState.DISCONNECTED -> stringResource(R.string.connection_status_disconnected)
        ConnectVisualState.CONNECTING -> connectingMessage?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.connection_connecting)
        ConnectVisualState.DISCONNECTING -> stringResource(R.string.connection_disconnecting)
    }

    val actionLabel = when (connectState) {
        ConnectVisualState.CONNECTED -> stringResource(R.string.action_disconnect)
        ConnectVisualState.DISCONNECTED -> stringResource(R.string.action_connect)
        ConnectVisualState.CONNECTING -> stringResource(R.string.connection_connecting)
        ConnectVisualState.DISCONNECTING -> stringResource(R.string.connection_disconnecting)
    }

    val contentColor = when (connectState) {
        ConnectVisualState.CONNECTED -> colors.onLime
        ConnectVisualState.DISCONNECTED,
        ConnectVisualState.CONNECTING,
        ConnectVisualState.DISCONNECTING -> colors.onNeutralButton
    }

    val containerBrush = when (connectState) {
        ConnectVisualState.CONNECTED -> Brush.horizontalGradient(
            listOf(colors.lime, colors.limePressed)
        )
        ConnectVisualState.DISCONNECTED -> Brush.horizontalGradient(
            listOf(colors.disconnectedButton, colors.disconnectedButton)
        )
        ConnectVisualState.CONNECTING -> Brush.horizontalGradient(
            listOf(colors.connectingButton, colors.connectingButton)
        )
        ConnectVisualState.DISCONNECTING -> Brush.horizontalGradient(
            listOf(colors.disconnectingButton, colors.disconnectingButton)
        )
    }

    val shadowColor = when (connectState) {
        ConnectVisualState.CONNECTED -> colors.lime.copy(alpha = if (colors.isDark) 0.45f else 0.60f)
        ConnectVisualState.DISCONNECTED,
        ConnectVisualState.CONNECTING,
        ConnectVisualState.DISCONNECTING -> colors.cardShadow.copy(alpha = if (colors.isDark) 0.45f else 0.18f)
    }
    val elevation = if (connectState == ConnectVisualState.CONNECTED) 16.dp else 8.dp
    val borderColor = if (connectState == ConnectVisualState.CONNECTED) {
        colors.limePressed.copy(alpha = 0.6f)
    } else {
        colors.cardBorder
    }

    Surface(
        modifier = modifier
            .height(72.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .shadow(
                elevation = elevation,
                shape = CircleShape,
                ambientColor = shadowColor,
                spotColor = shadowColor,
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBrush, CircleShape)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, contentColor.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (connectState == ConnectVisualState.CONNECTING ||
                        connectState == ConnectVisualState.DISCONNECTING
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(21.dp),
                            color = contentColor,
                            strokeWidth = 2.4.dp,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_power_24dp),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .height(34.dp),
                    thickness = 0.8.dp,
                    color = contentColor.copy(alpha = 0.22f),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = statusText,
                        fontFamily = NovaTheme.uiFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = durationText,
                            style = TextStyle(
                                fontFamily = NovaTheme.numericFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                                letterSpacing = 0.6.sp,
                                color = contentColor,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                if (enabled) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 14.dp)
                            .height(34.dp),
                        thickness = 0.8.dp,
                        color = contentColor.copy(alpha = 0.22f),
                    )
                    Text(
                        text = actionLabel,
                        fontFamily = NovaTheme.uiFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
