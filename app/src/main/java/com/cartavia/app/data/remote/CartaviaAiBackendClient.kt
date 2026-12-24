package com.cartavia.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Serializable
data class BackendCardSlotPayload(
    @SerialName("slot_index")
    val slotIndex: Int,
    @SerialName("slot_role")
    val slotRole: String,
    @SerialName("card_id")
    val cardId: String,
    @SerialName("card_name_en")
    val cardNameEn: String,
    val orientation: String
)

@Serializable
data class BackendClientMetadata(
    @SerialName("system_prompt_version")
    val systemPromptVersion: String,
    @SerialName("knowledge_version")
    val knowledgeVersion: String,
    @SerialName("safety_policy_version")
    val safetyPolicyVersion: String,
    @SerialName("ai_mode")
    val aiMode: String
)

@Serializable
data class BackendInterpretRequest(
    @SerialName("spread_id")
    val spreadId: String,
    @SerialName("spread_title_en")
    val spreadTitleEn: String,
    @SerialName("focus_domain")
    val focusDomain: String,
    @SerialName("scenario_id")
    val scenarioId: String? = null,
    @SerialName("emotional_probe_id")
    val emotionalProbeId: String? = null,
    @SerialName("user_question_vi")
    val userQuestionVi: String = "",
    val cards: List<BackendCardSlotPayload>,
    @SerialName("client_metadata")
    val clientMetadata: BackendClientMetadata
)

interface CartaviaBackendGateway {
    suspend fun requestInterpretation(
        request: BackendInterpretRequest,
        overrideBaseUrl: String? = null
    ): GeminiCallResult
}

@Singleton
class CartaviaAiBackendClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
    @Named("backendBaseUrl") private val defaultBaseUrl: String
) : CartaviaBackendGateway {

    override suspend fun requestInterpretation(
        request: BackendInterpretRequest,
        overrideBaseUrl: String?
    ): GeminiCallResult = withContext(Dispatchers.IO) {
        val baseUrl = (overrideBaseUrl?.takeIf { it.isNotBlank() } ?: defaultBaseUrl).trimEnd('/')
        if (baseUrl.isBlank()) {
            return@withContext GeminiCallResult.Failure(message = "Backend URL is not configured")
        }

        runCatching {
            val bodyJson = json.encodeToString(request)
            val httpRequest = Request.Builder()
                .url("$baseUrl/api/v1/readings/interpret")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            okHttpClient.newCall(httpRequest).execute().use { response ->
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

                val payload = json.decodeFromString<GeminiReadingPayload>(rawBody)
                if (payload.overallSynthesis.isBlank() ||
                    payload.combinedGuidance.isBlank() ||
                    payload.reflectionPrompt.isBlank()
                ) {
                    return@withContext GeminiCallResult.Failure(
                        httpCode = response.code,
                        message = "Incomplete backend proxy response"
                    )
                }
                GeminiCallResult.Success(payload)
            }
        }.getOrElse { throwable ->
            GeminiCallResult.Failure(
                httpCode = null,
                message = throwable.message ?: "Backend proxy network error"
            )
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
