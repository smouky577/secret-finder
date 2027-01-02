package com.drbaysinger.onionfinder.ui

import com.drbaysinger.onionfinder.scan.Certainty
import com.drbaysinger.onionfinder.scan.Finding
import com.drbaysinger.onionfinder.scan.Place
import com.drbaysinger.onionfinder.scan.PlaceKind
import org.junit.Assert.assertEquals
import org.junit.Test

class SummaryTest {
    private fun finding(certainty: Certainty, locked: Int? = null) = Finding(certainty, if (locked == null) "text" else "", Place(PlaceKind.PIXELS), emptyList(), locked = locked)

    @Test
    fun lockedMessageIsToldAtOnce() {
        val locked = finding(Certainty.POSSIBLE, 14)
        val possible = finding(Certainty.POSSIBLE)
        assertEquals("Може да има скрито съобщение, заключено с парола.", summary(listOf(locked), true))
        assertEquals("Може да има скрито съобщение, заключено с парола.", summary(listOf(possible, locked), true))
        assertEquals("Found: sure 1, possible 1. There may be a hidden message, locked with a password.", summary(listOf(finding(Certainty.SURE), possible, locked), false))
        assertEquals("Не намерих нищо сигурно или вероятно. Може да има нещо, скрито с парола или по друг начин.", summary(listOf(possible), true))
    }
}
