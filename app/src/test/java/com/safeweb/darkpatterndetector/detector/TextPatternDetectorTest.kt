package com.safeweb.darkpatterndetector.detector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextPatternDetectorTest {
    @Test
    fun detectsMultiplePatternTypes() {
        val results = TextPatternDetector.matchPatterns(
            "Hurry, offer ends tonight. Only 2 left. A $4.99 service fee applies."
        )

        assertEquals(
            setOf(
                PatternType.FAKE_URGENCY,
                PatternType.FAKE_SCARCITY,
                PatternType.HIDDEN_COSTS
            ),
            results.map { it.type }.toSet()
        )
    }

    @Test
    fun returnsAtMostOneResultPerPatternType() {
        val results = TextPatternDetector.matchPatterns(
            "Hurry, act now: this limited-time offer ends tonight."
        )

        assertEquals(1, results.count { it.type == PatternType.FAKE_URGENCY })
    }

    @Test
    fun ignoresOrdinaryText() {
        val results = TextPatternDetector.matchPatterns(
            "Read the product details and choose the option that works for you."
        )

        assertTrue(results.isEmpty())
    }
}
