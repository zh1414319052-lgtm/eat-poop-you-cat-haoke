package dev.develsinthedetails.eatpoopyoucat.utilities

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Resolves the app UI locale strictly from the first item of the OS system language preference list.
 *
 * Rules:
 * - Primary language subtag == "zh" (including zh-CN, zh-SG, zh-Hans, zh-Hant, zh-TW, zh-HK, zh-MO) -> Simplified Chinese (zh-CN)
 * - Primary language subtag == "en" (any English region/variant) -> English (en)
 * - Any other primary language or unavailable locale -> English (en)
 *
 * Subsequent fallback languages in the system list are intentionally ignored so e.g. [en-US, zh-CN]
 * and [ja-JP, zh-TW] always resolve to English, while [zh-TW, en-US] resolves to Simplified Chinese.
 */
object AppLocaleManager {

    private val SIMPLIFIED_CHINESE: Locale = Locale.SIMPLIFIED_CHINESE
    private val ENGLISH: Locale = Locale.ENGLISH

    fun getSystemPrimaryLocale(): Locale? {
        return try {
            val config = Resources.getSystem().configuration
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val locales = config.locales
                if (!locales.isEmpty) locales.get(0) else null
            } else {
                @Suppress("DEPRECATION")
                config.locale
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun resolveLocaleFromTag(languageTag: String?): Locale {
        if (languageTag.isNullOrBlank()) return ENGLISH
        val primarySubtag = languageTag
            .trim()
            .replace('_', '-')
            .substringBefore('-')
            .lowercase(Locale.ROOT)
        return if (primarySubtag == "zh") SIMPLIFIED_CHINESE else ENGLISH
    }

    fun resolveLocale(primaryLocale: Locale?): Locale {
        if (primaryLocale == null) return ENGLISH
        val lang = primaryLocale.language.lowercase(Locale.ROOT)
        if (lang.isNotBlank()) {
            return if (lang == "zh") SIMPLIFIED_CHINESE else ENGLISH
        }
        return resolveLocaleFromTag(primaryLocale.toLanguageTag())
    }

    fun resolveLocaleFromList(locales: List<Locale>): Locale {
        return resolveLocale(locales.firstOrNull())
    }

    fun resolvedLocale(): Locale = resolveLocale(getSystemPrimaryLocale())

    fun isChinese(): Boolean = resolvedLocale().language.equals("zh", ignoreCase = true)

    fun metadataDirectoryName(): String = if (isChinese()) "zh-CN" else "en-US"

    fun wrapContext(base: Context): Context {
        val targetLocale = resolvedLocale()
        Locale.setDefault(targetLocale)
        // Use a fresh Configuration with uiMode = 0 so DayNight, fontScale, and density continue
        // following the OS dynamically instead of freezing launch-time uiMode.
        val config = Configuration()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(targetLocale))
        } else {
            @Suppress("DEPRECATION")
            config.setLocale(targetLocale)
        }
        return base.createConfigurationContext(config)
    }

    fun applyToResources(context: Context) {
        val targetLocale = resolvedLocale()
        Locale.setDefault(targetLocale)
        val res = context.resources
        val config = Configuration(res.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(targetLocale))
        } else {
            @Suppress("DEPRECATION")
            config.setLocale(targetLocale)
        }
        @Suppress("DEPRECATION")
        res.updateConfiguration(config, res.displayMetrics)
    }
}
