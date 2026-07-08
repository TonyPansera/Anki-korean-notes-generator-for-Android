package com.tony.ankicardgenerator.data.repository

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.ichi2.anki.api.AddContentApi
import com.tony.ankicardgenerator.data.local.AppSettings
import com.tony.ankicardgenerator.data.remote.CardContent
import com.tony.ankicardgenerator.domain.buildFieldValues
import com.tony.ankicardgenerator.domain.cardFromFieldValues
import java.io.File
import java.io.FileOutputStream

class AnkiRepository(private val context: Context) {
    private val api = AddContentApi(context)

    fun hasAnkiPermission(): Boolean {
        return context.checkSelfPermission("com.ichi2.anki.permission.READ_WRITE_DATABASE") == PackageManager.PERMISSION_GRANTED
    }

    fun getDeckNames(): List<String> =
        api.deckList?.values?.sorted() ?: emptyList()

    fun getNoteTypeNames(): List<String> =
        api.modelList?.values?.sorted() ?: emptyList()

    fun getFieldNames(noteTypeName: String): List<String> {
        val modelId = findModelId(noteTypeName) ?: return emptyList()
        return api.getFieldList(modelId)?.toList() ?: emptyList()
    }

    /**
     * Duplicate lookup relies on AnkiDroid's first-field checksum, so the WORD
     * role should be mapped to the note type's first field.
     */
    fun findNoteByWord(word: String, settings: AppSettings): Pair<Long, CardContent>? {
        val modelId = findModelId(settings.noteTypeName) ?: return null
        val notes = api.findDuplicateNotes(modelId, word)

        if (notes.isNullOrEmpty()) return null

        val noteId = notes[0].id
        return getNoteContent(noteId, modelId, settings)?.let { noteId to it }
    }

    private fun getNoteContent(noteId: Long, modelId: Long, settings: AppSettings): CardContent? {
        val values = getRawFieldValues(noteId) ?: return null
        val fieldNames = api.getFieldList(modelId)?.toList() ?: return null
        return cardFromFieldValues(fieldNames, values, settings.fieldMapping)
    }

    fun addNote(card: CardContent, settings: AppSettings): Long? {
        val modelId = findModelId(settings.noteTypeName) ?: return null
        val deckId = findDeckId(settings.deckName) ?: return null
        val fieldNames = api.getFieldList(modelId)?.toList() ?: return null

        val fields = buildFieldValues(fieldNames, settings.fieldMapping, card)

        return try {
            api.addNote(modelId, deckId, fields, null)
        } catch (e: Exception) {
            null
        }
    }

    /** Re-reads a note's content so background work can check what is still missing. */
    fun getNoteFields(noteId: Long, settings: AppSettings): CardContent? {
        val modelId = getNoteModelId(noteId) ?: return null
        return getNoteContent(noteId, modelId, settings)
    }

    fun updateNoteFields(noteId: Long, fields: Map<String, String>): Boolean {
        val modelId = getNoteModelId(noteId) ?: return false
        val fieldNames = api.getFieldList(modelId) ?: return false

        val currentValues = getRawFieldValues(noteId) ?: return false
        val newValues = currentValues.toMutableList()

        fields.forEach { (name, value) ->
            val index = fieldNames.indexOf(name)
            if (index != -1 && index < newValues.size) {
                newValues[index] = value
            }
        }

        return try {
            api.updateNoteFields(noteId, newValues.toTypedArray())
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun getNoteModelId(noteId: Long): Long? {
        val uri = Uri.parse("content://com.ichi2.anki.flashcards/notes")
        val projection = arrayOf("mid")
        val selection = "_id = ?"
        val selectionArgs = arrayOf(noteId.toString())
        context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getLong(0)
        }
        return null
    }

    private fun getRawFieldValues(noteId: Long): List<String>? {
        val uri = Uri.parse("content://com.ichi2.anki.flashcards/notes")
        val projection = arrayOf("flds")
        val selection = "_id = ?"
        val selectionArgs = arrayOf(noteId.toString())
        context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0).split("\u001f")
        }
        return null
    }

    fun storeMediaFile(filename: String, data: ByteArray): String? {
        return try {
            // Save to internal cache first
            val file = File(context.cacheDir, filename)
            FileOutputStream(file).use { it.write(data) }

            val authority = "com.ichi2.anki.flashcards"
            val mediaUri = Uri.parse("content://$authority/media")

            val fileUri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )

            context.grantUriPermission(
                "com.ichi2.anki", fileUri, Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            val values = ContentValues().apply {
                put("file_uri", fileUri.toString())
                put("preferred_name", filename)
            }

            val resultUri = context.contentResolver.insert(mediaUri, values)
            if (resultUri != null) filename else null
        } catch (e: Exception) {
            null
        }
    }

    private fun findModelId(name: String): Long? {
        return api.modelList?.entries?.find { it.value == name }?.key
    }

    private fun findDeckId(name: String): Long? {
        return api.deckList?.entries?.find { it.value == name }?.key
    }
}
