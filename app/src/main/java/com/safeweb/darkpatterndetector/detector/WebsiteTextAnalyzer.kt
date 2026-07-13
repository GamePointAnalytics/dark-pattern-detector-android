package com.safeweb.darkpatterndetector.detector

import android.util.Log
import android.os.SystemClock
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.TextPart
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

private const val TAG = "WebsiteTextAnalyzer"

/**
 * Analyzes extracted website text for dark patterns.
 *
 * Strategy:
 *  1. Try Gemini Nano if available (best accuracy).
 *  2. Fall back to local regex matching.
 */
class WebsiteTextAnalyzer {

    /**
     * Analyze website text.
     * 
     * @param extractedText The text to analyze
     */
    suspend fun analyze(extractedText: String): AnalysisResult {
        val startTime = SystemClock.elapsedRealtime()

        // --- Attempt 1: Gemini Nano Prompt API (only if available) ---
        var nanoResult: List<DarkPattern>? = null
        nanoResult = try {
            withTimeoutOrNull(8.seconds) { tryGeminiNano(extractedText) }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini Nano process failed", e)
            null
        }

        if (nanoResult != null) {
            val elapsed = SystemClock.elapsedRealtime() - startTime
            return AnalysisResult(
                patterns = nanoResult,
                modelUsed = "Gemini Nano (Text, on-device)",
                analysisTimeMs = elapsed,
                extractedText = extractedText
            )
        }

        // --- Attempt 2: Regex fallback ---
        val regexPatterns = TextPatternDetector.matchPatterns(extractedText)
        val elapsed = SystemClock.elapsedRealtime() - startTime
        return AnalysisResult(
            patterns = regexPatterns,
            modelUsed = "Regex (on-device fallback)",
            analysisTimeMs = elapsed,
            extractedText = extractedText
        )
    }

    private suspend fun tryGeminiNano(text: String): List<DarkPattern>? {
        return try {
            val client = Generation.getClient()
            try {
                if (!client.ensureAvailable()) return null
                val request = GenerateContentRequest.builder(TextPart(buildPrompt(text))).build()
                val response = client.generateContent(request)
                NanoResponseParser.parse(response.candidates.firstOrNull()?.text)
                    .takeIf { it.isNotEmpty() }
            } finally {
                client.close()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildPrompt(websiteText: String): String {
        val truncated = if (websiteText.length > 1000) websiteText.take(1000) + "..." else websiteText
        return """
            Analyze the following website text for dark patterns.
            Output format: PATTERN: <type>|<text excerpt>
            Types: FAKE_URGENCY, FAKE_SCARCITY, FAKE_SOCIAL_PROOF, CONFIRMSHAMING, HIDDEN_COSTS, HIDDEN_SUBSCRIPTION, NAGGING, OBSTRUCTION, PRESELECTION, TRICK_WORDING, FORCED_ACTION, SNEAKING.
            If none, output: NONE
            
            Text: $truncated
        """.trimIndent()
    }

}
