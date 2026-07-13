package com.safeweb.darkpatterndetector

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safeweb.darkpatterndetector.ui.screens.AnalyzingScreen
import com.safeweb.darkpatterndetector.ui.screens.ErrorScreen
import com.safeweb.darkpatterndetector.ui.screens.HomeScreen
import com.safeweb.darkpatterndetector.ui.screens.ResultsScreen
import com.safeweb.darkpatterndetector.ui.screens.WebsiteProgressScreen
import com.safeweb.darkpatterndetector.ui.theme.DarkPatternDetectorTheme
import com.safeweb.darkpatterndetector.web.WebsiteTextExtractor

class MainActivity : ComponentActivity() {
    private val analysisViewModel: AnalysisViewModel by viewModels {
        AnalysisViewModel.factory(applicationContext)
    }
    private lateinit var websiteTextExtractor: WebsiteTextExtractor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        websiteTextExtractor = WebsiteTextExtractor(this)

        setContent {
            DarkPatternDetectorTheme {
                val uiState by analysisViewModel.uiState.collectAsStateWithLifecycle()
                val galleryLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri: Uri? -> uri?.let(analysisViewModel::analyzeFromUri) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    when (val state = uiState) {
                        AnalysisViewModel.UiState.Idle -> HomeScreen(
                            onImportFromGallery = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onAnalyzeWebsite = ::startWebsiteAnalysis,
                            modifier = modifier
                        )

                        is AnalysisViewModel.UiState.Analyzing -> {
                            if (state.websiteUrl != null) {
                                WebsiteProgressScreen(state.websiteUrl, modifier)
                            } else {
                                AnalyzingScreen(modifier)
                            }
                        }

                        is AnalysisViewModel.UiState.Results -> ResultsScreen(
                            result = state.result,
                            screenshotBitmap = state.screenshotBitmap,
                            onDismiss = analysisViewModel::reset,
                            modifier = modifier
                        )

                        is AnalysisViewModel.UiState.Error -> ErrorScreen(
                            message = state.message,
                            onDismiss = analysisViewModel::reset,
                            modifier = modifier
                        )
                    }
                }
            }
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onDestroy() {
        websiteTextExtractor.destroy()
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        when {
            intent.type?.startsWith("image/") == true -> extractImageUri(intent)?.let {
                analysisViewModel.analyzeFromUri(it)
            } ?: analysisViewModel.showError("Could not read the shared image.")

            intent.type == "text/plain" -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                startWebsiteAnalysis(sharedText)
            }
        }
    }

    private fun startWebsiteAnalysis(rawUrl: String) {
        val normalizedUrl = websiteTextExtractor.extract(
            rawUrl = rawUrl,
            onTextExtracted = analysisViewModel::analyzeWebsite,
            onError = analysisViewModel::showError
        ) ?: return
        analysisViewModel.beginWebsiteLoading(normalizedUrl)
    }

    private fun extractImageUri(intent: Intent): Uri? {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
    }
}
