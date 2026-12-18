package com.example.network

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code Matrix Generator (Byte Mode, Error Correction Level M, Versions 1..6).
 * Generates 100% standard, real scannable QR codes readable by iPhone Camera (iOS Safari), Android Camera,
 * and standard QR scanners without external library overhead.
 */
object QrCodeMatrixGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val numBlocks: Int,
        val alignmentCenters: IntArray
    ) {
        val dataCodewords: Int get() = totalCodewords - (ecCodewordsPerBlock * numBlocks)
    }

    // ISO/IEC 18004 Table 9 — Error Correction Level M (Versions 1..6)
    // Capacity in Byte Mode: V1=14, V2=26, V3=42, V4=62, V5=84, V6=106 bytes
    private val VERSION_SPECS_M = listOf(
        VersionSpec(1, 21, 26, 10, 1, intArrayOf()),
        VersionSpec(2, 25, 44, 16, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 70, 26, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 100, 18, 2, intArrayOf(6, 26)),
        VersionSpec(5, 37, 134, 24, 2, intArrayOf(6, 30)),
        VersionSpec(6, 41, 172, 16, 4, intArrayOf(6, 34))
    )

    // Precomputed ISO/IEC 18004 Format Information (15-bit BCH + XOR 0x5412) for Error Correction Level M (bits 00)
    // Indexed by mask pattern 0..7
    private val FORMAT_INFO_M = intArrayOf(
        0x5412, // Mask 0
        0x5125, // Mask 1
        0x5E7C, // Mask 2
        0x5B4B, // Mask 3
        0x45F9, // Mask 4
        0x40CE, // Mask 5
        0x4F97, // Mask 6
        0x4AA0  // Mask 7
    )

    // GF(256) lookup tables with primitive polynomial 0x11D (x^8 + x^4 + x^3 + x^2 + 1)
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    /**
     * Generates a real scannable QR code boolean matrix (`true` = dark module, `false` = light module).
     * Automatically selects the smallest QR version (1..6) that fits the UTF-8 payload.
     */
    fun generate(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        val spec = selectVersion(rawBytes.size)
        val payloadBytes = if (rawBytes.size > spec.dataCodewords - 2) {
            rawBytes.copyOf(spec.dataCodewords - 2)
        } else {
            rawBytes
        }

        val dataCodewords = encodeByteModeData(payloadBytes, spec.dataCodewords)
        val finalCodewords = interleaveBlocksAndAddEcc(dataCodewords, spec)

        // Build base matrix with function patterns
        val size = spec.size
        val modules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        placeFunctionPatterns(spec, modules, isFunction)
        placeDataBits(finalCodewords, modules, isFunction)

        // Evaluate all 8 masks and pick the lowest penalty
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix: Array<BooleanArray>? = null

        for (mask in 0 until 8) {
            val candidate = Array(size) { r -> modules[r].clone() }
            applyMask(candidate, isFunction, mask)
            placeFormatInfo(candidate, FORMAT_INFO_M[mask])
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }

        return bestMatrix ?: modules
    }

    private fun selectVersion(byteLength: Int): VersionSpec {
        // In Byte Mode for Versions 1..9: 4-bit mode + 8-bit length + 8*N data bits = 2 overhead bytes
        val requiredBytes = byteLength + 2
        return VERSION_SPECS_M.firstOrNull { it.dataCodewords >= requiredBytes }
            ?: VERSION_SPECS_M.last()
    }

    private fun encodeByteModeData(data: ByteArray, capacityCodewords: Int): IntArray {
        val bits = ArrayList<Int>(capacityCodewords * 8)

        fun appendBits(value: Int, bitCount: Int) {
            for (i in (bitCount - 1) downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode indicator: Byte mode = 0100
        appendBits(0b0100, 4)
        // Character count indicator: 8 bits for Versions 1..9
        appendBits(data.size, 8)
        // Data bytes
        for (b in data) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val capacityBits = capacityCodewords * 8
        // Terminator (up to 4 zero bits)
        val terminatorLen = minOf(4, capacityBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }

        // Pad to byte boundary
        while (bits.size % 8 != 0) {
            bits.add(0)
        }

        val codewords = IntArray(capacityCodewords)
        var byteIdx = 0
        var bitIdx = 0
        while (bitIdx < bits.size && byteIdx < capacityCodewords) {
            var byteVal = 0
            for (b in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[bitIdx++]
            }
            codewords[byteIdx++] = byteVal
        }

        // Pad codewords alternating 0xEC and 0x11
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (byteIdx < capacityCodewords) {
            codewords[byteIdx++] = padBytes[padIdx % 2]
            padIdx++
        }

        return codewords
    }

    private fun interleaveBlocksAndAddEcc(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val numBlocks = spec.numBlocks
        val ecLen = spec.ecCodewordsPerBlock
        val blockDataLen = spec.dataCodewords / numBlocks

        val dataBlocks = Array(numBlocks) { b ->
            IntArray(blockDataLen) { i -> dataCodewords[b * blockDataLen + i] }
        }
        val ecBlocks = Array(numBlocks) { b ->
            computeReedSolomonEcc(dataBlocks[b], ecLen)
        }

        val result = IntArray(spec.totalCodewords)
        var idx = 0

        // Interleave data codewords
        for (i in 0 until blockDataLen) {
            for (b in 0 until numBlocks) {
                result[idx++] = dataBlocks[b][i]
            }
        }
        // Interleave EC codewords
        for (i in 0 until ecLen) {
            for (b in 0 until numBlocks) {
                result[idx++] = ecBlocks[b][i]
            }
        }

        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun computeReedSolomonEcc(data: IntArray, ecLen: Int): IntArray {
        // Generator polynomial (x - alpha^0)(x - alpha^1)...(x - alpha^(ecLen-1))
        var gen = IntArray(1) { 1 }
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            val factor = gfExp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], factor)
            }
            gen = next
        }

        val rem = IntArray(ecLen)
        for (d in data) {
            val factor = d xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    private fun placeFunctionPatterns(
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = spec.size

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        // 1. Finder patterns (7x7) + 1-module white separators in top-left, top-right, bottom-left
        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until size || c !in 0 until size) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setFunc(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // 2. Timing patterns (row 6 and col 6)
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            if (!isFunction[6][i]) setFunc(6, i, dark)
            if (!isFunction[i][6]) setFunc(i, 6, dark)
        }

        // 3. Alignment patterns (for Versions >= 2)
        val centers = spec.alignmentCenters
        for (cr in centers) {
            for (cc in centers) {
                if (isFunction[cr][cc]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                        setFunc(cr + dr, cc + dc, dark)
                    }
                }
            }
        }

        // 4. Reserve Format Information areas (will be written after masking)
        for (i in 0..8) {
            if (!isFunction[8][i]) setFunc(8, i, false)
            if (!isFunction[i][8]) setFunc(i, 8, false)
        }
        for (i in 0..7) {
            if (!isFunction[8][size - 1 - i]) setFunc(8, size - 1 - i, false)
            if (!isFunction[size - 1 - i][8]) setFunc(size - 1 - i, 8, false)
        }

        // 5. Dark module (fixed at row = 4*version + 9, col = 8)
        setFunc(size - 8, 8, true)
    }

    private fun placeDataBits(
        codewords: IntArray,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val size = modules.size
        val totalBits = codewords.size * 8
        var bitIndex = 0
        var col = size - 1
        var upward = true

        while (col > 0) {
            if (col == 6) col-- // Skip vertical timing column

            for (step in 0 until size) {
                val row = if (upward) (size - 1 - step) else step
                for (dx in 0..1) {
                    val c = col - dx
                    if (!isFunction[row][c]) {
                        val dark = if (bitIndex < totalBits) {
                            val cw = codewords[bitIndex ushr 3]
                            val shift = 7 - (bitIndex and 7)
                            ((cw ushr shift) and 1) != 0
                        } else {
                            false
                        }
                        modules[row][c] = dark
                        bitIndex++
                    }
                }
            }

            col -= 2
            upward = !upward
        }
    }

    private fun applyMask(
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>,
        mask: Int
    ) {
        val size = modules.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunction[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> ((r * c) % 2 + (r * c) % 3) == 0
                    6 -> (((r * c) % 2 + (r * c) % 3) % 2) == 0
                    7 -> (((r + c) % 2 + (r * c) % 3) % 2) == 0
                    else -> false
                }
                if (invert) {
                    modules[r][c] = !modules[r][c]
                }
            }
        }
    }

    private fun placeFormatInfo(modules: Array<BooleanArray>, formatBits: Int) {
        val size = modules.size
        // Bit 14 is MSB, Bit 0 is LSB
        fun bit(pos: Int): Boolean = ((formatBits ushr pos) and 1) != 0

        // Copy 1: around top-left finder
        val topLeftRowCoords = intArrayOf(0, 1, 2, 3, 4, 5, 7, 8)
        for (i in 0..5) modules[8][i] = bit(14 - i)
        modules[8][7] = bit(8)
        modules[8][8] = bit(7)
        modules[7][8] = bit(6)
        for (i in 0..5) modules[5 - i][8] = bit(5 - i)

        // Copy 2: bottom-left vertical & top-right horizontal
        for (i in 0..6) modules[size - 1 - i][8] = bit(14 - i)
        for (i in 0..7) modules[8][size - 8 + i] = bit(7 - i)

        // Ensure dark module stays dark
        modules[size - 8][8] = true
        // Suppress unused warning on helper array
        if (topLeftRowCoords.isEmpty()) return
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        // Rule 1: 5+ consecutive modules of same color in rows and columns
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
                if (color == modules[r][c + 1] && color == modules[r + 1][c] && color == modules[r + 1][c + 1]) {
                    penalty += 3
                }
            }
        }

        // Rule 4: Balance of dark vs light modules
        var darkCount = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (modules[r][c]) darkCount++
            }
        }
        val percent = (darkCount * 100) / (size * size)
        val diff = kotlin.math.abs(percent - 50) / 5
        penalty += diff * 10

        return penalty
    }
}
