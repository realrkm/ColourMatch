package com.colourmatch.app.core.color

import android.graphics.Bitmap
import kotlin.math.sqrt

/**
 * On-device edge-aware wall recoloring engine using BFS region growing in Lab
 * space and luminance-preserving Lab blending.
 */
object WallVisualizerEngine {

    /**
     * Recolors the wall region connected to ([seedX], [seedY]) with [targetColor]
     * while preserving original surface luminance (shadows, highlights, texture)
     * and feathering along region boundaries.
     */
    fun recolorWall(
        source: Bitmap,
        seedX: Int,
        seedY: Int,
        targetColor: RgbColor,
        tolerance: Float = 26f
    ): Bitmap {
        val width = source.width
        val height = source.height
        val total = width * height
        val pixels = IntArray(total)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        if (width == 0 || height == 0 || seedX !in 0 until width || seedY !in 0 until height) {
            result.setPixels(pixels, 0, width, 0, 0, width, height)
            return result
        }

        // Precompute Lab values for fast BFS + blending
        val lArr = DoubleArray(total)
        val aArr = DoubleArray(total)
        val bArr = DoubleArray(total)
        for (i in 0 until total) {
            val argb = pixels[i]
            val lab = ColorConverter.rgbToLab(
                RgbColor((argb ushr 16) and 0xFF, (argb ushr 8) and 0xFF, argb and 0xFF)
            )
            lArr[i] = lab.l
            aArr[i] = lab.a
            bArr[i] = lab.b
        }

        val seedIdx = seedY * width + seedX
        val seedL = lArr[seedIdx]
        val seedA = aArr[seedIdx]
        val seedB = bArr[seedIdx]

        val effectiveTol = tolerance.coerceAtLeast(1f).toDouble()
        val localEdgeTol = effectiveTol * 0.65

        val inMask = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        inMask[seedIdx] = true
        queue[tail++] = seedIdx

        while (head < tail) {
            val curr = queue[head++]
            val cx = curr % width
            val cy = curr / width

            val currL = lArr[curr]
            val currA = aArr[curr]
            val currB = bArr[curr]

            // 4-connected neighbors
            if (cx > 0) {
                val n = curr - 1
                if (!inMask[n] && isWithinRegion(n, seedL, seedA, seedB, currL, currA, currB, lArr, aArr, bArr, effectiveTol, localEdgeTol)) {
                    inMask[n] = true
                    queue[tail++] = n
                }
            }
            if (cx + 1 < width) {
                val n = curr + 1
                if (!inMask[n] && isWithinRegion(n, seedL, seedA, seedB, currL, currA, currB, lArr, aArr, bArr, effectiveTol, localEdgeTol)) {
                    inMask[n] = true
                    queue[tail++] = n
                }
            }
            if (cy > 0) {
                val n = curr - width
                if (!inMask[n] && isWithinRegion(n, seedL, seedA, seedB, currL, currA, currB, lArr, aArr, bArr, effectiveTol, localEdgeTol)) {
                    inMask[n] = true
                    queue[tail++] = n
                }
            }
            if (cy + 1 < height) {
                val n = curr + width
                if (!inMask[n] && isWithinRegion(n, seedL, seedA, seedB, currL, currA, currB, lArr, aArr, bArr, effectiveTol, localEdgeTol)) {
                    inMask[n] = true
                    queue[tail++] = n
                }
            }
        }

        // Compute feathered blend weights (1.0 interior, 0.7 boundary, 0.35 1px fringe)
        val weights = FloatArray(total)
        val fringeTol = effectiveTol * 1.25
        for (i in 0 until total) {
            val x = i % width
            val y = i / width
            val hasUnmaskedNeighbor =
                (x > 0 && !inMask[i - 1]) ||
                    (x + 1 < width && !inMask[i + 1]) ||
                    (y > 0 && !inMask[i - width]) ||
                    (y + 1 < height && !inMask[i + width])

            if (inMask[i]) {
                weights[i] = if (hasUnmaskedNeighbor) 0.7f else 1.0f
            } else {
                val hasMaskedNeighbor =
                    (x > 0 && inMask[i - 1]) ||
                        (x + 1 < width && inMask[i + 1]) ||
                        (y > 0 && inMask[i - width]) ||
                        (y + 1 < height && inMask[i + width])
                if (hasMaskedNeighbor &&
                    weightedLabDistance(lArr[i], aArr[i], bArr[i], seedL, seedA, seedB) <= fringeTol
                ) {
                    weights[i] = 0.35f
                }
            }
        }

        // Luminance-preserving Lab recoloring
        val targetLab = ColorConverter.rgbToLab(targetColor)
        for (i in 0 until total) {
            val w = weights[i]
            if (w <= 0f) continue

            val blendedA = aArr[i] + (targetLab.a - aArr[i]) * w
            val blendedB = bArr[i] + (targetLab.b - bArr[i]) * w
            val recolored = ColorConverter.labToRgb(LabColor(l = lArr[i], a = blendedA, b = blendedB))

            val origAlpha = pixels[i] and 0xFF000000.toInt()
            pixels[i] = origAlpha or (recolored.r shl 16) or (recolored.g shl 8) or recolored.b
        }

        result.setPixels(pixels, 0, width, 0, 0, width, height)
        return result
    }

    private fun isWithinRegion(
        idx: Int,
        seedL: Double,
        seedA: Double,
        seedB: Double,
        parentL: Double,
        parentA: Double,
        parentB: Double,
        lArr: DoubleArray,
        aArr: DoubleArray,
        bArr: DoubleArray,
        seedTol: Double,
        localEdgeTol: Double
    ): Boolean {
        val l = lArr[idx]
        val a = aArr[idx]
        val b = bArr[idx]
        return weightedLabDistance(l, a, b, seedL, seedA, seedB) <= seedTol &&
            weightedLabDistance(l, a, b, parentL, parentA, parentB) <= localEdgeTol
    }

    /**
     * Weighted Lab distance that down-weights L* (0.65) relative to a* and b* (1.0)
     * so wall shadows/gradients stay connected while hue/chroma edges stop the fill.
     */
    private fun weightedLabDistance(
        l1: Double,
        a1: Double,
        b1: Double,
        l2: Double,
        a2: Double,
        b2: Double
    ): Double {
        val dL = (l1 - l2) * 0.65
        val da = a1 - a2
        val db = b1 - b2
        return sqrt(dL * dL + da * da + db * db)
    }
}
