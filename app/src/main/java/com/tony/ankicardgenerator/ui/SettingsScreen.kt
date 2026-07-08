package com.tony.ankicardgenerator.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tony.ankicardgenerator.data.local.AppSettings
import com.tony.ankicardgenerator.data.local.CardField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onClose: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings

    LaunchedEffect(Unit) { viewModel.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            SectionTitle("Languages")
            OutlinedTextField(
                value = settings.learningLanguage,
                onValueChange = { value -> viewModel.update { it.copy(learningLanguage = value) } },
                label = { Text("Language you're learning") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = settings.nativeLanguage,
                onValueChange = { value -> viewModel.update { it.copy(nativeLanguage = value) } },
                label = { Text("Your language (translations)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Explain idioms in ${settings.idiomLanguage()}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.idiomExplanationsInLearnedLanguage,
                    onCheckedChange = { value ->
                        viewModel.update { it.copy(idiomExplanationsInLearnedLanguage = value) }
                    }
                )
            }

            SectionTitle("AI model")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSettings.MODEL_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = settings.chatModel == preset,
                        onClick = { viewModel.update { it.copy(chatModel = preset) } },
                        label = { Text(preset) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = settings.chatModel,
                onValueChange = { value -> viewModel.update { it.copy(chatModel = value) } },
                label = { Text("Model name (free entry)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("Anki")
            DropdownField(
                label = "Deck",
                value = settings.deckName,
                options = state.deckNames,
                missingText = "Deck not found in AnkiDroid",
                onSelected = { value -> viewModel.update { it.copy(deckName = value) } }
            )
            Spacer(Modifier.height(8.dp))
            DropdownField(
                label = "Note type",
                value = settings.noteTypeName,
                options = state.noteTypeNames,
                missingText = "Note type not found in AnkiDroid",
                onSelected = { value -> viewModel.update { it.copy(noteTypeName = value) } }
            )

            SectionTitle("Field mapping")
            Text(
                text = "Map each card element to a field of the selected note type. " +
                    "The Word must be the note type's FIRST field so duplicate detection works.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            CardField.entries.forEach { role ->
                val mappedName = settings.fieldMapping[role] ?: ""
                DropdownField(
                    label = role.label,
                    value = mappedName.ifEmpty { NOT_MAPPED },
                    options = state.fieldNames + NOT_MAPPED,
                    missingText = "Field \"$mappedName\" not in note type",
                    isMissing = mappedName.isNotEmpty() &&
                        state.fieldNames.isNotEmpty() && mappedName !in state.fieldNames,
                    onSelected = { selected ->
                        viewModel.update {
                            if (selected == NOT_MAPPED) it.copy(fieldMapping = it.fieldMapping - role)
                            else it.copy(fieldMapping = it.fieldMapping + (role to selected))
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private const val NOT_MAPPED = "— not mapped —"

private val CardField.label: String
    get() = when (this) {
        CardField.WORD -> "Word"
        CardField.TRANSLATION -> "Translation"
        CardField.IMAGE -> "Image"
        CardField.DEFINITION -> "Definition"
        CardField.EXAMPLES -> "Example sentences"
        CardField.NOTES -> "Notes"
        CardField.ETYMOLOGY -> "Etymology (e.g. Hanja)"
        CardField.SOUND -> "Audio"
        CardField.IDIOMS -> "Idioms"
    }

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun DropdownField(
    label: String,
    value: String,
    options: List<String>,
    missingText: String,
    onSelected: (String) -> Unit,
    isMissing: Boolean = options.isNotEmpty() && value !in options
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            supportingText = if (isMissing) {
                { Text(missingText, color = MaterialTheme.colorScheme.error) }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledSupportingTextColor = MaterialTheme.colorScheme.error
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (options.isEmpty()) {
                DropdownMenuItem(
                    text = { Text("Nothing found — is AnkiDroid installed and its permission granted?") },
                    onClick = { expanded = false }
                )
            }
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
