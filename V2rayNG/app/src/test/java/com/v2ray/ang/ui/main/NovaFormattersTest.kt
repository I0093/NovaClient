package com.v2ray.ang.ui.main

import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.dto.TrafficStatsSnapshot
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.handler.UpdateCheckerManager
import com.v2ray.ang.ui.mobile.compose.containsPersianOrArabic
import com.v2ray.ang.ui.mobile.compose.formatOptionDisplayLabel
import com.v2ray.ang.ui.mobile.compose.isNumericOrIpText
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.vm.formatCoreVersionForDisplay
import com.v2ray.ang.ui.mobile.main.component.ConnectVisualState
import com.v2ray.ang.ui.mobile.main.component.CoreKind
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.MainMoreMenuAction
import com.v2ray.ang.ui.mobile.main.component.NovaMainTab
import com.v2ray.ang.ui.mobile.main.component.PingTier
import com.v2ray.ang.ui.mobile.main.component.countryCodeToFlagEmoji
import com.v2ray.ang.ui.mobile.main.component.extractProfileSpecs
import com.v2ray.ang.ui.mobile.main.component.extractReliableFlagEmoji
import com.v2ray.ang.ui.mobile.main.component.formatDurationLatin
import com.v2ray.ang.ui.mobile.main.component.formatSpeedLatin
import com.v2ray.ang.ui.mobile.main.component.formatTrafficLatin
import com.v2ray.ang.ui.mobile.main.component.resolveConnectVisualState
import com.v2ray.ang.ui.mobile.main.component.resolvePingTier
import com.v2ray.ang.ui.mobile.main.component.toLatinDigits
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

class NovaFormattersTest {

    @Test
    fun resolveConnectVisualStateTracksAllFourDaemonStates() {
        assertEquals(
            ConnectVisualState.DISCONNECTED,
            resolveConnectVisualState(isRunning = false, status = MainStatus.Disconnected),
        )
        assertEquals(
            ConnectVisualState.CONNECTING,
            resolveConnectVisualState(isRunning = false, status = MainStatus.Connecting("")),
        )
        assertEquals(
            ConnectVisualState.CONNECTING,
            resolveConnectVisualState(isRunning = true, status = MainStatus.Connecting("Warming up")),
        )
        assertEquals(
            ConnectVisualState.CONNECTED,
            resolveConnectVisualState(isRunning = true, status = MainStatus.Connected),
        )
        assertEquals(
            ConnectVisualState.DISCONNECTING,
            resolveConnectVisualState(isRunning = true, status = MainStatus.Disconnecting),
        )
    }

