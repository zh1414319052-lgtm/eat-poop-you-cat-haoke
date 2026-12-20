package dev.develsinthedetails.eatpoopyoucat.utilities

import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import dev.develsinthedetails.eatpoopyoucat.data.entriesAreValid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.UUID

class AppLocaleManagerTest {

    @Test
    fun primaryChineseVariantsMapToSimplifiedChinese() {
        val tags = listOf("zh", "zh-CN", "zh-SG", "zh-Hans", "zh-Hans-CN", "zh-Hant", "zh-Hant-TW", "zh-TW", "zh-HK", "zh-MO", "ZH_tw")
        for (tag in tags) {
            assertEquals("Expected zh-CN for $tag", Locale.SIMPLIFIED_CHINESE, AppLocaleManager.resolveLocaleFromTag(tag))
        }
    }

    @Test
    fun primaryEnglishAndOtherLanguagesMapToEnglish() {
        val tags = listOf("en", "en-US", "en-GB", "ja-JP", "ko-KR", "fr-FR", "de-DE", "", null)
        for (tag in tags) {
            assertEquals("Expected English for $tag", Locale.ENGLISH, AppLocaleManager.resolveLocaleFromTag(tag))
        }
    }

    @Test
    fun systemLocaleListUsesFirstItemOnly() {
        assertEquals(
            Locale.ENGLISH,
            AppLocaleManager.resolveLocaleFromList(listOf(Locale.US, Locale.SIMPLIFIED_CHINESE))
        )
        assertEquals(
            Locale.ENGLISH,
            AppLocaleManager.resolveLocaleFromList(listOf(Locale.JAPAN, Locale.TRADITIONAL_CHINESE))
        )
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            AppLocaleManager.resolveLocaleFromList(listOf(Locale.TRADITIONAL_CHINESE, Locale.US))
        )
        assertEquals(
            Locale.ENGLISH,
            AppLocaleManager.resolveLocaleFromList(emptyList())
        )
    }

    @Test
    fun emptyGameEntriesAreInvalid() {
        val game = Game(id = UUID.randomUUID(), timeout = null, turns = null)
        assertFalse(GameWithEntries(game, emptyList()).entriesAreValid())

        val validEntry = Entry(
            id = UUID.randomUUID(),
            playerId = UUID.randomUUID(),
            sequence = 0,
            gameId = game.id,
            timePassed = 0,
            sentence = "A cat drawing a dog"
        )
        assertTrue(GameWithEntries(game, listOf(validEntry)).entriesAreValid())
    }
}
