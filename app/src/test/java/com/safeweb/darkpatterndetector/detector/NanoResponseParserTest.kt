package com.safeweb.darkpatterndetector.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoResponseParserTest {
    @Test
    fun parsesStructuredFindingsAndDeduplicatesTypes() {
        val patterns = NanoResponseParser.parse(
            """
                PATTERN: FAKE_URGENCY|Offer ends tonight
                PATTERN: FAKE_URGENCY|Only ten minutes remain
                PATTERN: HIDDEN_COSTS|Service fee shown at checkout
            """.trimIndent()
        )

        assertEquals(listOf(PatternType.FAKE_URGENCY, PatternType.HIDDEN_COSTS), patterns.map { it.type })
    }

    @Test
    fun rejectsUnknownOrUnstructuredOutput() {
        assertTrue(NanoResponseParser.parse("NONE").isEmpty())
        assertTrue(NanoResponseParser.parse("This page looks suspicious.").isEmpty())
        assertTrue(NanoResponseParser.parse("PATTERN: MADE_UP|evidence").isEmpty())
    }
}
