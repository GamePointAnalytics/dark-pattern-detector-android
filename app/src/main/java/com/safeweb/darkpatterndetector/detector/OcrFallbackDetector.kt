package com.safeweb.darkpatterndetector.detector

import android.graphics.Bitmap
import android.os.SystemClock
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Fallback detector using ML Kit OCR + regex matching.
 * Used when Gemini Nano is unavailable on the device.
 * Still 100% on-device — no network required.
 */
class OcrFallbackDetector {

    /**
     * Analyze a screenshot using OCR + regex matching.
     */
    suspend fun analyze(bitmap: Bitmap): AnalysisResult {
        val startTime = SystemClock.elapsedRealtime()
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

        val extractedText = try {
            extractText(bitmap, recognizer)
        } finally {
            recognizer.close()
        }

        // Step 2: Match against regex patterns using shared detector
        val patterns = TextPatternDetector.matchPatterns(extractedText)

        val elapsed = SystemClock.elapsedRealtime() - startTime

        return AnalysisResult(
            patterns = patterns,
            modelUsed = "OCR + Regex (fallback)",
            analysisTimeMs = elapsed,
            extractedText = extractedText
        )
    }

    /**
     * Extract text from bitmap using ML Kit Text Recognition.
     */
    private suspend fun extractText(
        bitmap: Bitmap,
        recognizer: com.google.mlkit.vision.text.TextRecognizer
    ): String {
        val inputImage = InputImage.fromBitmap(bitmap, 0)

        return suspendCancellableCoroutine { cont ->
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    cont.resume(visionText.text)
                }
                .addOnFailureListener { e ->
                    cont.resumeWithException(e)
                }
        }
    }
}
