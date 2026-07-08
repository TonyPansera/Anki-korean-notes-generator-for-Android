package com.tony.ankicardgenerator

import com.tony.ankicardgenerator.data.local.CardField
import com.tony.ankicardgenerator.data.remote.CardContent
import com.tony.ankicardgenerator.domain.buildFieldValues
import com.tony.ankicardgenerator.domain.cardFromFieldValues
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class FieldMapperTest {

    private val card = CardContent(
        word = "사과",
        translation = "apple",
        definition = "먹는 과일이에요.",
        examples = "사과가 맛있어요.",
        notes = "과일 이름",
        etymology = "沙果",
        idioms = "사과를 깎다;;예시 설명",
        imagePrompt = "a red apple",
        image = "<svg></svg>",
        sound = "[sound:a.mp3]"
    )

    private val mapping = mapOf(
        CardField.WORD to "Hangeul",
        CardField.TRANSLATION to "Traduction",
        CardField.SOUND to "sound",
        CardField.IMAGE to "Image",
        CardField.IDIOMS to "idioms"
    )

    @Test
    fun `builds values following the note type field order`() {
        val fieldNames = listOf("Traduction", "Hangeul", "Unmapped_extra", "sound", "Image")

        val values = buildFieldValues(fieldNames, mapping, card)

        assertArrayEquals(
            arrayOf("apple", "사과", "", "[sound:a.mp3]", "<svg></svg>"),
            values
        )
    }

    @Test
    fun `mapped role whose field is absent from note type is skipped`() {
        val fieldNames = listOf("Hangeul", "Traduction") // no "idioms" field in note type

        val values = buildFieldValues(fieldNames, mapping, card)

        assertArrayEquals(arrayOf("사과", "apple"), values)
    }

    @Test
    fun `reads a card back from raw field values via reverse mapping`() {
        val fieldNames = listOf("Hangeul", "Traduction", "idioms", "sound")
        val values = listOf("배", "pear", "배보다 배꼽이 더 크다;;설명", "[sound:b.mp3]")

        val result = cardFromFieldValues(fieldNames, values, mapping)

        assertEquals("배", result.word)
        assertEquals("pear", result.translation)
        assertEquals("배보다 배꼽이 더 크다;;설명", result.idioms)
        assertEquals("[sound:b.mp3]", result.sound)
        assertEquals("", result.definition)
        assertEquals("", result.imagePrompt)
    }

    @Test
    fun `fewer values than field names does not crash`() {
        val fieldNames = listOf("Hangeul", "Traduction", "idioms")
        val values = listOf("배", "pear")

        val result = cardFromFieldValues(fieldNames, values, mapping)

        assertEquals("배", result.word)
        assertEquals("pear", result.translation)
        assertEquals("", result.idioms)
    }
}
