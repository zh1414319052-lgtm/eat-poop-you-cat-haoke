package dev.develsinthedetails.eatpoopyoucat.updates

import kotlinx.serialization.Serializable

@Serializable
data class HaokeUpdateEnvelope(
    val algorithm: String = "",
    val keyId: String = "",
    val payload: String = "",
    val signature: String = "",
)

@Serializable
data class HaokeLocalizedNotes(
    val zh: String? = null,
    val en: String? = null,
)

@Serializable
data class HaokeUpdateRelease(
    val releaseId: String = "",
    val softwareId: String = "",
    val versionCode: Long = 0L,
    val versionName: String = "",
    val publishedAt: String = "",
    val notes: HaokeLocalizedNotes? = null,
    val notesZh: String? = null,
    val notesEn: String? = null,
    val releasePageUrl: String = "",
    val artifactSha256: String = "",
    val artifactSize: Long = 0L,
    val signingCertificateSha256: String = "",
    val minSdk: Int = 21,
    val supportedAbis: List<String> = emptyList(),
)

@Serializable
data class HaokeUpdatePayload(
    val schemaVersion: Int = 0,
    val applicationId: String = "",
    val channel: String = "",
    val revision: Long = -1L,
    val issuedAt: String = "",
    val expiresAt: String = "",
    val status: String = "",
    val release: HaokeUpdateRelease? = null,
)

data class HaokeInstalledAppInfo(
    val softwareId: String,
    val applicationId: String,
    val channel: String,
    val versionCode: Long,
    val versionName: String,
    val signingCertificateSha256: String,
    val sdkInt: Int,
    val supportedAbis: List<String>,
)

data class VerifiedHaokeUpdate(
    val revision: Long,
    val releaseId: String,
    val versionCode: Long,
    val versionName: String,
    val notesZh: String,
    val notesEn: String,
    val releasePageUrl: String,
    val artifactSha256: String,
    val artifactSize: Long,
)

sealed class HaokeUpdateCheckOutcome {
    data class UpdateAvailable(val update: VerifiedHaokeUpdate) : HaokeUpdateCheckOutcome()
    data class UpToDate(val revision: Long) : HaokeUpdateCheckOutcome()
    data class Failed(val reason: String) : HaokeUpdateCheckOutcome()
}
