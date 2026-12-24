package com.cartavia.app.data.local.slm

sealed interface SlmGenerationResult {
    data class Success(
        val rawText: String,
        val coldLoadMs: Long,
        val ttftMs: Long,
        val totalGenerateMs: Long,
        val estimatedOutputTokens: Int,
        val peakPssMb: Int
    ) : SlmGenerationResult

    data class MemoryGuardTriggered(val observedPssMb: Int) : SlmGenerationResult
    data class Failure(val reason: String) : SlmGenerationResult
}

interface SlmRuntimeGateway {
    fun ramProfile(): SlmRamProfile = SlmModelCatalog.resolveRamProfile(8_192L)
    fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean
    suspend fun generate(
        modelSpec: SlmModelSpec,
        useGpuBackend: Boolean,
        systemPrompt: String,
        userPrompt: String
    ): SlmGenerationResult
    suspend fun unload()
    fun onMemoryTrim(level: Int)
}
