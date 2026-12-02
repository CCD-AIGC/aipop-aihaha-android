package news.aipop.studio

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import news.aipop.studio.data.AppRepository
import news.aipop.studio.data.CalcPreset
import news.aipop.studio.data.GlobalSignalsBundle
import news.aipop.studio.data.HotlistArticle
import news.aipop.studio.data.ImageProbeAnalysis
import news.aipop.studio.data.ModelsCostBundle
import news.aipop.studio.data.SavedOpportunity
import news.aipop.studio.domain.CreativeLabEngine
import news.aipop.studio.domain.PaymentChannel
import news.aipop.studio.domain.WorkflowAuditReport

enum class AppTab(val title: String) {
    GROSSING("吸金榜"),
    RADAR("开源排雷"),
    ECONOMICS("算毛利"),
    LAB("实验室"),
    SHORTLIST("备选库")
}

data class StudioUiState(
    val darkTheme: Boolean = true,
    val currentTab: AppTab = AppTab.GROSSING,
    val isRefreshing: Boolean = false,
    val syncStatusText: String = "已加载内置核验快照",
    val signals: GlobalSignalsBundle = GlobalSignalsBundle(),
    val modelsBundle: ModelsCostBundle = ModelsCostBundle(),
    val hotlist: List<HotlistArticle> = emptyList(),
    val shortlist: List<SavedOpportunity> = emptyList(),
    // Economics calculator state
    val calcMode: String = "multimodal", // "multimodal" | "token"
    val paymentChannel: PaymentChannel = PaymentChannel.APPLE_SMALL_15,
    val mmUnitCost: Double = 0.035,
    val mmRuns: Int = 80,
    val mmRetryFactor: Double = 1.15,
    val subPriceUsd: Double = 19.9,
    val selectedModelIndex: Int = 0,
    val inTokens: Int = 18000,
    val outTokens: Int = 2200,
    val cacheHitRatio: Double = 0.45,
    val tokenRuns: Int = 75,
    val monthlyVisitorDownloads: Int = 2500,
    val fixedMonthlyInfraUsd: Double = 120.0,
    val cacPerInstallUsd: Double = 0.35,
    // Creative Lab state
    val labWidth: Int = 1088,
    val labHeight: Int = 1344,
    val videoSeconds: Double = 5.0,
    val videoFps: Int = 16,
    val imageProbe: ImageProbeAnalysis? = null,
    val workflowJsonText: String = CreativeLabEngine.SAMPLE_SAFE_JSON,
    val workflowAudit: WorkflowAuditReport = CreativeLabEngine.auditComfyWorkflowJson(CreativeLabEngine.SAMPLE_SAFE_JSON)
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        StudioUiState(
            darkTheme = repo.loadDarkThemePref(),
            shortlist = repo.loadShortlist()
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val initSignals = repo.loadInitialSignals()
            val initModels = repo.loadInitialModels()
            val cachedHotlist = repo.loadCachedHotlist()
            val sampleProbe = repo.analyzeStudioSample()
            _uiState.update {
                it.copy(
                    signals = initSignals,
                    modelsBundle = initModels,
                    hotlist = cachedHotlist,
                    imageProbe = sampleProbe
                )
            }
            refreshAllLive()
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun toggleTheme() {
        val next = !_uiState.value.darkTheme
        repo.saveDarkThemePref(next)
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun refreshAllLive() {
        if (_uiState.value.isRefreshing) return
        _uiState.update { it.copy(isRefreshing = true, syncStatusText = "正在同步云端实时数据…") }
        viewModelScope.launch {
            val (freshSig, freshMod, freshHot) = repo.refreshLiveAll()
            _uiState.update { cur ->
                val okAny = freshSig != null || freshMod != null || freshHot != null
                cur.copy(
                    isRefreshing = false,
                    signals = freshSig ?: cur.signals,
                    modelsBundle = freshMod ?: cur.modelsBundle,
                    hotlist = freshHot ?: cur.hotlist,
                    syncStatusText = if (okAny) "已同步最新线上情报 ✓" else "离线模式 · 使用本地核验快照"
                )
            }
        }
    }

    fun toggleSaveOpportunity(item: SavedOpportunity) {
        val cur = _uiState.value.shortlist
        val next = if (cur.any { it.id == item.id }) {
            cur.filterNot { it.id == item.id }
        } else {
            listOf(item) + cur.take(49)
        }
        repo.saveShortlist(next)
        _uiState.update { it.copy(shortlist = next) }
    }

    fun clearShortlist() {
        repo.saveShortlist(emptyList())
        _uiState.update { it.copy(shortlist = emptyList()) }
    }

    fun applyCalcPresetAndJump(preset: CalcPreset, fromAppStore: Boolean = true) {
        _uiState.update { cur ->
            if (preset.mode == "token") {
                cur.copy(
                    currentTab = AppTab.ECONOMICS,
                    calcMode = "token",
                    paymentChannel = if (fromAppStore) PaymentChannel.APPLE_SMALL_15 else PaymentChannel.STRIPE_WEB,
                    inTokens = preset.inTokens,
                    outTokens = preset.outTokens,
                    tokenRuns = preset.runs,
                    subPriceUsd = preset.price
                )
            } else {
                cur.copy(
                    currentTab = AppTab.ECONOMICS,
                    calcMode = "multimodal",
                    paymentChannel = if (fromAppStore) PaymentChannel.APPLE_SMALL_15 else PaymentChannel.STRIPE_WEB,
                    mmUnitCost = preset.unitCost,
                    mmRuns = preset.runs,
                    subPriceUsd = preset.price
                )
            }
        }
    }

    fun updateCalcMode(mode: String) {
        _uiState.update { it.copy(calcMode = mode) }
    }

    fun updatePaymentChannel(channel: PaymentChannel) {
        _uiState.update { it.copy(paymentChannel = channel) }
    }

    fun updateMultimodalParams(unitCost: Double? = null, runs: Int? = null, price: Double? = null) {
        _uiState.update {
            it.copy(
                mmUnitCost = unitCost ?: it.mmUnitCost,
                mmRuns = runs ?: it.mmRuns,
                subPriceUsd = price ?: it.subPriceUsd
            )
        }
    }

    fun updateTokenParams(
        modelIdx: Int? = null,
        inTok: Int? = null,
        outTok: Int? = null,
        runs: Int? = null,
        price: Double? = null
    ) {
        _uiState.update {
            it.copy(
                selectedModelIndex = modelIdx ?: it.selectedModelIndex,
                inTokens = inTok ?: it.inTokens,
                outTokens = outTok ?: it.outTokens,
                tokenRuns = runs ?: it.tokenRuns,
                subPriceUsd = price ?: it.subPriceUsd
            )
        }
    }

    fun updateOpcParams(uv: Int? = null, fixedUsd: Double? = null, cacUsd: Double? = null) {
        _uiState.update {
            it.copy(
                monthlyVisitorDownloads = uv ?: it.monthlyVisitorDownloads,
                fixedMonthlyInfraUsd = fixedUsd ?: it.fixedMonthlyInfraUsd,
                cacPerInstallUsd = cacUsd ?: it.cacPerInstallUsd
            )
        }
    }

    fun setLabDimensions(width: Int, height: Int) {
        _uiState.update {
            it.copy(
                labWidth = width.coerceIn(64, 16384),
                labHeight = height.coerceIn(64, 16384)
            )
        }
    }

    fun setVideoParams(seconds: Double? = null, fps: Int? = null) {
        _uiState.update {
            it.copy(
                videoSeconds = seconds ?: it.videoSeconds,
                videoFps = fps ?: it.videoFps
            )
        }
    }

    fun inspectGalleryPhoto(uri: Uri) {
        viewModelScope.launch {
            repo.analyzeGalleryUri(uri)?.let { probe ->
                _uiState.update { it.copy(imageProbe = probe) }
            }
        }
    }

    fun loadStudioSamplePhoto() {
        viewModelScope.launch {
            repo.analyzeStudioSample()?.let { probe ->
                _uiState.update { it.copy(imageProbe = probe) }
            }
        }
    }

    fun updateWorkflowJson(text: String) {
        _uiState.update {
            it.copy(
                workflowJsonText = text,
                workflowAudit = CreativeLabEngine.auditComfyWorkflowJson(text)
            )
        }
    }

    fun importWorkflowJsonUri(uri: Uri) {
        viewModelScope.launch {
            repo.readDocumentText(uri)?.let { content ->
                updateWorkflowJson(content)
            }
        }
    }
}
