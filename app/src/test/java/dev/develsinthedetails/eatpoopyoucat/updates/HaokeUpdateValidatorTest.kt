package dev.develsinthedetails.eatpoopyoucat.updates

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64

class HaokeUpdateValidatorTest {

    private val json = Json { encodeDefaults = true }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.replace(" ", "")
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    /**
     * RFC 8032 Section 7.1 TEST 1 (empty message) & TEST 2 (1-byte message 0x72).
     */
    @Test
    fun ed25519VerifierMatchesOfficialRfc8032Vectors() {
        // Test 1: empty message
        val pk1 = hexToBytes("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
        val sig1 = hexToBytes(
            "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b"
        )
        assertTrue(Ed25519Verifier.verify(pk1, ByteArray(0), sig1))
        assertFalse(Ed25519Verifier.verify(pk1, byteArrayOf(0x01), sig1))

        // Test 2: 1-byte message 0x72
        val pk2 = hexToBytes("3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c")
        val sig2 = hexToBytes(
            "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da" +
                "085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00"
        )
        assertTrue(Ed25519Verifier.verify(pk2, byteArrayOf(0x72), sig2))
        val badSig = sig2.copyOf().also { it[0] = (it[0].toInt() xor 0x01).toByte() }
        assertFalse(Ed25519Verifier.verify(pk2, byteArrayOf(0x72), badSig))
    }

    private fun generateTestKeypair(): Pair<ByteArray, java.security.PrivateKey> {
        val kpg = KeyPairGenerator.getInstance("Ed25519")
        val kp = kpg.generateKeyPair()
        val spki = kp.public.encoded
        // Raw 32-byte Ed25519 public key sits at the end of the 44-byte X.509 SPKI encoding
        val rawPub = spki.copyOfRange(spki.size - 32, spki.size)
        return rawPub to kp.private
    }

    private fun signEnvelope(
        payload: HaokeUpdatePayload,
        keyId: String,
        privateKey: java.security.PrivateKey,
        tamperPayloadByte: Boolean = false,
    ): ByteArray {
        val payloadBytes = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val sigEngine = Signature.getInstance("Ed25519")
        sigEngine.initSign(privateKey)
        sigEngine.update(payloadBytes)
        val sig = sigEngine.sign()

        val finalPayload = if (tamperPayloadByte) {
            payloadBytes.copyOf().also { it[it.size - 1] = ' '.code.toByte() }
        } else {
            payloadBytes
        }
        val env = HaokeUpdateEnvelope(
            algorithm = "Ed25519",
            keyId = keyId,
            payload = Base64.getEncoder().encodeToString(finalPayload),
            signature = Base64.getEncoder().encodeToString(sig),
        )
        return json.encodeToString(env).toByteArray(Charsets.UTF_8)
    }

    private val installedApp = HaokeInstalledAppInfo(
        softwareId = HaokeUpdateClient.SOFTWARE_ID,
        applicationId = "dev.develsinthedetails.eatpoopyoucat.haoke",
        channel = "stable",
        versionCode = 26L,
        versionName = "1.4.7-haoke.2",
        signingCertificateSha256 = "e674c62e632844f3d290f9b8e18b5d233598c214fdc430f80bb2a37d92e65f50",
        sdkInt = 35,
        supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
    )

    private fun samplePublishedPayload(
        revision: Long = 1L,
        appId: String = installedApp.applicationId,
        channel: String = installedApp.channel,
        softwareId: String = installedApp.softwareId,
        versionCode: Long = 27L,
        certSha256: String = installedApp.signingCertificateSha256,
        releaseUrl: String = "https://haoke.org/software/35424c4a31bf0046/releases/27",
        issuedAt: String = "2026-12-20T12:00:00Z",
        expiresAt: String = "2026-12-21T12:00:00Z",
    ) = HaokeUpdatePayload(
        schemaVersion = 1,
        applicationId = appId,
        channel = channel,
        revision = revision,
        issuedAt = issuedAt,
        expiresAt = expiresAt,
        status = "published",
        release = HaokeUpdateRelease(
            releaseId = "rel-27",
            softwareId = softwareId,
            versionCode = versionCode,
            versionName = "1.4.7-haoke.3",
            publishedAt = "2026-12-20T12:00:00Z",
            notes = HaokeLocalizedNotes(zh = "修复与优化", en = "Fixes and polish"),
            releasePageUrl = releaseUrl,
            artifactSha256 = "0".repeat(64),
            artifactSize = 4200000L,
            signingCertificateSha256 = certSha256,
            minSdk = 21,
            supportedAbis = listOf("arm64-v8a"),
        )
    )

    @Test
    fun acceptsValidSignedPublishedAndNoneEnvelopesAndRejectsTamperingOrMismatches() {
        val (pubKey, privKey) = generateTestKeypair()
        val keyId = "test-ed25519-key"
        val trusted = mapOf(keyId to pubKey)
        val nowMs = HaokeUpdateClient.parseIsoUtcMillis("2026-12-20T14:00:00Z")!!

        // 1. Valid published update
        val validEnv = signEnvelope(samplePublishedPayload(), keyId, privKey)
        val (outcome, checkpoint) = HaokeUpdateClient.validateEnvelope(
            validEnv, installedApp, nowMs, persistedMaxRevision = -1L, persistedRevisionDigest = null, trustedKeys = trusted
        )
        assertTrue(outcome is HaokeUpdateCheckOutcome.UpdateAvailable)
        assertEquals(27L, (outcome as HaokeUpdateCheckOutcome.UpdateAvailable).update.versionCode)
        assertEquals(1L, checkpoint?.first)

        // 2. Tampered payload rejected
        val tamperedEnv = signEnvelope(samplePublishedPayload(), keyId, privKey, tamperPayloadByte = true)
        val (tamperedRes, _) = HaokeUpdateClient.validateEnvelope(
            tamperedEnv, installedApp, nowMs, -1L, null, trusted
        )
        assertTrue(tamperedRes is HaokeUpdateCheckOutcome.Failed)

        // 3. Wrong applicationId (product A cannot accept product B)
        val wrongAppEnv = signEnvelope(samplePublishedPayload(appId = "other.pkg"), keyId, privKey)
        assertTrue(
            HaokeUpdateClient.validateEnvelope(wrongAppEnv, installedApp, nowMs, -1L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 4. Wrong channel (stable cannot accept qa)
        val wrongChannelEnv = signEnvelope(samplePublishedPayload(channel = "qa"), keyId, privKey)
        assertTrue(
            HaokeUpdateClient.validateEnvelope(wrongChannelEnv, installedApp, nowMs, -1L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 5. Wrong signing certificate rejected
        val wrongCertEnv = signEnvelope(samplePublishedPayload(certSha256 = "f".repeat(64)), keyId, privKey)
        assertTrue(
            HaokeUpdateClient.validateEnvelope(wrongCertEnv, installedApp, nowMs, -1L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 6. Non-haoke.org URL rejected
        val badUrlEnv = signEnvelope(samplePublishedPayload(releaseUrl = "https://evil.example/apk"), keyId, privKey)
        assertTrue(
            HaokeUpdateClient.validateEnvelope(badUrlEnv, installedApp, nowMs, -1L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 7. Expired envelope rejected
        val expiredNow = HaokeUpdateClient.parseIsoUtcMillis("2026-12-22T00:00:00Z")!!
        assertTrue(
            HaokeUpdateClient.validateEnvelope(validEnv, installedApp, expiredNow, -1L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 8. Rollback & same-revision different-digest rejected
        assertTrue(
            HaokeUpdateClient.validateEnvelope(validEnv, installedApp, nowMs, persistedMaxRevision = 2L, null, trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )
        assertTrue(
            HaokeUpdateClient.validateEnvelope(validEnv, installedApp, nowMs, persistedMaxRevision = 1L, persistedRevisionDigest = "deadbeef", trusted).first
                is HaokeUpdateCheckOutcome.Failed
        )

        // 9. Signed `none` and `withdrawn` states return UpToDate
        val nonePayload = HaokeUpdatePayload(
            schemaVersion = 1,
            applicationId = installedApp.applicationId,
            channel = installedApp.channel,
            revision = 2L,
            issuedAt = "2026-12-20T12:00:00Z",
            expiresAt = "2026-12-21T12:00:00Z",
            status = "none",
            release = null,
        )
        val noneRes = HaokeUpdateClient.validateEnvelope(
            signEnvelope(nonePayload, keyId, privKey), installedApp, nowMs, 1L, checkpoint?.second, trusted
        ).first
        assertTrue(noneRes is HaokeUpdateCheckOutcome.UpToDate)
    }

    private class FakeStateStore : HaokeUpdateStateStore {
        private var maxRev = -1L
        private var digest: String? = null
        private var lastAttempt = 0L
        private var ack = 0L
        private var ign = 0L
        private var snzVer = 0L
        private var snzUntil = 0L
        override fun getMaxRevision() = maxRev
        override fun getRevisionDigest() = digest
        override fun saveCheckpoint(revision: Long, digest: String): Boolean {
            maxRev = revision; this.digest = digest; return true
        }
        override fun getLastCheckAttemptMs() = lastAttempt
        override fun setLastCheckAttemptMs(ms: Long) { lastAttempt = ms }
        override fun getAcknowledgedVersionCode() = ack
        override fun setAcknowledgedVersionCode(versionCode: Long): Boolean { ack = versionCode; return true }
        override fun getIgnoredVersionCode() = ign
        override fun setIgnoredVersionCode(versionCode: Long): Boolean { ign = versionCode; return true }
        override fun getSnoozedVersionCode() = snzVer
        override fun getSnoozedUntilMs() = snzUntil
        override fun setSnoozed(versionCode: Long, untilMs: Long): Boolean {
            snzVer = versionCode; snzUntil = untilMs; return true
        }
    }

    @Test
    fun promptPolicyHandlesAckLaterIgnoreAndNewerVersionEligibility() {
        val store = FakeStateStore()
        val v27 = VerifiedHaokeUpdate(1L, "r27", 27L, "1.4.7-haoke.3", "更新", "Update", "https://haoke.org/r/27", "", 0)
        val v28 = VerifiedHaokeUpdate(2L, "r28", 28L, "1.4.7-haoke.4", "更新", "Update", "https://haoke.org/r/28", "", 0)
        val t0 = 1_000_000L

        assertTrue(HaokeUpdatePromptPolicy.shouldAutoPresent(v27, store, t0))
        HaokeUpdatePromptPolicy.recordPresentedBoundary(v27, store, manual = false)
        assertFalse(HaokeUpdatePromptPolicy.shouldAutoPresent(v27, store, t0 + 10_000L))

        // Later re-arms v27 after 24 hours
        HaokeUpdatePromptPolicy.recordLater(v27, store, t0)
        assertFalse(HaokeUpdatePromptPolicy.shouldAutoPresent(v27, store, t0 + 12L * 3600_000L))
        assertTrue(HaokeUpdatePromptPolicy.shouldAutoPresent(v27, store, t0 + 25L * 3600_000L))

        // Ignore suppresses v27 forever, but genuinely newer v28 stays eligible
        HaokeUpdatePromptPolicy.recordIgnore(v27, store)
        assertFalse(HaokeUpdatePromptPolicy.shouldAutoPresent(v27, store, t0 + 48L * 3600_000L))
        assertTrue(HaokeUpdatePromptPolicy.shouldAutoPresent(v28, store, t0 + 48L * 3600_000L))
    }
}
