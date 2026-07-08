package com.tony.ankicardgenerator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tony.ankicardgenerator.data.local.SecurityManager
import com.tony.ankicardgenerator.data.local.SettingsRepository
import com.tony.ankicardgenerator.data.local.WordTracker
import com.tony.ankicardgenerator.domain.CreatedCard
import com.tony.ankicardgenerator.domain.FlashcardGenerator
import com.tony.ankicardgenerator.domain.GenerationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val securityManager: SecurityManager,
    private val settingsRepository: SettingsRepository,
    private val generator: FlashcardGenerator,
    private val wordTracker: WordTracker,
    private val enqueueMediaGeneration: (noteId: Long, imagePrompt: String) -> Unit
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState

    private val _pendingWords = MutableStateFlow<List<String>>(emptyList())
    val pendingWords: StateFlow<List<String>> = _pendingWords

    init {
        checkApiKey()
        refreshPendingWords()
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

    fun generateCard(word: String, onSuccess: () -> Unit = {}) {
        val apiKey = securityManager.getApiKey() ?: run {
            _uiState.value = UiState.ApiKeyMissing
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val settings = settingsRepository.getSettings()
            when (val result = generator.generateCards(word.trim(), apiKey, settings)) {
                is GenerationResult.Success -> {
                    _uiState.value = UiState.Success(result.cards, result.warning)
                    onSuccess()
                    enqueueMediaForNewCards(result.cards)
                }
                is GenerationResult.Error -> {
                    _uiState.value = UiState.Error(result.word, result.message)
                }
            }
            refreshPendingWords()
        }
    }

    fun retryPendingWords() {
        val words = _pendingWords.value
        if (words.isEmpty()) return
        val apiKey = securityManager.getApiKey() ?: run {
            _uiState.value = UiState.ApiKeyMissing
            return
        }

        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val settings = settingsRepository.getSettings()
            var lastResult: GenerationResult? = null
            for (word in words) {
                lastResult = generator.generateCards(word, apiKey, settings)
                if (lastResult is GenerationResult.Success) {
                    enqueueMediaForNewCards(lastResult.cards)
                }
            }
            _uiState.value = when (val result = lastResult) {
                is GenerationResult.Success -> UiState.Success(result.cards, result.warning)
                is GenerationResult.Error -> UiState.Error(result.word, result.message)
                null -> UiState.Idle
            }
            refreshPendingWords()
        }
    }

    fun dismissPendingWords() {
        wordTracker.clear()
        refreshPendingWords()
    }

    // Also runs for already-existing notes: the worker is idempotent and fills
    // whatever media a crash or connection loss left missing.
    private fun enqueueMediaForNewCards(cards: List<CreatedCard>) {
        cards.forEach { created ->
            val noteId = created.noteId
            if (noteId != null) {
                enqueueMediaGeneration(noteId, created.card.imagePrompt)
            }
        }
    }

    private fun refreshPendingWords() {
        _pendingWords.value = wordTracker.getPendingWords()
    }
}

sealed class UiState {
    object Idle : UiState()
    object Loading : UiState()
    object ApiKeyMissing : UiState()
    data class Success(
        val cards: List<CreatedCard>,
        val warning: String? = null
    ) : UiState()
    data class Error(val word: String, val message: String) : UiState()
}
