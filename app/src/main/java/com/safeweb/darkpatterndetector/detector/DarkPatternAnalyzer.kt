package com.safeweb.darkpatterndetector.detector

import android.graphics.Bitmap

/**
 * Orchestrator that selects the best available detection engine.
 * Tries Gemini Nano first (best accuracy), falls back to OCR + regex.
 * All processing is 100% on-device.
 */
class DarkPatternAnalyzer {

    /**
     * Analyze a screenshot for dark patterns.
     *
     * @param bitmap The screenshot to analyze (in-memory only)
     * @return Analysis results
     */
    suspend fun analyze(bitmap: Bitmap): AnalysisResult {
        val nanoResult = GeminiNanoDetector().analyze(bitmap)
        if (nanoResult?.patterns?.isNotEmpty() == true) return nanoResult

        val ocrResult = OcrFallbackDetector().analyze(bitmap)
        return if (ocrResult.patterns.isNotEmpty() || nanoResult == null) ocrResult else nanoResult
    }
}
