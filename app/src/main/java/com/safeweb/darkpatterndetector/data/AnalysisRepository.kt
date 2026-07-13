package com.safeweb.darkpatterndetector.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.safeweb.darkpatterndetector.detector.AnalysisResult
import com.safeweb.darkpatterndetector.detector.DarkPatternAnalyzer
import com.safeweb.darkpatterndetector.detector.WebsiteTextAnalyzer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MAX_IMAGE_DIMENSION = 2048

data class ScreenshotAnalysis(
    val result: AnalysisResult,
    val bitmap: Bitmap
)

class AnalysisRepository(context: Context) {
    private val appContext = context.applicationContext
    private val screenshotAnalyzer = DarkPatternAnalyzer()
    private val websiteAnalyzer = WebsiteTextAnalyzer()

    suspend fun analyzeScreenshot(uri: Uri): ScreenshotAnalysis {
        val bitmap = loadBoundedBitmap(uri)
            ?: throw IllegalArgumentException("The selected file is not a readable image.")
        return ScreenshotAnalysis(
            result = screenshotAnalyzer.analyze(bitmap),
            bitmap = bitmap
        )
    }

    suspend fun analyzeWebsiteText(text: String): AnalysisResult {
        return websiteAnalyzer.analyze(text.take(50_000))
    }

    private suspend fun loadBoundedBitmap(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val mimeType = appContext.contentResolver.getType(uri)
        if (mimeType != null && !mimeType.startsWith("image/")) return@withContext null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                width = bounds.outWidth,
                height = bounds.outHeight,
                maxDimension = MAX_IMAGE_DIMENSION
            )
        }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }
}

internal fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var sampleSize = 1
    while (width / sampleSize > maxDimension || height / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    return sampleSize
}
