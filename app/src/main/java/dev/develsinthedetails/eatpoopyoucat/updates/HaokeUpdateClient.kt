package dev.develsinthedetails.eatpoopyoucat.updates

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Haoke Android v1 signed update-notification client and strict fail-closed cryptographic validator.
 *
 * Security invariants:
 * - HTTPS only, zero redirects, bounded sizes (64 KiB envelope / 32 KiB payload) and 12s timeout.
 * - Pinned Ed25519 public key verifies exact decoded payload bytes BEFORE parsing payload JSON.
 * - Rejects unknown schema/key, tampering, expiry (>48h lifetime or expired), future issuedAt (>5m skew),
 *   rollback (lower revision or changed content at equal revision), wrong softwareId/applicationId/channel/cert,
 *   incompatible minSdk/ABI, and non-haoke.org release URLs.
 */
object HaokeUpdateClient {

    const val SOFTWARE_ID = "35424c4a31bf0046"
    const val FEED_HOST = "haoke.org"
    const val PINNED_KEY_ID = "haoke-updates-000ef7a45a5a58d5"
    const val PINNED_PUBLIC_KEY_B64 = "+8cSV1C+t+6GipgPi3a2zjZ4T3W/Z+tZDKzzO4tQXOY="

    private const val MAX_ENVELOPE_BYTES = 65_536
    private const val MAX_PAYLOAD_BYTES = 32_768
    private const val MAX_LIFETIME_MS = 48L * 60L * 60L * 1000L
    private const val MAX_CLOCK_SKEW_MS = 5L * 60L * 1000L

    private val json = Json { ignoreUnknownKeys = true }

    fun feedUrlFor(applicationId: String, channel: String): String {
        return "https://$FEED_HOST/api/client-updates/v1/$applicationId/$channel"
    }

