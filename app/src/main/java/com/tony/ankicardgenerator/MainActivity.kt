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
import com.tony.ankicardgenerator.data.remote.OpenAIService
import com.tony.ankicardgenerator.data.repository.AnkiRepository
import com.tony.ankicardgenerator.domain.FlashcardGenerator
import com.tony.ankicardgenerator.ui.MainScreen
import com.tony.ankicardgenerator.ui.MainViewModel
import com.tony.ankicardgenerator.ui.theme.AnkiCardGeneratorTheme
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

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
        val ankiRepository = AnkiRepository(applicationContext)

        if (!ankiRepository.hasAnkiPermission()) {
            requestPermissionLauncher.launch("com.ichi2.anki.permission.READ_WRITE_DATABASE")
        }
        
        val retrofit = Retrofit.Builder()
            .baseUrl("https://api.openai.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val openAIService = retrofit.create(OpenAIService::class.java)
        
        val generator = FlashcardGenerator(ankiRepository, openAIService)
        
        val viewModelFactory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(securityManager, generator) as T
            }
        }
        val viewModel = ViewModelProvider(this, viewModelFactory)[MainViewModel::class.java]

        setContent {
            AnkiCardGeneratorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(viewModel)
                }
            }
        }
    }
}
