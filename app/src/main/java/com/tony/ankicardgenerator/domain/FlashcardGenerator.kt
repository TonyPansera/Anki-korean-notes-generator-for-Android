package com.tony.ankicardgenerator.domain

import com.google.gson.Gson
import com.tony.ankicardgenerator.data.remote.*
import com.tony.ankicardgenerator.data.repository.AnkiRepository

class FlashcardGenerator(
    private val ankiRepository: AnkiRepository,
    private val openAIService: OpenAIService
) {
    private val gson = Gson()

    suspend fun generateCard(word: String, apiKey: String): GenerationResult {
        // 1. Check Anki
        val existingCard = ankiRepository.findNoteByHangeul(word)
        if (existingCard != null) {
            return GenerationResult.Success(existingCard, alreadyExists = true)
        }

        // 2. Call OpenAI
        return try {
            val response = openAIService.getChatCompletion(
                apiKey = "Bearer $apiKey",
                request = ChatRequest(
                    messages = listOf(
                        ChatMessage("system", SYSTEM_PROMPT),
                        ChatMessage("user", word)
                    )
                )
            )

            val content = response.choices.firstOrNull()?.message?.content ?: return GenerationResult.Error("No response from AI")
            val payload = gson.fromJson(content, AnkiCardPayload::class.java)
            val newCard = payload.cards.firstOrNull() ?: return GenerationResult.Error("No card generated")

            // 3. Add to Anki
            val noteId = ankiRepository.addNote(newCard)
            if (noteId != null) {
                GenerationResult.Success(newCard, alreadyExists = false)
            } else {
                GenerationResult.Error("Failed to add card to Anki")
            }
        } catch (e: Exception) {
            GenerationResult.Error("Error: ${e.message}")
        }
    }

    companion object {
        const val SYSTEM_PROMPT = """You are a strict data parsing backend for a Korean-English dictionary app. Analyze the input list of Korean words. For each word, generate its English translation, a short Korean definition, exactly 5 polite informal example sentences in Korean, helpful grammatical/nuance notes in Korean, and Hanja if applicable. If a word has multiple meanings, duplicate the entry for each meaning.

CRITICAL: Return exclusively a JSON object with a single root key 'cards' containing an array of objects. Each object MUST strictly use these exact field names:
- "Hangeul": The exact word in Korean characters.
- "Traduction": The primary meaning translated clearly into English.
- "Image": Leave this as an empty string ("").
- "Definition_kr": A simple, natural monolingual definition written ENTIRELY in Korean (no French/English).
- "example_korean": A single string containing EXACTLY 5 natural example sentences using the word, separated by the '|' character (e.g., "Sentence 1.|Sentence 2.|..."). Each sentence must be strictly conjugated in the polite informal style (해요체), written ENTIRELY in Korean.
- "notes": Contextual, high-value notes written in Korean.
- "Hanja": Traditional Chinese characters if applicable, otherwise an empty string ("").

Do not include markdown wrappers or extra text."""
    }
}

sealed class GenerationResult {
    data class Success(val card: AnkiCardFields, val alreadyExists: Boolean) : GenerationResult()
    data class Error(val message: String) : GenerationResult()
}
