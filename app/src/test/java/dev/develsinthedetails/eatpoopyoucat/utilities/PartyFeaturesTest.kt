package dev.develsinthedetails.eatpoopyoucat.utilities

import androidx.compose.ui.graphics.Color
import dev.develsinthedetails.eatpoopyoucat.lan.LanClient
import dev.develsinthedetails.eatpoopyoucat.lan.QrCodeEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyFeaturesTest {

    @Test
    fun promptBankReturnsNonBlankBilingualPromptsWithoutImmediateRepeat() {
        val zh1 = PromptBank.randomPrompt(isChinese = true)
        val zh2 = PromptBank.randomPrompt(isChinese = true)
        assertTrue(zh1.isNotBlank())
        assertTrue(zh2.isNotBlank())
        assertTrue(zh1 != zh2)

        val en1 = PromptBank.randomPrompt(isChinese = false)
        val en2 = PromptBank.randomPrompt(isChinese = false)
        assertTrue(en1.isNotBlank())
        assertTrue(en2.isNotBlank())
        assertTrue(en1 != en2)
    }

    @Test
    fun brushPaletteResolvesLegacyAdaptiveInkAndColorStrokes() {
        assertEquals(8, BrushPalette.colors.size)
        val bg = Color.White
        val pen = Color(0xFF1B1B1F)

        assertEquals(pen, BrushPalette.resolveStrokeColor(BrushPalette.ADAPTIVE_INK_ARGB, false, bg, pen))
        assertEquals(pen, BrushPalette.resolveStrokeColor(0, false, bg, pen))
        assertEquals(bg, BrushPalette.resolveStrokeColor(0xFFE53935.toInt(), true, bg, pen))
        assertEquals(Color(0xFFE53935), BrushPalette.resolveStrokeColor(0xFFE53935.toInt(), false, bg, pen))
    }

    @Test
    fun qrCodeEncoderGeneratesValidVersionAndFinderPatterns() {
        val url = "http://192.168.43.1:8765"
        val matrix = QrCodeEncoder.encode(url)
        assertNotNull(matrix)
        val size = matrix!!.size
        // 24 bytes fits in Version 2 (25x25)
        assertEquals(25, size)
        assertEquals(0x77C4, QrCodeEncoder.formatBitsLevelL(0))

        // Verify top-left 7x7 finder outer border and 3x3 center
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[6][6])
        assertFalse(matrix[1][1])
        assertTrue(matrix[3][3])
        // Fixed dark module
        assertTrue(matrix[size - 8][8])
    }

    @Test
    fun lanClientStrictlyAllowsOnlyPrivateLanHosts() {
        assertTrue(LanClient.isPrivateLanHost("192.168.1.10"))
        assertTrue(LanClient.isPrivateLanHost("10.0.0.5"))
        assertTrue(LanClient.isPrivateLanHost("172.16.4.2"))
        assertTrue(LanClient.isPrivateLanHost("172.31.255.1"))
        assertTrue(LanClient.isPrivateLanHost("169.254.10.20"))
        assertTrue(LanClient.isPrivateLanHost("127.0.0.1"))
        assertTrue(LanClient.isPrivateLanHost("localhost"))

        assertFalse(LanClient.isPrivateLanHost("8.8.8.8"))
        assertFalse(LanClient.isPrivateLanHost("1.1.1.1"))
        assertFalse(LanClient.isPrivateLanHost("172.32.0.1"))
        assertFalse(LanClient.isPrivateLanHost("example.com"))
        assertFalse(LanClient.isPrivateLanHost("haoke.org"))

        assertEquals("http://192.168.43.1:8765", LanClient.normalizeAndValidateLanUrl("192.168.43.1:8765"))
        assertEquals("http://192.168.43.1:8765", LanClient.normalizeAndValidateLanUrl("192.168.43.1"))
        assertNull(LanClient.normalizeAndValidateLanUrl("https://192.168.43.1:8765"))
        assertNull(LanClient.normalizeAndValidateLanUrl("http://8.8.8.8:8765"))
    }
}
