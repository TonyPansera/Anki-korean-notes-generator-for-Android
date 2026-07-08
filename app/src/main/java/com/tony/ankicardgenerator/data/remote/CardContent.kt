package com.tony.ankicardgenerator.data.remote

import com.google.gson.annotations.SerializedName

/**
 * Canonical card content as produced by the AI. The keys never change regardless
 * of the user's Anki field names; mapping to real fields happens in FieldMapper.
 * All properties need defaults so Gson uses the no-arg constructor and missing
 * JSON keys become "" instead of null.
 */
data class CardContent(
    @SerializedName("word") val word: String = "",
    @SerializedName("translation") val translation: String = "",
    @SerializedName("definition") val definition: String = "",
    @SerializedName("examples") val examples: String = "",
    @SerializedName("notes") val notes: String = "",
    @SerializedName("etymology") val etymology: String = "",
    @SerializedName("idioms") val idioms: String = "",
    @SerializedName("image_prompt") val imagePrompt: String = "",
    val image: String = "",
    val sound: String = ""
)

data class CardPayload(
    @SerializedName("cards") val cards: List<CardContent> = emptyList()
)
