package com.tony.ankicardgenerator.data.local

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * The semantic roles a note field can play. The AI always fills these roles;
 * the user maps each role to a field name of their own note type in settings.
 */
enum class CardField {
    WORD, TRANSLATION, IMAGE, DEFINITION, EXAMPLES, NOTES, ETYMOLOGY, SOUND, IDIOMS
}

data class AppSettings(
    val learningLanguage: String = "Korean",
    val nativeLanguage: String = "English",
    val idiomExplanationsInLearnedLanguage: Boolean = true,
    val deckName: String = "korean_vocab",
    val noteTypeName: String = "Vocab_new_cards",
    val chatModel: String = "gpt-5.5",
    val fieldMapping: Map<CardField, String> = DEFAULT_FIELD_MAPPING
) {
    fun idiomLanguage(): String =
        if (idiomExplanationsInLearnedLanguage) learningLanguage else nativeLanguage

    companion object {
        val DEFAULT_FIELD_MAPPING = mapOf(
            CardField.WORD to "Hangeul",
            CardField.TRANSLATION to "Traduction",
            CardField.IMAGE to "Image",
            CardField.DEFINITION to "Definition_kr",
            CardField.EXAMPLES to "example_korean",
            CardField.NOTES to "notes",
            CardField.ETYMOLOGY to "Hanja",
            CardField.SOUND to "sound",
            CardField.IDIOMS to "idioms"
        )
        val MODEL_PRESETS = listOf("gpt-5.5", "gpt-5.4", "gpt-5.4-mini")
    }
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            learningLanguage = prefs.getString(KEY_LEARNING_LANGUAGE, null) ?: defaults.learningLanguage,
            nativeLanguage = prefs.getString(KEY_NATIVE_LANGUAGE, null) ?: defaults.nativeLanguage,
            idiomExplanationsInLearnedLanguage =
                prefs.getBoolean(KEY_IDIOM_IN_LEARNED, defaults.idiomExplanationsInLearnedLanguage),
            deckName = prefs.getString(KEY_DECK, null) ?: defaults.deckName,
            noteTypeName = prefs.getString(KEY_NOTE_TYPE, null) ?: defaults.noteTypeName,
            chatModel = prefs.getString(KEY_CHAT_MODEL, null) ?: defaults.chatModel,
            fieldMapping = readFieldMapping()
        )
    }

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_LEARNING_LANGUAGE, settings.learningLanguage)
            .putString(KEY_NATIVE_LANGUAGE, settings.nativeLanguage)
            .putBoolean(KEY_IDIOM_IN_LEARNED, settings.idiomExplanationsInLearnedLanguage)
            .putString(KEY_DECK, settings.deckName)
            .putString(KEY_NOTE_TYPE, settings.noteTypeName)
            .putString(KEY_CHAT_MODEL, settings.chatModel)
            .putString(KEY_FIELD_MAPPING, gson.toJson(settings.fieldMapping))
            .apply()
    }

    private fun readFieldMapping(): Map<CardField, String> {
        val json = prefs.getString(KEY_FIELD_MAPPING, null) ?: return AppSettings.DEFAULT_FIELD_MAPPING
        return try {
            val type = object : TypeToken<Map<CardField, String>>() {}.type
            gson.fromJson(json, type) ?: AppSettings.DEFAULT_FIELD_MAPPING
        } catch (e: Exception) {
            AppSettings.DEFAULT_FIELD_MAPPING
        }
    }

    companion object {
        private const val KEY_LEARNING_LANGUAGE = "learning_language"
        private const val KEY_NATIVE_LANGUAGE = "native_language"
        private const val KEY_IDIOM_IN_LEARNED = "idiom_in_learned_language"
        private const val KEY_DECK = "deck_name"
        private const val KEY_NOTE_TYPE = "note_type_name"
        private const val KEY_CHAT_MODEL = "chat_model"
        private const val KEY_FIELD_MAPPING = "field_mapping"
    }
}
