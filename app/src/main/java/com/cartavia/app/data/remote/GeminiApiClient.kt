package com.cartavia.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class GeminiGenerateContentRequest(
    val systemInstruction: GeminiContent,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig
)

@Serializable
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@Serializable
data class GeminiPart(
    val text: String
)

@Serializable
data class GeminiGenerationConfig(
    val responseMimeType: String = "application/json",
    val temperature: Double = 0.7
)

@Serializable
data class GeminiGenerateContentResponse(
    val candidates: List<GeminiCandidate> = emptyList()
)

@Serializable
data class GeminiCandidate(
    val content: GeminiContent? = null
)

@Serializable
data class GeminiReadingPayload(
    val overallSynthesis: String,
    val positionInterpretations: List<String> = emptyList(),
    val combinedGuidance: String,
    val reflectionPrompt: String
)

sealed interface GeminiCallResult {
    data class Success(val payload: GeminiReadingPayload) : GeminiCallResult
    data class QuotaOrServiceUnavailable(val httpCode: Int, val message: String) : GeminiCallResult
    data class Failure(val httpCode: Int? = null, val message: String) : GeminiCallResult
}

interface GeminiGateway {
    suspend fun generateReading(
        modelId: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): GeminiCallResult
}

@Singleton
class GeminiApiClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json
) : GeminiGateway {

    override suspend fun generateReading(
        modelId: String,
        apiKey: String,
        systemPrompt: String,
        userPrompt: String
    ): GeminiCallResult = withContext(Dispatchers.IO) {
        runCatching {
            val requestPayload = GeminiGenerateContentRequest(
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
                contents = listOf(
                    GeminiContent(
                        role = "user",
                        parts = listOf(GeminiPart(text = userPrompt))
                    )
                ),
                generationConfig = GeminiGenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.7
                )
            )
            val bodyJson = json.encodeToString(requestPayload)
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.code == 429 || response.code == 503) {
                    return@withContext GeminiCallResult.QuotaOrServiceUnavailable(
                        httpCode = response.code,
                        message = rawBody.take(300)
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext GeminiCallResult.Failure(
                        httpCode = response.code,
                        message = rawBody.take(300)
                    )
                }

                val decodedResponse = json.decodeFromString<GeminiGenerateContentResponse>(rawBody)
                val candidateText = decodedResponse.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull()
                    ?.text
                    ?.trim()
                    .orEmpty()

                if (candidateText.isBlank()) {
                    return@withContext GeminiCallResult.Failure(
                        httpCode = response.code,
                        message = "Empty Gemini candidate text"
                    )
                }

                val cleanedJson = stripMarkdownCodeFence(candidateText)
                val payload = json.decodeFromString<GeminiReadingPayload>(cleanedJson)
                if (payload.overallSynthesis.isBlank() ||
                    payload.combinedGuidance.isBlank() ||
                    payload.reflectionPrompt.isBlank()
                ) {
                    return@withContext GeminiCallResult.Failure(
                        httpCode = response.code,
                        message = "Incomplete Gemini reading payload"
                    )
                }
                GeminiCallResult.Success(payload)
            }
        }.getOrElse { throwable ->
            GeminiCallResult.Failure(
                httpCode = null,
                message = throwable.message ?: "Network error"
            )
        }
    }

    private fun stripMarkdownCodeFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
