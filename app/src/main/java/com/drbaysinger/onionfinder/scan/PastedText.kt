package com.drbaysinger.onionfinder.scan

class PastedReport(val findings: List<Finding>, val limited: Boolean)

/** Tries all ways on one text that a person pasted. Nothing is run and nothing is sent. */
object PastedText {
    const val MAX_LENGTH = 20_000

    fun search(text: String, tick: () -> Unit): PastedReport {
        val search = TextSearch(pasted = true, tick)
        val place = Place(PlaceKind.TEXT)
        // When everything is one code, what comes out is shown even when it is only two letters.
        for (way in listOf(Way.BASE64, Way.BASE32, Way.HEX, Way.BINARY, Way.DECIMAL)) {
            val decoded = (Ways.decode(way, text) as? Decoded.Text)?.text ?: continue
            if (decoded.trim().length >= 2) search.search(decoded, place, Trust.FIELD, listOf(way.step()))
        }
        search.search(text, place, Trust.NONE)
        search.searchWhitespace(text)
        return PastedReport(search.findings.sortedWith(Finding.order), search.limited)
    }
}
