package com.safeweb.darkpatterndetector.detector

import android.graphics.Bitmap
import android.os.SystemClock
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** Uses Gemini Nano's multimodal Prompt API to classify the screenshot directly. */
class GeminiNanoDetector {
    suspend fun analyze(bitmap: Bitmap): AnalysisResult? {
        val client = Generation.getClient()
        val startedAt = SystemClock.elapsedRealtime()
        return try {
            if (!client.ensureAvailable()) return null

            val request = generateContentRequest(
                ImagePart(bitmap),
                TextPart(DETECTION_PROMPT)
            ) {
                temperature = 0.1f
                candidateCount = 1
                maxOutputTokens = 512
            }
            val response = withTimeoutOrNull(15.seconds) {
                client.generateContent(request)
            } ?: return null

            AnalysisResult(
                patterns = NanoResponseParser.parse(response.candidates.firstOrNull()?.text),
                modelUsed = "Gemini Nano (multimodal, on-device)",
                analysisTimeMs = SystemClock.elapsedRealtime() - startedAt
            )
        } catch (_: Exception) {
            null
        } finally {
            client.close()
        }
    }

    private companion object {
        val DETECTION_PROMPT = """
            Inspect this screenshot for manipulative interface design.
            Return one finding per line using exactly: PATTERN: <TYPE>|<visible text or concise evidence>
            Valid types: FAKE_URGENCY, FAKE_SCARCITY, FAKE_SOCIAL_PROOF, CONFIRMSHAMING,
            HIDDEN_COSTS, HIDDEN_SUBSCRIPTION, NAGGING, OBSTRUCTION, PRESELECTION,
            TRICK_WORDING, FORCED_ACTION, SNEAKING.
            Return NONE if there is no clear evidence. Do not infer facts that are not visible.
        """.trimIndent()
    }
}
