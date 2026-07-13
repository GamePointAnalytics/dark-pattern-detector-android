package com.safeweb.darkpatterndetector

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.safeweb.darkpatterndetector.detector.AnalysisResult
import com.safeweb.darkpatterndetector.data.AnalysisRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import android.content.Context

/**
 * ViewModel for the analysis flow.
 * Manages the screenshot bitmap (in-memory only) and analysis state.
 */
class AnalysisViewModel(
    private val repository: AnalysisRepository
) : ViewModel() {

    sealed class UiState {
        data object Idle : UiState()
        data class Analyzing(val websiteUrl: String? = null) : UiState()
        data class Results(
            val result: AnalysisResult,
            val screenshotBitmap: Bitmap? = null
        ) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null

    /**
     * Load a bitmap from a content URI and start analysis.
     */
    fun analyzeFromUri(uri: Uri) {
        startAnalysis(UiState.Analyzing()) {
            try {
                val analysis = repository.analyzeScreenshot(uri)
                _uiState.value = UiState.Results(
                    result = analysis.result,
                    screenshotBitmap = analysis.bitmap
                )
            } catch (_: Exception) {
                _uiState.value = UiState.Error("Could not analyze this image.")
            }
        }
    }

    fun beginWebsiteLoading(url: String) {
        analysisJob?.cancel()
        _uiState.value = UiState.Analyzing(websiteUrl = url)
    }

    fun analyzeWebsite(text: String) {
        startAnalysis(UiState.Analyzing(websiteUrl = "")) {
            try {
                val result = repository.analyzeWebsiteText(text)
                _uiState.value = UiState.Results(result = result)
            } catch (_: Exception) {
                _uiState.value = UiState.Error("Website analysis failed.")
            }
        }
    }

    fun showError(message: String) {
        analysisJob?.cancel()
        _uiState.value = UiState.Error(message)
    }

    /**
     * Reset to idle state and discard the bitmap from memory.
     */
    fun reset() {
        analysisJob?.cancel()
        _uiState.value = UiState.Idle
    }

    override fun onCleared() {
        analysisJob?.cancel()
    }

    private fun startAnalysis(state: UiState.Analyzing, block: suspend () -> Unit) {
        analysisJob?.cancel()
        _uiState.value = state
        analysisJob = viewModelScope.launch { block() }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val repository = AnalysisRepository(context)
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AnalysisViewModel::class.java))
                    return AnalysisViewModel(repository) as T
                }
            }
        }
    }
}
