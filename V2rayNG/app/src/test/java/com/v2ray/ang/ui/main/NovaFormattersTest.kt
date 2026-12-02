package com.v2ray.ang.ui.main

import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.ConnectVisualState
import com.v2ray.ang.ui.mobile.main.component.CoreKind
import com.v2ray.ang.ui.mobile.main.component.countryCodeToFlagEmoji
import com.v2ray.ang.ui.mobile.main.component.extractProfileSpecs
import com.v2ray.ang.ui.mobile.main.component.extractReliableFlagEmoji
import com.v2ray.ang.ui.mobile.main.component.formatDurationLatin
import com.v2ray.ang.ui.mobile.main.component.formatSpeedLatin
import com.v2ray.ang.ui.mobile.main.component.formatTrafficLatin
import com.v2ray.ang.ui.mobile.main.component.resolveConnectVisualState
import com.v2ray.ang.ui.mobile.main.component.toLatinDigits
import org.junit.jupiter.api.Assertions.assertEquals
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
}
