package com.tony.ankicardgenerator.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface OpenAIService {
    @POST("v1/chat/completions")
    suspend fun getChatCompletion(
        @Header("Authorization") apiKey: String,
        @Body request: ChatRequest
    ): ChatResponse
}

data class ChatRequest(
    val model: String = "gpt-4o",
    val messages: List<ChatMessage>,
    @SerializedName("response_format")
    val responseFormat: ResponseFormat? = ResponseFormat("json_object")
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ResponseFormat(
    val type: String
)

data class ChatResponse(
    val choices: List<Choice>
)

data class Choice(
    val message: ChatMessage
)

data class AnkiCardPayload(
    @SerializedName("cards")
    val cards: List<AnkiCardFields>
)

data class AnkiCardFields(
    @SerializedName("Hangeul")
    val hangeul: String,
    @SerializedName("Traduction")
    val traduction: String,
    @SerializedName("Image")
    val image: String = "",
    @SerializedName("Definition_kr")
    val definitionKr: String,
    @SerializedName("example_korean")
    val exampleKorean: String,
    @SerializedName("notes")
    val notes: String,
    @SerializedName("Hanja")
    val hanja: String,
    @SerializedName("sound")
    val sound: String = ""
)
