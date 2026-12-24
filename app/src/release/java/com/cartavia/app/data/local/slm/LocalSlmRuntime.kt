package com.cartavia.app.data.local.slm

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Release stub for [SlmRuntimeGateway].
 * LiteRT-LM native libraries are excluded from release artifacts while preserving
 * the experimental interface contract and graceful offline fallback.
 */
@Singleton
class LocalSlmRuntime @Inject constructor(
    @ApplicationContext private val context: Context
) : SlmRuntimeGateway {

    override fun ramProfile(): SlmRamProfile = SlmModelCatalog.detectRamProfile(context)

    override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean = false

    override suspend fun generate(
        modelSpec: SlmModelSpec,
        useGpuBackend: Boolean,
        systemPrompt: String,
        userPrompt: String
    ): SlmGenerationResult =
        SlmGenerationResult.Failure("Experimental Local SLM is disabled in release builds")

    override suspend fun unload() = Unit

    override fun onMemoryTrim(level: Int) = Unit
}
