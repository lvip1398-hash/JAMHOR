package com.example.util

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Pure Kotlin ISO-18004 QR Code Generator (Version 3-L, 29x29 modules, up to 53 UTF-8 bytes)
 * supporting scannable QR code generation with zero external dependencies.
 */
object QrGenerator {

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsCompute(data: ByteArray, ecLen: Int): ByteArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            val root = GF_EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }

        val rem = IntArray(data.size + ecLen)
        for (i in data.indices) rem[i] = data[i].toInt() and 0xFF
        for (i in data.indices) {
            val factor = rem[i]
            if (factor != 0) {
                for (j in gen.indices) {
                    rem[i + j] = rem[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return ByteArray(ecLen) { idx -> rem[data.size + idx].toByte() }
    }

    /**
     * Encodes UTF-8 payload (up to 53 bytes) into a Version 3-L (29x29) scannable QR Bitmap.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
        val bytes = content.toByteArray(Charsets.UTF_8).take(53).toByteArray()
        val dataCodewords = 55
        val ecCodewords = 15
        val versionSize = 29

        // Build bit stream: 4-bit mode (0100 = Byte), 8-bit length, payload, 4-bit terminator
        val bits = ArrayList<Int>(dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (b in count - 1 downTo 0) {
                bits.add((value shr b) and 1)
            }
        }

        pushBits(0b0100, 4) // Byte mode
        pushBits(bytes.size, 8)
        bytes.forEach { pushBits(it.toInt() and 0xFF, 8) }
        val remaining = dataCodewords * 8 - bits.size
        pushBits(0, minOf(4, remaining))
        while (bits.size % 8 != 0) bits.add(0)

        val dataBytes = ByteArray(dataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < dataCodewords) {
            var v = 0
            for (b in 0 until 8) v = (v shl 1) or bits[i + b]
            dataBytes[byteIdx++] = v.toByte()
            i += 8
        }
        val pad = intArrayOf(0xEC, 0x11)
        var pIdx = 0
        while (byteIdx < dataCodewords) {
            dataBytes[byteIdx++] = pad[pIdx % 2].toByte()
            pIdx++
        }

        val ecBytes = rsCompute(dataBytes, ecCodewords)
        val fullCodewords = dataBytes + ecBytes

        val grid = Array(versionSize) { IntArray(versionSize) { -1 } } // -1 empty, 0 light, 1 dark
        val reserved = Array(versionSize) { BooleanArray(versionSize) }

        fun setFunctionModule(r: Int, c: Int, dark: Boolean) {
            grid[r][c] = if (dark) 1 else 0
            reserved[r][c] = true
        }

        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until versionSize || c !in 0 until versionSize) continue
                    val dark = if (dr in 0..6 && dc in 0..6) {
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                    } else {
                        false
                    }
                    setFunctionModule(r, c, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, versionSize - 7)
        drawFinder(versionSize - 7, 0)

        // Version 3 alignment pattern centered at (22, 22)
        for (dr in -2..2) {
            for (dc in -2..2) {
                val dark = kotlin.math.abs(dr) == 2 || kotlin.math.abs(dc) == 2 || (dr == 0 && dc == 0)
                setFunctionModule(22 + dr, 22 + dc, dark)
            }
        }

        // Timing patterns
        for (idx in 8 until versionSize - 8) {
            val dark = idx % 2 == 0
            setFunctionModule(6, idx, dark)
            setFunctionModule(idx, 6, dark)
        }

        // Dark module
        setFunctionModule(versionSize - 8, 8, true)

        // Reserve format info areas
        for (k in 0..8) {
            if (k != 6) {
                reserved[8][k] = true
                reserved[k][8] = true
            }
        }
        for (k in 0..7) {
            reserved[8][versionSize - 1 - k] = true
            reserved[versionSize - 1 - k][8] = true
        }

        // Place data bits in zigzag + apply Mask 0 ((r + c) % 2 == 0)
        var bitPtr = 0
        val totalBits = fullCodewords.size * 8
        var up = true
        var col = versionSize - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until versionSize) {
                val row = if (up) versionSize - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!reserved[row][c]) {
                        val bit = if (bitPtr < totalBits) {
                            ((fullCodewords[bitPtr / 8].toInt() ushr (7 - (bitPtr % 8))) and 1)
                        } else {
                            0
                        }
                        bitPtr++
                        val masked = if ((row + c) % 2 == 0) bit xor 1 else bit
                        grid[row][c] = masked
                    }
                }
            }
            up = !up
            col -= 2
        }

        // Format info for EC Level L (01) + Mask 0 (000) -> 15-bit BCH + mask 0x5412 = 0x77C4 (111011111000100)
        val formatBits = 0x77C4
        for (k in 0 until 15) {
            val dark = ((formatBits ushr (14 - k)) and 1) == 1
            // Copy 1
            when {
                k < 6 -> setFunctionModule(8, k, dark)
                k == 6 -> setFunctionModule(8, 7, dark)
                k == 7 -> setFunctionModule(8, 8, dark)
                k == 8 -> setFunctionModule(7, 8, dark)
                else -> setFunctionModule(14 - k, 8, dark)
            }
            // Copy 2
            if (k < 7) {
                setFunctionModule(versionSize - 1 - k, 8, dark)
            } else {
                setFunctionModule(8, versionSize - 15 + k, dark)
            }
        }

        // Render with 2-module quiet zone
        val quiet = 2
        val totalModules = versionSize + quiet * 2
        val scale = (sizePx / totalModules).coerceAtLeast(4)
        val imgDim = totalModules * scale
        val bitmap = Bitmap.createBitmap(imgDim, imgDim, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)

        val pixels = IntArray(imgDim * imgDim) { Color.WHITE }
        for (r in 0 until versionSize) {
            for (c in 0 until versionSize) {
                if (grid[r][c] == 1) {
                    val startY = (r + quiet) * scale
                    val startX = (c + quiet) * scale
                    for (py in startY until startY + scale) {
                        val rowOffset = py * imgDim
                        for (px in startX until startX + scale) {
                            pixels[rowOffset + px] = Color.BLACK
                        }
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, imgDim, 0, 0, imgDim, imgDim)
        return bitmap
    }
}
