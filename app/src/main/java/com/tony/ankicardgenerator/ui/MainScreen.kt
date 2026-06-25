package com.tony.ankicardgenerator.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tony.ankicardgenerator.data.remote.AnkiCardFields

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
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
        OutlinedTextField(
            value = word,
            onValueChange = { word = it },
            label = { Text("Korean Word") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = { viewModel.generateCard(word) },
            modifier = Modifier.fillMaxWidth(),
            enabled = word.isNotBlank() && uiState !is UiState.Loading
        ) {
            Text("Check / Generate")
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        // Main Section: Content
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Success -> {
                    CardResult(state.card, state.alreadyExists)
                }
                is UiState.Error -> {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    Text(
                        text = "Enter a Korean word to start",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
fun CardResult(card: AnkiCardFields, alreadyExists: Boolean) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Text(
                text = if (alreadyExists) "Card already exists!" else "Card created!",
                style = MaterialTheme.typography.headlineSmall,
                color = if (alreadyExists) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            ResultField("Hangeul", card.hangeul)
            ResultField("Translation", card.traduction)
            ResultField("Korean Definition", card.definitionKr)
            ResultField("Examples", card.exampleKorean.replace("|", "\n"))
            ResultField("Notes", card.notes)
            ResultField("Hanja", card.hanja)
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
