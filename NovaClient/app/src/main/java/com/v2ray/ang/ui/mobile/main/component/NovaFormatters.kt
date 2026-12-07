package com.v2ray.ang.ui.mobile.main.component

import com.v2ray.ang.core.AetherCore
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.ui.mobile.main.MainStatus
import java.util.Locale

enum class ConnectVisualState {
    DISCONNECTED,
    NO_INTERNET,
    CONNECTING,
    CONNECTED_NO_INTERNET,
    CONNECTED,
    DISCONNECTING,
}

enum class CoreKind {
    XRAY,
    AETHER,
}

data class ProfileSpecsUi(
    val protocol: String,
    val transport: String,
    val security: String,
    val core: CoreKind?,
)

private const val UNAVAILABLE_DASH = "—"
private const val REGIONAL_INDICATOR_START = 0x1F1E6
private const val REGIONAL_INDICATOR_END = 0x1F1FF

/** Resolves the real service states for both the connect button and the status header. */
fun resolveConnectVisualState(
    isRunning: Boolean,
    status: MainStatus,
    hasInternet: Boolean = true,
): ConnectVisualState = when {
    status is MainStatus.Disconnecting -> ConnectVisualState.DISCONNECTING
    status is MainStatus.Connecting -> ConnectVisualState.CONNECTING
    isRunning && (status is MainStatus.ConnectedNoInternet || !hasInternet) ->
        ConnectVisualState.CONNECTED_NO_INTERNET
    isRunning -> ConnectVisualState.CONNECTED
    status is MainStatus.NoInternet -> ConnectVisualState.NO_INTERNET
    else -> ConnectVisualState.DISCONNECTED
}

/** Normalizes any Persian or Arabic-Indic digits to ASCII Latin digits. */
fun toLatinDigits(input: String): String {
    if (input.isEmpty()) return input
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - '\u06F0'.code)).toChar())
            in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - '\u0660'.code)).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatTrafficLatin(bytes: Long): String {
    val safeBytes = bytes.coerceAtLeast(0L)
    if (safeBytes < 1000L) return String.format(Locale.US, "%d B", safeBytes)
    val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    var value = safeBytes.toDouble()
    var unitIndex = 0
    while (value >= 1000.0 && unitIndex < units.size - 1) {
        value /= 1024.0
        unitIndex++
    }
    return when {
        value < 10.0 -> String.format(Locale.US, "%.2f %s", value, units[unitIndex])
        value < 100.0 -> String.format(Locale.US, "%.1f %s", value, units[unitIndex])
        else -> String.format(Locale.US, "%.0f %s", value, units[unitIndex])
    }
}

fun formatSpeedLatin(bytesPerSec: Long): String = "${formatTrafficLatin(bytesPerSec)}/s"

fun formatDurationLatin(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun countryCodeToFlagEmoji(countryCode: String?): String? {
    val code = countryCode?.trim()?.uppercase(Locale.US) ?: return null
    if (code.length != 2 || !code[0].isLetter() || !code[1].isLetter()) return null
    if (code[0] !in 'A'..'Z' || code[1] !in 'A'..'Z') return null
    val first = Character.toChars(REGIONAL_INDICATOR_START + (code[0] - 'A'))
    val second = Character.toChars(REGIONAL_INDICATOR_START + (code[1] - 'A'))
    return String(first) + String(second)
}

/**
 * Extracts a Unicode regional-indicator flag emoji only when one is explicitly present in the
 * source text (e.g., profile remarks or subscription title). Never infers or invents countries.
 */
fun extractReliableFlagEmoji(vararg candidates: String?): String? {
    for (candidate in candidates) {
        if (candidate.isNullOrEmpty()) continue
        var i = 0
        while (i < candidate.length) {
            val cp1 = candidate.codePointAt(i)
            val step1 = Character.charCount(cp1)
            if (cp1 in REGIONAL_INDICATOR_START..REGIONAL_INDICATOR_END && i + step1 < candidate.length) {
                val cp2 = candidate.codePointAt(i + step1)
                if (cp2 in REGIONAL_INDICATOR_START..REGIONAL_INDICATOR_END) {
                    val step2 = Character.charCount(cp2)
                    return candidate.substring(i, i + step1 + step2)
                }
            }
            i += step1
        }
    }
    return null
}

fun resolveCountryDisplayName(countryOrCode: String?, locale: Locale = Locale.getDefault()): String? {
    val trimmed = countryOrCode?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (trimmed.length == 2 && trimmed[0] in 'A'..'Z' || (trimmed.length == 2 && trimmed[0].isLetter() && trimmed[1].isLetter())) {
        val code = trimmed.uppercase(Locale.US)
        if (code[0] in 'A'..'Z' && code[1] in 'A'..'Z') {
            val display = Locale.Builder().setRegion(code).build().getDisplayCountry(locale)
            return display.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) } ?: code
        }
    }
    return trimmed
}

