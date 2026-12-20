package dev.develsinthedetails.eatpoopyoucat.utilities

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

data class BrushColorOption(
    val argb: Int,
    val isAdaptiveInk: Boolean = false,
)

/**
 * Curated 8-color vector brush palette.
 * Color.Black.toArgb() (0xFF000000) serves as the theme-adaptive primary ink so both legacy
 * monochrome drawings and newly drawn primary strokes stay crisp in Light and Dark themes.
 */
object BrushPalette {
    val ADAPTIVE_INK_ARGB: Int = Color.Black.toArgb()

    val colors: List<BrushColorOption> = listOf(
        BrushColorOption(ADAPTIVE_INK_ARGB, isAdaptiveInk = true),
        BrushColorOption(0xFFE53935.toInt()), // Crimson Red
        BrushColorOption(0xFFFB8C00.toInt()), // Tangerine Orange
        BrushColorOption(0xFFF9A825.toInt()), // Amber Yellow
        BrushColorOption(0xFF43A047.toInt()), // Emerald Green
        BrushColorOption(0xFF1E88E5.toInt()), // Sky Blue
        BrushColorOption(0xFF8E24AA.toInt()), // Royal Purple
        BrushColorOption(0xFF795548.toInt()), // Warm Brown
    )

    fun resolveStrokeColor(
        storedColorArgb: Int,
        eraseMode: Boolean,
        canvasBackground: Color,
        adaptivePenColor: Color,
    ): Color {
        if (eraseMode) return canvasBackground
        return if (storedColorArgb == ADAPTIVE_INK_ARGB || storedColorArgb == 0) {
            adaptivePenColor
        } else {
            Color(storedColorArgb)
        }
    }

    fun resolveExportColorArgb(
        storedColorArgb: Int,
        eraseMode: Boolean,
        exportBackgroundArgb: Int,
        exportPenArgb: Int,
    ): Int {
        if (eraseMode) return exportBackgroundArgb
        return if (storedColorArgb == ADAPTIVE_INK_ARGB || storedColorArgb == 0) {
            exportPenArgb
        } else {
            storedColorArgb
        }
    }
}
