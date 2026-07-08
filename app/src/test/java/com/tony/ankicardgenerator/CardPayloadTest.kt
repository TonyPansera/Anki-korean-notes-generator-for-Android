package com.tony.ankicardgenerator

import com.google.gson.Gson
import com.tony.ankicardgenerator.data.remote.CardPayload
import org.junit.Assert.assertEquals
import org.junit.Test

class CardPayloadTest {

    private val gson = Gson()

    @Test
    fun `parses multiple cards with canonical keys`() {
        val json = """
            {"cards":[
              {"word":"배","translation":"pear","definition":"먹는 과일이에요.",
               "examples":"배가 맛있어요.|배를 샀어요.","notes":"과일",
               "etymology":"","idioms":"배보다 배꼽이 더 크다;;주객이 전도되다",
               "image_prompt":"a simple yellow pear"},
              {"word":"배","translation":"boat","definition":"물 위를 다니는 탈것이에요.",
               "examples":"배를 타요.","notes":"교통수단","etymology":"",
               "idioms":"","image_prompt":"a small boat on water"}
            ]}
        """.trimIndent()

        val payload = gson.fromJson(json, CardPayload::class.java)

        assertEquals(2, payload.cards.size)
        assertEquals("pear", payload.cards[0].translation)
        assertEquals("a simple yellow pear", payload.cards[0].imagePrompt)
        assertEquals("배보다 배꼽이 더 크다;;주객이 전도되다", payload.cards[0].idioms)
        assertEquals("boat", payload.cards[1].translation)
        assertEquals("a small boat on water", payload.cards[1].imagePrompt)
    }

    @Test
    fun `missing optional keys default to empty strings not null`() {
        val json = """{"cards":[{"word":"가다","translation":"to go"}]}"""

        val card = gson.fromJson(json, CardPayload::class.java).cards[0]

        assertEquals("가다", card.word)
        assertEquals("to go", card.translation)
        assertEquals("", card.definition)
        assertEquals("", card.examples)
        assertEquals("", card.notes)
        assertEquals("", card.etymology)
        assertEquals("", card.idioms)
        assertEquals("", card.imagePrompt)
        assertEquals("", card.image)
        assertEquals("", card.sound)
    }
}
