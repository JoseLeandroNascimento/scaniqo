package com.joseleandro.scaniqo.data.signatures

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Estimates local paper illumination without including the signature's ink. */
internal class SignaturePaperBackground(
    private val pixels: IntArray,
    private val width: Int,
    private val height: Int,
    checkCancelled: () -> Unit,
) {
    private val spacing = (minOf(width, height) / 5).coerceIn(24, 64)
    private val columns = maxOf(2, ceil((width - 1).toFloat() / spacing).toInt() + 1)
    private val rows = maxOf(2, ceil((height - 1).toFloat() / spacing).toInt() + 1)
    private val grid = Array(columns * rows) { FloatArray(3) }

    init {
        for (gy in 0 until rows) {
            checkCancelled()
            val y = (gy.toFloat() * (height - 1) / (rows - 1)).roundToInt()
            for (gx in 0 until columns) {
                val x = (gx.toFloat() * (width - 1) / (columns - 1)).roundToInt()
                grid[gy * columns + gx] = estimate(x, y)
            }
        }
    }

    fun at(x: Int, y: Int, output: FloatArray) {
        val gx = x.toFloat() * (columns - 1) / maxOf(1, width - 1)
        val gy = y.toFloat() * (rows - 1) / maxOf(1, height - 1)
        val ix = gx.toInt().coerceIn(0, columns - 2)
        val iy = gy.toInt().coerceIn(0, rows - 2)
        val tx = gx - ix
        val ty = gy - iy
        for (channel in 0..2) {
            val upper = grid[iy * columns + ix][channel] * (1 - tx) +
                grid[iy * columns + ix + 1][channel] * tx
            val lower = grid[(iy + 1) * columns + ix][channel] * (1 - tx) +
                grid[(iy + 1) * columns + ix + 1][channel] * tx
            output[channel] = upper * (1 - ty) + lower * ty
        }
    }

    private fun estimate(centerX: Int, centerY: Int): FloatArray {
        val radius = spacing
        val step = maxOf(1, radius / 16)
        val redHistogram = IntArray(256)
        val greenHistogram = IntArray(256)
        val blueHistogram = IntArray(256)
        var samples = 0
        fun visit(action: (Int, Int, Int) -> Unit) {
            for (y in maxOf(0, centerY - radius)..minOf(height - 1, centerY + radius) step step) {
                for (x in maxOf(0, centerX - radius)..minOf(width - 1, centerX + radius) step step) {
                    val color = pixels[y * width + x]
                    if (color ushr 24 >= 250) action(x, y, color)
                }
            }
        }
        visit { _, _, color ->
            redHistogram[red(color)]++
            greenHistogram[green(color)]++
            blueHistogram[blue(color)]++
            samples++
        }
        fun median(histogram: IntArray): Float {
            var count = 0
            for (i in histogram.indices) {
                count += histogram[i]
                if (count > samples / 2) return i.toFloat()
            }
            return 255f
        }
        val median = floatArrayOf(
            median(redHistogram), median(greenHistogram), median(blueHistogram),
        )
        var plane = Array(3) { channel -> floatArrayOf(median[channel], 0f, 0f) }
        repeat(2) { pass ->
            val fit = ColourPlaneFit()
            visit { x, y, color ->
                val dx = (x - centerX).toFloat() / radius
                val dy = (y - centerY).toFloat() / radius
                var deviation = 0f
                for (channel in 0..2) {
                    val observed = (color ushr (16 - channel * 8)) and 255
                    deviation = maxOf(deviation, abs(observed - (
                        plane[channel][0] + dx * plane[channel][1] + dy * plane[channel][2]
                    )))
                }
                if (deviation <= if (pass == 0) 32f else 7f) {
                    fit.add(dx, dy, color)
                }
            }
            if (fit.count >= 6) plane = fit.solve(plane)
        }
        return FloatArray(3) { plane[it][0].coerceIn(0f, 255f) }
    }

    private class ColourPlaneFit {
        var count = 0
        private var sx = 0.0
        private var sy = 0.0
        private var sxx = 0.0
        private var sxy = 0.0
        private var syy = 0.0
        private val sc = DoubleArray(3)
        private val sxc = DoubleArray(3)
        private val syc = DoubleArray(3)

        fun add(x: Float, y: Float, color: Int) {
            count++
            sx += x
            sy += y
            sxx += x.toDouble() * x
            sxy += x.toDouble() * y
            syy += y.toDouble() * y
            for (channel in 0..2) {
                val observed = (color ushr (16 - channel * 8)) and 255
                sc[channel] += observed
                sxc[channel] += x.toDouble() * observed
                syc[channel] += y.toDouble() * observed
            }
        }

        fun solve(fallback: Array<FloatArray>): Array<FloatArray> {
            val vx = sxx - sx * sx / count
            val vy = syy - sy * sy / count
            val cov = sxy - sx * sy / count
            val determinant = vx * vy - cov * cov
            if (abs(determinant) < 0.00001) return fallback
            return Array(3) { channel ->
                val cx = sxc[channel] - sx * sc[channel] / count
                val cy = syc[channel] - sy * sc[channel] / count
                val bx = (cx * vy - cy * cov) / determinant
                val by = (cy * vx - cx * cov) / determinant
                floatArrayOf(
                    ((sc[channel] - bx * sx - by * sy) / count).toFloat(),
                    bx.toFloat(),
                    by.toFloat(),
                )
            }
        }
    }

    companion object {
        /** Robust high-frequency noise estimate; smooth gradients and sparse pen edges do not raise it. */
        fun estimateNoiseFloor(
            pixels: IntArray, width: Int, height: Int, checkCancelled: () -> Unit,
        ): Int {
            val histogram = IntArray(256)
            var count = 0
            val step = maxOf(2, kotlin.math.sqrt(pixels.size / 30_000.0).toInt())
            for (y in 1 until height - 1 step step) {
                checkCancelled()
                for (x in 1 until width - 1 step step) {
                    val index = y * width + x
                    if (pixels[index] ushr 24 < 250) continue
                    var deviation = 0
                    for (shift in intArrayOf(16, 8, 0)) {
                        val average = (
                            ((pixels[index - 1] ushr shift) and 255) +
                                ((pixels[index + 1] ushr shift) and 255) +
                                ((pixels[index - width] ushr shift) and 255) +
                                ((pixels[index + width] ushr shift) and 255)
                            ) / 4
                        deviation = maxOf(deviation, abs(((pixels[index] ushr shift) and 255) - average))
                    }
                    histogram[deviation]++
                    count++
                }
            }
            var accumulated = 0
            for (noise in histogram.indices) {
                accumulated += histogram[noise]
                if (accumulated > count / 2) return maxOf(NOISE_FLOOR, noise * 3)
            }
            return NOISE_FLOOR
        }

        private fun red(color: Int) = (color ushr 16) and 255
        private fun green(color: Int) = (color ushr 8) and 255
        private fun blue(color: Int) = color and 255
        private const val NOISE_FLOOR = 5
    }
}
