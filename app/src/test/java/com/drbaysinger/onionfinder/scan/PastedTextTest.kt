package com.drbaysinger.onionfinder.scan

import com.drbaysinger.onionfinder.decode.Step
import com.drbaysinger.onionfinder.onion.OnionCheck
import com.drbaysinger.onionfinder.scan.TestImages.address
import java.util.Base64
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PastedTextTest {
    private val message = "The secret key is under the bridge"
    private fun b64(text: String) = Base64.getEncoder().encodeToString(text.toByteArray())
    private fun search(text: String) = PastedText.search(text) {}.findings

    private fun List<Finding>.text(text: String, certainty: Certainty = Certainty.PROBABLE): Finding {
        val found = firstOrNull { it.value == text }
        assertNotNull("not found, only: ${map { it.value.take(80) to it.steps }}", found)
        assertEquals(certainty, found!!.certainty)
        return found
    }

    private fun decimal(text: String) = text.toByteArray().joinToString(" ") { "${it.toInt() and 0xFF}" }
    private fun percent(text: String) = text.toByteArray().joinToString("") { "%%%02X".format(it) }
    private fun entities(text: String) = text.map { "&#${it.code};" }.joinToString("")
    private fun rot47(text: String) = (Ways.decode(Way.ROT47, text) as Decoded.Text).text
    private fun atbash(text: String) = (Ways.decode(Way.ATBASH, text) as Decoded.Text).text

    @Test
    fun theExampleOfTheMockup() {
        val a = address()
        val found = search(b64(a) + "\n" + b64(encodeCaesar(message, 3)))
        assertEquals(OnionCheck.Valid, found.first().onion)
        assertEquals(a, found.first().value)
        assertEquals(listOf(Step.Base64, Step.Caesar(3)), found.text(message).steps)
    }

    @Test
    fun newWays() {
        val ways = mapOf(Step.Decimal to decimal(message), Step.Url to percent(message), Step.Html to entities(message), Step.Rot47 to rot47(message), Step.Atbash to atbash(message))
        for ((step, code) in ways) {
            assertEquals(listOf(step), search(code).text(message).steps)
            assertEquals(listOf(Step.Base64, step), search(b64(code)).text(message).steps)
        }
        val morse = ".... . .-.. .-.. --- / .-- --- .-. .-.. -.."
        assertEquals(listOf(Step.Morse), search(morse).text("HELLO WORLD").steps)
        assertEquals(listOf(Step.Base64, Step.Morse), search(b64(morse)).text("HELLO WORLD").steps)
        // Inside another text.
        assertEquals(listOf(Step.Decimal), search("Find this: ${decimal(message)}!").text(message).steps)
        assertEquals(listOf(Step.Base64), search("key: ${b64("Hello")}").text("Hello").steps)
    }

    @Test
    fun addressIsSureInEveryWay() {
        val a = address()
        for ((step, code) in mapOf(Step.Decimal to decimal(a), Step.Url to percent(a), Step.Html to entities(a), Step.Rot47 to rot47(a), Step.Atbash to atbash(a), Step.Reverse to a.reversed())) {
            val found = search(code).first()
            assertEquals("$step", a, found.value)
            assertEquals(Certainty.SURE, found.certainty)
            assertEquals(listOf(step), found.steps)
        }
    }

    /** In a file a few letters are chance, but here they are everything that was pasted. */
    @Test
    fun shortCodes() {
        for (code in listOf("SGVsbG8=", "48656c6c6f", "JBSWY3DP", "72 101 108 108 111", "Khoor", "olleH", "Svool", "%48%65%6c%6c%6f")) search(code).text("Hello")
        for (code in listOf("SGk=", "4869", "%48%69", "72 105")) search(code).text("Hi", Certainty.POSSIBLE)
    }

    @Test
    fun clearTextIsNotDecoded() {
        for (text in listOf(message, "Meet me at the old bridge at midnight", "Ключът е под камъка до реката", "password", "Fish &amp; chips, 100% sure", "12.05.2027 08:30", "0888 123 456"))
            assertEquals(text, emptyList<String>(), search(text).filter { it.certainty != Certainty.POSSIBLE }.map { it.value })
        // A link in a text that is not decoded is still told.
        assertTrue(search("see https://site.test/a?b=1&amp;c=2 now").any { it.isLink && it.steps.isEmpty() })
    }

    @Test
    fun spacesAndTabs() {
        val bits = message.toByteArray().joinToString("") { (it.toInt() and 0xFF).toString(2).padStart(8, '0') }
        val code = bits.map { if (it == '1') ' ' else '\t' }.joinToString("")
        assertEquals(listOf(Step.Whitespace(true)), search("Nothing here$code").text(message).steps)
        assertEquals(listOf(Step.Whitespace(true)), search(code.chunked(8).joinToString("\n") { "word$it" }).text(message).steps)
    }

    /** Random codes must not become "probable" texts. */
    @Test
    fun randomIsNotProbable() {
        val random = Random(5)
        val letters = ('a'..'z') + ('A'..'Z') + ('0'..'9') + listOf('+', '/')
        var wrong = 0
        repeat(150) { i ->
            val text = (1..8 + i).map { letters.random(random) }.joinToString("")
            val words = (1..4 + i / 8).joinToString(" ") { (1..random.nextInt(3, 9)).map { ('a'..'z').random(random) }.joinToString("") }
            for (code in listOf(text, words)) if (search(code).any { it.certainty != Certainty.POSSIBLE }) wrong++
        }
        println("random codes with a probable text: $wrong of 300")
        assertTrue("$wrong", wrong <= 6)
    }

    @Test
    fun longTextIsFast() {
        val random = Random(3)
        val letters = ('a'..'z') + ('A'..'Z') + ('0'..'9')
        val words = (1..4000).joinToString(" ") { (1..4).map { letters.random(random) }.joinToString("") }
        for (code in listOf(words.take(PastedText.MAX_LENGTH), b64(words).take(PastedText.MAX_LENGTH), b64(b64(words)).take(PastedText.MAX_LENGTH), decimal(words).take(PastedText.MAX_LENGTH), "&#65;%41 ".repeat(2500).take(PastedText.MAX_LENGTH))) {
            val start = System.nanoTime()
            search(code)
            val ms = (System.nanoTime() - start) / 1_000_000
            println("pasted ${code.length} characters: $ms ms")
            assertTrue("$ms ms", ms < 8000)
        }
    }
}