    @Test
    fun formattingAlwaysUsesLatinDigitsEvenUnderPersianLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))
            assertEquals("00:00:00", formatDurationLatin(0L))
            assertEquals("01:02:03", formatDurationLatin(((1 * 3600) + (2 * 60) + 3) * 1000L))
            assertEquals("0 B", formatTrafficLatin(0L))
            assertEquals("0 B/s", formatSpeedLatin(0L))
            val speed = formatSpeedLatin(25_800_000L)
            assertTrue(speed.all { it.code < 128 }, "Expected ASCII Latin digits in '$speed'")
            assertEquals("185.243.115.92", toLatinDigits("۱۸۵.۲۴۳.۱۱۵.۹۲"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun flagExtractionOnlyUsesExplicitCountryCodesOrFlagEmojis() {
        assertEquals("🇩🇪", countryCodeToFlagEmoji("de"))
        assertEquals("🇺🇸", countryCodeToFlagEmoji("US"))
        assertNull(countryCodeToFlagEmoji("Germany"))
        assertNull(countryCodeToFlagEmoji(""))

        assertEquals("🇳🇱", extractReliableFlagEmoji("🇳🇱 Amsterdam VLESS"))
        assertNull(extractReliableFlagEmoji("Germany Frankfurt Server"))
    }

    @Test
    fun profileSpecsReadsRealProtocolTransportSecurityAndCore() {
        val vless = ProfileItem.create(EConfigType.VLESS).apply {
            network = "tcp"
            security = "reality"
        }
        val vlessSpecs = extractProfileSpecs(vless)
        assertEquals("VLESS", vlessSpecs.protocol)
        assertEquals("TCP", vlessSpecs.transport)
        assertEquals("Reality", vlessSpecs.security)
        assertEquals(CoreKind.XRAY, vlessSpecs.core)

        val aether = ProfileItem.create(EConfigType.AETHER).apply {
            aetherEch = true
        }
        val aetherSpecs = extractProfileSpecs(aether)
        assertEquals("Aether", aetherSpecs.protocol)
        assertEquals("UDP", aetherSpecs.transport)
        assertEquals("ECH", aetherSpecs.security)
        assertEquals(CoreKind.AETHER, aetherSpecs.core)

        val nullSpecs = extractProfileSpecs(null)
        assertEquals("—", nullSpecs.protocol)
        assertEquals("—", nullSpecs.transport)
        assertEquals("—", nullSpecs.security)
        assertNull(nullSpecs.core)
    }

    @Test
    fun profileSpecsCoversEverySupportedConfigType() {
        val vmess = ProfileItem.create(EConfigType.VMESS).apply {
            network = "ws"
            security = "tls"
        }
        assertEquals("VMess" to "WS", extractProfileSpecs(vmess).let { it.protocol to it.transport })
        assertEquals("TLS", extractProfileSpecs(vmess).security)

        val trojan = ProfileItem.create(EConfigType.TROJAN).apply {
            network = "grpc"
            security = "tls"
        }
        assertEquals("Trojan" to "gRPC", extractProfileSpecs(trojan).let { it.protocol to it.transport })

        val ss = ProfileItem.create(EConfigType.SHADOWSOCKS)
        assertEquals("SS" to "TCP", extractProfileSpecs(ss).let { it.protocol to it.transport })
        assertEquals("None", extractProfileSpecs(ss).security)

        val socks = ProfileItem.create(EConfigType.SOCKS)
        assertEquals("SOCKS" to "TCP", extractProfileSpecs(socks).let { it.protocol to it.transport })

        val http = ProfileItem.create(EConfigType.HTTP)
        assertEquals("HTTP" to "TCP", extractProfileSpecs(http).let { it.protocol to it.transport })

        val wireguard = ProfileItem.create(EConfigType.WIREGUARD)
        extractProfileSpecs(wireguard).let {
            assertEquals("WireGuard", it.protocol)
            assertEquals("UDP", it.transport)
            assertEquals("Noise", it.security)
            assertEquals(CoreKind.XRAY, it.core)
        }

        val hysteria2 = ProfileItem.create(EConfigType.HYSTERIA2)
        extractProfileSpecs(hysteria2).let {
            assertEquals("Hysteria2", it.protocol)
            assertEquals("QUIC", it.transport)
            assertEquals("TLS", it.security)
        }

        val hysteria = ProfileItem.create(EConfigType.HYSTERIA)
        assertEquals("Hysteria" to "QUIC", extractProfileSpecs(hysteria).let { it.protocol to it.transport })

        val masque = ProfileItem.create(EConfigType.MASQUE).apply { alpn = "h3" }
        extractProfileSpecs(masque).let {
            assertEquals("MASQUE", it.protocol)
            assertEquals("H3", it.transport)
            assertEquals("TLS", it.security)
        }

        val aetherTcp = ProfileItem.create(EConfigType.AETHER).apply {
            aetherTransport = "tcp"
            aetherEch = false
        }
        extractProfileSpecs(aetherTcp).let {
            assertEquals("Aether", it.protocol)
            assertEquals("TCP", it.transport)
            assertEquals("TLS", it.security)
            assertEquals(CoreKind.AETHER, it.core)
        }

        val chain = ProfileItem.create(EConfigType.PROXYCHAIN)
        extractProfileSpecs(chain).let {
            assertEquals("Chain", it.protocol)
            assertEquals("—", it.transport)
            assertEquals("—", it.security)
            assertEquals(CoreKind.XRAY, it.core)
        }

        val policy = ProfileItem.create(EConfigType.POLICYGROUP)
        assertEquals("Policy", extractProfileSpecs(policy).protocol)

        val custom = ProfileItem.create(EConfigType.CUSTOM)
        assertEquals("Custom", extractProfileSpecs(custom).protocol)
    }

    @Test
    fun novaClientDestinationsAndNavigationContractAreEnforced() {
        assertEquals("https://github.com/I0093/NovaClient", AppConfig.APP_URL)
        assertEquals("https://api.github.com/repos/I0093/NovaClient/releases", AppConfig.APP_API_URL)
        assertEquals("https://github.com/I0093/NovaClient/issues", AppConfig.APP_ISSUES_URL)
        assertEquals("https://i0093.github.io/NovaClient/privacy.html", AppConfig.APP_PRIVACY_POLICY)
        assertEquals("https://github.com/CluvexStudio/aether", AppConfig.AETHER_URL)

        assertEquals(listOf(NovaMainTab.HOME, NovaMainTab.CONFIGS, NovaMainTab.SETTINGS), NovaMainTab.entries)
        assertFalse(MainDestination.entries.any { it.name.contains("Telegram", ignoreCase = true) })
        assertEquals(10, MainMoreMenuAction.entries.size)
    }

    @Test
    fun persianGlyphDetectionAndTrafficSnapshotDefaultsHold() {
        assertTrue(containsPersianOrArabic("تهران یک"))
        assertTrue(containsPersianOrArabic("Nova کلاینت"))
        assertFalse(containsPersianOrArabic("Frankfurt 01"))
        assertFalse(containsPersianOrArabic("185.243.115.92"))

        val defaultStats = TrafficStatsSnapshot()
        assertEquals(0L, defaultStats.connectedAtMillis)
        assertEquals(0L, defaultStats.totalDownloadBytes)
        assertEquals(0L, defaultStats.totalUploadBytes)
    }

    @Test
    fun versionDisplayStripsPatternihaPrefixAndPlayStoreUrisMatchPackageId() {
        assertEquals(
            "Xray 25.3.6 (Xray, Penetrates Everything.)",
            formatCoreVersionForDisplay("patterniha/Xray 25.3.6 (Xray, Penetrates Everything.)"),
        )
        assertFalse(formatCoreVersionForDisplay("Patterniha/Xray 1.0").contains("patterniha", ignoreCase = true))

        assertEquals(
            "market://details?id=com.example.nova",
            UpdateCheckerManager.playStoreMarketUri("com.example.nova"),
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.example.nova",
            UpdateCheckerManager.playStoreWebUri("com.example.nova"),
        )
    }

    @Test
    fun pingTierReflectsLatencyThresholds() {
        assertEquals(PingTier.NONE, resolvePingTier(pingMillis = null, isTesting = false))
        assertEquals(PingTier.NONE, resolvePingTier(pingMillis = 90L, isTesting = true))
        assertEquals(PingTier.GOOD, resolvePingTier(pingMillis = 0L, isTesting = false))
        assertEquals(PingTier.GOOD, resolvePingTier(pingMillis = 200L, isTesting = false))
        assertEquals(PingTier.FAIR, resolvePingTier(pingMillis = 201L, isTesting = false))
        assertEquals(PingTier.FAIR, resolvePingTier(pingMillis = 350L, isTesting = false))
        assertEquals(PingTier.POOR, resolvePingTier(pingMillis = 351L, isTesting = false))
        assertEquals(PingTier.POOR, resolvePingTier(pingMillis = -1L, isTesting = false))
    }

    @Test
    fun numericOrIpFieldDetectionMatchesPortsUnitsAndRanges() {
        assertTrue(isNumericOrIpText("2"))
        assertTrue(isNumericOrIpText("443"))
        assertTrue(isNumericOrIpText("3m"))
        assertTrue(isNumericOrIpText("5m"))
        assertTrue(isNumericOrIpText("30s"))
        assertTrue(isNumericOrIpText("100ms"))
        assertTrue(isNumericOrIpText("100 ms"))
        assertTrue(isNumericOrIpText("1h30m"))
        assertTrue(isNumericOrIpText("185.243.115.92"))
        assertTrue(isNumericOrIpText("10.10.14.x"))
        assertTrue(isNumericOrIpText("192.168.100.x"))
        assertTrue(isNumericOrIpText("1.1.1.1:2408"))
        assertTrue(isNumericOrIpText("2606:4700:4700::1111"))
        assertTrue(isNumericOrIpText("[2606:4700::1]:443"))
        assertTrue(isNumericOrIpText("10.0.0.1/24"))
        assertTrue(isNumericOrIpText("1000-2000"))

        assertFalse(isNumericOrIpText(""))
        assertFalse(isNumericOrIpText("   "))
        assertFalse(isNumericOrIpText("HEAD"))
        assertFalse(isNumericOrIpText("GET"))
        assertFalse(isNumericOrIpText("h2"))
        assertFalse(isNumericOrIpText("http/1.1"))
        assertFalse(isNumericOrIpText("X25519"))
        assertFalse(isNumericOrIpText("2022-blake3-aes-128-gcm"))
        assertFalse(isNumericOrIpText("Frankfurt 01"))
        assertFalse(isNumericOrIpText("example.com"))
        assertFalse(isNumericOrIpText("https://example.com/sub"))
        assertFalse(isNumericOrIpText("تهران ۱"))
    }

    @Test
    fun bottomNavTabsUseExpectedNovaIconsAndSizes() {
        assertEquals(R.drawable.ic_home_nova, NovaMainTab.HOME.iconRes)
        assertEquals(22.dp, NovaMainTab.HOME.iconSize)
        assertEquals(R.drawable.ic_configs_nova, NovaMainTab.CONFIGS.iconRes)
        assertEquals(22.dp, NovaMainTab.CONFIGS.iconSize)
        assertEquals(R.drawable.ic_settings_nova, NovaMainTab.SETTINGS.iconRes)
        assertEquals(22.dp, NovaMainTab.SETTINGS.iconSize)
    }

    @Test
    fun optionDisplayLabelCapitalizesHumanLabelsOnly() {
        assertEquals("Auto", formatOptionDisplayLabel("auto"))
        assertEquals("Warn", formatOptionDisplayLabel("warn"))
        assertEquals("Reject", formatOptionDisplayLabel("reject"))
        assertEquals("Bridgedb and public relays", formatOptionDisplayLabel("bridgedb and public relays"))
        assertEquals("10.10.14.x", formatOptionDisplayLabel("10.10.14.x"))
        assertEquals("cloudflare-ech.com", formatOptionDisplayLabel("cloudflare-ech.com"))
        assertEquals("udp://1.1.1.1", formatOptionDisplayLabel("udp://1.1.1.1"))
        assertEquals("http/1.1", formatOptionDisplayLabel("http/1.1"))
    }
}
