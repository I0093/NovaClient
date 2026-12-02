package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toastSuccess
import com.v2ray.ang.ui.mobile.compose.NovaColors
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.MainUiState
import com.v2ray.ang.util.Utils

@Composable
fun NovaHomeScreen(
    uiState: MainUiState,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onOpenAddConfig: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenConfigsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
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

    val ipCopiedMsg = stringResource(R.string.nova_ip_copied)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NovaColors.Background),
    ) {
        NovaHomeHeader(
            onScanQr = { onAction(MainAction.ImportQRcode) },
            onOpenAddConfig = onOpenAddConfig,
            onNavigate = onNavigate,
            onOpenDonate = onOpenDonate,
            onRestartService = { onAction(MainAction.RestartService) },
            onExit = { onAction(MainAction.Exit) },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ConnectionHeroCard(
                connectState = connectState,
                connectingMessage = (uiState.status as? MainStatus.Connecting)?.message,
                coreKind = specs.core ?: CoreKind.XRAY,
                flagEmoji = activeFlag,
                countryName = activeCountryDisplay,
                cityName = uiState.endpoint.city,
                exitIp = uiState.endpoint.ipAddress,
                pingMillis = uiState.lastPingMillis,
                isTestingPing = uiState.isTesting && uiState.status is MainStatus.Testing,
                onCopyIp = { ip ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    Utils.setClipboard(context, ip)
                    context.toastSuccess(ipCopiedMsg)
                },
                onTestPing = { onAction(MainAction.TestCurrentServer) },
            )

            ProfileSpecsRowCard(specs = specs)

            ConnectionTimeCard(
                durationText = formatDurationLatin(0L),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TrafficSpeedTile(
                    title = stringResource(R.string.nova_label_download),
                    speedText = formatSpeedLatin(uiState.traffic.downloadBps),
                    history = uiState.traffic.downloadHistory,
                    accentColor = NovaColors.DownloadBlue,
                    badgeBackground = NovaColors.BlueSurface,
                    iconRes = R.drawable.ic_arrow_down_24dp,
                    modifier = Modifier.weight(1f),
                )
                TrafficSpeedTile(
                    title = stringResource(R.string.nova_label_upload),
                    speedText = formatSpeedLatin(uiState.traffic.uploadBps),
                    history = uiState.traffic.uploadHistory,
                    accentColor = NovaColors.UploadGreen,
                    badgeBackground = NovaColors.GreenSurface,
                    iconRes = R.drawable.ic_arrow_up_24dp,
                    modifier = Modifier.weight(1f),
                )
            }

            TotalSessionUsageCard(
                downloadedText = formatTrafficLatin(uiState.traffic.totalDownloadBytes),
                uploadedText = formatTrafficLatin(uiState.traffic.totalUploadBytes),
            )

            CurrentConfigSummaryCard(
                profile = selectedProfile,
                specs = specs,
                flagEmoji = activeFlag,
                countryName = activeCountryDisplay,
                cityName = uiState.endpoint.city,
                onClick = {
                    val guid = uiState.selectedGuid
                    if (guid != null && selectedProfile != null) {
                        onAction(MainAction.EditServer(guid, selectedProfile))
                    } else {
                        onOpenConfigsTab()
                    }
                },
            )

            Spacer(modifier = Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            NovaConnectButton(
                connectState = connectState,
                onClick = { onAction(MainAction.ToggleService) },
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NovaHomeHeader(
    onScanQr: () -> Unit,
    onOpenAddConfig: () -> Unit,
    onNavigate: (MainDestination) -> Unit,
    onOpenDonate: () -> Unit,
    onRestartService: () -> Unit,
    onExit: () -> Unit,
) {
    var showOverflow by remember { mutableStateOf(false) }
    val overflowScroll = rememberScrollState()
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val maxMenuHeight = LocalConfiguration.current.screenHeightDp.dp - statusBarHeight - navBarHeight - 24.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_nova_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(38.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaColors.NavyText,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = NovaColors.MutedText,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderIconPill(
                iconRes = R.drawable.ic_qu_scan_24dp,
                contentDescription = stringResource(R.string.nova_acc_qr_scan),
                onClick = onScanQr,
            )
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
                DropdownMenu(
                    expanded = showOverflow,
                    onDismissRequest = { showOverflow = false },
                    scrollState = overflowScroll,
                    containerColor = NovaColors.Card,
                    modifier = Modifier
                        .heightIn(max = maxMenuHeight)
                        .verticalScrollbar(overflowScroll),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.title_donate)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_donate_24dp), contentDescription = null)
                        },
                        onClick = {
                            showOverflow = false
                            onOpenDonate()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.title_service_restart)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_refresh_24dp), contentDescription = null)
                        },
                        onClick = {
                            showOverflow = false
                            onRestartService()
                        },
                    )
                    HorizontalDivider(color = NovaColors.CardBorder)
                    drawerItems.forEach { destination ->
                        if (destination != MainDestination.Settings) {
                            DropdownMenuItem(
                                text = { Text(stringResource(destination.labelRes)) },
                                leadingIcon = {
                                    Icon(painterResource(destination.iconRes), contentDescription = null)
                                },
                                onClick = {
                                    showOverflow = false
                                    onNavigate(destination)
                                },
                            )
                        }
                    }
                    HorizontalDivider(color = NovaColors.CardBorder)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_exit),
                                color = NovaColors.ErrorRed,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_power_24dp),
                                contentDescription = null,
                                tint = NovaColors.ErrorRed,
                            )
                        },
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
    Surface(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = NovaColors.CardTranslucent,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = NovaColors.NavyText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConnectionHeroCard(
    connectState: ConnectVisualState,
    connectingMessage: String?,
    coreKind: CoreKind,
    flagEmoji: String?,
    countryName: String?,
    cityName: String?,
    exitIp: String?,
    pingMillis: Long?,
    isTestingPing: Boolean,
    onCopyIp: (String) -> Unit,
    onTestPing: () -> Unit,
) {
    val statusDotColor = when (connectState) {
        ConnectVisualState.DISCONNECTED -> NovaColors.DisconnectingGray
        ConnectVisualState.CONNECTING -> NovaColors.ConnectingAmber
        ConnectVisualState.CONNECTED -> NovaColors.ConnectedGreen
        ConnectVisualState.DISCONNECTING -> NovaColors.DisconnectingGray
    }
    val statusLabel = when (connectState) {
        ConnectVisualState.DISCONNECTED -> stringResource(R.string.connection_status_disconnected)
        ConnectVisualState.CONNECTING -> connectingMessage?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.connection_connecting)
        ConnectVisualState.CONNECTED -> stringResource(R.string.connection_status_connected)
        ConnectVisualState.DISCONNECTING -> stringResource(R.string.connection_disconnecting)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Static Canvas wavy orange gradient (no backdrop blur — GPU-safe on mid-range phones)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.Center),
            ) {
                val w = size.width
                val h = size.height

                val wave1 = Path().apply {
                    moveTo(0f, h * 0.52f)
                    cubicTo(w * 0.25f, h * 0.18f, w * 0.55f, h * 0.85f, w, h * 0.40f)
                    lineTo(w, h * 0.85f)
                    cubicTo(w * 0.65f, h * 0.98f, w * 0.30f, h * 0.55f, 0f, h * 0.78f)
                    close()
                }
                drawPath(
                    path = wave1,
                    brush = Brush.horizontalGradient(
                        listOf(
                            NovaColors.SecondaryOrange.copy(alpha = 0.06f),
                            NovaColors.BrandOrange.copy(alpha = 0.22f),
                            NovaColors.SecondaryOrange.copy(alpha = 0.08f),
                        )
                    ),
                )

                val wave2 = Path().apply {
                    moveTo(0f, h * 0.65f)
                    cubicTo(w * 0.32f, h * 0.92f, w * 0.68f, h * 0.22f, w, h * 0.58f)
                    lineTo(w, h * 0.92f)
                    cubicTo(w * 0.60f, h * 0.60f, w * 0.25f, h * 1.00f, 0f, h * 0.84f)
                    close()
                }
                drawPath(
                    path = wave2,
                    brush = Brush.horizontalGradient(
                        listOf(
                            NovaColors.BrandOrange.copy(alpha = 0.14f),
                            NovaColors.SecondaryOrange.copy(alpha = 0.20f),
                            NovaColors.BrandOrange.copy(alpha = 0.05f),
                        )
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusDotColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusLabel,
                            color = statusDotColor,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_layers_24dp),
                            contentDescription = null,
                            tint = NovaColors.MutedText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(
                                if (coreKind == CoreKind.AETHER) R.string.nova_core_aether else R.string.nova_core_xray
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = NovaColors.MutedText,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.size(62.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = NovaColors.Card,
                    border = BorderStroke(1.dp, NovaColors.CardBorder),
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (flagEmoji != null) {
                            Text(
                                text = flagEmoji,
                                fontSize = 32.sp,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.ic_globe_24dp),
                                contentDescription = null,
                                tint = NovaColors.BrandOrange,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val unavailable = stringResource(R.string.nova_unavailable)
                Text(
                    text = countryName ?: unavailable,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = NovaColors.NavyText,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cityName ?: unavailable,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = NovaColors.MutedText,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val copyDesc = stringResource(R.string.nova_acc_copy_ip)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = {
                                    if (!exitIp.isNullOrBlank()) onCopyIp(exitIp)
                                },
                                onLongClick = {
                                    if (!exitIp.isNullOrBlank()) onCopyIp(exitIp)
                                },
                                onLongClickLabel = copyDesc,
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = NovaColors.GraySurface,
                        border = BorderStroke(1.dp, NovaColors.CardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(NovaColors.MutedText.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.nova_label_ip),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NovaColors.MutedText,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = exitIp?.let(::toLatinDigits) ?: unavailable,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = NovaColors.NavyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val pingColor = when {
                        isTestingPing -> NovaColors.ConnectingAmber
                        pingMillis != null && pingMillis >= 0L -> NovaColors.ConnectedGreen
                        pingMillis != null && pingMillis < 0L -> NovaColors.ErrorRed
                        else -> NovaColors.MutedText
                    }
                    val pingText = when {
                        isTestingPing -> stringResource(R.string.nova_ping_testing)
                        pingMillis != null && pingMillis >= 0L ->
                            toLatinDigits(stringResource(R.string.nova_ping_ms, pingMillis.toInt()))
                        else -> unavailable
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                enabled = connectState == ConnectVisualState.CONNECTED,
                                role = Role.Button,
                                onClick = onTestPing,
                            ),
                        shape = RoundedCornerShape(12.dp),
                        color = NovaColors.GraySurface,
                        border = BorderStroke(1.dp, NovaColors.CardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.nova_label_ping),
                                fontSize = 12.sp,
                                color = NovaColors.MutedText,
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = pingText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pingColor,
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

@Composable
private fun SignalStrengthBars(
    activeBars: Int,
    activeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(16.dp, 13.dp)) {
        val barWidth = size.width / 5.5f
        val gap = (size.width - barWidth * 4) / 3f
        val heights = listOf(0.32f, 0.54f, 0.76f, 1.0f)
        heights.forEachIndexed { index, ratio ->
            val h = size.height * ratio
            val x = index * (barWidth + gap)
            val color = if (index < activeBars) activeColor else NovaColors.MutedText.copy(alpha = 0.28f)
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
private fun ProfileSpecsRowCard(specs: ProfileSpecsUi) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpecColumnItem(
                label = stringResource(R.string.nova_label_protocol),
                iconRes = R.drawable.ic_link_24dp,
                value = specs.protocol,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                thickness = 1.dp,
                color = NovaColors.CardBorder,
            )
            SpecColumnItem(
                label = stringResource(R.string.nova_label_transport),
                iconRes = R.drawable.ic_swap_24dp,
                value = specs.transport,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                thickness = 1.dp,
                color = NovaColors.CardBorder,
            )
            SpecColumnItem(
                label = stringResource(R.string.nova_label_security),
                iconRes = R.drawable.ic_shield_24dp,
                value = specs.security,
                modifier = Modifier.weight(1f),
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                thickness = 1.dp,
                color = NovaColors.CardBorder,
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
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = NovaColors.MutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = NovaColors.MutedText,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = NovaColors.NavyText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ConnectionTimeCard(durationText: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_stopwatch_24dp),
                    contentDescription = null,
                    tint = NovaColors.MutedText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nova_label_connection_time),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = NovaColors.MutedText,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = durationText,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = NovaColors.BrandOrange,
                    letterSpacing = 1.sp,
                )
            }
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 14.dp, end = 14.dp, bottom = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    color = NovaColors.MutedText,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = speedText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaColors.NavyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            SparklineCanvas(
                samples = history,
                color = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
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
            val y = h * 0.85f
            drawLine(
                color = color.copy(alpha = 0.25f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            return@Canvas
        }

        val maxVal = (samples.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        val topPad = 3.dp.toPx()
        val usableH = (h - topPad * 2f).coerceAtLeast(1f)

        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { index, value ->
            val x = index * stepX
            val normalized = (value.coerceAtLeast(0L).toFloat() / maxVal).coerceIn(0f, 1f)
            val y = h - topPad - (normalized * usableH)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(
                    color.copy(alpha = 0.26f),
                    color.copy(alpha = 0.02f),
                )
            ),
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(
                width = 2.2.dp.toPx(),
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 2.dp,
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
                    tint = NovaColors.SecondaryOrange,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nova_label_total_usage),
                    fontSize = 13.sp,
                    color = NovaColors.MutedText,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                UsageColumnItem(
                    label = stringResource(R.string.nova_label_downloaded),
                    value = downloadedText,
                    dotColor = NovaColors.DownloadBlue,
                    modifier = Modifier.weight(1f),
                )
                UsageColumnItem(
                    label = stringResource(R.string.nova_label_uploaded),
                    value = uploadedText,
                    dotColor = NovaColors.UploadGreen,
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
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = NovaColors.MutedText,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = value,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaColors.NavyText,
                )
            }
        }
    }
}

@Composable
private fun CurrentConfigSummaryCard(
    profile: ProfileItem?,
    specs: ProfileSpecsUi,
    flagEmoji: String?,
    countryName: String?,
    cityName: String?,
    onClick: () -> Unit,
) {
    val subtitle = if (profile == null) {
        stringResource(R.string.nova_tap_to_select_config)
    } else {
        val locationPart = listOfNotNull(
            countryName,
            cityName?.let { "($it)" },
        ).joinToString(" ").ifBlank {
            profile.server?.takeIf { it.isNotBlank() }
        }
        val protoSecurity = listOf(specs.protocol, specs.security)
            .filter { it != "—" && it.isNotBlank() }
            .joinToString(" / ")
        listOfNotNull(protoSecurity.takeIf { it.isNotBlank() }, locationPart)
            .joinToString("  •  ")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = NovaColors.Card,
        border = BorderStroke(1.dp, NovaColors.CardBorder),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NovaColors.PeachSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_server_24dp),
                    contentDescription = null,
                    tint = NovaColors.BrandOrange,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.nova_label_current_config),
                        fontSize = 12.sp,
                        color = NovaColors.MutedText,
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_end_24dp),
                        contentDescription = null,
                        tint = NovaColors.MutedText,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(flagEmoji, profile?.remarks?.takeIf { it.isNotBlank() })
                        .joinToString(" ")
                        .ifBlank { stringResource(R.string.nova_no_config_selected) },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = NovaColors.NavyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = NovaColors.MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (profile != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_check_circle_24dp),
                    contentDescription = stringResource(R.string.acc_selected_server),
                    tint = NovaColors.BrandOrange,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun NovaConnectButton(
    connectState: ConnectVisualState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = connectState == ConnectVisualState.DISCONNECTED ||
        connectState == ConnectVisualState.CONNECTED
    val buttonColor = when (connectState) {
        ConnectVisualState.DISCONNECTED -> NovaColors.BrandOrange
        ConnectVisualState.CONNECTING -> NovaColors.ConnectingAmber
        ConnectVisualState.CONNECTED -> NovaColors.ConnectButtonGreen
        ConnectVisualState.DISCONNECTING -> NovaColors.DisconnectingGray
    }
    val label = stringResource(
        when (connectState) {
            ConnectVisualState.DISCONNECTED -> R.string.action_connect
            ConnectVisualState.CONNECTING -> R.string.connection_connecting
            ConnectVisualState.CONNECTED -> R.string.action_disconnect
            ConnectVisualState.DISCONNECTING -> R.string.connection_disconnecting
        }
    )

    val containerBrush = if (connectState == ConnectVisualState.DISCONNECTED) {
        Brush.horizontalGradient(
            listOf(NovaColors.SecondaryOrange, NovaColors.BrandOrange, Color(0xFFE55924))
        )
    } else {
        Brush.horizontalGradient(listOf(buttonColor, buttonColor))
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.94f),
        ),
        contentPadding = PaddingValues(0.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 6.dp,
            pressedElevation = 2.dp,
            disabledElevation = 2.dp,
        ),
        modifier = modifier.height(56.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBrush, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (connectState == ConnectVisualState.CONNECTING ||
                    connectState == ConnectVisualState.DISCONNECTING
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.4.dp,
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_power_24dp),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
