package com.safeweb.darkpatterndetector.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisRepositoryTest {
    @Test
    fun calculatesPowerOfTwoImageSampling() {
        assertEquals(1, calculateInSampleSize(1200, 800, 2048))
        assertEquals(2, calculateInSampleSize(4096, 2048, 2048))
        assertEquals(4, calculateInSampleSize(8000, 6000, 2048))
    }
}
