package com.tony.ankicardgenerator

import com.tony.ankicardgenerator.data.local.AppSettings
import com.tony.ankicardgenerator.domain.buildSystemPrompt
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    @Test
    fun `prompt includes both configured languages and all canonical keys`() {
        val prompt = buildSystemPrompt(
            AppSettings(learningLanguage = "Japanese", nativeLanguage = "French")
        )
        assertTrue(prompt.contains("Japanese"))
        assertTrue(prompt.contains("French"))
        for (key in listOf(
            "cards", "word", "translation", "definition", "examples",
            "notes", "etymology", "idioms", "image_prompt"
        )) {
            assertTrue("prompt should mention canonical key '$key'", prompt.contains("\"$key\""))
        }
    }

    @Test
    fun `korean register instruction only present when learning korean`() {
        val korean = buildSystemPrompt(AppSettings(learningLanguage = "Korean"))
        val japanese = buildSystemPrompt(AppSettings(learningLanguage = "Japanese"))
        assertTrue(korean.contains("해요체"))
        assertFalse(japanese.contains("해요체"))
    }

    @Test
    fun `idiom explanations use learned language when toggled on`() {
        val prompt = buildSystemPrompt(
            AppSettings(
                learningLanguage = "Korean",
                nativeLanguage = "French",
                idiomExplanationsInLearnedLanguage = true
            )
        )
        val idiomLine = prompt.lines().first { it.contains("\"idioms\"") }
        assertTrue("idiom instruction should name Korean: $idiomLine", idiomLine.contains("Korean"))
        assertFalse("idiom instruction should not name French: $idiomLine", idiomLine.contains("French"))
    }

    @Test
    fun `idiom explanations use native language when toggled off`() {
        val prompt = buildSystemPrompt(
            AppSettings(
                learningLanguage = "Korean",
                nativeLanguage = "French",
                idiomExplanationsInLearnedLanguage = false
            )
        )
        val idiomLine = prompt.lines().first { it.contains("\"idioms\"") }
        assertTrue("idiom instruction should name French: $idiomLine", idiomLine.contains("French"))
    }

    @Test
    fun `image prompt instruction is conditional on picturability`() {
        val prompt = buildSystemPrompt(AppSettings())
        val imageLine = prompt.lines().first { it.contains("\"image_prompt\"") }
        assertTrue(
            "image_prompt instruction should allow an empty value: $imageLine",
            imageLine.contains("empty string")
        )
    }
}
