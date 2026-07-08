package com.tony.ankicardgenerator.data.local

import android.content.Context
import java.io.File

class WordTracker(context: Context) {
    private val logFile = File(context.filesDir, "pending_words.txt")

    fun addWord(word: String) {
        logFile.appendText("$word\n")
    }

    fun removeWord(word: String) {
        if (!logFile.exists()) return
        val lines = logFile.readLines().filter { it != word }
        logFile.writeText(lines.joinToString("\n") + if (lines.isNotEmpty()) "\n" else "")
    }

    fun getPendingWords(): List<String> {
        if (!logFile.exists()) return emptyList()
        return logFile.readLines().filter { it.isNotBlank() }.distinct()
    }

    fun clear() {
        if (logFile.exists()) logFile.delete()
    }
}
