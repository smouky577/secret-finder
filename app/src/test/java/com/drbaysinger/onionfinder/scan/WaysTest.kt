package com.drbaysinger.onionfinder.scan

import com.drbaysinger.onionfinder.decode.Step
import com.drbaysinger.onionfinder.scan.TestImages.address
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Test

class WaysTest {
    private fun b64(data: ByteArray) = Base64.getEncoder().encodeToString(data)
    private fun b64(text: String) = b64(text.toByteArray())
    private fun text(way: Way, text: String, shift: Int = 0) = (Ways.decode(way, text, shift) as? Decoded.Text)?.text

    @Test
    fun everyWayDecodes() {
        val ways = mapOf(
            Way.BASE64 to "SGVsbG8=", Way.BASE32 to "JBSWY3DP", Way.HEX to "48 65 6c 6c 6f", Way.BINARY to "01001000 01100101 01101100 01101100 01101111",
            Way.DECIMAL to "72, 101, 108, 108, 111", Way.URL to "%48%65llo", Way.HTML to "&#72;&#x65;llo", Way.ROT47 to "w6==@", Way.ATBASH to "Svool", Way.REVERSE to "olleH",
        )
        for ((way, code) in ways) assertEquals(way.name, "Hello", text(way, code))
        assertEquals("HELLO 2 YOU", text(Way.MORSE, ".... . .-.. .-.. --- / ..--- / -.-- --- ..-"))
        assertEquals("Hello", text(Way.CAESAR, "Khoor", 3))
        assertEquals(Way.entries.toSet(), ways.keys + Way.MORSE + Way.CAESAR)
    }

    @Test
    fun codesAreWrittenInManyWays() {
        for (hex in listOf("48656C6C6F", "0x48, 0x65, 0x6c, 0x6c, 0x6f", "\\x48\\x65\\x6c\\x6c\\x6f", "48:65:6c:6c:6f", "4865\n6c6c6f")) assertEquals(hex, "Hello", text(Way.HEX, hex))
        for (code in listOf("SGVs\nbG8=", " SGVsbG8 ")) assertEquals("Hello", text(Way.BASE64, code))
        assertEquals("a?b>c", text(Way.BASE64, "YT9iPmM".replace('+', '-').replace('/', '_')))
        // Two codes one after another, each with its own end.
        assertEquals("Hello\nworld", text(Way.BASE64, "SGVsbG8=\nd29ybGQ="))
        assertEquals("Ключ", text(Way.DECIMAL, "1050 1083 1102 1095"))
        assertEquals("Ключ", text(Way.URL, "%D0%9A%D0%BB%D1%8E%D1%87"))
        assertEquals("a & b < c", text(Way.HTML, "a &amp; b &lt; c"))
        for (code in listOf("··· −−− ···", "... --- ...", "••• ––– •••")) assertEquals("SOS", text(Way.MORSE, code))
        assertEquals("HI YOU", text(Way.MORSE, ".... ..   -.-- --- ..-"))
        assertEquals("HI YOU", text(Way.MORSE, ".... ..\n-.-- --- ..-"))
        // Commands for Windows are often written like this.
        assertEquals("Get-Date", text(Way.BASE64, b64("Get-Date".toByteArray(Charsets.UTF_16LE))))
        assertEquals("Паролата", text(Way.BASE64, b64("Паролата")))
    }

    @Test
    fun wrongWayIsTold() {
        for (way in listOf(Way.BASE64, Way.BASE32, Way.HEX, Way.BINARY, Way.DECIMAL, Way.URL, Way.HTML, Way.MORSE)) assertEquals(way.name, Decoded.NotThis, Ways.decode(way, "Среща на моста!"))
        for (way in listOf(Way.CAESAR, Way.ATBASH)) assertEquals(way.name, Decoded.NotThis, Ways.decode(way, "123 среща", 3))
        assertEquals(Decoded.NotThis, Ways.decode(Way.ROT47, "среща"))
        for ((way, code) in listOf(Way.HEX to "486", Way.BINARY to "0100100", Way.DECIMAL to "72", Way.DECIMAL to "99999999 1", Way.BASE64 to "SGVsb", Way.MORSE to "........ .", Way.URL to "100% sure")) assertEquals(code, Decoded.NotThis, Ways.decode(way, code))
        for (way in Way.entries) assertEquals(way.name, Decoded.NotThis, Ways.decode(way, "  ", 3))
        // It is such a code, but what comes out is not a text.
        assertEquals(Decoded.NotText, Ways.decode(Way.BASE64, b64(byteArrayOf(0, 1, 2, -1, -2, 7))))
        assertEquals(Decoded.NotText, Ways.decode(Way.HEX, "00 01 ff fe 07"))
        assertEquals(Decoded.NotText, Ways.decode(Way.URL, "a%FF%FEb"))
        assertEquals(Decoded.NotText, Ways.decode(Way.DECIMAL, "1 2 3 4"))
    }

    @Test
    fun caesarSuggestsTheShift() {
        for (shift in 1..25) assertEquals(shift, Ways.suggestShift(encodeCaesar("The secret key is under the bridge", shift)))
        val a = address()
        for (shift in listOf(1, 13, 25)) assertEquals(shift, Ways.suggestShift(encodeCaesar(a, shift)))
        assertEquals(1, Ways.suggestShift("xqzt"))
    }

    @Test
    fun everyWayHasItsOwnStep() {
        assertEquals(Way.entries.size, Way.entries.map { it.step(3) }.toSet().size)
        assertEquals(Step.Caesar(3), Way.CAESAR.step(3))
    }
}
