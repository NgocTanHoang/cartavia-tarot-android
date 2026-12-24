package com.cartavia.app.data.local.slm

import android.content.ComponentCallbacks2
import android.content.Context
import android.os.SystemClock
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalSlmRuntime @Inject constructor(
    @ApplicationContext private val context: Context
) : SlmRuntimeGateway {

    private val inferenceMutex = Mutex()
    private var activeEngine: Engine? = null
    private var activeModelPath: String? = null
    private var activeUseGpu: Boolean? = null
    private var activeMaxTokens: Int? = null

    override fun ramProfile(): SlmRamProfile = SlmModelCatalog.detectRamProfile(context)

    override fun isModelFilePresent(modelSpec: SlmModelSpec): Boolean {
        val file = SlmModelCatalog.resolveModelFile(context, modelSpec)
        return file.exists() && file.isFile && file.length() > 0L
    }

    override suspend fun generate(
        modelSpec: SlmModelSpec,
        useGpuBackend: Boolean,
        systemPrompt: String,
        userPrompt: String
    ): SlmGenerationResult = inferenceMutex.withLock {
        val profile = ramProfile()
        val effectiveSpec = SlmModelCatalog.resolveEffectiveModel(modelSpec, profile)
        val effectiveUseGpu = useGpuBackend && profile.allowGpuDelegate
        val modelFile = SlmModelCatalog.resolveModelFile(context, effectiveSpec)
        if (!modelFile.exists() || modelFile.length() == 0L) {
            return@withLock SlmGenerationResult.Failure("Model file missing: ${modelFile.absolutePath}")
        }

        val initialPss = SlmModelCatalog.measureAppPssMb()
        if (initialPss > profile.hardPssCeilingMb) {
            releaseEngineLocked()
            return@withLock SlmGenerationResult.MemoryGuardTriggered(initialPss)
        }

        return@withLock withContext(Dispatchers.IO) {
            try {
                val loadStart = SystemClock.elapsedRealtime()
                val engine = ensureEngineLocked(modelFile, effectiveUseGpu, profile.maxContextTokens)
                val coldLoadMs = SystemClock.elapsedRealtime() - loadStart

                val postLoadPss = SlmModelCatalog.measureAppPssMb()
                if (postLoadPss > profile.hardPssCeilingMb) {
                    releaseEngineLocked()
                    return@withContext SlmGenerationResult.MemoryGuardTriggered(postLoadPss)
                }

                val conversationConfig = ConversationConfig(
                    systemInstruction = Contents.of(systemPrompt),
                    samplerConfig = SamplerConfig(
                        temperature = 0.7,
                        topK = 40,
                        topP = 0.95
                    )
                )

                val genStart = SystemClock.elapsedRealtime()
                var ttftMs = -1L
                val outputBuilder = StringBuilder()
                var peakPssMb = postLoadPss
                var chunkCount = 0
                var memGuardObserved: Int? = null

                withTimeoutOrNull(45_000L) {
                    engine.createConversation(conversationConfig).use { conversation ->
                        try {
                            conversation.sendMessageAsync(userPrompt).collect { chunk ->
                                if (ttftMs < 0L) {
                                    ttftMs = SystemClock.elapsedRealtime() - genStart
                                }
                                outputBuilder.append(chunk.toString())
                                chunkCount++
                                if (chunkCount % 32 == 0) {
                                    val livePss = SlmModelCatalog.measureAppPssMb()
                                    peakPssMb = maxOf(peakPssMb, livePss)
                                    if (livePss > profile.hardPssCeilingMb) {
                                        memGuardObserved = livePss
                                        throw StreamStopException()
                                    }
                                }
                                val approxTokens = outputBuilder.length / 4
                                if (approxTokens >= profile.maxOutputTokens) {
                                    throw StreamStopException()
                                }
                            }
                        } catch (_: StreamStopException) {
                            // Intentional early stop when token budget or PSS ceiling is reached
                        }
                    }
                }

                memGuardObserved?.let { observed ->
                    releaseEngineLocked()
                    return@withContext SlmGenerationResult.MemoryGuardTriggered(observed)
                }

                val totalGenMs = SystemClock.elapsedRealtime() - genStart
                peakPssMb = maxOf(peakPssMb, SlmModelCatalog.measureAppPssMb())
                if (peakPssMb > profile.hardPssCeilingMb) {
                    releaseEngineLocked()
                    return@withContext SlmGenerationResult.MemoryGuardTriggered(peakPssMb)
                }

                val rawText = outputBuilder.toString().trim()
                if (rawText.isBlank()) {
                    return@withContext SlmGenerationResult.Failure("Empty SLM output")
                }

                val estimatedTokens = (rawText.length / 4).coerceAtLeast(1)
                SlmGenerationResult.Success(
                    rawText = rawText,
                    coldLoadMs = coldLoadMs,
                    ttftMs = if (ttftMs < 0L) totalGenMs else ttftMs,
                    totalGenerateMs = totalGenMs,
                    estimatedOutputTokens = estimatedTokens,
                    peakPssMb = peakPssMb
                )
            } catch (oom: OutOfMemoryError) {
                releaseEngineLocked()
                SlmGenerationResult.MemoryGuardTriggered(SlmModelCatalog.measureAppPssMb())
            } catch (t: Throwable) {
                releaseEngineLocked()
                SlmGenerationResult.Failure(t.message ?: "LiteRT-LM inference error")
            }
        }
    }

    override suspend fun unload() {
        inferenceMutex.withLock {
            releaseEngineLocked()
        }
    }

    override fun onMemoryTrim(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            if (inferenceMutex.tryLock()) {
                try {
                    releaseEngineLocked()
                } finally {
                    inferenceMutex.unlock()
                }
            }
        }
    }

    private fun ensureEngineLocked(
        modelFile: File,
        useGpuBackend: Boolean,
        maxContextTokens: Int
    ): Engine {
        val effectiveMaxTokens = if (useGpuBackend) maxContextTokens else minOf(maxContextTokens, 1024)
        val existing = activeEngine
        if (existing != null &&
            activeModelPath == modelFile.absolutePath &&
            activeUseGpu == useGpuBackend &&
            activeMaxTokens == effectiveMaxTokens
        ) {
            return existing
        }
        releaseEngineLocked()

        val config = EngineConfig(
            modelPath = modelFile.absolutePath,
            backend = if (useGpuBackend) Backend.GPU() else Backend.CPU(),
            maxNumTokens = effectiveMaxTokens
        )
        val engine = Engine(config)
        engine.initialize()
        activeEngine = engine
        activeModelPath = modelFile.absolutePath
        activeUseGpu = useGpuBackend
        activeMaxTokens = effectiveMaxTokens
        return engine
    }

    private class StreamStopException : CancellationException()

    private fun releaseEngineLocked() {
        runCatching { activeEngine?.close() }
        activeEngine = null
        activeModelPath = null
        activeUseGpu = null
        activeMaxTokens = null
    }
}
