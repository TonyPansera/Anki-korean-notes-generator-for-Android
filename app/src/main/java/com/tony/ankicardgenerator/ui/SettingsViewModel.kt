package com.tony.ankicardgenerator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tony.ankicardgenerator.data.local.AppSettings
import com.tony.ankicardgenerator.data.local.SettingsRepository
import com.tony.ankicardgenerator.data.repository.AnkiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val ankiRepository: AnkiRepository
) : ViewModel() {

    data class SettingsUiState(
        val settings: AppSettings = AppSettings(),
        val deckNames: List<String> = emptyList(),
        val noteTypeNames: List<String> = emptyList(),
        val fieldNames: List<String> = emptyList(),
        val loaded: Boolean = false
    )

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState

    /** Re-queries AnkiDroid so newly created decks/note types show up. */
    fun load() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = settingsRepository.getSettings()
            _uiState.value = SettingsUiState(
                settings = settings,
                deckNames = ankiRepository.getDeckNames(),
                noteTypeNames = ankiRepository.getNoteTypeNames(),
                fieldNames = ankiRepository.getFieldNames(settings.noteTypeName),
                loaded = true
            )
        }
    }

    /** Applies a change and persists immediately (no separate save button). */
    fun update(transform: (AppSettings) -> AppSettings) {
        val previous = _uiState.value.settings
        val newSettings = transform(previous)
        settingsRepository.saveSettings(newSettings)
        _uiState.update { it.copy(settings = newSettings) }

        if (newSettings.noteTypeName != previous.noteTypeName) {
            viewModelScope.launch(Dispatchers.IO) {
                val fields = ankiRepository.getFieldNames(newSettings.noteTypeName)
                _uiState.update { it.copy(fieldNames = fields) }
            }
        }
    }
}
