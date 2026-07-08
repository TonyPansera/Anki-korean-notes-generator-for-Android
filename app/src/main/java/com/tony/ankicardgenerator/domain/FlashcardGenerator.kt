package com.tony.ankicardgenerator.domain

import com.google.gson.Gson
import com.tony.ankicardgenerator.data.local.AppSettings
import com.tony.ankicardgenerator.data.local.CardField
import com.tony.ankicardgenerator.data.local.WordTracker
import com.tony.ankicardgenerator.data.remote.CardContent
import com.tony.ankicardgenerator.data.remote.CardPayload
import com.tony.ankicardgenerator.data.remote.ChatMessage
import com.tony.ankicardgenerator.data.remote.ChatRequest
import com.tony.ankicardgenerator.data.remote.OpenAIService
import com.tony.ankicardgenerator.data.remote.SpeechRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import com.tony.ankicardgenerator.data.repository.AnkiRepository
import java.util.UUID

class FlashcardGenerator(
    private val ankiRepository: AnkiRepository,
    private val openAIService: OpenAIService,
    private val wordTracker: WordTracker
) {
    private val gson = Gson()

    suspend fun generateCards(word: String, apiKey: String, settings: AppSettings): GenerationResult {
        // 0. Track the word immediately for recovery
        wordTracker.addWord(word)

        // 1. Check Anki for existing
        val existing = ankiRepository.findNoteByWord(word, settings)
        if (existing != null) {
            wordTracker.removeWord(word)
            val (noteId, card) = existing
            return GenerationResult.Success(
                listOf(CreatedCard(card, noteId, alreadyExists = true))
            )
        }

        // 2. Call OpenAI Chat and add one note per distinct meaning
        return try {
            val response = openAIService.getChatCompletion(
                apiKey = "Bearer $apiKey",
                request = ChatRequest(
                    model = settings.chatModel,
                    messages = listOf(
                        ChatMessage("system", buildSystemPrompt(settings)),
                        ChatMessage("user", word)
                    )
                )
            )

            val content = response.choices.firstOrNull()?.message?.content
                ?: throw Exception("No response from OpenAI for '$word'")

            val payload = try {
                gson.fromJson(content, CardPayload::class.java)
            } catch (e: Exception) {
                throw Exception("Invalid JSON format from AI for '$word'")
            }
            if (payload.cards.isEmpty()) {
                throw Exception("No card objects found in AI response for '$word'")
            }

            val created = payload.cards.mapNotNull { card ->
                ankiRepository.addNote(card, settings)?.let { noteId ->
                    CreatedCard(card, noteId, alreadyExists = false)
                }
            }

            if (created.isEmpty()) {
                GenerationResult.Error(
                    word,
                    "AnkiDroid rejected the new card(s). Check deck, note type and field mapping in settings."
                )
            } else {
                wordTracker.removeWord(word)
                val failedCount = payload.cards.size - created.size
                val warning = if (failedCount > 0) {
                    "$failedCount of ${payload.cards.size} meanings could not be added to Anki."
                } else null
                GenerationResult.Success(created, warning)
            }
        } catch (e: Exception) {
            GenerationResult.Error(word, e.message ?: "Unknown error occurred.")
        }
    }

    /**
     * Fills whatever media is still missing on the note (audio for the example
     * sentences, an SVG illustration when [imagePrompt] is non-empty). Designed
     * to run repeatedly: it re-reads the note and only generates what is absent.
     *
     * @return true when nothing is missing anymore; false when a retry is needed.
     */
    suspend fun generateMediaForNote(
        noteId: Long,
        imagePrompt: String,
        apiKey: String,
        settings: AppSettings
    ): Boolean = withContext(Dispatchers.IO) {
        // Note deleted or AnkiDroid unavailable: nothing useful to retry forever
        val card = ankiRepository.getNoteFields(noteId, settings) ?: return@withContext true

        var allDone = true

        if (card.sound.isBlank()) {
            if (!generateAudio(noteId, card, apiKey, settings)) allDone = false
        }

        if (card.image.isBlank() && imagePrompt.isNotBlank()) {
            val svg = generateSvg(imagePrompt, apiKey, settings)
            val imageField = settings.fieldMapping[CardField.IMAGE]
            if (svg == null || imageField == null ||
                !ankiRepository.updateNoteFields(noteId, mapOf(imageField to svg))
            ) {
                allDone = false
            }
        }

        allDone
    }

    private suspend fun generateAudio(
        noteId: Long,
        card: CardContent,
        apiKey: String,
        settings: AppSettings
    ): Boolean = coroutineScope {
        val sentences = card.examples.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.isEmpty()) return@coroutineScope true

        val shortId = UUID.randomUUID().toString().take(8)
        val audioResults = sentences.mapIndexed { index, sentence ->
            async {
                try {
                    val filename = "vocab_audio_${shortId}_${index}.mp3"
                    val ttsResponse = openAIService.generateSpeech(
                        apiKey = "Bearer $apiKey",
                        request = SpeechRequest(input = sentence)
                    )
                    val storedName = ankiRepository.storeMediaFile(filename, ttsResponse.bytes())
                    if (storedName != null) sentence to storedName else null
                } catch (e: Exception) {
                    null
                }
            }
        }.awaitAll()

        // All-or-nothing so a retry starts from a consistent state
        if (audioResults.any { it == null }) return@coroutineScope false

        val pairs = audioResults.filterNotNull()
        val updates = buildMap {
            settings.fieldMapping[CardField.SOUND]?.let { field ->
                put(field, pairs.joinToString(" | ") { "[sound:${it.second}]" })
            }
            settings.fieldMapping[CardField.EXAMPLES]?.let { field ->
                put(field, pairs.joinToString(" | ") { "${it.first};;${it.second}" })
            }
        }
        if (updates.isEmpty()) return@coroutineScope true

        ankiRepository.updateNoteFields(noteId, updates)
    }

    private suspend fun generateSvg(
        imagePrompt: String,
        apiKey: String,
        settings: AppSettings
    ): String? {
        return try {
            val response = openAIService.getChatCompletion(
                apiKey = "Bearer $apiKey",
                request = ChatRequest(
                    model = settings.chatModel,
                    messages = listOf(
                        ChatMessage("system", SVG_PROMPT),
                        ChatMessage("user", imagePrompt)
                    ),
                    responseFormat = null // raw SVG markup, not JSON
                )
            )
            val text = response.choices.firstOrNull()?.message?.content ?: return null
            val start = text.indexOf("<svg")
            val end = text.lastIndexOf("</svg>")
            if (start == -1 || end == -1 || end < start) null
            else text.substring(start, end + "</svg>".length)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        const val SVG_PROMPT = """You draw minimalist flat vector illustrations for flashcards. Reply with a single self-contained <svg> element and nothing else: no markdown, no explanation. Requirements: viewBox="0 0 200 200", width="200", height="200", only simple flat shapes with clear silhouettes and pleasant colors, no external references, no scripts, no embedded text."""
    }
}

data class CreatedCard(
    val card: CardContent,
    val noteId: Long?,
    val alreadyExists: Boolean
)

sealed class GenerationResult {
    data class Success(
        val cards: List<CreatedCard>,
        val warning: String? = null
    ) : GenerationResult()

    data class Error(val word: String, val message: String) : GenerationResult()
}
