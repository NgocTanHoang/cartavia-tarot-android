package com.cartavia.app.data.remote

import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class GeminiModelSpec(
    val id: String,
    val displayName: String
)

object GeminiModelCascade {
    val orderedModels: List<GeminiModelSpec> = listOf(
        GeminiModelSpec(id = "gemini-4-hydrogen", displayName = "Gemini 4 Hydrogen"),
        GeminiModelSpec(id = "gemini-3.8-flash", displayName = "Gemini 3.8 Flash"),
        GeminiModelSpec(id = "gemini-3.6-flash", displayName = "Gemini 3.6 Flash"),
        GeminiModelSpec(id = "gemini-3.5-flash-lite", displayName = "Gemini 3.5 Flash Lite")
    )
}

@Singleton
class ModelQuotaTracker(
    private val clock: () -> Long,
    private val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS
) {
    @Inject
    constructor() : this(
        clock = { System.currentTimeMillis() },
        cooldownMillis = DEFAULT_COOLDOWN_MILLIS
    )

    private val cooldownUntilMs = ConcurrentHashMap<String, Long>()

    fun isAvailable(modelId: String): Boolean {
        val blockedUntil = cooldownUntilMs[modelId] ?: return true
        val now = clock()
        if (now >= blockedUntil) {
            cooldownUntilMs.remove(modelId, blockedUntil)
            return true
        }
        return false
    }

    fun markQuotaOrServerFailure(modelId: String) {
        cooldownUntilMs[modelId] = clock() + cooldownMillis
    }

    fun reset() {
        cooldownUntilMs.clear()
    }

    companion object {
        const val DEFAULT_COOLDOWN_MILLIS = 60_000L
    }
}