fun extractProfileSpecs(profile: ProfileItem?): ProfileSpecsUi {
    if (profile == null) {
        return ProfileSpecsUi(
            protocol = UNAVAILABLE_DASH,
            transport = UNAVAILABLE_DASH,
            security = UNAVAILABLE_DASH,
            core = null,
        )
    }
    val protocol = when (profile.configType) {
        EConfigType.VMESS -> "VMess"
        EConfigType.VLESS -> "VLESS"
        EConfigType.TROJAN -> "Trojan"
        EConfigType.SHADOWSOCKS -> "SS"
        EConfigType.SOCKS -> "SOCKS"
        EConfigType.HTTP -> "HTTP"
        EConfigType.WIREGUARD -> "WireGuard"
        EConfigType.HYSTERIA2 -> "Hysteria2"
        EConfigType.HYSTERIA -> "Hysteria"
        EConfigType.MASQUE -> "MASQUE"
        EConfigType.AETHER -> "Aether"
        EConfigType.POLICYGROUP -> "Policy"
        EConfigType.PROXYCHAIN -> "Chain"
        EConfigType.CUSTOM, EConfigType.CUSTOM_OUTBOUND -> "Custom"
    }
    val transport = when (profile.configType) {
        EConfigType.WIREGUARD -> "UDP"
        EConfigType.HYSTERIA2, EConfigType.HYSTERIA -> "QUIC"
        EConfigType.MASQUE -> (profile.alpn?.takeIf { it.isNotBlank() } ?: "H3").uppercase(Locale.US)
        EConfigType.AETHER -> profile.aetherTransport?.takeIf { it.isNotBlank() }?.uppercase(Locale.US)
            ?: if (AetherCore.connectsOverTcp(profile)) "TCP" else "UDP"
        EConfigType.POLICYGROUP, EConfigType.PROXYCHAIN -> UNAVAILABLE_DASH
        EConfigType.CUSTOM, EConfigType.CUSTOM_OUTBOUND ->
            profile.network?.takeIf { it.isNotBlank() }?.let(::formatTransportName) ?: UNAVAILABLE_DASH
        EConfigType.VMESS, EConfigType.VLESS, EConfigType.TROJAN, EConfigType.SHADOWSOCKS,
        EConfigType.SOCKS, EConfigType.HTTP ->
            profile.network?.takeIf { it.isNotBlank() }?.let(::formatTransportName) ?: "TCP"
    }
    val security = when (profile.configType) {
        EConfigType.WIREGUARD -> "Noise"
        EConfigType.MASQUE -> "TLS"
        EConfigType.HYSTERIA2, EConfigType.HYSTERIA ->
            profile.security?.takeIf { it.isNotBlank() }?.let(::formatSecurityName) ?: "TLS"
        EConfigType.AETHER -> if (profile.aetherEch == true) "ECH" else "TLS"
        EConfigType.POLICYGROUP, EConfigType.PROXYCHAIN -> UNAVAILABLE_DASH
        EConfigType.CUSTOM, EConfigType.CUSTOM_OUTBOUND ->
            profile.security?.takeIf { it.isNotBlank() }?.let(::formatSecurityName) ?: UNAVAILABLE_DASH
        EConfigType.VMESS, EConfigType.VLESS, EConfigType.TROJAN, EConfigType.SHADOWSOCKS,
        EConfigType.SOCKS, EConfigType.HTTP ->
            profile.security?.takeIf { it.isNotBlank() }?.let(::formatSecurityName) ?: "None"
    }
    val core = if (profile.configType == EConfigType.AETHER) CoreKind.AETHER else CoreKind.XRAY
    return ProfileSpecsUi(
        protocol = protocol,
        transport = transport,
        security = security,
        core = core,
    )
}

private fun formatTransportName(raw: String): String = when (raw.trim().lowercase(Locale.US)) {
    "tcp", "raw" -> "TCP"
    "ws", "websocket" -> "WS"
    "grpc" -> "gRPC"
    "xhttp", "splithttp" -> "xHTTP"
    "httpupgrade" -> "HTTPUp"
    "kcp", "mkcp" -> "mKCP"
    "h2" -> "H2"
    "http" -> "HTTP"
    "hysteria" -> "QUIC"
    "masque" -> "H3"
    "xdrive" -> "xDrive"
    else -> raw.trim().uppercase(Locale.US)
}

private fun formatSecurityName(raw: String): String = when (raw.trim().lowercase(Locale.US)) {
    "reality" -> "Reality"
    "tls" -> "TLS"
    "none", "" -> "None"
    else -> raw.trim().replaceFirstChar { it.uppercase(Locale.US) }
}
