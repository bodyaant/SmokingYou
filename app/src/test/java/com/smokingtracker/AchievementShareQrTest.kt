package com.smokingtracker

import com.smokingtracker.ui.achievements.share.GITHUB_QR_MATRIX
import com.smokingtracker.ui.achievements.share.SMOKING_YOU_GITHUB_URL
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs
import kotlin.math.max

class AchievementShareQrTest {

    @Test
    fun qrMatrixHasValidVersion3Structure() {
        val size = GITHUB_QR_MATRIX.size
        assertEquals(29, size)
        GITHUB_QR_MATRIX.forEach { row ->
            assertEquals(29, row.length)
            assertTrue(row.all { it == '#' || it == '.' })
        }

        // Verify 7x7 finder patterns and 1-module white separators.
        val finders = listOf(3 to 3, 3 to (size - 4), (size - 4) to 3)
        for ((cr, cc) in finders) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val r = cr + dy
                    val c = cc + dx
                    if (r !in 0 until size || c !in 0 until size) continue
                    val dist = max(abs(dx), abs(dy))
                    val expectedDark = dist != 2 && dist != 4
                    assertEquals(
                        expectedDark,
                        GITHUB_QR_MATRIX[r][c] == '#',
                        "Finder mismatch at ($r, $c)",
                    )
                }
            }
        }

        // Verify horizontal and vertical timing patterns between finder separators (row 6 and column 6).
        for (i in 8 until size - 8) {
            assertEquals(i % 2 == 0, GITHUB_QR_MATRIX[6][i] == '#', "Timing row mismatch at (6, $i)")
            assertEquals(i % 2 == 0, GITHUB_QR_MATRIX[i][6] == '#', "Timing col mismatch at ($i, 6)")
        }

        // Verify Version 3 alignment pattern centered at (22, 22).
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = max(abs(dx), abs(dy))
                assertEquals(
                    dist != 1,
                    GITHUB_QR_MATRIX[22 + dy][22 + dx] == '#',
                    "Alignment mismatch at (${22 + dy}, ${22 + dx})",
                )
            }
        }

        // Verify fixed dark module at (4 * version + 9, 8) = (21, 8).
        assertEquals('#', GITHUB_QR_MATRIX[21][8])
    }

    @Test
    fun qrMatrixDecodesToGitHubUrlWithZeroReedSolomonSyndromes() {
        val size = GITHUB_QR_MATRIX.size
        fun bitAt(r: Int, c: Int): Int = if (GITHUB_QR_MATRIX[r][c] == '#') 1 else 0

        // Read both redundant copies of the 15-bit format info (MSB -> LSB).
        val topLeftFormatCoords = listOf(
            8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
            7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8,
        )
        var format1 = 0
        for ((r, c) in topLeftFormatCoords) {
            format1 = (format1 shl 1) or bitAt(r, c)
        }
        var format2 = 0
        for (k in 0 until 7) {
            format2 = (format2 shl 1) or bitAt(size - 1 - k, 8)
        }
        for (k in 0 until 8) {
            format2 = (format2 shl 1) or bitAt(8, size - 8 + k)
        }
        assertEquals(format1, format2, "Format copies disagree")
        assertEquals(0x5E7C, format1, "Unexpected BCH format word")

        val rawFormat = format1 xor 0x5412
        val eccLevelBits = rawFormat ushr 13
        val mask = (rawFormat ushr 10) and 0b111
        assertEquals(0, eccLevelBits, "Expected ECC level M (00)")
        assertEquals(2, mask, "Expected mask 2")
        assertEquals(format1, computeFormatBits(eccLevelBits, mask), "BCH check failed")

        val isFunction = Array(size) { BooleanArray(size) }
        for (i in 0 until size) {
            isFunction[6][i] = true
            isFunction[i][6] = true
        }
        for ((cr, cc) in listOf(3 to 3, 3 to (size - 4), (size - 4) to 3)) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val r = cr + dy
                    val c = cc + dx
                    if (r in 0 until size && c in 0 until size) isFunction[r][c] = true
                }
            }
        }
        for (dy in -2..2) {
            for (dx in -2..2) {
                isFunction[22 + dy][22 + dx] = true
            }
        }
        for (i in 0..5) isFunction[8][i] = true
        isFunction[8][7] = true
        isFunction[8][8] = true
        isFunction[7][8] = true
        for (i in 0..5) isFunction[i][8] = true
        for (i in (size - 8) until size) isFunction[8][i] = true
        for (i in (size - 7) until size) isFunction[i][8] = true
        isFunction[21][8] = true

        // Zigzag data extraction with unmasking.
        val bits = ArrayList<Int>(70 * 8 + 7)
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    if (!isFunction[y][x]) {
                        val raw = bitAt(y, x)
                        val inverted = when (mask) {
                            0 -> (y + x) % 2 == 0
                            1 -> y % 2 == 0
                            2 -> x % 3 == 0
                            3 -> (y + x) % 3 == 0
                            4 -> (y / 2 + x / 3) % 2 == 0
                            5 -> (y * x) % 2 + (y * x) % 3 == 0
                            6 -> ((y * x) % 2 + (y * x) % 3) % 2 == 0
                            else -> ((y + x) % 2 + (y * x) % 3) % 2 == 0
                        }
                        bits.add(if (inverted) raw xor 1 else raw)
                    }
                }
            }
            right -= 2
        }
        assertEquals(70 * 8 + 7, bits.size)

        val codewords = IntArray(70) { idx ->
            var byte = 0
            for (b in 0 until 8) {
                byte = (byte shl 1) or bits[idx * 8 + b]
            }
            byte
        }

        // Verify all 26 Reed-Solomon syndromes over GF(256) with primitive polynomial 0x11D.
        val gfExp = IntArray(512)
        val gfLog = IntArray(256)
        var v = 1
        for (i in 0 until 255) {
            gfExp[i] = v
            gfLog[v] = i
            v = v shl 1
            if ((v and 0x100) != 0) v = v xor 0x11D
        }
        for (i in 255 until 512) gfExp[i] = gfExp[i - 255]
        fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else gfExp[gfLog[a] + gfLog[b]]

        for (i in 0 until 26) {
            val root = gfExp[i]
            var eval = 0
            for (coef in codewords) {
                eval = gfMul(eval, root) xor coef
            }
            assertEquals(0, eval, "Non-zero RS syndrome at root $i")
        }

        // Decode Byte mode payload.
        val mode = codewords[0] ushr 4
        assertEquals(0b0100, mode)
        val byteLen = ((codewords[0] and 0xF) shl 4) or (codewords[1] ushr 4)
        val payload = ByteArray(byteLen) { i ->
            (((codewords[1 + i] and 0xF) shl 4) or (codewords[2 + i] ushr 4)).toByte()
        }
        assertEquals(SMOKING_YOU_GITHUB_URL, payload.decodeToString())
    }

    private fun computeFormatBits(eccLevelBits: Int, mask: Int): Int {
        val data = (eccLevelBits shl 3) or mask
        var rem = data shl 10
        for (i in 14 downTo 10) {
            if ((rem and (1 shl i)) != 0) {
                rem = rem xor (0x537 shl (i - 10))
            }
        }
        return ((data shl 10) or rem) xor 0x5412
    }
}
