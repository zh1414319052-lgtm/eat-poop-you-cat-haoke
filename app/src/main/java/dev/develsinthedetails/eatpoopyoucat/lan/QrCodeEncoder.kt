package dev.develsinthedetails.eatpoopyoucat.lan

import kotlin.math.abs
import kotlin.math.max

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Model 2 encoder (Byte mode, ECC Level L, Versions 1..4).
 * Zero third-party dependencies; supports UTF-8 payloads up to 78 bytes (plenty for local LAN URLs).
 */
object QrCodeEncoder {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val maxPayloadBytes: Int,
    )

    private val versions = listOf(
        VersionSpec(version = 1, size = 21, dataCodewords = 19, ecCodewords = 7, maxPayloadBytes = 17),
        VersionSpec(version = 2, size = 25, dataCodewords = 34, ecCodewords = 10, maxPayloadBytes = 32),
        VersionSpec(version = 3, size = 29, dataCodewords = 55, ecCodewords = 15, maxPayloadBytes = 53),
        VersionSpec(version = 4, size = 33, dataCodewords = 80, ecCodewords = 20, maxPayloadBytes = 78),
    )

    /**
     * Encodes [text] into a square boolean matrix where `true` = dark module and `false` = light module.
     * Returns null if [text] is empty or exceeds the 78-byte Version 4-L capacity.
     */
    fun encode(text: String): Array<BooleanArray>? {
        val payload = text.toByteArray(Charsets.UTF_8)
        if (payload.isEmpty()) return null
        val spec = versions.firstOrNull { payload.size <= it.maxPayloadBytes } ?: return null

        val dataCodewords = encodeByteModeCodewords(payload, spec.dataCodewords)
        val ecCodewords = computeReedSolomon(dataCodewords, spec.ecCodewords)
        val allCodewords = IntArray(dataCodewords.size + ecCodewords.size)
        dataCodewords.copyInto(allCodewords, destinationOffset = 0)
        ecCodewords.copyInto(allCodewords, destinationOffset = dataCodewords.size)

        val size = spec.size
        val baseModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        placeFunctionPatterns(spec, baseModules, isFunction)
        placeDataBits(size, allCodewords, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix: Array<BooleanArray>? = null

        for (mask in 0..7) {
            val candidate = Array(size) { r -> baseModules[r].copyOf() }
            applyMask(size, mask, candidate, isFunction)
            placeFormatBits(size, mask, candidate)
            val penalty = evaluatePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }

        return bestMatrix
    }

    private fun encodeByteModeCodewords(payload: ByteArray, capacityBytes: Int): IntArray {
        val bits = ArrayList<Int>(capacityBytes * 8)
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit length (for versions 1..9)
        appendBits(0b0100, 4)
        appendBits(payload.size, 8)
        for (b in payload) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val capacityBits = capacityBytes * 8
        val terminator = minOf(4, capacityBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) {
            bits.add(0)
        }

        val out = IntArray(capacityBytes)
        var byteIndex = 0
        var bitPos = 0
        while (bitPos < bits.size && byteIndex < capacityBytes) {
            var value = 0
            for (k in 0 until 8) {
                value = (value shl 1) or bits[bitPos + k]
            }
            out[byteIndex++] = value
            bitPos += 8
        }

        var padToggle = false
        while (byteIndex < capacityBytes) {
            out[byteIndex++] = if (!padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }
        return out
    }

    private fun gfMul(a: Int, b: Int): Int {
        var x = a and 0xFF
        var y = b and 0xFF
        var result = 0
        repeat(8) {
            if ((y and 1) != 0) result = result xor x
            val hi = x and 0x80
            x = (x shl 1) and 0xFF
            if (hi != 0) x = x xor 0x1D
            y = y ushr 1
        }
        return result
    }

    private fun reedSolomonGenerator(degree: Int): IntArray {
        var poly = intArrayOf(1)
        var root = 1
        repeat(degree) {
            val next = IntArray(poly.size + 1)
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
            root = gfMul(root, 2)
        }
        return poly
    }

    internal fun computeReedSolomon(data: IntArray, ecCount: Int): IntArray {
        val gen = reedSolomonGenerator(ecCount)
        val rem = IntArray(ecCount)
        for (d in data) {
            val factor = (d and 0xFF) xor rem[0]
            for (i in 0 until ecCount - 1) {
                rem[i] = rem[i + 1]
            }
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    private fun placeFunctionPatterns(
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
    ) {
        val size = spec.size

        // Finder patterns + 1-module white separator
        fun placeFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r in 0 until size && c in 0 until size) {
                        isFunction[r][c] = true
                        val inPattern = dr in 0..6 && dc in 0..6
                        val dist = max(abs(dr - 3), abs(dc - 3))
                        modules[r][c] = inPattern && (dist == 3 || dist <= 1)
                    }
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        // Timing patterns
        for (i in 0 until size) {
            if (!isFunction[6][i]) {
                isFunction[6][i] = true
                modules[6][i] = (i % 2 == 0)
            }
            if (!isFunction[i][6]) {
                isFunction[i][6] = true
                modules[i][6] = (i % 2 == 0)
            }
        }

        // Alignment pattern (Versions 2..4 have a single alignment pattern at (size - 7, size - 7))
        if (spec.version >= 2) {
            val center = size - 7
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val r = center + dr
                    val c = center + dc
                    isFunction[r][c] = true
                    modules[r][c] = max(abs(dr), abs(dc)) != 1
                }
            }
        }

        // Fixed dark module
        isFunction[size - 8][8] = true
        modules[size - 8][8] = true

        // Reserve format information areas
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8][i] = true
                isFunction[i][8] = true
            }
        }
        for (i in size - 8 until size) {
            isFunction[8][i] = true
        }
        for (i in size - 7 until size) {
            isFunction[i][8] = true
        }
    }

    private fun placeDataBits(
        size: Int,
        codewords: IntArray,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
    ) {
        val totalBits = codewords.size * 8
        var bitIdx = 0
        var upward = true
        var right = size - 1

        while (right >= 1) {
            if (right == 6) right--
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = right - dx
                    if (!isFunction[r][c]) {
                        val bit = if (bitIdx < totalBits) {
                            val cw = codewords[bitIdx ushr 3]
                            ((cw ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[r][c] = bit
                        bitIdx++
                    }
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun applyMask(
        size: Int,
        mask: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
    ) {
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                    6 -> (((r * c) % 2) + ((r * c) % 3)) % 2 == 0
                    7 -> (((r + c) % 2) + ((r * c) % 3)) % 2 == 0
                    else -> false
                }
                if (invert) {
                    modules[r][c] = !modules[r][c]
                }
            }
        }
    }

    internal fun formatBitsLevelL(mask: Int): Int {
        val data = (0b01 shl 3) or (mask and 0x7)
        var d = data shl 10
        for (i in 4 downTo 0) {
            if (((d ushr (i + 10)) and 1) != 0) {
                d = d xor (0x537 shl i)
            }
        }
        return ((data shl 10) or d) xor 0x5412
    }

    private fun placeFormatBits(size: Int, mask: Int, modules: Array<BooleanArray>) {
        val bits = formatBitsLevelL(mask)

        fun bitAt(pos: Int): Boolean = ((bits ushr pos) and 1) != 0

        // Copy 1: around top-left finder
        for (i in 0..5) {
            modules[8][i] = bitAt(14 - i)
        }
        modules[8][7] = bitAt(8)
        modules[8][8] = bitAt(7)
        modules[7][8] = bitAt(6)
        for (i in 0..5) {
            modules[5 - i][8] = bitAt(5 - i)
        }

        // Copy 2: bottom-left vertical + top-right horizontal
        for (i in 0..6) {
            modules[size - 1 - i][8] = bitAt(14 - i)
        }
        for (i in 0..7) {
            modules[8][size - 1 - i] = bitAt(i)
        }
    }

    private fun evaluatePenalty(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        // Rule 1: adjacent runs of 5+ same-colored modules in rows and columns
        for (r in 0 until size) {
            var runColor = modules[r][0]
            var runLen = 1
            for (c in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runColor = modules[0][c]
            var runLen = 1
            for (r in 1 until size) {
                if (modules[r][c] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[r][c]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks of same color
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (color == modules[r][c + 1] &&
                    color == modules[r + 1][c] &&
                    color == modules[r + 1][c + 1]
                ) {
                    penalty += 3
                }
            }
        }

        // Rule 4: balance of dark vs light modules
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (modules[r][c]) darkCount++
            }
        }
        val total = size * size
        val percent = (darkCount * 100) / total
        val deviation = abs(percent - 50) / 5
        penalty += deviation * 10

        return penalty
    }
}