    suspend fun fetchRawEnvelope(applicationId: String, channel: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val urlStr = feedUrlFor(applicationId, channel)
                val uri = URI(urlStr)
                require(uri.scheme.equals("https", ignoreCase = true)) { "HTTPS required" }
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 10_000
                    readTimeout = 12_000
                    useCaches = false
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    val code = conn.responseCode
                    if (code != HttpURLConnection.HTTP_OK) {
                        error("HTTP $code")
                    }
                    conn.inputStream.use { input ->
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var total = 0
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_ENVELOPE_BYTES) {
                                error("Envelope exceeds $MAX_ENVELOPE_BYTES bytes")
                            }
                            out.write(buf, 0, read)
                        }
                        out.toByteArray()
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }

    /**
     * Pure deterministic validation entry point (fully testable on JVM with synthetic fixtures).
     */
    fun validateEnvelope(
        envelopeBytes: ByteArray,
        installed: HaokeInstalledAppInfo,
        nowEpochMs: Long,
        persistedMaxRevision: Long,
        persistedRevisionDigest: String?,
        trustedKeys: Map<String, ByteArray> = defaultTrustedKeys(),
    ): Pair<HaokeUpdateCheckOutcome, Pair<Long, String>?> {
        if (envelopeBytes.isEmpty() || envelopeBytes.size > MAX_ENVELOPE_BYTES) {
            return HaokeUpdateCheckOutcome.Failed("Invalid envelope size") to null
        }

        val envelope = runCatching {
            json.decodeFromString<HaokeUpdateEnvelope>(envelopeBytes.decodeToString())
        }.getOrNull() ?: return HaokeUpdateCheckOutcome.Failed("Malformed envelope JSON") to null

        if (envelope.algorithm != "Ed25519") {
            return HaokeUpdateCheckOutcome.Failed("Unsupported signature algorithm") to null
        }
        val pubKey = trustedKeys[envelope.keyId]
            ?: return HaokeUpdateCheckOutcome.Failed("Untrusted keyId") to null

        val payloadBytes = decodeStandardBase64(envelope.payload)
            ?: return HaokeUpdateCheckOutcome.Failed("Invalid payload base64") to null
        if (payloadBytes.isEmpty() || payloadBytes.size > MAX_PAYLOAD_BYTES) {
            return HaokeUpdateCheckOutcome.Failed("Invalid payload size") to null
        }
        val signatureBytes = decodeStandardBase64(envelope.signature)
            ?: return HaokeUpdateCheckOutcome.Failed("Invalid signature base64") to null
        if (signatureBytes.size != 64) {
            return HaokeUpdateCheckOutcome.Failed("Invalid signature length") to null
        }

        // Verify cryptographic Ed25519 signature over exact decoded payload bytes BEFORE parsing JSON
        if (!Ed25519Verifier.verify(pubKey, payloadBytes, signatureBytes)) {
            return HaokeUpdateCheckOutcome.Failed("Signature verification failed") to null
        }

        val payloadDigest = sha256Hex(payloadBytes)
        val payload = runCatching {
            json.decodeFromString<HaokeUpdatePayload>(payloadBytes.decodeToString())
        }.getOrNull() ?: return HaokeUpdateCheckOutcome.Failed("Malformed payload JSON") to null

        if (payload.schemaVersion != 1) {
            return HaokeUpdateCheckOutcome.Failed("Unsupported schemaVersion") to null
        }
        if (payload.applicationId != installed.applicationId || payload.channel != installed.channel) {
            return HaokeUpdateCheckOutcome.Failed("Application/channel mismatch") to null
        }
        if (payload.revision < 0L) {
            return HaokeUpdateCheckOutcome.Failed("Negative revision") to null
        }

        // Anti-rollback & same-revision tamper check
        if (payload.revision < persistedMaxRevision) {
            return HaokeUpdateCheckOutcome.Failed("Revision rollback rejected") to null
        }
        if (payload.revision == persistedMaxRevision &&
            !persistedRevisionDigest.isNullOrBlank() &&
            persistedRevisionDigest != payloadDigest
        ) {
            return HaokeUpdateCheckOutcome.Failed("Content mismatch at same revision") to null
        }

        val issuedMs = parseIsoUtcMillis(payload.issuedAt)
            ?: return HaokeUpdateCheckOutcome.Failed("Invalid issuedAt") to null
        val expiresMs = parseIsoUtcMillis(payload.expiresAt)
            ?: return HaokeUpdateCheckOutcome.Failed("Invalid expiresAt") to null
        if (expiresMs <= issuedMs || (expiresMs - issuedMs) > MAX_LIFETIME_MS) {
            return HaokeUpdateCheckOutcome.Failed("Invalid validity window") to null
        }
        if (issuedMs > nowEpochMs + MAX_CLOCK_SKEW_MS) {
            return HaokeUpdateCheckOutcome.Failed("issuedAt in future") to null
        }
        if (nowEpochMs >= expiresMs) {
            return HaokeUpdateCheckOutcome.Failed("Envelope expired") to null
        }

        val checkpoint = payload.revision to payloadDigest

        return when (payload.status) {
            "none", "withdrawn" -> {
                if (payload.release != null) {
                    HaokeUpdateCheckOutcome.Failed("Non-published status must have null release") to null
                } else {
                    HaokeUpdateCheckOutcome.UpToDate(payload.revision) to checkpoint
                }
            }

            "published" -> {
                val rel = payload.release
                    ?: return HaokeUpdateCheckOutcome.Failed("Published status missing release") to null
                if (rel.softwareId != installed.softwareId) {
                    return HaokeUpdateCheckOutcome.Failed("softwareId mismatch") to null
                }
                if (rel.releaseId.isBlank() || rel.versionName.isBlank() || rel.versionCode <= 0L) {
                    return HaokeUpdateCheckOutcome.Failed("Incomplete release metadata") to null
                }
                val expectedCert = installed.signingCertificateSha256.lowercase(Locale.ROOT)
                val releaseCert = rel.signingCertificateSha256.trim().lowercase(Locale.ROOT)
                if (expectedCert.isBlank() || releaseCert != expectedCert) {
                    return HaokeUpdateCheckOutcome.Failed("Signing certificate mismatch") to null
                }
                if (!isAllowedHaokeReleaseUrl(rel.releasePageUrl)) {
                    return HaokeUpdateCheckOutcome.Failed("Invalid releasePageUrl") to null
                }
                if (rel.minSdk > installed.sdkInt) {
                    return HaokeUpdateCheckOutcome.UpToDate(payload.revision) to checkpoint
                }
                if (rel.supportedAbis.isNotEmpty() &&
                    rel.supportedAbis.none { it in installed.supportedAbis }
                ) {
                    return HaokeUpdateCheckOutcome.UpToDate(payload.revision) to checkpoint
                }
                if (rel.versionCode <= installed.versionCode) {
                    return HaokeUpdateCheckOutcome.UpToDate(payload.revision) to checkpoint
                }
                val notesZh = rel.notes?.zh?.takeIf { it.isNotBlank() }
                    ?: rel.notesZh?.takeIf { it.isNotBlank() }
                    ?: ""
                val notesEn = rel.notes?.en?.takeIf { it.isNotBlank() }
                    ?: rel.notesEn?.takeIf { it.isNotBlank() }
                    ?: ""
                HaokeUpdateCheckOutcome.UpdateAvailable(
                    VerifiedHaokeUpdate(
                        revision = payload.revision,
                        releaseId = rel.releaseId,
                        versionCode = rel.versionCode,
                        versionName = rel.versionName,
                        notesZh = notesZh,
                        notesEn = notesEn,
                        releasePageUrl = rel.releasePageUrl,
                        artifactSha256 = rel.artifactSha256,
                        artifactSize = rel.artifactSize,
                    )
                ) to checkpoint
            }

            else -> HaokeUpdateCheckOutcome.Failed("Unknown status") to null
        }
    }

    fun defaultTrustedKeys(): Map<String, ByteArray> {
        val raw = decodeStandardBase64(PINNED_PUBLIC_KEY_B64) ?: return emptyMap()
        return mapOf(PINNED_KEY_ID to raw)
    }

    internal fun isAllowedHaokeReleaseUrl(url: String): Boolean {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return (host == "haoke.org" || host == "www.haoke.org") && (uri.path?.isNotBlank() == true)
    }

    internal fun parseIsoUtcMillis(value: String): Long? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
        )
        for (pattern in patterns) {
            val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = runCatching { fmt.parse(trimmed)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    internal fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Pure-Kotlin strict standard RFC 4648 base64 decoder (works identically on Android API 21+ and JVM tests).
     */
    internal fun decodeStandardBase64(input: String): ByteArray? {
        val cleaned = input.trim()
        if (cleaned.isEmpty() || cleaned.length % 4 != 0) return null
        val table = IntArray(128) { -1 }
        for (i in 0 until 26) table['A'.code + i] = i
        for (i in 0 until 26) table['a'.code + i] = 26 + i
        for (i in 0 until 10) table['0'.code + i] = 52 + i
        table['+'.code] = 62
        table['/'.code] = 63

        val out = ByteArrayOutputStream((cleaned.length * 3) / 4)
        var i = 0
        while (i < cleaned.length) {
            val c0 = cleaned[i].code
            val c1 = cleaned[i + 1].code
            val c2 = cleaned[i + 2].code
            val c3 = cleaned[i + 3].code
            if (c0 >= 128 || c1 >= 128 || c2 >= 128 || c3 >= 128) return null
            val v0 = table[c0]
            val v1 = table[c1]
            if (v0 < 0 || v1 < 0) return null
            val pad2 = c2 == '='.code
            val pad3 = c3 == '='.code
            if (pad2 && !pad3) return null
            if ((pad2 || pad3) && i + 4 != cleaned.length) return null
            val v2 = if (pad2) 0 else table[c2]
            val v3 = if (pad3) 0 else table[c3]
            if (v2 < 0 || v3 < 0) return null

            val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3
            out.write((triple ushr 16) and 0xFF)
            if (!pad2) out.write((triple ushr 8) and 0xFF)
            if (!pad3) out.write(triple and 0xFF)
            i += 4
        }
        return out.toByteArray()
    }
}
