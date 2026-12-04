package com.v2ray.ang.fmt

import com.google.gson.JsonParser
import com.v2ray.ang.util.JsonUtil
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CustomFmtTest {

    private fun loadFixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResourceAsStream(name)) {
            "Missing test fixture: $name"
        }.bufferedReader().use { it.readText() }

    @Test
    fun `vnext VLESS fixture converts to exact direct fixture`() {
        val vnextJson = JsonParser.parseString(loadFixture("test-vnext-vless.json")).asJsonObject
        val directJson = JsonParser.parseString(loadFixture("test-direct-vless.json")).asJsonObject

        CustomFmt.normalizeOutbounds(vnextJson)

        assertEquals(directJson, vnextJson)
        assertEquals(JsonUtil.toJsonPretty(directJson), JsonUtil.toJsonPretty(vnextJson))
    }

    @Test
    fun `direct VLESS fixture passes through unchanged`() {
        val original = loadFixture("test-direct-vless.json")
        val json = JsonParser.parseString(original).asJsonObject
        val expected = JsonParser.parseString(original).asJsonObject

        CustomFmt.normalizeOutbounds(json)

        assertEquals(expected, json)
        assertEquals(JsonUtil.toJsonPretty(expected), JsonUtil.toJsonPretty(json))
    }

    @Test
    fun `vnext VLESS defaults encryption to none and omits absent flow`() {
        val raw = """
            {
              "outbounds": [
                {
                  "protocol": "vless",
                  "tag": "proxy",
                  "settings": {
                    "vnext": [
                      {
                        "address": "203.0.113.20",
                        "port": 8443,
                        "users": [
                          {
                            "id": "11111111-2222-3333-4444-555555555555"
                          }
                        ]
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val json = JsonParser.parseString(raw).asJsonObject
        CustomFmt.normalizeOutbounds(json)

        val settings = json.getAsJsonArray("outbounds")[0].asJsonObject.getAsJsonObject("settings")
        assertEquals("203.0.113.20", settings.get("address").asString)
        assertEquals(8443, settings.get("port").asInt)
        assertEquals("11111111-2222-3333-4444-555555555555", settings.get("id").asString)
        assertEquals("none", settings.get("encryption").asString)
        assertFalse(settings.has("flow"))
        assertFalse(settings.has("vnext"))
    }

    @Test
    fun `vnext VMess converts to direct form without alterId`() {
        val raw = """
            {
              "outbounds": [
                {
                  "protocol": "vmess",
                  "tag": "vmess-out",
                  "settings": {
                    "vnext": [
                      {
                        "address": "198.51.100.5",
                        "port": 443,
                        "users": [
                          {
                            "id": "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
                            "security": "aes-128-gcm",
                            "alterId": 0
                          }
                        ]
                      }
                    ]
                  },
                  "streamSettings": {
                    "network": "ws"
                  }
                }
              ]
            }
        """.trimIndent()
        val json = JsonParser.parseString(raw).asJsonObject
        CustomFmt.normalizeOutbounds(json)
        CustomFmt.validateNormalizedConfig(json)

        val outbound = json.getAsJsonArray("outbounds")[0].asJsonObject
        val settings = outbound.getAsJsonObject("settings")
        assertEquals("198.51.100.5", settings.get("address").asString)
        assertEquals(443, settings.get("port").asInt)
        assertEquals("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee", settings.get("id").asString)
        assertEquals("aes-128-gcm", settings.get("security").asString)
        assertFalse(settings.has("alterId"))
        assertFalse(settings.has("vnext"))
        assertEquals("ws", outbound.getAsJsonObject("streamSettings").get("network").asString)
    }

    @Test
    fun `parseAndNormalize populates profile server and port from vnext fixture`() {
        val (profile, normalized) = CustomFmt.parseAndNormalize(loadFixture("test-vnext-vless.json"))
        assertEquals("TestFixture", profile.remarks)
        assertEquals("203.0.113.10", profile.server)
        assertEquals("443", profile.serverPort)
        assertFalse(normalized.contains("\"vnext\""))
    }

    @Test
    fun `validation rejects broken VLESS outbound with no address`() {
        val broken = """
            {
              "inbounds": [],
              "routing": {},
              "outbounds": [
                {
                  "protocol": "vless",
                  "tag": "proxy",
                  "settings": {
                    "port": 443,
                    "id": "11111111-2222-3333-4444-555555555555"
                  }
                }
              ]
            }
        """.trimIndent()
        val ex = assertThrows(InvalidCustomConfigException::class.java) {
            CustomFmt.parseAndNormalize(broken)
        }
        assertTrue(ex.detail.contains("vless"))
        assertTrue(ex.detail.contains("proxy"))
        assertTrue(ex.detail.contains("address"))
    }

    @Test
    fun `validation rejects unparseable JSON`() {
        val ex = assertThrows(InvalidCustomConfigException::class.java) {
            CustomFmt.parseAndNormalize("{ not valid json")
        }
        assertTrue(ex.detail.isNotBlank())
    }
}
