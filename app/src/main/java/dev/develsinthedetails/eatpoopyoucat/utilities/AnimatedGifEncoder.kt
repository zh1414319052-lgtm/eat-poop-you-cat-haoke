package dev.develsinthedetails.eatpoopyoucat.utilities

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Pure-Kotlin, zero-dependency GIF89a animated image encoder with a deterministic 256-color
 * global color table (6x6x6 RGB cube + 32 grayscale steps + exact app/brush accent colors).
 */
class AnimatedGifEncoder(
    private val width: Int,
    private val height: Int,
    private val frameDelayCentis: Int = 220, // 2.2s per turn frame
) {
    private val paletteR = IntArray(256)
    private val paletteG = IntArray(256)
    private val paletteB = IntArray(256)

    // Precomputed 32x32x32 RGB lookup table for O(1) fast nearest-palette mapping
    private val rgbLookup = ByteArray(32 * 32 * 32)

    init {
        buildPalette()
        buildLookupTable()
    }

    private fun buildPalette() {
        var idx = 0
        // 0..215: 6x6x6 color cube
        val levels = intArrayOf(0, 51, 102, 153, 204, 255)
        for (r in levels) {
            for (g in levels) {
                for (b in levels) {
                    paletteR[idx] = r
                    paletteG[idx] = g
                    paletteB[idx] = b
                    idx++
                }
            }
        }
        // 216..247: 32 smooth grayscale levels for crisp anti-aliased text
        for (i in 0 until 32) {
            val v = (i * 255) / 31
            paletteR[idx] = v
            paletteG[idx] = v
            paletteB[idx] = v
            idx++
        }
        // 248..255: Exact brand & brush accent colors
        val accents = intArrayOf(
            0xA00000, // Header crimson
            0x006E00, // Brand green
            0xE53935, // Brush red
            0xFB8C00, // Brush orange
            0xF9A825, // Brush yellow
            0x43A047, // Brush green
            0x1E88E5, // Brush blue
            0x8E24AA, // Brush purple
        )
        for (rgb in accents) {
            paletteR[idx] = (rgb shr 16) and 0xFF
            paletteG[idx] = (rgb shr 8) and 0xFF
            paletteB[idx] = rgb and 0xFF
            idx++
        }
    }

    private fun buildLookupTable() {
        var outIdx = 0
        for (r5 in 0 until 32) {
            val r = (r5 * 255) / 31
            for (g5 in 0 until 32) {
                val g = (g5 * 255) / 31
                for (b5 in 0 until 32) {
                    val b = (b5 * 255) / 31
                    var bestIdx = 0
                    var bestDist = Int.MAX_VALUE
                    for (i in 0 until 256) {
                        val dr = r - paletteR[i]
                        val dg = g - paletteG[i]
                        val db = b - paletteB[i]
                        val dist = dr * dr + dg * dg + db * db
                        if (dist < bestDist) {
                            bestDist = dist
                            bestIdx = i
                            if (dist == 0) break
                        }
                    }
                    rgbLookup[outIdx++] = bestIdx.toByte()
                }
            }
        }
    }

    fun encode(frames: List<Bitmap>, output: OutputStream) {
        if (frames.isEmpty()) return
        // Header: GIF89a
        output.write("GIF89a".toByteArray(Charsets.US_ASCII))
        // Logical Screen Descriptor
        writeShortLE(output, width)
        writeShortLE(output, height)
        output.write(0xF7) // Global Color Table = 1, 8-bit color res, 256 entries
        output.write(0x00) // Background color index
        output.write(0x00) // Pixel aspect ratio

        // Global Color Table (256 * 3 bytes)
        for (i in 0 until 256) {
            output.write(paletteR[i])
            output.write(paletteG[i])
            output.write(paletteB[i])
        }

        // Netscape 2.0 Application Extension (infinite loop)
        output.write(0x21)
        output.write(0xFF)
        output.write(0x0B)
        output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        output.write(0x03)
        output.write(0x01)
        writeShortLE(output, 0) // loop forever
        output.write(0x00)

        val pixels = IntArray(width * height)
        val indexed = ByteArray(width * height)

        for (frame in frames) {
            val scaled = if (frame.width == width && frame.height == height) {
                frame
            } else {
                Bitmap.createScaledBitmap(frame, width, height, true)
            }
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            if (scaled !== frame) {
                scaled.recycle()
            }
            for (i in pixels.indices) {
                val c = pixels[i]
                val r5 = ((c ushr 16) and 0xFF) ushr 3
                val g5 = ((c ushr 8) and 0xFF) ushr 3
                val b5 = (c and 0xFF) ushr 3
                indexed[i] = rgbLookup[(r5 shl 10) or (g5 shl 5) or b5]
            }

            // Graphic Control Extension
            output.write(0x21)
            output.write(0xF9)
            output.write(0x04)
            output.write(0x04) // Disposal = do not dispose
            writeShortLE(output, frameDelayCentis)
            output.write(0x00) // No transparent index
            output.write(0x00)

            // Image Descriptor
            output.write(0x2C)
            writeShortLE(output, 0)
            writeShortLE(output, 0)
            writeShortLE(output, width)
            writeShortLE(output, height)
            output.write(0x00) // No local color table

            // LZW Image Data (minCodeSize = 8)
            writeLzwData(indexed, output)
        }

        // GIF Trailer
        output.write(0x3B)
        output.flush()
    }

    private fun writeLzwData(indexed: ByteArray, output: OutputStream) {
        val minCodeSize = 8
        output.write(minCodeSize)

        val clearCode = 1 shl minCodeSize // 256
        val eoiCode = clearCode + 1       // 257
        var nextCode = eoiCode + 1        // 258
        var codeSize = minCodeSize + 1    // 9
        var maxCodeForSize = (1 shl codeSize) - 1

        // Open-addressing hash table for fast LZW dictionary lookup (table size = 5003 prime)
        val hashSize = 5003
        val hashKeys = IntArray(hashSize) { -1 }
        val hashValues = IntArray(hashSize)

        fun resetTable() {
            hashKeys.fill(-1)
            nextCode = eoiCode + 1
            codeSize = minCodeSize + 1
            maxCodeForSize = (1 shl codeSize) - 1
        }

        val blockBuf = ByteArray(256)
        var blockLen = 0
        var bitAccum = 0
        var bitCount = 0

        fun flushBlock() {
            if (blockLen > 0) {
                output.write(blockLen)
                output.write(blockBuf, 0, blockLen)
                blockLen = 0
            }
        }

        fun emitByte(b: Int) {
            blockBuf[blockLen++] = b.toByte()
            if (blockLen == 255) {
                flushBlock()
            }
        }

        fun emitCode(code: Int) {
            bitAccum = bitAccum or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                emitByte(bitAccum and 0xFF)
                bitAccum = bitAccum ushr 8
                bitCount -= 8
            }
        }

        emitCode(clearCode)
        var prefix = indexed[0].toInt() and 0xFF

        for (i in 1 until indexed.size) {
            val k = indexed[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            var slot = ((key * 31) and 0x7FFFFFFF) % hashSize
            var found = -1
            while (hashKeys[slot] != -1) {
                if (hashKeys[slot] == key) {
                    found = hashValues[slot]
                    break
                }
                slot++
                if (slot == hashSize) slot = 0
            }

            if (found != -1) {
                prefix = found
            } else {
                emitCode(prefix)
                if (nextCode < 4096) {
                    hashKeys[slot] = key
                    hashValues[slot] = nextCode
                    if (nextCode > maxCodeForSize && codeSize < 12) {
                        codeSize++
                        maxCodeForSize = (1 shl codeSize) - 1
                    }
                    nextCode++
                } else {
                    emitCode(clearCode)
                    resetTable()
                }
                prefix = k
            }
        }

        emitCode(prefix)
        emitCode(eoiCode)
        if (bitCount > 0) {
            emitByte(bitAccum and 0xFF)
        }
        flushBlock()
        output.write(0x00) // Block terminator
    }

    private fun writeShortLE(output: OutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value ushr 8) and 0xFF)
    }

    companion object {
        fun encodeToBytes(frames: List<Bitmap>, width: Int, height: Int, frameDelayCentis: Int = 220): ByteArray {
            val baos = ByteArrayOutputStream()
            AnimatedGifEncoder(width, height, frameDelayCentis).encode(frames, baos)
            return baos.toByteArray()
        }
    }
}
