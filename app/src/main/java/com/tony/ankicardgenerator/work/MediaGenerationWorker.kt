package com.tony.ankicardgenerator.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.tony.ankicardgenerator.data.local.SecurityManager
import com.tony.ankicardgenerator.data.local.SettingsRepository
import com.tony.ankicardgenerator.data.local.WordTracker
import com.tony.ankicardgenerator.data.remote.OpenAI
import com.tony.ankicardgenerator.data.repository.AnkiRepository
import com.tony.ankicardgenerator.domain.FlashcardGenerator
import java.util.concurrent.TimeUnit

/**
 * Fills a note's audio and image fields in the background. Survives app death
 * and connection loss: WorkManager holds the request until the network is back
 * and retries with exponential backoff, and the work itself is idempotent.
 */
class MediaGenerationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val noteId = inputData.getLong(KEY_NOTE_ID, -1L)
        if (noteId == -1L) return Result.failure()
        val imagePrompt = inputData.getString(KEY_IMAGE_PROMPT) ?: ""

        val context = applicationContext
        // The API key stays in EncryptedSharedPreferences; never put it in input data,
        // which WorkManager persists unencrypted.
        val apiKey = SecurityManager(context).getApiKey() ?: return Result.failure()
        val settings = SettingsRepository(context).getSettings()
        val generator = FlashcardGenerator(
            AnkiRepository(context),
            OpenAI.createService(),
            WordTracker(context)
        )

        val done = try {
            generator.generateMediaForNote(noteId, imagePrompt, apiKey, settings)
        } catch (e: Exception) {
            false
        }

        return when {
            done -> Result.success()
            runAttemptCount >= MAX_ATTEMPTS - 1 -> Result.failure()
            else -> Result.retry()
        }
    }

    companion object {
        private const val KEY_NOTE_ID = "note_id"
        private const val KEY_IMAGE_PROMPT = "image_prompt"
        private const val MAX_ATTEMPTS = 5

        fun enqueue(context: Context, noteId: Long, imagePrompt: String) {
            val request = OneTimeWorkRequestBuilder<MediaGenerationWorker>()
                .setInputData(workDataOf(KEY_NOTE_ID to noteId, KEY_IMAGE_PROMPT to imagePrompt))
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("media_$noteId", ExistingWorkPolicy.KEEP, request)
        }
    }
}
