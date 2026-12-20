package dev.develsinthedetails.eatpoopyoucat.lan

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URI
import java.net.URL
import java.net.URLEncoder

/**
 * Pure local LAN HTTP client and network utility.
 * Strictly blocks any public/non-LAN host so the app never sends user game data outside the local Wi-Fi/hotspot.
 */
object LanClient {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Finds private local IPv4 addresses on this device (preferring Wi-Fi / personal hotspot interfaces).
     */
    fun findLocalIpv4Addresses(): List<String> {
        val prioritized = mutableListOf<Pair<Int, String>>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (iface in interfaces.toList()) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                if (name.startsWith("tun") ||
                    name.startsWith("tap") ||
                    name.startsWith("ppp") ||
                    name.startsWith("rmnet") ||
                    name.startsWith("ccmni") ||
                    name.startsWith("dummy")
                ) {
                    continue
                }
                val priority = when {
                    name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan") -> 0
                    name.startsWith("en") || name.startsWith("eth") || name.startsWith("rndis") -> 1
                    else -> 2
                }
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        val ip = addr.hostAddress ?: continue
                        prioritized.add(priority to ip)
                    }
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return prioritized
            .sortedBy { it.first }
            .map { it.second }
            .distinct()
    }

    /**
     * Checks whether a host string refers strictly to a private local LAN / loopback / link-local address.
     */
    fun isPrivateLanHost(host: String): Boolean {
        val cleaned = host.trim().lowercase().removePrefix("[").removeSuffix("]")
        if (cleaned.isEmpty()) return false
        if (cleaned == "localhost" || cleaned == "127.0.0.1" || cleaned == "::1") return true

        // Fast literal IPv4 validation (works offline and in pure JVM unit tests without DNS)
        val ipv4Parts = cleaned.split(".")
        if (ipv4Parts.size == 4 && ipv4Parts.all { part ->
                part.isNotEmpty() && part.length <= 3 && part.all { it.isDigit() }
            }
        ) {
            val octets = ipv4Parts.map { it.toIntOrNull() ?: return false }
            if (octets.any { it !in 0..255 }) return false
            val a = octets[0]
            val b = octets[1]
            return a == 10 ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 169 && b == 254) ||
                a == 127
        }

        // Allow .local mDNS or local LAN hostnames ONLY if they resolve strictly to private/local IP
        if (!cleaned.endsWith(".local") && cleaned.contains(".")) {
            return false
        }
        return try {
            val resolved = InetAddress.getByName(cleaned)
            resolved.isSiteLocalAddress || resolved.isLoopbackAddress || resolved.isLinkLocalAddress
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Normalizes user-entered host/URL (e.g. `192.168.43.1:8765` or `http://192.168.1.5:8765`)
     * and validates that the target host is strictly a local private LAN address.
     * Returns null if invalid or non-LAN.
     */
    fun normalizeAndValidateLanUrl(rawInput: String, defaultPort: Int = 8765): String? {
        val trimmed = rawInput.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val uri = try {
            URI(withScheme)
        } catch (_: Exception) {
            return null
        }
        if (uri.scheme?.lowercase() != "http") return null
        val host = uri.host ?: return null
        if (!isPrivateLanHost(host)) return null
        val port = if (uri.port > 0) uri.port else defaultPort
        if (port !in 1..65535) return null
        return "http://$host:$port"
    }

    suspend fun join(baseUrl: String, playerId: String, name: String): Result<LanRoomStatus> =
        withContext(Dispatchers.IO) {
            postJson(
                urlString = "$baseUrl/api/join",
                bodyJson = json.encodeToString(LanJoinRequest(playerId = playerId, name = name))
            )
        }

    suspend fun fetchState(baseUrl: String, playerId: String): Result<LanRoomStatus> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encodedId = URLEncoder.encode(playerId, "UTF-8")
                val conn = (URL("$baseUrl/api/state?playerId=$encodedId").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 6000
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    if (code !in 200..299) {
                        error("HTTP $code: $responseText")
                    }
                    json.decodeFromString<LanRoomStatus>(responseText)
                } finally {
                    conn.disconnect()
                }
            }
        }

    suspend fun submit(baseUrl: String, request: LanSubmitRequest): Result<LanRoomStatus> =
        withContext(Dispatchers.IO) {
            postJson(
                urlString = "$baseUrl/api/submit",
                bodyJson = json.encodeToString(request)
            )
        }

    private fun postJson(urlString: String, bodyJson: String): Result<LanRoomStatus> = runCatching {
        val bytes = bodyJson.toByteArray(Charsets.UTF_8)
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 4000
            readTimeout = 8000
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setFixedLengthStreamingMode(bytes.size)
        }
        try {
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                error("HTTP $code: $responseText")
            }
            val parsed = json.decodeFromString<LanActionResponse>(responseText)
            if (!parsed.ok || parsed.status == null) {
                error(parsed.error ?: "Unknown LAN error")
            }
            parsed.status
        } finally {
            conn.disconnect()
        }
    }
}
