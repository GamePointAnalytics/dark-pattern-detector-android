package com.safeweb.darkpatterndetector.detector

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.GenerativeModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

internal suspend fun GenerativeModel.ensureAvailable(): Boolean {
    return when (checkStatus()) {
        FeatureStatus.AVAILABLE -> true
        FeatureStatus.DOWNLOADABLE,
        FeatureStatus.DOWNLOADING -> withTimeoutOrNull(60.seconds) {
            val terminalStatus = download().first {
                it is DownloadStatus.DownloadCompleted || it is DownloadStatus.DownloadFailed
            }
            terminalStatus is DownloadStatus.DownloadCompleted
        } ?: false
        else -> false
    }
}
