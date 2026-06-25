package com.tony.ankicardgenerator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tony.ankicardgenerator.data.local.SecurityManager
import com.tony.ankicardgenerator.data.remote.AnkiCardFields
import com.tony.ankicardgenerator.domain.FlashcardGenerator
import com.tony.ankicardgenerator.domain.GenerationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val securityManager: SecurityManager,
    private val generator: FlashcardGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState

    init {
        checkApiKey()
    }

    fun checkApiKey() {
        if (securityManager.getApiKey() == null) {
            _uiState.value = UiState.ApiKeyMissing
        } else if (_uiState.value is UiState.ApiKeyMissing) {
            _uiState.value = UiState.Idle
        }
    }

    fun saveApiKey(key: String) {
        securityManager.saveApiKey(key)
        _uiState.value = UiState.Idle
    }

    fun generateCard(word: String) {
        val apiKey = securityManager.getApiKey() ?: run {
            _uiState.value = UiState.ApiKeyMissing
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            when (val result = generator.generateCard(word, apiKey)) {
                is GenerationResult.Success -> {
                    _uiState.value = UiState.Success(result.card, result.alreadyExists)
                }
                is GenerationResult.Error -> {
                    _uiState.value = UiState.Error(result.message)
                }
            }
        }
    }
}

sealed class UiState {
    object Idle : UiState()
    object Loading : UiState()
    object ApiKeyMissing : UiState()
    data class Success(val card: AnkiCardFields, val alreadyExists: Boolean) : UiState()
    data class Error(val message: String) : UiState()
}
