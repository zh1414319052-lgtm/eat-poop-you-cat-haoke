package dev.develsinthedetails.eatpoopyoucat.updates

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import dev.develsinthedetails.eatpoopyoucat.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.util.Locale

/**
 * Persisted reminder / anti-rollback state store interface (allows deterministic pure-JVM testing).
 */
interface HaokeUpdateStateStore {
    fun getMaxRevision(): Long
    fun getRevisionDigest(): String?
    fun saveCheckpoint(revision: Long, digest: String): Boolean
    fun getLastCheckAttemptMs(): Long
    fun setLastCheckAttemptMs(ms: Long)
    fun getAcknowledgedVersionCode(): Long
    fun setAcknowledgedVersionCode(versionCode: Long): Boolean
    fun getIgnoredVersionCode(): Long
    fun setIgnoredVersionCode(versionCode: Long): Boolean
    fun getSnoozedVersionCode(): Long
    fun getSnoozedUntilMs(): Long
    fun setSnoozed(versionCode: Long, untilMs: Long): Boolean
}

class SharedPrefsUpdateStateStore(
    private val prefs: SharedPreferences,
    private val keyPrefix: String,
) : HaokeUpdateStateStore {
    override fun getMaxRevision(): Long = prefs.getLong("${keyPrefix}max_rev", -1L)
    override fun getRevisionDigest(): String? = prefs.getString("${keyPrefix}rev_digest", null)
    override fun saveCheckpoint(revision: Long, digest: String): Boolean =
        prefs.edit()
            .putLong("${keyPrefix}max_rev", revision)
            .putString("${keyPrefix}rev_digest", digest)
            .commit()

    override fun getLastCheckAttemptMs(): Long = prefs.getLong("${keyPrefix}last_attempt", 0L)
    override fun setLastCheckAttemptMs(ms: Long) {
        prefs.edit().putLong("${keyPrefix}last_attempt", ms).apply()
    }

    override fun getAcknowledgedVersionCode(): Long = prefs.getLong("${keyPrefix}ack_ver", 0L)
    override fun setAcknowledgedVersionCode(versionCode: Long): Boolean =
        prefs.edit().putLong("${keyPrefix}ack_ver", versionCode).commit()

    override fun getIgnoredVersionCode(): Long = prefs.getLong("${keyPrefix}ign_ver", 0L)
    override fun setIgnoredVersionCode(versionCode: Long): Boolean =
        prefs.edit().putLong("${keyPrefix}ign_ver", versionCode).commit()

    override fun getSnoozedVersionCode(): Long = prefs.getLong("${keyPrefix}snz_ver", 0L)
    override fun getSnoozedUntilMs(): Long = prefs.getLong("${keyPrefix}snz_until", 0L)
    override fun setSnoozed(versionCode: Long, untilMs: Long): Boolean =
        prefs.edit()
            .putLong("${keyPrefix}snz_ver", versionCode)
            .putLong("${keyPrefix}snz_until", untilMs)
            .commit()
}

/**
 * Pure policy helper for deciding whether a verified update should auto-present to the user.
 */
object HaokeUpdatePromptPolicy {
    const val DEBOUNCE_MS: Long = 60_000L
    const val SNOOZE_DURATION_MS: Long = 24L * 60L * 60L * 1000L
    val FOREGROUND_RETRY_DELAYS_MS: List<Long> = listOf(60_000L, 5L * 60_000L)

    fun isDebounced(store: HaokeUpdateStateStore, nowMs: Long): Boolean {
        val last = store.getLastCheckAttemptMs()
        return last > 0L && (nowMs - last) in 0 until DEBOUNCE_MS
    }

    fun shouldAutoPresent(
        update: VerifiedHaokeUpdate,
        store: HaokeUpdateStateStore,
        nowMs: Long,
    ): Boolean {
        val vc = update.versionCode
        if (store.getIgnoredVersionCode() == vc) return false
        val snoozedVer = store.getSnoozedVersionCode()
        if (snoozedVer == vc && nowMs < store.getSnoozedUntilMs()) return false
        if (snoozedVer != vc && store.getAcknowledgedVersionCode() >= vc) return false
        return true
    }

    fun recordPresentedBoundary(
        update: VerifiedHaokeUpdate,
        store: HaokeUpdateStateStore,
        manual: Boolean,
    ): Boolean {
        if (manual) return true
        // Clear any expired snooze for this version and persist acknowledgement fail-closed
        if (store.getSnoozedVersionCode() == update.versionCode) {
            store.setSnoozed(0L, 0L)
        }
        return store.setAcknowledgedVersionCode(update.versionCode)
    }

