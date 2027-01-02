package com.drbaysinger.onionfinder.scan

import com.drbaysinger.onionfinder.decode.Decoders
import com.drbaysinger.onionfinder.decode.Language
import com.drbaysinger.onionfinder.decode.Links
import com.drbaysinger.onionfinder.decode.Step
import com.drbaysinger.onionfinder.onion.OnionCheck
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import org.jsoup.parser.Parser

/** The ways to decode a text by hand, in the order of their buttons. */
enum class Way {
    BASE64, BASE32, HEX, BINARY, DECIMAL, URL, HTML, MORSE, CAESAR, ROT47, ATBASH, REVERSE;

    fun step(shift: Int = 0): Step = when (this) {
        BASE64 -> Step.Base64
        BASE32 -> Step.Base32
        HEX -> Step.Hex
        BINARY -> Step.Binary
        DECIMAL -> Step.Decimal
        URL -> Step.Url
        HTML -> Step.Html
        MORSE -> Step.Morse
        CAESAR -> Step.Caesar(shift)
        ROT47 -> Step.Rot47
        ATBASH -> Step.Atbash
        REVERSE -> Step.Reverse
    }
}

sealed interface Decoded {
    data class Text(val text: String) : Decoded

    /** The text is not written in this way. */
    data object NotThis : Decoded

    /** It is written in this way, but what comes out is not a text. */
    data object NotText : Decoded
}

object Ways {
    /** Decodes the whole [text]. [shift] is only for Caesar. */
    fun decode(way: Way, text: String, shift: Int = 0): Decoded = when {
        text.isBlank() -> Decoded.NotThis
        else -> when (way) {
            Way.BASE64 -> codes(Decoders.wholeBase64(text))
            Way.BASE32 -> codes(Decoders.wholeBase32(text))
            Way.HEX -> codes(Decoders.wholeHex(text)?.let(::listOf))
            Way.BINARY -> codes(Decoders.wholeBinary(text)?.let(::listOf))
            Way.DECIMAL -> codes(Decoders.wholeDecimal(text)?.let(::listOf))
            Way.URL -> url(text)
            Way.HTML -> Parser.unescapeEntities(text, false).let { if (it == text) Decoded.NotThis else Decoded.Text(it) }
            Way.MORSE -> morse(text)?.let { Decoded.Text(it) } ?: Decoded.NotThis
            Way.CAESAR -> if (text.any(::isLatin)) Decoded.Text(Decoders.caesar(text, shift)) else Decoded.NotThis
            Way.ROT47 -> if (text.any { it in '!'..'~' }) Decoded.Text(Decoders.rot47(text)) else Decoded.NotThis
            Way.ATBASH -> if (text.any(::isLatin)) Decoded.Text(Decoders.atbash(text)) else Decoded.NotThis
            Way.REVERSE -> Decoded.Text(Decoders.reverse(text))
        }
    }

    /** The shift that gives a right address or the most known words, or 1 when nothing is known. */
    fun suggestShift(text: String): Int {
        val beginning = text.take(2000)
        val moved = (1..25).map { it to Decoders.caesar(beginning, it) }
        return moved.firstOrNull { (_, clear) -> Links.addresses(clear).any { it.check == OnionCheck.Valid } }?.first
            ?: moved.map { (shift, clear) -> shift to Language.score(clear) }.filter { it.second > 0 }.maxByOrNull { it.second }?.first ?: 1
    }

    /** How many letters and digits of [decoded] stood as codes in [text]. */
    fun hiddenLetters(way: Way, text: String, decoded: String): Int {
        val open = text.replace(if (way == Way.URL) percent else entity, "")
        return decoded.count { it.isLetterOrDigit() } - open.count { it.isLetterOrDigit() }
    }

    private val percent = Regex("%[0-9A-Fa-f]{2}")
    private val entity = Regex("&#?\\w{1,10};?")

    private fun isHex(c: Char) = c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F'
    private fun isLatin(c: Char) = c in 'a'..'z' || c in 'A'..'Z'

    private fun codes(codes: List<ByteArray>?): Decoded {
        if (codes == null) return Decoded.NotThis
        return Decoded.Text(codes.map { TextBytes.decode(it) ?: return Decoded.NotText }.joinToString("\n"))
    }

    /** What is not written with "%" stays as it is. */
    private fun url(text: String): Decoded {
        val result = StringBuilder()
        var found = false
        var i = 0
        while (i < text.length) {
            // Neighbouring codes are one piece, because a Cyrillic letter is two of them.
            val bytes = ByteArrayOutputStream()
            while (i + 2 < text.length && text[i] == '%') {
                val byte = text.substring(i + 1, i + 3).takeIf { it.all(::isHex) }?.toInt(16) ?: break
                bytes.write(byte)
                i += 3
            }
            if (bytes.size() == 0) { result.append(text[i++]); continue }
            found = true
            val clear = try { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString() } catch (_: CharacterCodingException) { return Decoded.NotText }
            if (clear.any { it.isISOControl() && it !in "\n\r\t" }) return Decoded.NotText
            result.append(clear)
        }
        return if (found) Decoded.Text(result.toString()) else Decoded.NotThis
    }

    private val wordGap = Regex("\\s*[/|]\\s*|\\s*\\n\\s*|\\s{2,}")

    private fun morse(text: String): String? {
        val signs = text.trim().map { if (it in "·•∙") '.' else if (it in "–—−_‒") '-' else it }.joinToString("")
        if (signs.any { it != '.' && it != '-' && it != '/' && it != '|' && !it.isWhitespace() }) return null
        val words = signs.split(wordGap).filter { it.isNotEmpty() }
        return words.map { word -> word.split(' ', '\t').map { morse[it] ?: return null }.joinToString("") }.joinToString(" ").ifEmpty { null }
    }

    private val morse: Map<String, Char> = (
        "A.- B-... C-.-. D-.. E. F..-. G--. H.... I.. J.--- K-.- L.-.. M-- N-. O--- P.--. Q--.- R.-. S... T- U..- V...- W.-- X-..- Y-.-- Z--.. " +
            "0----- 1.---- 2..--- 3...-- 4....- 5..... 6-.... 7--... 8---.. 9----. ,--..-- ?..--.. '.----. !-.-.-- (-.--. )-.--.- :---... ;-.-.-. =-...- +.-.-. \".-..-. @.--.-."
        ).split(' ').associate { it.drop(1) to it[0] } + mapOf(".-.-.-" to '.', "-..-." to '/', "-....-" to '-')
}
