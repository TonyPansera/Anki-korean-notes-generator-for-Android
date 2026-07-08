package com.tony.ankicardgenerator.data.remote

import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

interface OpenAIService {
    @POST("v1/chat/completions")
    suspend fun getChatCompletion(
        @Header("Authorization") apiKey: String,
        @Body request: ChatRequest
    ): ChatResponse

    @Streaming
    @POST("v1/audio/speech")
    suspend fun generateSpeech(
        @Header("Authorization") apiKey: String,
        @Body request: SpeechRequest
    ): ResponseBody
}

object OpenAI {
    fun createService(): OpenAIService {
        // Frontier models can take well over OkHttp's 10s default to finish a response
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://api.openai.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenAIService::class.java)
    }
}

data class SpeechRequest(
    val model: String = "tts-1",
    val input: String,
    val voice: String = "alloy"
)

data class ChatRequest(
    val model: String,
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