    fun recordLater(update: VerifiedHaokeUpdate, store: HaokeUpdateStateStore, nowMs: Long) {
        store.setAcknowledgedVersionCode(update.versionCode)
        store.setSnoozed(update.versionCode, nowMs + SNOOZE_DURATION_MS)
    }

    fun recordIgnore(update: VerifiedHaokeUpdate, store: HaokeUpdateStateStore) {
        store.setIgnoredVersionCode(update.versionCode)
    }
}

/**
 * Single-flight Android lifecycle-safe Haoke signed update manager.
 */
object HaokeUpdateManager {

    private val mutex = Mutex()

    fun readInstalledAppInfo(context: Context): HaokeInstalledAppInfo {
        val appCtx = context.applicationContext
        val pkgName = appCtx.packageName
        val pm = appCtx.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val pkgInfo = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkgName, flags)
            }
        }.getOrNull()

        val versionCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode
            else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else {
            BuildConfig.VERSION_CODE.toLong()
        }
        val versionName = pkgInfo?.versionName ?: BuildConfig.VERSION_NAME

        val certBytes = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
                    ?: pkgInfo.signingInfo?.signingCertificateHistory?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
        } else null

        val certSha256 = certBytes?.let { bytes ->
            MessageDigest.getInstance("SHA-256").digest(bytes)
                .joinToString("") { "%02x".format(it) }
                .lowercase(Locale.ROOT)
        }.orEmpty()

        return HaokeInstalledAppInfo(
            softwareId = HaokeUpdateClient.SOFTWARE_ID,
            applicationId = pkgName,
            channel = BuildConfig.HAOKE_UPDATE_CHANNEL,
            versionCode = versionCode,
            versionName = versionName,
            signingCertificateSha256 = certSha256,
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
        )
    }

    fun stateStore(context: Context, info: HaokeInstalledAppInfo): HaokeUpdateStateStore {
        val prefs = context.applicationContext.getSharedPreferences(
            "haoke_signed_updates_v1",
            Context.MODE_PRIVATE
        )
        val certShort = info.signingCertificateSha256.take(16)
        val prefix = "${info.applicationId}_${info.channel}_${certShort}_"
        return SharedPrefsUpdateStateStore(prefs, prefix)
    }

    suspend fun checkForUpdates(
        context: Context,
        manual: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): HaokeUpdateCheckOutcome? {
        val info = readInstalledAppInfo(context)
        val store = stateStore(context, info)

        return mutex.withLock {
            if (!manual && HaokeUpdatePromptPolicy.isDebounced(store, nowMs)) {
                return@withLock null
            }
            store.setLastCheckAttemptMs(nowMs)

            val rawRes = try {
                HaokeUpdateClient.fetchRawEnvelope(info.applicationId, info.channel)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }

            val rawBytes = rawRes.getOrElse { err ->
                return@withLock HaokeUpdateCheckOutcome.Failed(err.message ?: "Network error")
            }

            val (outcome, checkpoint) = HaokeUpdateClient.validateEnvelope(
                envelopeBytes = rawBytes,
                installed = info,
                nowEpochMs = nowMs,
                persistedMaxRevision = store.getMaxRevision(),
                persistedRevisionDigest = store.getRevisionDigest(),
            )

            if (checkpoint != null) {
                val saved = store.saveCheckpoint(checkpoint.first, checkpoint.second)
                if (!saved) {
                    return@withLock HaokeUpdateCheckOutcome.Failed("State persistence failed")
                }
            }
            outcome
        }
    }

    /**
     * Synchronous presentation boundary: returns true iff the dialog may be opened now.
     */
    fun markPresentOrSkip(
        context: Context,
        update: VerifiedHaokeUpdate,
        manual: Boolean,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val info = readInstalledAppInfo(context)
        val store = stateStore(context, info)
        if (!manual && !HaokeUpdatePromptPolicy.shouldAutoPresent(update, store, nowMs)) {
            return false
        }
        return HaokeUpdatePromptPolicy.recordPresentedBoundary(update, store, manual)
    }

    fun onUserLater(context: Context, update: VerifiedHaokeUpdate) {
        val info = readInstalledAppInfo(context)
        val store = stateStore(context, info)
        HaokeUpdatePromptPolicy.recordLater(update, store, System.currentTimeMillis())
    }

    fun onUserIgnore(context: Context, update: VerifiedHaokeUpdate) {
        val info = readInstalledAppInfo(context)
        val store = stateStore(context, info)
        HaokeUpdatePromptPolicy.recordIgnore(update, store)
    }
}
