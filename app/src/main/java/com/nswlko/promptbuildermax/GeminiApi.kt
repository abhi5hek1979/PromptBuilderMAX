package com.nswlko.promptbuildermax

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

data class GeminiApiRequest(
    @SerializedName("contents") val contents: List<GeminiContent>,
    @SerializedName("generation_config") val generationConfig: GenerationConfig
)

data class GeminiContent(
    @SerializedName("parts") val parts: List<GeminiPart>
)

data class GeminiPart(
    @SerializedName("text") val text: String
)

data class GenerationConfig(
    @SerializedName("response_modalities") val responseModalities: List<String>
)

data class GeminiApiResponse(
    val candidates: List<GeminiCandidate>?,
    val promptFeedback: Any? // Add this to handle potential prompt feedback
)

data class GeminiCandidate(
    val content: GeminiResponseContent?,
    val finishReason: String?
)

data class GeminiResponseContent(
    val parts: List<GeminiResponsePart>?
)

data class GeminiResponsePart(
    val inlineData: GeminiInlineData?,
    val text: String?
)

data class GeminiInlineData(
    @SerializedName("mime_type") val mimeType: String,
    @SerializedName("data") val data: String
)

interface GeminiApiService {
    @POST
    suspend fun generateImage(
        @Url url: String,
        @Body request: GeminiApiRequest
    ): GeminiApiResponse
}

object GeminiNetwork {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    val api: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApiService::class.java)
    }
}
