package dev.develsinthedetails.eatpoopyoucat.utilities

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.EntryType
import dev.develsinthedetails.eatpoopyoucat.data.Resolution
import dev.develsinthedetails.eatpoopyoucat.data.type
import dev.develsinthedetails.eatpoopyoucat.ui.previousgames.PreviewData
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissLightObsidian
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissLightVermilion
import dev.develsinthedetails.eatpoopyoucat.ui.theme.md_theme_light_drawing_background
import dev.develsinthedetails.eatpoopyoucat.ui.theme.md_theme_light_drawing_pen
import dev.develsinthedetails.eatpoopyoucat.viewmodels.DrawViewModel
import java.util.Date
import kotlin.math.max

class ImageExport(
    private val entries: List<Entry>,
    private val appIcon: Bitmap,
    private val appName: String,
    private val bottomBlurb: String,
    private val roundSentenceFormatter: (Int) -> String = { "#$it" },
    private val roundDrawingFormatter: (Int) -> String = { "#$it" },
    private val entryStampLabelsProvider: (Entry) -> List<String> = { emptyList() },
) {

    private val penColor = md_theme_light_drawing_pen
    private val eraseColor = md_theme_light_drawing_background
    private val headerBgColor = SwissLightObsidian.toArgb()
    private val dividerColor = Color(0xFFE5E8EE).toArgb()
    private val subtitleColor = Color(0xFF6B7280).toArgb()
    private val sentenceBgColor = Color(0xFFF5F6F8).toArgb()
    private val stampBgColor = Color(0xFFFDECEC).toArgb()
    private val stampTextColor = Color(0xFFB91C1C).toArgb()

    fun makeBitmap(): Bitmap {
        val sortedEntries = entries.sortedBy { it.sequence }
        val bitmaps = mutableListOf<Bitmap>()
        bitmaps.add(headerBitmap(WIDTH))
        val background = Paint().apply {
            color = eraseColor.toArgb()
        }

        val firstDate = sortedEntries.firstOrNull()?.createdAt
        if (firstDate != null) {
            val dateText = firstDate.localDate()
            if (dateText.isNotBlank()) {
                bitmaps.add(sentenceBitmap(dateText, WIDTH, center = true, shaded = false))
            }
        }

        sortedEntries.forEachIndexed { index, entry ->
            val turnNo = index + 1
            val badge = when (entry.type) {
                EntryType.Sentence -> roundSentenceFormatter(turnNo)
                EntryType.Drawing -> roundDrawingFormatter(turnNo)
                else -> ""
            }
            if (badge.isNotBlank()) {
                bitmaps.add(roundHeaderBitmap(badge, WIDTH))
            }
            if (entry.type == EntryType.Sentence && !entry.sentence.isNullOrBlank()) {
                bitmaps.add(sentenceBitmap(entry.sentence, WIDTH, shaded = true))
            }
            if (entry.type == EntryType.Drawing && entry.drawing != null) {
                bitmaps.add(drawingBitmap(entry.drawing, WIDTH))
            }
            val stamps = entryStampLabelsProvider(entry)
            if (stamps.isNotEmpty()) {
                bitmaps.add(stampsBitmap(stamps, WIDTH))
            }
            if (entry.createdAt != null || !entry.localPlayerName.isNullOrBlank()) {
                bitmaps.add(metadataBitmap(entry.createdAt, entry.localPlayerName, WIDTH))
            }
            bitmaps.add(dividerBitmap(WIDTH))
        }
        bitmaps.add(footerBitmap(WIDTH))
        val totalHeight = bitmaps.sumOf { it.height }.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), totalHeight.toFloat(), background)
        var currentY = 0
        bitmaps.forEach { part ->
            canvas.drawBitmap(part, 0f, currentY.toFloat(), null)
            currentY += part.height
            part.recycle()
        }

        return bitmap
    }

    /**
     * Generates one crisp self-contained story card per turn (used for multi-PNG sharing and GIF frames).
     */
    fun makeCardBitmaps(cardWidth: Int = CARD_WIDTH, cardHeight: Int = CARD_HEIGHT): List<Bitmap> {
        val sortedEntries = entries.sortedBy { it.sequence }
        if (sortedEntries.isEmpty()) return emptyList()
        val total = sortedEntries.size
        val bgPaint = Paint().apply { color = eraseColor.toArgb() }
        val header = headerBitmap(cardWidth)
        val footer = footerBitmap(cardWidth)

        return try {
            sortedEntries.mapIndexed { index, entry ->
                val turnNo = index + 1
                val card = Bitmap.createBitmap(cardWidth, cardHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(card)
                canvas.drawRect(0f, 0f, cardWidth.toFloat(), cardHeight.toFloat(), bgPaint)

                // Top header + bottom footer
                canvas.drawBitmap(header, 0f, 0f, null)
                val footerTop = (cardHeight - footer.height).coerceAtLeast(header.height)
                canvas.drawBitmap(footer, 0f, footerTop.toFloat(), null)

                var y = header.height + PADDING
                val badge = when (entry.type) {
                    EntryType.Sentence -> "${roundSentenceFormatter(turnNo)} ($turnNo/$total)"
                    EntryType.Drawing -> "${roundDrawingFormatter(turnNo)} ($turnNo/$total)"
                    else -> "$turnNo/$total"
                }
                val roundBmp = roundHeaderBitmap(badge, cardWidth)
                canvas.drawBitmap(roundBmp, 0f, y.toFloat(), null)
                y += roundBmp.height
                roundBmp.recycle()

                val stamps = entryStampLabelsProvider(entry)
                val stampsBmp = if (stamps.isNotEmpty()) stampsBitmap(stamps, cardWidth) else null
                val metaBmp = if (entry.createdAt != null || !entry.localPlayerName.isNullOrBlank()) {
                    metadataBitmap(entry.createdAt, entry.localPlayerName, cardWidth)
                } else {
                    null
                }
                val reservedBottom = (stampsBmp?.height ?: 0) + (metaBmp?.height ?: 0) + PADDING
                val contentBottom = (footerTop - reservedBottom).coerceAtLeast(y + 100)
                val availHeight = (contentBottom - y).coerceAtLeast(80)

                if (entry.type == EntryType.Drawing && entry.drawing != null) {
                    val drawSide = minOf(cardWidth - PADDING * 4, availHeight).coerceAtLeast(80)
                    val drawBmp = drawingBitmap(entry.drawing, drawSide)
                    val left = (cardWidth - drawSide) / 2f
                    val top = y + (availHeight - drawSide) / 2f
                    canvas.drawBitmap(drawBmp, left, top, null)
                    drawBmp.recycle()
                } else if (!entry.sentence.isNullOrBlank()) {
                    val textPaint = TextPaint().apply {
                        color = Color.Black.toArgb()
                        textSize = (cardWidth * 0.056f).coerceIn(26f, 40f)
                        isFakeBoldText = true
                        isAntiAlias = true
                    }
                    val sl = staticLayout(
                        entry.sentence,
                        textPaint,
                        Layout.Alignment.ALIGN_CENTER,
                        textWidth = (cardWidth - PADDING * 8).coerceAtLeast(160)
                    )
                    val boxHeight = (sl.height + PADDING * 6).coerceAtMost(availHeight)
                    val boxTop = y + (availHeight - boxHeight) / 2f
                    val boxPaint = Paint().apply {
                        color = sentenceBgColor
                        isAntiAlias = true
                    }
                    canvas.drawRoundRect(
                        PADDING * 2.5f,
                        boxTop,
                        cardWidth - PADDING * 2.5f,
                        boxTop + boxHeight,
                        22f,
                        22f,
                        boxPaint
                    )
                    canvas.save()
                    canvas.translate(PADDING * 4f, boxTop + (boxHeight - sl.height) / 2f)
                    sl.draw(canvas)
                    canvas.restore()
                }

                var bottomCursor = footerTop - PADDING
                if (metaBmp != null) {
                    bottomCursor -= metaBmp.height
                    canvas.drawBitmap(metaBmp, 0f, bottomCursor.toFloat(), null)
                    metaBmp.recycle()
                }
                if (stampsBmp != null) {
                    bottomCursor -= stampsBmp.height
                    canvas.drawBitmap(stampsBmp, 0f, bottomCursor.toFloat(), null)
                    stampsBmp.recycle()
                }
                card
            }
        } finally {
            header.recycle()
            footer.recycle()
        }
    }

    private fun dividerBitmap(targetWidth: Int): Bitmap {
        val height = 16
        val tmpBitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        val paint = Paint().apply {
            color = dividerColor
            strokeWidth = 2f
        }
        tmpCanvas.drawLine(
            PADDING * 2f,
            height / 2f,
            targetWidth - PADDING * 2f,
            height / 2f,
            paint
        )
        return tmpBitmap
    }

    private fun roundHeaderBitmap(label: String, targetWidth: Int): Bitmap {
        val textPaint = TextPaint().apply {
            color = SwissLightVermilion.toArgb()
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val sl = staticLayout(label, textPaint, Layout.Alignment.ALIGN_NORMAL, textWidth = targetWidth - PADDING * 4)
        val height = sl.height + PADDING * 2
        val tmpBitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 2f, PADDING.toFloat())
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        return tmpBitmap
    }

    private fun stampsBitmap(stamps: List<String>, targetWidth: Int): Bitmap {
        val text = stamps.joinToString("   ")
        val textPaint = TextPaint().apply {
            color = stampTextColor
            textSize = 19f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val sl = staticLayout(text, textPaint, Layout.Alignment.ALIGN_CENTER, textWidth = targetWidth - PADDING * 6)
        val height = sl.height + PADDING * 2
        val tmpBitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        val bgPaint = Paint().apply {
            color = stampBgColor
            isAntiAlias = true
        }
        tmpCanvas.drawRoundRect(
            PADDING * 2f,
            PADDING * 0.4f,
            targetWidth - PADDING * 2f,
            height - PADDING * 0.4f,
            14f,
            14f,
            bgPaint
        )
        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 3f, (height - sl.height) / 2f)
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        return tmpBitmap
    }

    private fun metadataBitmap(createdAt: Date?, playerName: String?, targetWidth: Int): Bitmap {
        val textPaint = TextPaint().apply {
            color = subtitleColor
            textSize = 18f
            isAntiAlias = true
        }
        val dateText = createdAt.localTimestamp()
        val label = listOfNotNull(
            playerName?.takeIf { it.isNotBlank() },
            dateText.takeIf { it.isNotBlank() }
        ).joinToString(" · ")

        val sl = staticLayout(
            label.ifBlank { "—" },
            textPaint,
            Layout.Alignment.ALIGN_OPPOSITE,
            textWidth = targetWidth - PADDING * 4
        )

        val textHeight = sl.height + PADDING * 2
        val tmpBitmap = Bitmap.createBitmap(targetWidth, textHeight, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)

        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 2f, PADDING.toFloat())
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        return tmpBitmap
    }

    private fun headerBitmap(targetWidth: Int): Bitmap {
        val textPaint = TextPaint().apply {
            color = Color.White.toArgb()
            textSize = (targetWidth * 0.052f).coerceIn(28f, 38f)
            isFakeBoldText = true
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = headerBgColor
        }
        val iconSize = minOf((targetWidth * 0.12f).toInt(), appIcon.width, appIcon.height).coerceIn(44, 84)
        val scaledIcon = if (appIcon.width != iconSize || appIcon.height != iconSize) {
            Bitmap.createScaledBitmap(appIcon, iconSize, iconSize, true)
        } else {
            null
        }
        val iconToDraw = scaledIcon ?: appIcon

        val textWidth = (targetWidth - PADDING * 5 - iconSize).coerceAtLeast(140)
        val sl = staticLayout(
            appName,
            textPaint,
            Layout.Alignment.ALIGN_CENTER,
            textWidth = textWidth
        )
        val height = max(iconSize + PADDING * 2, sl.height + PADDING * 3)
        val textTop = (height - sl.height) / 2f
        val iconTop = (height - iconSize) / 2f

        val tmpBitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        tmpCanvas.drawRect(0f, 0f, targetWidth.toFloat(), height.toFloat(), headerPaint)
        tmpCanvas.drawBitmap(iconToDraw, PADDING * 2f, iconTop, null)
        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 3f + iconSize, textTop)
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        scaledIcon?.recycle()
        return tmpBitmap
    }

    private fun drawingBitmap(drawing: ByteArray, side: Int): Bitmap {
        val tmpBitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        val bgPaint = Paint().apply { color = eraseColor.toArgb() }
        tmpCanvas.drawRect(0f, 0f, side.toFloat(), side.toFloat(), bgPaint)
        val targetResolution = Resolution(side, side)

        val borderPaint = Paint().apply {
            color = Color(0xFFCCCCCC).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val penPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }
        val dotPaint = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val lines = DrawingDecodeCache.decode(drawing)
        lines.forEach { line ->
            val rawStroke = line.properties.strokeWidth.takeIf { it > 0f }
                ?: if (line.properties.eraseMode) ERASE_STROKE else PEN_STROKE
            val stroke = DrawViewModel.scaleStroke(targetResolution, line.resolution, rawStroke)
            val colorInt = BrushPalette.resolveExportColorArgb(
                storedColorArgb = line.properties.color,
                eraseMode = line.properties.eraseMode,
                exportBackgroundArgb = eraseColor.toArgb(),
                exportPenArgb = penColor.toArgb()
            )
            val scaledPath = DrawViewModel.scalePath(line.toPath(), targetResolution, line.resolution)
            val isSinglePoint = line.lineSegments.size == 2 &&
                line.lineSegments[0] == line.lineSegments[1]

            if (isSinglePoint) {
                val bounds = scaledPath.getBounds()
                dotPaint.color = colorInt
                tmpCanvas.drawCircle(bounds.left, bounds.top, stroke / 2f, dotPaint)
            } else {
                penPaint.color = colorInt
                penPaint.strokeWidth = stroke
                tmpCanvas.drawPath(scaledPath.asAndroidPath(), penPaint)
            }
        }
        tmpCanvas.drawRect(
            2f,
            2f,
            (side - 2).toFloat(),
            (side - 2).toFloat(),
            borderPaint
        )
        return tmpBitmap
    }

    private fun sentenceBitmap(
        sentence: String,
        targetWidth: Int,
        center: Boolean = false,
        shaded: Boolean = false,
    ): Bitmap {
        val textPaint = TextPaint().apply {
            color = Color.Black.toArgb()
            textSize = 28f
            isAntiAlias = true
        }

        val textLayout =
            if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val sl = staticLayout(sentence, textPaint, textLayout, textWidth = targetWidth - PADDING * 5)

        val textHeight = sl.height + PADDING * 3
        val tmpBitmap = Bitmap.createBitmap(targetWidth, textHeight, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)

        if (shaded) {
            val bgPaint = Paint().apply {
                color = sentenceBgColor
                isAntiAlias = true
            }
            tmpCanvas.drawRoundRect(
                PADDING * 1.5f,
                PADDING * 0.5f,
                targetWidth - PADDING * 1.5f,
                textHeight - PADDING * 0.5f,
                16f,
                16f,
                bgPaint
            )
        }

        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 2.5f, (textHeight - sl.height) / 2f)
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        return tmpBitmap
    }

    private fun footerBitmap(targetWidth: Int): Bitmap {
        val footerPaint = Paint().apply {
            color = headerBgColor
        }

        val textPaint = TextPaint().apply {
            color = Color.White.toArgb()
            textSize = (targetWidth * 0.032f).coerceIn(18f, 22f)
            isFakeBoldText = true
            isAntiAlias = true
        }

        val sl = staticLayout(bottomBlurb, textPaint, Layout.Alignment.ALIGN_CENTER, textWidth = targetWidth - PADDING * 4)

        val height = sl.height + PADDING * 3
        val tmpBitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val tmpCanvas = Canvas(tmpBitmap)
        tmpCanvas.drawRect(0f, 0f, targetWidth.toFloat(), height.toFloat(), footerPaint)
        tmpCanvas.save()
        tmpCanvas.translate(PADDING * 2f, (height - sl.height) / 2f)
        sl.draw(tmpCanvas)
        tmpCanvas.restore()
        return tmpBitmap
    }

    companion object {
        const val WIDTH = 640
        const val CARD_WIDTH = 720
        const val CARD_HEIGHT = 860
        const val GIF_WIDTH = 500
        const val GIF_HEIGHT = 600
        const val PEN_STROKE = 12f
        const val ERASE_STROKE = 48f
        const val PADDING = 10

        private fun staticLayout(
            text: String,
            tp: TextPaint,
            textLayout: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
            textWidth: Int = WIDTH - PADDING * 5,
            spacingAddition: Float = 4f,
            spacingMultiplier: Float = 1.1f,
            includePadding: Boolean = false
        ): StaticLayout {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StaticLayout.Builder.obtain(text, 0, text.length, tp, textWidth.coerceAtLeast(1))
                    .setAlignment(textLayout)
                    .setLineSpacing(spacingAddition, spacingMultiplier)
                    .setIncludePad(includePadding)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                StaticLayout(
                    text,
                    tp,
                    textWidth.coerceAtLeast(1),
                    textLayout,
                    spacingMultiplier,
                    spacingAddition,
                    includePadding
                )
            }
        }
    }
}

@Preview
@Composable
fun SharePreview() {
    val appName = stringResource(id = R.string.app_name)
    val option = BitmapFactory.Options()
    option.inPreferredConfig = Bitmap.Config.ARGB_8888
    val appIcon = getBitmapFromVectorDrawable(LocalContext.current, R.mipmap.ic_launcher_round)
    val isAvalibleOnFDroidAndGooglePlay =
        stringResource(id = R.string.is_avalible_on_f_droid_and_google_play, appName)
    val ie = ImageExport(PreviewData.entries, appIcon, appName, isAvalibleOnFDroidAndGooglePlay)
    Image(bitmap = ie.makeBitmap().asImageBitmap(), null)
}
