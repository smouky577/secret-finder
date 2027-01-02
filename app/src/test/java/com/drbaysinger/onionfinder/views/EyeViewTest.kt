package com.drbaysinger.onionfinder.views

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EyeViewTest {
    private fun EyeView.on(vararg pixels: Long) = IntArray(pixels.size) { pixels[it].toInt() }.also { apply(it) }
    private fun argb(vararg pixels: Long) = IntArray(pixels.size) { pixels[it].toInt() }

    @Test
    fun channelsAndBits() {
        assertArrayEquals(argb(0xFF121212, 0xFF000000), EyeView.Channel(16, null).on(0x80123456, 0x00000001))
        assertArrayEquals(argb(0xFF808080), EyeView.Channel(24, null).on(0x80123456))
        assertArrayEquals(argb(0xFFFFFFFF, 0xFF000000), EyeView.Channel(0, 0).on(0xFF000001, 0xFFFFFFFE))
        assertArrayEquals(argb(0xFFFFFFFF, 0xFF000000), EyeView.Channel(8, 7).on(0xFF008000, 0xFF007F00))
    }

    @Test
    fun originalIsNotChanged() = assertArrayEquals(argb(0x80123456, 0xFFFFFFFF, 0), EyeView.Original.on(0x80123456, 0xFFFFFFFF, 0))

    @Test
    fun onlyNearlyBlackIsBrightened() {
        assertArrayEquals(argb(0xFF1020F0, 0xFF000000), EyeView.Dark.on(0x0001020F, 0xFF000000))
        // One dark channel does not make the place dark: this is bright cyan, and it used to be shown as such.
        assertArrayEquals(argb(0xFF606060, 0xFF606060, 0xFF606060), EyeView.Dark.on(0xFF00C8C8, 0xFF10000F, 0xFFFFFFFF))
    }

    /** The image is 3 by 2: abc over def. */
    private fun turned(degrees: Int, flipped: Boolean, rowsAtOnce: Int): String {
        val turn = Turn(degrees, flipped)
        val (width, height) = turn.size(3, 2)
        val out = CharArray(width * height) { '?' }
        for (y in 0 until 2 step rowsAtOnce) {
            val rows = minOf(rowsAtOnce, 2 - y)
            val strip = IntArray(3 * rows) { "abcdef"[y * 3 + it].code }
            val part = turn.strip(strip, 3, 2, y, rows)
            for (i in 0 until part.width * part.height) out[(part.top + i / part.width) * width + part.left + i % part.width] = part.pixels[i].toChar()
        }
        return out.toList().chunked(width).joinToString("/") { it.joinToString("") }
    }

    @Test
    fun photoIsTurnedAsInTheGallery() {
        for (rows in 1..2) {
            assertEquals("abc/def", turned(0, false, rows))
            assertEquals("da/eb/fc", turned(90, false, rows))
            assertEquals("fed/cba", turned(180, false, rows))
            assertEquals("cf/be/ad", turned(270, false, rows))
            // The mirror comes first and then the turn, as in asInBrowser.
            assertEquals("cba/fed", turned(0, true, rows))
            assertEquals("fc/eb/da", turned(90, true, rows))
            assertEquals("def/abc", turned(180, true, rows))
            assertEquals("ad/be/cf", turned(270, true, rows))
        }
    }
}
