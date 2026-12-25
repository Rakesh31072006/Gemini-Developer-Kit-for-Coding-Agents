package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GeminiDocsAiRepository
import com.example.data.McpProbeRepository
import com.example.data.PreferencesRepository
import com.example.firebase.configureAppCheck
import com.example.ui.SkillMcpApp
import com.example.ui.SkillMcpViewModel
import com.example.ui.theme.SkillMcpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val preferencesRepository = PreferencesRepository(applicationContext)
        val probeRepository = McpProbeRepository()
        val aiRepository = GeminiDocsAiRepository()
        val factory = SkillMcpViewModel.Factory(
            preferencesRepository = preferencesRepository,
            probeRepository = probeRepository,
            aiRepository = aiRepository
        )

        setContent {
            val viewModel: SkillMcpViewModel = viewModel(factory = factory)
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            SkillMcpTheme(themeMode = themeMode) {
                SkillMcpApp(viewModel = viewModel)
            }
        }
    }
}
