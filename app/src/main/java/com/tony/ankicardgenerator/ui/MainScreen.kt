package com.tony.ankicardgenerator.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tony.ankicardgenerator.domain.CreatedCard

@Composable
fun MainScreen(viewModel: MainViewModel, settingsViewModel: SettingsViewModel) {
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(viewModel = settingsViewModel, onClose = { showSettings = false })
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val pendingWords by viewModel.pendingWords.collectAsState()
    var word by remember { mutableStateOf("") }
    var showApiKeyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        if (uiState is UiState.ApiKeyMissing) {
            showApiKeyDialog = true
        }
    }

    if (showApiKeyDialog) {
        ApiKeyDialog(
            onDismiss = { showApiKeyDialog = false },
            onSave = {
                viewModel.saveApiKey(it)
                showApiKeyDialog = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Section: Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = word,
                onValueChange = { word = it },
                label = { Text("Word to learn") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    viewModel.generateCard(word) {
                        word = "" // Clear text field on success
                    }
                },
                modifier = Modifier.height(56.dp), // Match TextField height
                enabled = word.isNotBlank() && uiState !is UiState.Loading,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Text("Generate")
            }

            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings")
            }
        }

        if (pendingWords.isNotEmpty()) {
            PendingWordsBanner(
                words = pendingWords,
                retryEnabled = uiState !is UiState.Loading,
                onRetry = { viewModel.retryPendingWords() },
                onDismiss = { viewModel.dismissPendingWords() }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        // Main Section: Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Success -> {
                    CardResults(state.cards, state.warning)
                }
                is UiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error with word: ${state.word}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                else -> {
                    Text(
                        text = "Enter a word to start",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
fun PendingWordsBanner(
    words: List<String>,
    retryEnabled: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        tonalElevation = 3.dp,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "${words.size} word(s) didn't finish: ${words.joinToString(", ")}",
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Dismiss") }
                TextButton(onClick = onRetry, enabled = retryEnabled) { Text("Retry") }
            }
        }
    }
}

@Composable
fun CardResults(cards: List<CreatedCard>, warning: String?) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            val alreadyExists = cards.all { it.alreadyExists }
            Text(
                text = when {
                    alreadyExists -> "Card already exists!"
                    cards.size == 1 -> "Card created!"
                    else -> "${cards.size} cards created (distinct meanings)!"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = if (alreadyExists) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.secondary
            )
            if (warning != null) {
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        itemsIndexed(cards) { index, created ->
            if (cards.size > 1) {
                Text(
                    text = "Meaning ${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = if (index > 0) 16.dp else 0.dp)
                )
            }
            val card = created.card
            ResultField("Word", card.word)
            ResultField("Translation", card.translation)
            ResultField("Definition", card.definition)
            ResultField("Examples", card.examples.replace("|", "\n"))
            ResultField("Notes", card.notes)
            ResultField("Etymology", card.etymology)
            ResultField("Idioms", card.idioms.replace(";;", " — ").replace("|", "\n"))
        }
    }
}

@Composable
fun ResultField(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(text = label, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ApiKeyDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var key by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter OpenAI API Key") },
        text = {
            TextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("API Key") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(key) },
                enabled = key.isNotBlank()
            ) {
                Text("Save")
            }
        }
    )
}
