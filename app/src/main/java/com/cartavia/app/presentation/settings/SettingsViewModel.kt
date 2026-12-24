package com.cartavia.app.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.BuildConfig
import com.cartavia.app.core.theme.AiRoutingMode
import com.cartavia.app.core.theme.ThemeMode
import com.cartavia.app.core.theme.ThemePreferencesRepository
import com.cartavia.app.data.local.slm.SlmBenchmarkReport
import com.cartavia.app.data.local.slm.SlmBenchmarkRunner
import com.cartavia.app.data.local.slm.SlmModelCatalog
import com.cartavia.app.data.local.slm.SlmModelSpec
import com.cartavia.app.data.local.slm.SlmRamProfile
import com.cartavia.app.data.local.slm.SlmRuntimeGateway
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val themePreferencesRepository: ThemePreferencesRepository,
    private val slmRuntimeGateway: SlmRuntimeGateway,
    private val slmBenchmarkRunner: SlmBenchmarkRunner
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = themePreferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ThemeMode.DARK
        )

    val useAiInterpretation: StateFlow<Boolean> = themePreferencesRepository.useAiInterpretation
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = true
        )

    val customGeminiApiKey: StateFlow<String> = themePreferencesRepository.customGeminiApiKey
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ""
        )

    val useLocalSlm: StateFlow<Boolean> = themePreferencesRepository.useLocalSlm
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

    val selectedSlmModelId: StateFlow<String> = themePreferencesRepository.selectedSlmModelId
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ThemePreferencesRepository.DEFAULT_SLM_MODEL_ID
        )

    val slmUseGpuBackend: StateFlow<Boolean> = themePreferencesRepository.slmUseGpuBackend
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

    val aiRoutingMode: StateFlow<AiRoutingMode> = themePreferencesRepository.aiRoutingMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AiRoutingMode.AUTO
        )

    val enableJournalPersonalization: StateFlow<Boolean> = themePreferencesRepository.enableJournalPersonalization
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = false
        )

    val isExperimentalSlmAvailable: Boolean = BuildConfig.ENABLE_EXPERIMENTAL_SLM
    val isDeepReadingConfigured: Boolean = BuildConfig.DEBUG || BuildConfig.CARTAVIA_BACKEND_URL.isNotBlank()

    val ramProfile: SlmRamProfile = slmRuntimeGateway.ramProfile()
    val deviceTotalRamMb: Long = ramProfile.totalRamMb
    val externalModelsDirPath: String = SlmModelCatalog.preferredPushPath(context)

    private val _isRunningSlmCheck = MutableStateFlow(false)
    val isRunningSlmCheck: StateFlow<Boolean> = _isRunningSlmCheck.asStateFlow()

    private val _slmBenchmarkReport = MutableStateFlow<SlmBenchmarkReport?>(null)
    val slmBenchmarkReport: StateFlow<SlmBenchmarkReport?> = _slmBenchmarkReport.asStateFlow()

    init {
        viewModelScope.launch {
            val currentModel = runCatching { themePreferencesRepository.selectedSlmModelId.first() }
                .getOrDefault(ThemePreferencesRepository.DEFAULT_SLM_MODEL_ID)
            if (!ramProfile.isModelSupported(currentModel)) {
                themePreferencesRepository.setSelectedSlmModelId(SlmModelCatalog.LOW_RAM_DEFAULT_MODEL_ID)
            }
            val currentGpu = runCatching { themePreferencesRepository.slmUseGpuBackend.first() }
                .getOrDefault(false)
            if (!ramProfile.allowGpuDelegate && currentGpu) {
                themePreferencesRepository.setSlmUseGpuBackend(false)
            }
        }
    }

    fun selectThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferencesRepository.setThemeMode(mode)
        }
    }

    fun setUseAiInterpretation(enabled: Boolean) {
        viewModelScope.launch {
            themePreferencesRepository.setUseAiInterpretation(enabled)
        }
    }

    fun updateCustomGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            themePreferencesRepository.setCustomGeminiApiKey(apiKey)
        }
    }

    fun setUseLocalSlm(enabled: Boolean) {
        viewModelScope.launch {
            themePreferencesRepository.setUseLocalSlm(enabled)
            if (!enabled) {
                slmRuntimeGateway.unload()
            }
        }
    }

    fun selectSlmModel(modelId: String) {
        if (!ramProfile.isModelSupported(modelId)) return
        viewModelScope.launch {
            themePreferencesRepository.setSelectedSlmModelId(modelId)
            _slmBenchmarkReport.value = null
        }
    }

    fun setSlmUseGpuBackend(useGpu: Boolean) {
        val effectiveGpu = useGpu && ramProfile.allowGpuDelegate
        viewModelScope.launch {
            themePreferencesRepository.setSlmUseGpuBackend(effectiveGpu)
        }
    }

    fun selectAiRoutingMode(mode: AiRoutingMode) {
        viewModelScope.launch {
            themePreferencesRepository.setAiRoutingMode(mode)
        }
    }

    fun setEnableJournalPersonalization(enabled: Boolean) {
        viewModelScope.launch {
            themePreferencesRepository.setEnableJournalPersonalization(enabled)
        }
    }

    fun isModelFilePresent(spec: SlmModelSpec): Boolean =
        slmRuntimeGateway.isModelFilePresent(spec)

    fun checkAndBenchmarkSlm() {
        if (_isRunningSlmCheck.value) return
        viewModelScope.launch {
            _isRunningSlmCheck.value = true
            try {
                val spec = SlmModelCatalog.findById(selectedSlmModelId.value)
                val report = slmBenchmarkRunner.runBenchmark(spec, slmUseGpuBackend.value)
                _slmBenchmarkReport.value = report
                if (report.memoryGuardTriggered) {
                    themePreferencesRepository.setUseLocalSlm(false)
                }
            } finally {
                _isRunningSlmCheck.value = false
            }
        }
    }
}
