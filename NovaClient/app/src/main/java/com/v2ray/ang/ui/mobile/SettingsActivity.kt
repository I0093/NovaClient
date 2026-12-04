package com.v2ray.ang.ui.mobile

import android.os.Build
import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.v2ray.ang.AppConfig
import com.v2ray.ang.AppConfig.VPN
import com.v2ray.ang.R
import com.v2ray.ang.handler.AppLocaleManager
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.MmkvManager.rememberMmkvString
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.root.RootManager
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.ui.mobile.compose.AppTopBar
import com.v2ray.ang.ui.mobile.compose.CollapsiblePreferenceGroupHeader
import com.v2ray.ang.ui.mobile.compose.NavigationBarsSpacer
import com.v2ray.ang.ui.mobile.compose.NovaTheme
import com.v2ray.ang.ui.mobile.compose.SettingsCardDivider
import com.v2ray.ang.ui.mobile.compose.SettingsEditItem
import com.v2ray.ang.ui.mobile.compose.SettingsListItem
import com.v2ray.ang.ui.mobile.compose.SettingsMenuItem
import com.v2ray.ang.ui.mobile.compose.SettingsSectionCard
import com.v2ray.ang.ui.mobile.compose.SettingsSwitchItem
import com.v2ray.ang.ui.mobile.compose.ThemeManager
import com.v2ray.ang.ui.mobile.compose.novaSettingsChipColors
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.util.LogUtil
import com.v2ray.ang.util.Utils
import com.v2ray.ang.vm.SettingsViewModel
import kotlinx.coroutines.launch

