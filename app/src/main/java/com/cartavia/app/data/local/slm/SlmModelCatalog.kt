package com.cartavia.app.data.local.slm

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import java.io.File

data class SlmModelSpec(
    val id: String,
    val displayName: String,
    val fileName: String,
    val approxSizeMb: Int,
    val tierRole: String
)

enum class SlmRamTier {
    LOW_RAM,
    HIGH_RAM
}

data class SlmRamProfile(
    val tier: SlmRamTier,
    val totalRamMb: Long,
    val maxContextTokens: Int,
    val maxOutputTokens: Int,
    val hardPssCeilingMb: Int,
    val allowGpuDelegate: Boolean,
    val allowedModelIds: Set<String>
) {
    fun isModelSupported(modelId: String): Boolean = modelId in allowedModelIds
}

object SlmModelCatalog {
    const val MODELS_DIR_NAME = "models"
    const val LOW_RAM_THRESHOLD_MB = 4_500L

    const val LOW_RAM_CONTEXT_TOKENS = 1536
    const val LOW_RAM_OUTPUT_TOKENS = 400
    const val LOW_RAM_PSS_CEILING_MB = 1100

    const val HIGH_RAM_CONTEXT_TOKENS = 2048
    const val HIGH_RAM_OUTPUT_TOKENS = 550
    const val HIGH_RAM_PSS_CEILING_MB = 1650

    const val MAX_CONTEXT_TOKENS = HIGH_RAM_CONTEXT_TOKENS
    const val MAX_OUTPUT_TOKENS = HIGH_RAM_OUTPUT_TOKENS
    const val HARD_PSS_CEILING_MB = HIGH_RAM_PSS_CEILING_MB
    const val LOW_RAM_DEFAULT_MODEL_ID = "qwen3_0_6b_q4"

    val candidates: List<SlmModelSpec> = listOf(
        SlmModelSpec(
            id = "qwen3_0_6b_q4",
            displayName = "Qwen3-0.6B (Q4)",
            fileName = "qwen3-0.6b-q4.litertlm",
            approxSizeMb = 450,
            tierRole = "Baseline nhẹ (4GB RAM)"
        ),
        SlmModelSpec(
            id = "qwen3_1_7b_q4",
            displayName = "Qwen3-1.7B (Q4)",
            fileName = "qwen3-1.7b-q4.litertlm",
            approxSizeMb = 1050,
            tierRole = "Ứng viên chính (6GB+ RAM)"
        ),
        SlmModelSpec(
            id = "gemma3_1b_q4",
            displayName = "Gemma 3-1B (Q4)",
            fileName = "gemma-3-1b-it-q4.litertlm",
            approxSizeMb = 750,
            tierRole = "Tham chiếu Google"
        )
    )

    fun findById(id: String): SlmModelSpec =
        candidates.firstOrNull { it.id == id } ?: candidates[1]

    fun resolveRamProfile(totalRamMb: Long): SlmRamProfile {
        return if (totalRamMb <= LOW_RAM_THRESHOLD_MB) {
            SlmRamProfile(
                tier = SlmRamTier.LOW_RAM,
                totalRamMb = totalRamMb,
                maxContextTokens = LOW_RAM_CONTEXT_TOKENS,
                maxOutputTokens = LOW_RAM_OUTPUT_TOKENS,
                hardPssCeilingMb = LOW_RAM_PSS_CEILING_MB,
                allowGpuDelegate = false,
                allowedModelIds = setOf(LOW_RAM_DEFAULT_MODEL_ID)
            )
        } else {
            SlmRamProfile(
                tier = SlmRamTier.HIGH_RAM,
                totalRamMb = totalRamMb,
                maxContextTokens = HIGH_RAM_CONTEXT_TOKENS,
                maxOutputTokens = HIGH_RAM_OUTPUT_TOKENS,
                hardPssCeilingMb = HIGH_RAM_PSS_CEILING_MB,
                allowGpuDelegate = true,
                allowedModelIds = candidates.map { it.id }.toSet()
            )
        }
    }

    fun detectRamProfile(context: Context): SlmRamProfile =
        resolveRamProfile(detectDeviceTotalRamMb(context))

    fun resolveEffectiveModel(spec: SlmModelSpec, profile: SlmRamProfile): SlmModelSpec =
        if (profile.isModelSupported(spec.id)) spec else findById(LOW_RAM_DEFAULT_MODEL_ID)

    fun internalModelsDir(context: Context): File =
        File(context.filesDir, MODELS_DIR_NAME).apply { mkdirs() }

    fun externalModelsDir(context: Context): File? =
        context.getExternalFilesDir(null)?.let { File(it, MODELS_DIR_NAME).apply { mkdirs() } }

    fun modelsDir(context: Context): File = internalModelsDir(context)

    fun preferredPushPath(context: Context): String =
        externalModelsDir(context)?.absolutePath ?: internalModelsDir(context).absolutePath

    fun resolveModelFile(context: Context, spec: SlmModelSpec): File {
        val internalFile = File(internalModelsDir(context), spec.fileName)
        if (internalFile.exists() && internalFile.isFile && internalFile.length() > 0L) {
            return internalFile
        }
        val externalFile = externalModelsDir(context)?.let { File(it, spec.fileName) }
        if (externalFile != null && externalFile.exists() && externalFile.isFile && externalFile.length() > 0L) {
            return externalFile
        }
        return externalFile ?: internalFile
    }

    fun detectDeviceTotalRamMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.totalMem / (1024L * 1024L)
    }

    fun measureAppPssMb(): Int {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        return memInfo.totalPss / 1024
    }
}
