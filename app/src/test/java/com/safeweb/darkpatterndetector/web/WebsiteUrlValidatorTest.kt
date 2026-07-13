package com.safeweb.darkpatterndetector.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteUrlValidatorTest {
    @Test
    fun normalizesValidHttpsUrl() {
        assertEquals(
            "https://example.com/path?q=1",
            WebsiteUrlValidator.normalize("  HTTPS://Example.COM/path?q=1#fragment  ")
        )
    }

    @Test
    fun rejectsInsecureAndLocalSchemes() {
        assertNull(WebsiteUrlValidator.normalize("http://example.com"))
        assertNull(WebsiteUrlValidator.normalize("file:///tmp/page.html"))
        assertNull(WebsiteUrlValidator.normalize("javascript:alert(1)"))
        assertNull(WebsiteUrlValidator.normalize("https://user:password@example.com"))
    }

    @Test
    fun allowsOnlySameSiteMainFrameNavigation() {
        assertTrue(WebsiteUrlValidator.isSameSite("https://www.example.com/shop", "https://example.com/"))
        assertFalse(WebsiteUrlValidator.isSameSite("https://login.example.net/", "https://example.com/"))
        assertFalse(WebsiteUrlValidator.isSameSite("http://example.com/", "https://example.com/"))
    }
}
