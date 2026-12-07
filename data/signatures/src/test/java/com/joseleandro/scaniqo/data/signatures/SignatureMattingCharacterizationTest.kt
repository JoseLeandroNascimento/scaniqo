package com.joseleandro.scaniqo.data.signatures

import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

/** Exact output fixtures protect alpha, color, crop coordinates and in-place processing. */
class SignatureMattingCharacterizationTest {
    @Test fun shadedAntialiasedInkRetainsItsExactPixelsAndCrop() {
        assertMatting(
            pixels = shadedInk(),
            expectedBounds = listOf(128, 19, 36, 47),
            expectedOutput = "3a392f9e7c118ab6322faa40fc46402c079af9efaf1b8a206604df033c9e0c68",
            expectedInput = "ef12c54016e37359d5dee145c42606005af221c2caa8913b211be727728d65b8",
        )
    }

    @Test fun lightInkRetainsItsExactPixelsAndCrop() {
        val pixels = IntArray(WIDTH * HEIGHT) { rgb(42, 51, 67) }
        for (x in 40..159) pixels[60 * WIDTH + x] = rgb(230, 220, 200)
        assertMatting(
            pixels = pixels,
            expectedBounds = listOf(128, 9, 36, 56),
            expectedOutput = "0878a71ae971991ab68a3aca1862201d443a809a8fe83e875fc69caeaa82c6c1",
            expectedInput = "6da73a6239c46c94bfcf04bbabf399046a06a2aee474aab559d290e74d1b2ca5",
        )
    }

    @Test fun transparentInkRetainsItsExactPixelsAndCrop() {
        val pixels = IntArray(WIDTH * HEIGHT)
        for (x in 40..159) pixels[60 * WIDTH + x] = 0x60203070
        assertMatting(
            pixels = pixels,
            expectedBounds = listOf(128, 9, 36, 56),
            expectedOutput = "cbb39459e467f24c9993f27760b36d635110b62fc9fe11287fe58228b34357a5",
            expectedInput = "ae67c0cf73bd5d62584d949e67e2fa52257652001c307b7c46d2bee639a2cfc9",
        )
    }

    @Test fun cancellationDuringProcessingPropagatesTheOriginalException() {
        for (cancelAt in listOf(10, 100, 1500)) {
            var checks = 0
            val cancellation = CancellationException("cancelled during processing")
            val thrown = assertThrows(CancellationException::class.java) {
                SignatureBackgroundRemover.remove(shadedInk(), WIDTH, HEIGHT) {
                    if (++checks == cancelAt) throw cancellation
                }
            }
            assertSame(cancellation, thrown)
        }
    }

    private fun assertMatting(
        pixels: IntArray,
        expectedBounds: List<Int>,
        expectedOutput: String,
        expectedInput: String,
    ) {
        val result = SignatureBackgroundRemover.remove(pixels, WIDTH, HEIGHT)
        assertEquals(
            expectedBounds,
            listOf(result.width, result.height, result.sourceLeft, result.sourceTop),
        )
        assertEquals("Output pixels", expectedOutput, digest(result.pixels))
        assertEquals("In-place input pixels", expectedInput, digest(pixels))
    }

    private fun shadedInk(): IntArray {
        val pixels = IntArray(WIDTH * HEIGHT) { index ->
            val x = index % WIDTH
            val y = index / WIDTH
            val paper = (250 - x * .15 - y * .12).roundToInt()
            rgb(paper, paper - 3, paper - 7)
        }
        for (x in 40..159) {
            for (y in 59..61) {
                val coverage = if (y == 60) 1f else .5f
                val paper = pixels[y * WIDTH + x]
                val ink = rgb(20, 50, 150)
                var color = 255 shl 24
                for (shift in intArrayOf(16, 8, 0)) {
                    val channel = (
                        ((paper ushr shift) and 255) * (1 - coverage) +
                            ((ink ushr shift) and 255) * coverage
                        ).roundToInt()
                    color = color or (channel shl shift)
                }
                pixels[y * WIDTH + x] = color
            }
        }
        for (y in 51..52) for (x in 98..99) pixels[y * WIDTH + x] = rgb(20, 50, 150)
        pixels[20 * WIDTH + 20] = rgb(20, 20, 20)
        return pixels
    }

    private fun digest(pixels: IntArray): String {
        val bytes = ByteBuffer.allocate(pixels.size * Int.SIZE_BYTES)
        pixels.forEach(bytes::putInt)
        return MessageDigest.getInstance("SHA-256").digest(bytes.array())
            .joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    private fun rgb(red: Int, green: Int, blue: Int) =
        (255 shl 24) or (red shl 16) or (green shl 8) or blue

    private companion object {
        const val WIDTH = 200
        const val HEIGHT = 120
    }
}
