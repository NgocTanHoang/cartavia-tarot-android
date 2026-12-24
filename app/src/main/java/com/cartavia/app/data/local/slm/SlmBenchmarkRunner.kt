package com.cartavia.app.data.local.slm

import android.content.Context
import android.util.Log
import com.cartavia.app.domain.safety.PromptSafetyPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SlmBenchmarkReport(
    val modelSpec: SlmModelSpec,
    val deviceTotalRamMb: Long,
    val modelFileExists: Boolean,
    val coldLoadMs: Long = 0L,
    val ttftMs: Long = 0L,
    val tokensPerSec: Float = 0f,
    val peakPssMb: Int = 0,
    val memoryGuardTriggered: Boolean = false,
    val statusMessageVi: String
)

@Singleton
class SlmBenchmarkRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val slmRuntime: SlmRuntimeGateway
) {
    suspend fun runBenchmark(
        modelSpec: SlmModelSpec,
        useGpuBackend: Boolean
    ): SlmBenchmarkReport {
        val profile = slmRuntime.ramProfile()
        val effectiveSpec = SlmModelCatalog.resolveEffectiveModel(modelSpec, profile)
        val effectiveUseGpu = useGpuBackend && profile.allowGpuDelegate
        val totalRamMb = profile.totalRamMb
        val currentPss = SlmModelCatalog.measureAppPssMb()

        if (!slmRuntime.isModelFilePresent(effectiveSpec)) {
            val targetPath = "${SlmModelCatalog.preferredPushPath(context)}/${effectiveSpec.fileName}"
            val msg = "Chưa tìm thấy tệp model tại $targetPath. Vui lòng chép tệp .litertlm vào thư mục models/ của ứng dụng."
            Log.i(TAG, "BENCH_SKIP model=${effectiveSpec.id} tier=${profile.tier} ramMb=$totalRamMb pssMb=$currentPss")
            return SlmBenchmarkReport(
                modelSpec = effectiveSpec,
                deviceTotalRamMb = totalRamMb,
                modelFileExists = false,
                peakPssMb = currentPss,
                statusMessageVi = msg
            )
        }

        val result = slmRuntime.generate(
            modelSpec = effectiveSpec,
            useGpuBackend = effectiveUseGpu,
            systemPrompt = PromptSafetyPolicy.buildSystemPrompt(1),
            userPrompt = "Spread: One Card | Focus: GENERAL | Card: The Star (Upright)"
        )

        return when (result) {
            is SlmGenerationResult.Success -> {
                val tps = if (result.totalGenerateMs > 0L) {
                    result.estimatedOutputTokens * 1000f / result.totalGenerateMs.toFloat()
                } else 0f
                Log.i(
                    TAG,
                    "BENCH_OK model=${effectiveSpec.id} tier=${profile.tier} gpu=$effectiveUseGpu coldLoadMs=${result.coldLoadMs} ttftMs=${result.ttftMs} totalGenerateMs=${result.totalGenerateMs} tps=${"%.2f".format(tps)} peakPssMb=${result.peakPssMb}"
                )
                SlmBenchmarkReport(
                    modelSpec = effectiveSpec,
                    deviceTotalRamMb = totalRamMb,
                    modelFileExists = true,
                    coldLoadMs = result.coldLoadMs,
                    ttftMs = result.ttftMs,
                    tokensPerSec = tps,
                    peakPssMb = result.peakPssMb,
                    statusMessageVi = "Đạt chuẩn (${result.coldLoadMs}ms load · ${result.totalGenerateMs}ms gen · ${"%.1f".format(tps)} tok/s · Peak PSS ${result.peakPssMb}MB)"
                )
            }

            is SlmGenerationResult.MemoryGuardTriggered -> {
                Log.w(TAG, "BENCH_OOM_GUARD model=${effectiveSpec.id} tier=${profile.tier} peakPssMb=${result.observedPssMb}")
                SlmBenchmarkReport(
                    modelSpec = effectiveSpec,
                    deviceTotalRamMb = totalRamMb,
                    modelFileExists = true,
                    peakPssMb = result.observedPssMb,
                    memoryGuardTriggered = true,
                    statusMessageVi = "Vượt ngưỡng RAM an toàn (${result.observedPssMb}MB > ${profile.hardPssCeilingMb}MB). Đã tự động tắt SLM."
                )
            }

            is SlmGenerationResult.Failure -> {
                Log.e(TAG, "BENCH_FAIL model=${effectiveSpec.id} tier=${profile.tier} reason=${result.reason}")
                SlmBenchmarkReport(
                    modelSpec = effectiveSpec,
                    deviceTotalRamMb = totalRamMb,
                    modelFileExists = true,
                    peakPssMb = currentPss,
                    statusMessageVi = "Không thể chạy model: ${result.reason}"
                )
            }
        }
    }

    companion object {
        const val TAG = "CartaviaSlmBench"
    }
}
