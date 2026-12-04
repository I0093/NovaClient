package com.v2ray.ang.fmt

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.v2ray.ang.dto.V2rayConfig
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.util.JsonUtil

class InvalidCustomConfigException(val detail: String) : IllegalArgumentException(detail)

object CustomFmt : FmtBase() {
    private val ADDRESS_REQUIRED_PROTOCOLS = setOf(
        "vless", "vmess", "trojan", "shadowsocks", "socks", "http", "hysteria", "hysteria2", "masque"
    )

    /**
     * Parses, normalizes, and validates a custom JSON string into a [ProfileItem] and
     * normalized pretty-printed JSON.
     *
     * @throws InvalidCustomConfigException if the JSON is malformed or missing required outbound fields.
     */
    fun parseAndNormalize(str: String): Pair<ProfileItem, String> = parseInternal(str, validate = true)

    private fun parseInternal(str: String, validate: Boolean): Pair<ProfileItem, String> {
        val json = try {
            JsonUtil.parseString(str)?.takeIf { it.isJsonObject }?.asJsonObject
        } catch (_: Exception) {
            null
        } ?: throw InvalidCustomConfigException("invalid JSON")

        normalizeOutbounds(json)
        if (validate) validateNormalizedConfig(json)

        val normalizedJson = JsonUtil.toJsonPretty(json) ?: str
        val fullConfig = JsonUtil.fromJson(normalizedJson, V2rayConfig::class.java)
        val outbound = fullConfig?.getProxyOutbound()

        val config = ProfileItem.create(EConfigType.CUSTOM)
        config.remarks = fullConfig?.remarks ?: System.currentTimeMillis().toString()
        config.server = outbound?.getServerAddress()
        config.serverPort = outbound?.getServerPort()?.toString()

        return config to normalizedJson
    }

    /**
     * Parses a JSON string into a ProfileItem object.
     *
     * @param str the JSON string to parse
     * @return the parsed ProfileItem object
     */
    fun parse(str: String): ProfileItem = parseInternal(str, validate = false).first

    /**
     * Normalizes `settings.vnext[0]` outbounds (VLESS and VMess) into direct `settings` form
     * in-place without reordering outbounds or altering any other keys.
     */
    fun normalizeOutbounds(json: JsonObject) {
        val outbounds = json.get("outbounds")?.takeIf { it.isJsonArray }?.asJsonArray ?: return
        for (elem in outbounds) {
            val outbound = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val protocol = outbound.getStringOrNull("protocol")?.lowercase() ?: continue
            if (protocol != "vless" && protocol != "vmess") continue

            val settings = outbound.get("settings")?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val firstVnext = settings.get("vnext")
                ?.takeIf { it.isJsonArray }?.asJsonArray
                ?.firstOrNull()
                ?.takeIf { it.isJsonObject }?.asJsonObject
                ?: continue

            val firstUser = firstVnext.get("users")
                ?.takeIf { it.isJsonArray }?.asJsonArray
                ?.firstOrNull()
                ?.takeIf { it.isJsonObject }?.asJsonObject

            val directSettings = JsonObject()
            firstVnext.get("address")?.let { directSettings.add("address", it) }
            firstVnext.get("port")?.let { directSettings.add("port", it) }
            firstUser?.get("id")?.let { directSettings.add("id", it) }

            if (protocol == "vless") {
                val encryption = firstUser?.getStringOrNull("encryption")?.takeIf { it.isNotBlank() } ?: "none"
                directSettings.addProperty("encryption", encryption)
                firstUser?.getStringOrNull("flow")?.takeIf { it.isNotEmpty() }?.let {
                    directSettings.addProperty("flow", it)
                }
            } else {
                val security = firstUser?.getStringOrNull("security")?.takeIf { it.isNotBlank() } ?: "auto"
                directSettings.addProperty("security", security)
            }

            outbound.add("settings", directSettings)
        }
    }

    /**
     * Validates that a normalized custom config JSON has runnable outbounds.
     *
     * @throws InvalidCustomConfigException naming the failing outbound protocol/tag.
     */
    fun validateNormalizedConfig(json: JsonObject) {
        val outbounds = json.get("outbounds")?.takeIf { it.isJsonArray }?.asJsonArray
        if (outbounds == null || outbounds.size() == 0) {
            throw InvalidCustomConfigException("outbounds")
        }

        for ((index, elem) in outbounds.withIndex()) {
            val outbound = elem.takeIf { it.isJsonObject }?.asJsonObject
                ?: throw InvalidCustomConfigException("outbounds[$index]")
            val tag = outbound.getStringOrNull("tag")?.takeIf { it.isNotBlank() }
            val protocol = outbound.getStringOrNull("protocol")?.takeIf { it.isNotBlank() }
                ?: throw InvalidCustomConfigException(tag ?: "outbounds[$index]")

            val lowerProto = protocol.lowercase()
            if (lowerProto !in ADDRESS_REQUIRED_PROTOCOLS) continue

            val label = if (tag != null) "$protocol / $tag" else "$protocol #$index"
            val settings = outbound.get("settings")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: throw InvalidCustomConfigException("$label: settings")

            val address = settings.getStringOrNull("address")?.takeIf { it.isNotBlank() }
                ?: throw InvalidCustomConfigException("$label: address")

            val port = settings.getIntOrNull("port")?.takeIf { it in 1..65535 }
                ?: throw InvalidCustomConfigException("$label: port")

            if ((lowerProto == "vless" || lowerProto == "vmess") &&
                settings.getStringOrNull("id")?.takeIf { it.isNotBlank() } == null
            ) {
                throw InvalidCustomConfigException("$label: id")
            }

            // Keep references used so compiler does not warn on local vals
            if (address.isEmpty() || port <= 0) {
                throw InvalidCustomConfigException(label)
            }
        }
    }

    private fun JsonObject.getStringOrNull(key: String): String? =
        get(key)?.asStringOrNull()

    private fun JsonObject.getIntOrNull(key: String): Int? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt

    private fun JsonElement.asStringOrNull(): String? =
        takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
}