package com.drbaysinger.onionfinder.hide

import com.drbaysinger.onionfinder.ui.describe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingTest {
    private val page = HidePage.open("<html><body><p>one</p><p onclick=\"x()\">two</p><img src=\"a.png\" width=\"100\" height=\"80\"></body></html>".toByteArray())!!
    private val file = HidePage.open("one\ntwo\n".toByteArray())!!
    private val text = Secret.of("a text to hide")
    private val link = Secret.of("https://example.com/a")

    private fun missing(secret: Secret, page: HidePage?, method: HideMethod, element: PageElement? = null, image: Boolean = false, zone: Zone? = null) =
        missing(secret, page != null, method, element, image, zone)

    @Test
    fun `the steps are asked for in their order`() {
        assertEquals(Missing.TEXT, missing(Secret.of(" "), null, HideMethod.COMMENT_BASE64))
        assertEquals(Missing.PAGE, missing(text, null, HideMethod.COMMENT_BASE64))
        assertNull(missing(text, page, HideMethod.COMMENT_BASE64))
    }

    @Test
    fun `a wrong address is asked for before the page`() {
        assertEquals(Missing.RIGHT_ADDRESS, missing(Secret.of("abc.onion"), null, HideMethod.COMMENT_BASE64))
    }

    @Test
    fun `the first way of a page and of a text file needs nothing more`() {
        assertNull(missing(text, page, HideMethod.first(page.isHtml)))
        assertNull(missing(text, file, HideMethod.first(file.isHtml)))
        // And it really hides.
        assertEquals("a text to hide", page.hide(text, HideMethod.first(true), null, null, false).payload)
        assertEquals("a text to hide", file.hide(text, HideMethod.first(false), null, null, false).payload)
    }

    @Test
    fun `an element has to be chosen, and for a tap it has to be free`() {
        val free = page.elements.first { !it.hasClick }
        val taken = page.elements.first { it.hasClick }
        assertEquals(Missing.ELEMENT, missing(text, page, HideMethod.DATA))
        assertNull(missing(text, page, HideMethod.DATA, taken))
        assertEquals(Missing.ADDRESS, missing(text, page, HideMethod.ONCLICK, free))
        assertEquals(Missing.ELEMENT, missing(link, page, HideMethod.ONCLICK))
        assertEquals(Missing.FREE_ELEMENT, missing(link, page, HideMethod.ONCLICK, taken))
        assertNull(missing(link, page, HideMethod.ONCLICK, free))
    }

    @Test
    fun `a zone needs an address, an image and the zone itself`() {
        assertEquals(Missing.ADDRESS, missing(text, page, HideMethod.AREA))
        assertEquals(Missing.IMAGE, missing(link, page, HideMethod.AREA))
        assertEquals(Missing.ZONE, missing(link, page, HideMethod.AREA, image = true))
        assertNull(missing(link, page, HideMethod.AREA, image = true, zone = Zone(0, 0, 50, 50)))
    }

    @Test
    fun `every missing thing is explained in both languages`() {
        for (it in Missing.entries) {
            assertTrue(describe(it, true).any { letter -> letter in 'а'..'я' })
            assertTrue(describe(it, false).none { letter -> letter in 'а'..'я' })
        }
    }
}
