package com.focuslock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SitesTest {
    @Test fun `reads the site from an address bar`() {
        assertEquals("youtube.com", Sites.hostOf("https://www.youtube.com/watch?v=1"))
        assertEquals("m.youtube.com", Sites.hostOf("m.youtube.com/feed"))
        assertEquals("reddit.com", Sites.hostOf("Reddit.com:443#top"))
    }

    @Test fun `ignores searches and empty address bars`() {
        assertNull(Sites.hostOf("youtube.com how to focus"))
        assertNull(Sites.hostOf("focus"))
        assertNull(Sites.hostOf(""))
        assertNull(Sites.hostOf(null))
    }
}