class SettingsActivity : BaseComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                viewModel.refreshSystemVpnSettingsAvailability()
            }
        }
    }

    @Composable
    override fun ScreenContent() {
        SettingsScreen(
            viewModel = viewModel,
            onBackClick = { finish() },
            onModeHelpClicked = { viewModel.openModeHelp(this) },
            onSystemVpnSettingsClicked = { viewModel.openSystemVpnSettings(this) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onModeHelpClicked: () -> Unit,
    onSystemVpnSettingsClicked: () -> Unit,
    showTopBar: Boolean = true,
    includeNavigationBarsSpacer: Boolean = true,
    topSection: (@Composable () -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val systemVpnSettingsAvailable by viewModel.systemVpnSettingsAvailable.collectAsStateWithLifecycle()
    val aetherListenPort by viewModel.aetherListenPort.collectAsStateWithLifecycle()
    var uiSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_UI_EXPANDED, true)
    var vpnSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_VPN_EXPANDED, true)
    var coreSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_CORE_EXPANDED, true)
    var muxSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_MUX_EXPANDED, false)
    var observatorySettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_OBSERVATORY_EXPANDED, false)
    var advancedSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_ADVANCED_EXPANDED, true)
    var modeSettingsExpanded by rememberPersistedSectionExpanded(AppConfig.PREF_SETTINGS_SECTION_MODE_EXPANDED, true)

    var localDns by rememberMmkvBool(AppConfig.PREF_LOCAL_DNS_ENABLED, true)
    var fakeDns by rememberMmkvBool(AppConfig.PREF_FAKE_DNS_ENABLED, true)
    var appendHttpProxy by rememberMmkvBool(AppConfig.PREF_APPEND_HTTP_PROXY, false)
    var vpnDns by rememberMmkvString(AppConfig.PREF_VPN_DNS, "")
    var vpnBypassLan by rememberMmkvString(AppConfig.PREF_VPN_BYPASS_LAN, AppConfig.DEFAULT_VPN_BYPASS_LAN)
    var vpnInterfaceAddress by rememberMmkvString(AppConfig.PREF_VPN_INTERFACE_ADDRESS_CONFIG_INDEX, "0")
    var vpnMtu by rememberMmkvString(AppConfig.PREF_VPN_MTU, "")

    var mux by rememberMmkvBool(AppConfig.PREF_MUX_ENABLED, false)
    var muxConcurrency by rememberMmkvString(AppConfig.PREF_MUX_CONCURRENCY, "8")
    var muxXudpConcurrency by rememberMmkvString(AppConfig.PREF_MUX_XUDP_CONCURRENCY, AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY)
    var muxXudpQuic by rememberMmkvString(AppConfig.PREF_MUX_XUDP_QUIC, "reject")

    var hysteriaPortHoppingInterval by rememberMmkvString(AppConfig.PREF_HYSTERIA_PORT_HOPPING_INTERVAL, "30")
    var observatoryLeastPingInterval by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_PING_INTERVAL, AppConfig.OBSERVATORY_LEAST_PING_INTERVAL)
    var observatoryLeastLoadInterval by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_INTERVAL, AppConfig.OBSERVATORY_LEAST_LOAD_INTERVAL)
    var observatoryLeastLoadMethod by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_METHOD, AppConfig.OBSERVATORY_LEAST_LOAD_METHOD)
    var observatoryLeastLoadSampling by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_SAMPLING, AppConfig.OBSERVATORY_LEAST_LOAD_SAMPLING)
    var observatoryLeastLoadTimeout by rememberMmkvString(AppConfig.PREF_OBSERVATORY_LEAST_LOAD_TIMEOUT, AppConfig.OBSERVATORY_LEAST_LOAD_TIMEOUT)

    var mode by rememberMmkvString(AppConfig.PREF_MODE, VPN)
    var enableRootMode by rememberMmkvBool(AppConfig.PREF_ROOT_MODE_ENABLE, false)
    var lanSharing by rememberMmkvBool(AppConfig.PREF_ROOT_LAN_SHARING, false)

    var hevTunLogLevel by rememberMmkvString(AppConfig.PREF_HEV_TUNNEL_LOGLEVEL, AppConfig.DEFAULT_HEV_TUNNEL_LOGLEVEL)
    var hevTunRwTimeout by rememberMmkvString(AppConfig.PREF_HEV_TUNNEL_RW_TIMEOUT, "")
    var useHevTun by rememberMmkvBool(AppConfig.PREF_USE_HEV_TUNNEL, false)

    var enableLocalProxy by rememberMmkvBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true)
    var socksPort by rememberMmkvString(AppConfig.PREF_SOCKS_PORT, "")
    var dynamicSocksPort by rememberMmkvBool(AppConfig.PREF_DYNAMIC_SOCKS_PORT, false)
    var socksUsername by rememberMmkvString(AppConfig.PREF_SOCKS_USERNAME, "")
    var socksPassword by rememberMmkvString(AppConfig.PREF_SOCKS_PASSWORD, "")
    var socksEnableUdp by rememberMmkvBool(AppConfig.PREF_SOCKS_ENABLE_UDP, AppConfig.DEFAULT_SOCKS_ENABLE_UDP)
    var proxySharing by rememberMmkvBool(AppConfig.PREF_PROXY_SHARING, false)

    var speedEnabled by rememberMmkvBool(AppConfig.PREF_SPEED_ENABLED, false)
    var confirmRemove by rememberMmkvBool(AppConfig.PREF_CONFIRM_REMOVE, false)
    var doubleColumnDisplay by rememberMmkvBool(AppConfig.PREF_DOUBLE_COLUMN_DISPLAY, false)
    var groupAllDisplay by rememberMmkvBool(AppConfig.PREF_GROUP_ALL_DISPLAY, false)
    var language by remember {
        mutableStateOf(
            MmkvManager.decodeSettingsString(AppConfig.PREF_LANGUAGE, "auto") ?: "auto"
        )
    }
    var uiModeNight by rememberMmkvString(AppConfig.PREF_UI_MODE_NIGHT, "0")
    var dynamicColor by rememberMmkvBool(AppConfig.PREF_DYNAMIC_COLOR, true)

    var ipv6Enabled by rememberMmkvBool(AppConfig.PREF_IPV6_ENABLED, AppConfig.DEFAULT_IPV6_ENABLED)
    var preferIpv6 by rememberMmkvBool(AppConfig.PREF_PREFER_IPV6, false)
    var sniffingEnabled by rememberMmkvBool(AppConfig.PREF_SNIFFING_ENABLED, true)
    var routeOnlyEnabled by rememberMmkvBool(AppConfig.PREF_ROUTE_ONLY_ENABLED, false)
    var remoteDns by rememberMmkvString(AppConfig.PREF_REMOTE_DNS, "")
    var domesticDns by rememberMmkvString(AppConfig.PREF_DOMESTIC_DNS, "")
    var dnsParallelQuery by rememberMmkvBool(AppConfig.PREF_DNS_PARALLEL_QUERY, false)
    var dnsServeStale by rememberMmkvBool(AppConfig.PREF_DNS_SERVE_STALE, false)
    var validateRegion by rememberMmkvBool(AppConfig.PREF_DNS_VALIDATE_REGION, false)
    var dnsHosts by rememberMmkvString(AppConfig.PREF_DNS_HOSTS, "")
    var coreLogLevel by rememberMmkvString(AppConfig.PREF_LOGLEVEL, "warning")
    var outboundResolveMethod by rememberMmkvString(AppConfig.PREF_OUTBOUND_DOMAIN_RESOLVE_METHOD, AppConfig.DEFAULT_OUTBOUND_DOMAIN_RESOLVE_METHOD)

    var isBooted by rememberMmkvBool(AppConfig.PREF_IS_BOOTED, false)
    var delayTestUrl by rememberMmkvString(AppConfig.PREF_DELAY_TEST_URL, "")
    var realPingConcurrency by rememberMmkvString(AppConfig.PREF_REAL_PING_CONCURRENCY, "16")
    var ipApiUrl by rememberMmkvString(AppConfig.PREF_IP_API_URL, "")

    val isVpn = mode == VPN
    val hevTunEnabled = isVpn && useHevTun
    // the core also keeps the local proxy for the root mode and its LAN sharing, which reach it through HEV
    val localProxyForced = hevTunEnabled || enableRootMode || lanSharing
    val effectiveLocalProxy = enableLocalProxy || localProxyForced
    val muxXudpConcurrencyInt = muxXudpConcurrency.toIntOrNull() ?: AppConfig.DEFAULT_MUX_XUDP_CONCURRENCY.toInt()

    val dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    LaunchedEffect(dynamicColorSupported) {
        if (!dynamicColorSupported && dynamicColor) {
            dynamicColor = false
            ThemeManager.setDynamicColorEnabled(false)
        }
    }

    val languageEntries = stringArrayResource(R.array.language_select).toList()
    val languageValues = stringArrayResource(R.array.language_select_value).toList()
    val uiModeNightEntries = stringArrayResource(R.array.ui_mode_night).toList()
    val uiModeNightValues = stringArrayResource(R.array.ui_mode_night_value).toList()
    val bypassLanEntries = stringArrayResource(R.array.vpn_bypass_lan).toList()
    val bypassLanValues = stringArrayResource(R.array.vpn_bypass_lan_value).toList()
    val interfaceAddrEntries = stringArrayResource(R.array.vpn_interface_address).toList()
    val interfaceAddrValues = stringArrayResource(R.array.vpn_interface_address_value).toList()
    val hevLogEntries = stringArrayResource(R.array.hev_tunnel_loglevel).toList()
    val hevLogValues = stringArrayResource(R.array.hev_tunnel_loglevel).toList()
    val coreLogLevelEntries = stringArrayResource(R.array.core_loglevel).toList()
    val coreLogLevelValues = stringArrayResource(R.array.core_loglevel).toList()
    val outboundResolveEntries = stringArrayResource(R.array.outbound_domain_resolve_method).toList()
    val outboundResolveValues = stringArrayResource(R.array.outbound_domain_resolve_method_value).toList()
    val xudpQuicEntries = stringArrayResource(R.array.mux_xudp_quic_entries).toList()
    val xudpQuicValues = stringArrayResource(R.array.mux_xudp_quic_value).toList()
    val observatoryLeastLoadMethodEntries = stringArrayResource(R.array.observatory_least_load_method).toList()
    val observatoryLeastLoadMethodValues = stringArrayResource(R.array.observatory_least_load_method).toList()
    val modeEntries = stringArrayResource(R.array.mode_entries).toList()
    val modeValues = stringArrayResource(R.array.mode_value).toList()

    Scaffold(
        containerColor = NovaTheme.colors.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (showTopBar) {
                AppTopBar(
                    title = stringResource(R.string.title_settings),
                    onBackClick = onBackClick,
                    isLoading = isLoading
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScrollbar(scrollState)
                .verticalScroll(scrollState)
        ) {
            topSection?.invoke()
            val isDark = NovaTheme.colors.isDark
            val uiHeaderChip = novaSettingsChipColors(2, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_ui_settings),
                expanded = uiSettingsExpanded,
                onExpandedChange = { uiSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_settings_24dp),
                iconTint = uiHeaderChip.iconTint,
                iconChipColor = uiHeaderChip.chipBackground,
            )
            if (uiSettingsExpanded) {
                SettingsSectionCard {
                    SettingsListItem(
                        icon = painterResource(R.drawable.ic_globe_24dp),
                        title = stringResource(R.string.title_language),
                        entries = languageEntries,
                        values = languageValues,
                        selectedValue = language,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onSelected = {
                            language = it
                            AppLocaleManager.setApplicationLanguage(it)
                        }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        icon = painterResource(R.drawable.ic_shield_24dp),
                        title = stringResource(R.string.title_pref_ui_mode_night),
                        entries = uiModeNightEntries,
                        values = uiModeNightValues,
                        selectedValue = uiModeNight,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onSelected = {
                            uiModeNight = it
                            ThemeManager.setThemeMode(it)
                        }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        icon = painterResource(R.drawable.ic_swap_24dp),
                        title = stringResource(R.string.title_pref_speed_enabled),
                        summary = stringResource(R.string.summary_pref_speed_enabled),
                        checked = speedEnabled,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onCheckedChange = { speedEnabled = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        icon = painterResource(R.drawable.ic_delete_24dp),
                        title = stringResource(R.string.title_pref_confirm_remove),
                        summary = stringResource(R.string.summary_pref_confirm_remove),
                        checked = confirmRemove,
                        chipColors = novaSettingsChipColors(6, isDark),
                        onCheckedChange = { confirmRemove = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        icon = painterResource(R.drawable.ic_layers_24dp),
                        title = stringResource(R.string.title_pref_double_column_display),
                        summary = stringResource(R.string.summary_pref_double_column_display),
                        checked = doubleColumnDisplay,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onCheckedChange = {
                            doubleColumnDisplay = it
                            SettingsChangeManager.makeSetupGroupTab()
                        }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        icon = painterResource(R.drawable.ic_select_all_24dp),
                        title = stringResource(R.string.title_pref_group_all_display),
                        summary = stringResource(R.string.summary_pref_group_all_display),
                        checked = groupAllDisplay,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onCheckedChange = {
                            groupAllDisplay = it
                            SettingsChangeManager.makeSetupGroupTab()
                        }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        icon = painterResource(R.drawable.ic_flash_on_24dp),
                        title = stringResource(R.string.title_pref_dynamic_color),
                        summary = stringResource(R.string.summary_pref_dynamic_color),
                        checked = dynamicColor,
                        enabled = dynamicColorSupported,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = {
                            dynamicColor = it
                            ThemeManager.setDynamicColorEnabled(it)
                        }
                    )
                }
            }

            val vpnHeaderChip = novaSettingsChipColors(0, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_vpn_settings),
                expanded = vpnSettingsExpanded,
                onExpandedChange = { vpnSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_shield_24dp),
                iconTint = vpnHeaderChip.iconTint,
                iconChipColor = vpnHeaderChip.chipBackground,
            )
            if (vpnSettingsExpanded) {
                SettingsSectionCard {
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_ipv6_enabled),
                        summary = stringResource(R.string.summary_pref_ipv6_enabled),
                        checked = ipv6Enabled,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onCheckedChange = { ipv6Enabled = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_prefer_ipv6),
                        summary = stringResource(R.string.summary_pref_prefer_ipv6),
                        checked = preferIpv6,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onCheckedChange = { preferIpv6 = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_local_dns_enabled),
                        summary = stringResource(R.string.summary_pref_local_dns_enabled),
                        checked = localDns,
                        enabled = isVpn,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = { localDns = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_fake_dns_enabled),
                        summary = stringResource(R.string.summary_pref_fake_dns_enabled),
                        checked = fakeDns,
                        enabled = isVpn && localDns,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onCheckedChange = { fakeDns = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_vpn_dns),
                        value = vpnDns,
                        enabled = isVpn && !localDns,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onValueChanged = { vpnDns = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_append_http_proxy),
                        summary = stringResource(R.string.summary_pref_append_http_proxy),
                        checked = appendHttpProxy,
                        enabled = effectiveLocalProxy,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onCheckedChange = { appendHttpProxy = it }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_pref_vpn_bypass_lan),
                        entries = bypassLanEntries,
                        values = bypassLanValues,
                        selectedValue = vpnBypassLan,
                        enabled = isVpn,
                        chipColors = novaSettingsChipColors(6, isDark),
                        onSelected = { vpnBypassLan = it }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_pref_vpn_interface_address),
                        entries = interfaceAddrEntries,
                        values = interfaceAddrValues,
                        selectedValue = vpnInterfaceAddress,
                        enabled = isVpn,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onSelected = { vpnInterfaceAddress = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_vpn_mtu),
                        value = vpnMtu,
                        enabled = isVpn,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onValueChanged = { vpnMtu = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_use_hev_tunnel),
                        summary = stringResource(R.string.summary_pref_use_hev_tunnel),
                        checked = useHevTun,
                        enabled = isVpn,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = {
                            useHevTun = it
                            if (it && !enableLocalProxy) {
                                enableLocalProxy = true
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_pref_hev_tunnel_loglevel),
                        entries = hevLogEntries,
                        values = hevLogValues,
                        selectedValue = hevTunLogLevel,
                        enabled = hevTunEnabled,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onSelected = { hevTunLogLevel = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_hev_tunnel_rw_timeout),
                        value = hevTunRwTimeout,
                        enabled = hevTunEnabled,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onValueChanged = { hevTunRwTimeout = it }
                    )
                }
            }

            val coreHeaderChip = novaSettingsChipColors(4, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_core_settings),
                expanded = coreSettingsExpanded,
                onExpandedChange = { coreSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_layers_24dp),
                iconTint = coreHeaderChip.iconTint,
                iconChipColor = coreHeaderChip.chipBackground,
            )
            if (coreSettingsExpanded) {
                SettingsSectionCard {
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_sniffing_enabled),
                        summary = stringResource(R.string.summary_pref_sniffing_enabled),
                        checked = sniffingEnabled,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onCheckedChange = { sniffingEnabled = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_route_only_enabled),
                        summary = stringResource(R.string.summary_pref_route_only_enabled),
                        checked = routeOnlyEnabled,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = { routeOnlyEnabled = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_enable_local_proxy),
                        summary = stringResource(R.string.summary_pref_enable_local_proxy),
                        checked = enableLocalProxy,
                        enabled = !localProxyForced,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onCheckedChange = {
                            if (!localProxyForced) {
                                enableLocalProxy = it
                                if (!it && appendHttpProxy) {
                                    appendHttpProxy = false
                                }
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_proxy_sharing_enabled),
                        summary = stringResource(R.string.summary_pref_proxy_sharing_enabled),
                        checked = proxySharing,
                        enabled = effectiveLocalProxy,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onCheckedChange = { proxySharing = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_dynamic_socks_port),
                        summary = stringResource(R.string.summary_pref_dynamic_socks_port),
                        checked = dynamicSocksPort,
                        enabled = effectiveLocalProxy,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onCheckedChange = { dynamicSocksPort = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_socks_port),
                        value = socksPort,
                        enabled = effectiveLocalProxy && !dynamicSocksPort,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onValueChanged = { socksPort = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_socks_username),
                        value = socksUsername,
                        enabled = effectiveLocalProxy,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onValueChanged = { socksUsername = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_socks_password),
                        value = socksPassword,
                        enabled = effectiveLocalProxy,
                        isPassword = true,
                        chipColors = novaSettingsChipColors(6, isDark),
                        onValueChanged = { socksPassword = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_socks_enable_udp),
                        summary = stringResource(R.string.summary_pref_socks_enable_udp),
                        checked = socksEnableUdp,
                        enabled = effectiveLocalProxy,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onCheckedChange = { socksEnableUdp = it }
                    )
                    SettingsCardDivider()
                    // PattNG: the port every Aether core listens on, the three after it taken as well; it is there with or without the local proxy.
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_aether_listen_port),
                        value = aetherListenPort,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onValueChanged = viewModel::setAetherListenPort
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_remote_dns),
                        value = remoteDns,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onValueChanged = { remoteDns = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_domestic_dns),
                        value = domesticDns,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onValueChanged = { domesticDns = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_dns_parallel_query),
                        summary = stringResource(R.string.summary_dns_parallel_query),
                        checked = dnsParallelQuery,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onCheckedChange = { dnsParallelQuery = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_dns_serve_stale),
                        summary = stringResource(R.string.summary_dns_serve_stale),
                        checked = dnsServeStale,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = { dnsServeStale = it }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_dns_validate_region),
                        summary = stringResource(R.string.summary_pref_dns_validate_region),
                        checked = validateRegion,
                        chipColors = novaSettingsChipColors(6, isDark),
                        onCheckedChange = { validateRegion = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_dns_hosts),
                        value = dnsHosts,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onValueChanged = { dnsHosts = it }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_core_loglevel),
                        entries = coreLogLevelEntries,
                        values = coreLogLevelValues,
                        selectedValue = coreLogLevel,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onSelected = { coreLogLevel = it }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_outbound_domain_resolve_method),
                        entries = outboundResolveEntries,
                        values = outboundResolveValues,
                        selectedValue = outboundResolveMethod,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onSelected = { outboundResolveMethod = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_hysteria_port_hopping_interval),
                        value = hysteriaPortHoppingInterval,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onValueChanged = { hysteriaPortHoppingInterval = it }
                    )
                }
            }

            val muxHeaderChip = novaSettingsChipColors(3, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_mux_settings),
                expanded = muxSettingsExpanded,
                onExpandedChange = { muxSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_swap_24dp),
                iconTint = muxHeaderChip.iconTint,
                iconChipColor = muxHeaderChip.chipBackground,
            )
            if (muxSettingsExpanded) {
                SettingsSectionCard {
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_mux_enabled),
                        summary = stringResource(R.string.summary_pref_mux_enabled),
                        checked = mux,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onCheckedChange = { mux = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_mux_concurrency),
                        value = muxConcurrency,
                        enabled = mux,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onValueChanged = { muxConcurrency = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_mux_xudp_concurrency),
                        value = muxXudpConcurrency,
                        enabled = mux,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onValueChanged = { muxXudpConcurrency = it }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_pref_mux_xudp_quic),
                        entries = xudpQuicEntries,
                        values = xudpQuicValues,
                        selectedValue = muxXudpQuic,
                        enabled = mux && muxXudpConcurrencyInt >= 0,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onSelected = { muxXudpQuic = it }
                    )
                }
            }

            val observatoryHeaderChip = novaSettingsChipColors(1, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_observatory_settings),
                expanded = observatorySettingsExpanded,
                onExpandedChange = { observatorySettingsExpanded = it },
                icon = painterResource(R.drawable.ic_globe_24dp),
                iconTint = observatoryHeaderChip.iconTint,
                iconChipColor = observatoryHeaderChip.chipBackground,
            )
            if (observatorySettingsExpanded) {
                SettingsSectionCard {
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_observatory_least_ping_interval),
                        value = observatoryLeastPingInterval,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onValueChanged = {
                            viewModel.validateObservatoryDuration(it)?.let { value ->
                                observatoryLeastPingInterval = value
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_observatory_least_load_interval),
                        value = observatoryLeastLoadInterval,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onValueChanged = {
                            viewModel.validateObservatoryDuration(it)?.let { value ->
                                observatoryLeastLoadInterval = value
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsListItem(
                        title = stringResource(R.string.title_pref_observatory_least_load_method),
                        entries = observatoryLeastLoadMethodEntries,
                        values = observatoryLeastLoadMethodValues,
                        selectedValue = observatoryLeastLoadMethod,
                        chipColors = novaSettingsChipColors(0, isDark),
                        onSelected = { observatoryLeastLoadMethod = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_observatory_least_load_sampling),
                        value = observatoryLeastLoadSampling,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(2, isDark),
                        onValueChanged = {
                            viewModel.validateObservatorySampling(it)?.let { value ->
                                observatoryLeastLoadSampling = value
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_observatory_least_load_timeout),
                        value = observatoryLeastLoadTimeout,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onValueChanged = {
                            viewModel.validateObservatoryDuration(it)?.let { value ->
                                observatoryLeastLoadTimeout = value
                            }
                        }
                    )
                }
            }

            val advancedHeaderChip = novaSettingsChipColors(5, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_advanced),
                expanded = advancedSettingsExpanded,
                onExpandedChange = { advancedSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_flash_on_24dp),
                iconTint = advancedHeaderChip.iconTint,
                iconChipColor = advancedHeaderChip.chipBackground,
            )
            if (advancedSettingsExpanded) {
                SettingsSectionCard {
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_pref_is_booted),
                        summary = stringResource(R.string.summary_pref_is_booted),
                        checked = isBooted,
                        chipColors = novaSettingsChipColors(5, isDark),
                        onCheckedChange = { isBooted = it }
                    )
                    if (systemVpnSettingsAvailable) {
                        SettingsCardDivider()
                        SettingsMenuItem(
                            title = stringResource(R.string.title_system_vpn_settings),
                            subtitle = stringResource(R.string.summary_system_vpn_settings),
                            chipColors = novaSettingsChipColors(0, isDark),
                            onClick = onSystemVpnSettingsClicked
                        )
                    }
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_delay_test_url),
                        value = delayTestUrl,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onValueChanged = { delayTestUrl = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_real_ping_concurrency),
                        value = realPingConcurrency,
                        keyboardNumber = true,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onValueChanged = { realPingConcurrency = it }
                    )
                    SettingsCardDivider()
                    SettingsEditItem(
                        title = stringResource(R.string.title_pref_ip_api_url),
                        value = ipApiUrl,
                        chipColors = novaSettingsChipColors(4, isDark),
                        onValueChanged = { ipApiUrl = it }
                    )
                }
            }

            val modeHeaderChip = novaSettingsChipColors(6, isDark)
            CollapsiblePreferenceGroupHeader(
                title = stringResource(R.string.title_mode_settings),
                expanded = modeSettingsExpanded,
                onExpandedChange = { modeSettingsExpanded = it },
                icon = painterResource(R.drawable.ic_routing_24dp),
                iconTint = modeHeaderChip.iconTint,
                iconChipColor = modeHeaderChip.chipBackground,
            )
            if (modeSettingsExpanded) {
                SettingsSectionCard {
                    SettingsListItem(
                        title = stringResource(R.string.title_mode),
                        entries = modeEntries,
                        values = modeValues,
                        selectedValue = mode,
                        chipColors = novaSettingsChipColors(6, isDark),
                        onSelected = { mode = it }
                    )
                    SettingsCardDivider()
                    SettingsMenuItem(
                        title = stringResource(R.string.title_mode_help),
                        chipColors = novaSettingsChipColors(0, isDark),
                        onClick = onModeHelpClicked
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_root_mode_enabled),
                        summary = stringResource(R.string.summary_root_mode_enabled),
                        checked = enableRootMode,
                        chipColors = novaSettingsChipColors(3, isDark),
                        onCheckedChange = { newValue ->
                            if (newValue && !RootManager.cachedRoot()) {
                                viewModel.checkAndRequestRoot {
                                    enableRootMode = true
                                }
                            } else {
                                enableRootMode = newValue
                            }
                        }
                    )
                    SettingsCardDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.title_root_lan_sharing),
                        summary = stringResource(R.string.summary_root_lan_sharing),
                        checked = lanSharing,
                        chipColors = novaSettingsChipColors(1, isDark),
                        onCheckedChange = { newValue ->
                            if (newValue && !RootManager.cachedRoot()) {
                                viewModel.checkAndRequestRoot {
                                    lanSharing = true
                                }
                            } else {
                                lanSharing = newValue
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            if (includeNavigationBarsSpacer) {
                NavigationBarsSpacer()
            }
        }
    }
}

@Composable
internal fun rememberPersistedSectionExpanded(
    key: String,
    defaultExpanded: Boolean,
): MutableState<Boolean> {
    val state = remember(key) {
        mutableStateOf(MmkvManager.decodeSettingsBool(key, defaultExpanded))
    }
    return remember(state, key) {
        object : MutableState<Boolean> {
            override var value: Boolean
                get() = state.value
                set(value) {
                    if (state.value != value) {
                        state.value = value
                        MmkvManager.encodeSettings(key, value)
                    }
                }

            override fun component1(): Boolean = value
            override fun component2(): (Boolean) -> Unit = { value = it }
        }
    }
}
