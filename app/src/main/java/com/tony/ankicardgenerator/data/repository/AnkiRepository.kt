package com.tony.ankicardgenerator.data.repository

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import com.ichi2.anki.api.AddContentApi
import com.tony.ankicardgenerator.data.remote.AnkiCardFields

class AnkiRepository(private val context: Context) {
    private val api = AddContentApi(context)

    fun hasAnkiPermission(): Boolean {
        return context.checkSelfPermission("com.ichi2.anki.permission.READ_WRITE_DATABASE") == PackageManager.PERMISSION_GRANTED
    }

    fun findNoteByHangeul(hangeul: String): AnkiCardFields? {
        val modelId = findModelId("Vocab_new_cards") ?: return null
        val notes = api.findDuplicateNotes(modelId, hangeul)
        
        if (notes.isNullOrEmpty()) return null
        
        val noteId = notes[0].id
        return getNoteContent(noteId, modelId)
    }

    private fun getNoteContent(noteId: Long, modelId: Long): AnkiCardFields? {
        val uri = Uri.parse("content://com.ichi2.anki.flashcards/notes")
        val projection = arrayOf("flds")
        val selection = "_id = ?"
        val selectionArgs = arrayOf(noteId.toString())

        context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val rawFields = cursor.getString(0)
                val fieldValues = rawFields.split("\u001f")
                val fieldNames = api.getFieldList(modelId) ?: return null
                
                return mapFieldsToCard(fieldNames, fieldValues)
            }
        }
        return null
    }

    private fun mapFieldsToCard(names: Array<String>, values: List<String>): AnkiCardFields {
        val map = names.zip(values).toMap()
        return AnkiCardFields(
            hangeul = map["Hangeul"] ?: "",
            traduction = map["Traduction"] ?: "",
            definitionKr = map["Definition_kr"] ?: "",
            exampleKorean = map["example_korean"] ?: "",
            notes = map["notes"] ?: "",
            hanja = map["Hanja"] ?: ""
        )
    }

    fun addNote(card: AnkiCardFields): Long? {
        val modelId = findModelId("Vocab_new_cards") ?: return null
        val deckId = findDeckId("korean_vocab") ?: return null
        
        val fields = arrayOf(
            card.hangeul,
            card.traduction,
            card.image,
            card.definitionKr,
            card.exampleKorean,
            card.notes,
            card.hanja,
            card.sound
        )
        
        return api.addNote(modelId, deckId, fields, null)
    }

    private fun findModelId(name: String): Long? {
        return api.modelList?.entries?.find { it.value == name }?.key
    }

    private fun findDeckId(name: String): Long? {
        return api.deckList?.entries?.find { it.value == name }?.key
    }
}
