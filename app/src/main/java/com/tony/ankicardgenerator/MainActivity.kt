package com.tony.ankicardgenerator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tony.ankicardgenerator.data.local.SecurityManager
import com.tony.ankicardgenerator.data.local.SettingsRepository
import com.tony.ankicardgenerator.data.local.WordTracker
import com.tony.ankicardgenerator.data.remote.OpenAI
import com.tony.ankicardgenerator.data.repository.AnkiRepository
import com.tony.ankicardgenerator.domain.FlashcardGenerator
import com.tony.ankicardgenerator.ui.MainScreen
import com.tony.ankicardgenerator.ui.MainViewModel
import com.tony.ankicardgenerator.ui.SettingsViewModel
import com.tony.ankicardgenerator.ui.theme.AnkiCardGeneratorTheme
import com.tony.ankicardgenerator.work.MediaGenerationWorker

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Permission granted
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val securityManager = SecurityManager(applicationContext)
        val wordTracker = WordTracker(applicationContext)
        val ankiRepository = AnkiRepository(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)

        if (!ankiRepository.hasAnkiPermission()) {
            requestPermissionLauncher.launch("com.ichi2.anki.permission.READ_WRITE_DATABASE")
        }

        val openAIService = OpenAI.createService()
        val generator = FlashcardGenerator(ankiRepository, openAIService, wordTracker)

        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(
                        securityManager,
                        settingsRepository,
                        generator,
                        wordTracker,
                        enqueueMediaGeneration = { noteId, imagePrompt ->
                            MediaGenerationWorker.enqueue(applicationContext, noteId, imagePrompt)
                        }
                    ) as T
                    modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                        SettingsViewModel(settingsRepository, ankiRepository) as T
                    else -> throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
                }
            }
        }
        val viewModel = ViewModelProvider(this, viewModelFactory)[MainViewModel::class.java]
        val settingsViewModel = ViewModelProvider(this, viewModelFactory)[SettingsViewModel::class.java]

        setContent {
            AnkiCardGeneratorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel, settingsViewModel)
                }
            }
        }
    }
}
