package com.v2ray.ang.dto

import com.google.gson.Gson
import com.v2ray.ang.enums.EConfigType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Unit tests for V2rayNShareItem, the profile JSON that v2rayN and the legacy code share. */
class V2rayNShareItemTest {

    @Test
    fun toProfileItem_readsTheEchOutboundThatPattNShares() {
        // the legacy code shares ProfileItem.EchOutbound under this name, next to EchConfigList.
        val echOutbound = """{"tag": "ech-out", "protocol": "freedom"}"""
        val item = Gson().fromJson(
            """
            {
              "ConfigType": 5, "Address": "example.com", "Port": 443, "Network": "raw", "StreamSecurity": "tls",
              "EchConfigList": "cloudflare-ech.com+https://1.1.1.1/dns-query",
              "EchOutbound": ${Gson().toJson(echOutbound)}
            }
            """,
            V2rayNShareItem::class.java,
        )

        val profile = item.toProfileItem()!!

        assertEquals(EConfigType.VLESS, profile.configType)
        assertEquals("cloudflare-ech.com+https://1.1.1.1/dns-query", profile.echConfigList)
        assertEquals(echOutbound, profile.echOutbound)
    }

    @Test
    fun toProfileItem_readsTheCurvePreferencesAndSessionResumptionThatPattNShares() {
        // the legacy code shares ProfileItem.CurvePreferences and EnableSessionResumption under these names, after CipherSuites.
        val item = Gson().fromJson(
            """
            {
              "ConfigType": 5, "Address": "example.com", "Port": 443, "Network": "raw", "StreamSecurity": "tls",
              "Fingerprint": "unsafe", "CipherSuites": "TLS_AES_128_GCM_SHA256",
              "CurvePreferences": "X25519MLKEM768,X25519", "EnableSessionResumption": true
            }
            """,
            V2rayNShareItem::class.java,
        )

        val profile = item.toProfileItem()!!

        assertEquals("TLS_AES_128_GCM_SHA256", profile.cipherSuites)
        assertEquals("X25519MLKEM768,X25519", profile.curvePreferences)
        assertEquals(true, profile.enableSessionResumption)
    }
}
