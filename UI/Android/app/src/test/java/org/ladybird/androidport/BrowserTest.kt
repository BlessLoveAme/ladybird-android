package org.ladybird.androidport

import org.junit.Assert.*
import org.junit.Test

class BrowserTest {
    @Test fun coverAndTablet() {
        assertNull(layout(360f, 780f, null).library)
        assertNull(layout(820f, 370f, null).library)
        val tablet = layout(900f, 740f, null)
        assertEquals(tablet.library!!.width, tablet.content.x)
    }
    @Test fun bookAndTabletop() {
        val book = layout(795f, 800f, Split(false, 370f, 400f))
        assertTrue(book.library!!.width < 370 && book.content.x > 400)
        val table = layout(660f, 750f, Split(true, 340f, 340f))
        assertTrue(table.tabletop)
        assertTrue(table.content.height < 340 && table.library!!.y > 340)
    }
    @Test fun tinySideAndKeyboard() {
        val small = layout(440f, 700f, Split(false, 80f, 90f))
        assertNull(small.library)
        assertTrue(small.content.x > 90)
        val keyboard = layout(400f, 320f, Split(true, 400f, 420f))
        assertEquals(320f, keyboard.content.height)
    }
    @Test fun hingeAtWindowEdge() {
        val edge = layout(380f, 780f, Split(false, -8f, 18f))
        assertTrue(edge.content.x > 18f)
    }
    @Test fun addressOrQuery() {
        assertEquals("https://example.org/page", destination(" http://example.org/page "))
        assertEquals("https://xn--e1afmkfd.xn--p1ai", destination("пример.рф"))
        assertEquals("https://duckduckgo.com/?q=a+b%26c", destination("a b&c"))
        assertNull(destination("javascript:alert(1)"))
        assertNull(destination("file:///etc/sample"))
        assertNull(destination("https://example.org@evil.example/"))
        assertFalse(isHttps("content://provider"))
    }
}
