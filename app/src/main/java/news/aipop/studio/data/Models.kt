package news.aipop.studio.data

data class CalcPreset(
    val mode: String = "multimodal", // "multimodal" | "token"
    val unitCost: Double = 0.035,
    val inTokens: Int = 18000,
    val outTokens: Int = 2200,
    val runs: Int = 80,
    val price: Double = 19.9
)

data class GrossingApp(
    val id: String,
    val market: String, // "US" | "JP" | "KR"
    val name: String,
    val seller: String,
    val isIndie: Boolean,
    val studioTier: String,
    val genre: String,
    val rank: Int,
    val wedge: String,
    val takeaway: String,
    val rating: Double?,
    val ratingCount: Int,
    val url: String,
    val preset: CalcPreset = CalcPreset()
)

data class GithubCossItem(
    val id: String,
    val fullName: String,
    val stars: Int,
    val forks: Int,
    val spdxId: String,
    val pushedDate: String,
    val saasSafe: Boolean,
    val licenseLabel: String,
    val verdict: String,
    val wedge: String,
    val url: String
)

data class ComfyNodeItem(
    val id: String,
    val name: String,
    val role: String,
    val scenario: String,
    val downloads: Int,
    val stars: Int,
    val version: String,
    val url: String
)

data class CivitaiLoraItem(
    val id: String,
    val name: String,
    val baseModel: String,
    val downloads: Int,
    val commercialSafe: Boolean,
    val licenseAudit: String,
    val url: String
)

data class SmitheryMcpItem(
    val id: String,
    val name: String,
    val qualifiedName: String,
    val description: String,
    val useCount: Int,
    val verified: Boolean,
    val url: String
)

data class MarketplaceGapItem(
    val id: String,
    val name: String,
    val channel: String,
    val installs: Int,
    val rating: Double?,
    val ratingCount: Int,
    val gapSignal: String,
    val url: String
)

data class HotlistArticle(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val date: String,
    val score: Int?,
    val url: String
)

data class GlobalSignalsBundle(
    val generatedAt: String = "",
    val usGrossing: List<GrossingApp> = emptyList(),
    val jpGrossing: List<GrossingApp> = emptyList(),
    val krGrossing: List<GrossingApp> = emptyList(),
    val githubCoss: List<GithubCossItem> = emptyList(),
    val comfyNodes: List<ComfyNodeItem> = emptyList(),
    val civitaiLoras: List<CivitaiLoraItem> = emptyList(),
    val smitheryMcp: List<SmitheryMcpItem> = emptyList(),
    val marketplaceGaps: List<MarketplaceGapItem> = emptyList()
)

data class LlmModelPricing(
    val id: String,
    val displayName: String,
    val provider: String,
    val licenseType: String,
    val inputUsdPer1M: Double,
    val outputUsdPer1M: Double,
    val cachedInputUsdPer1M: Double?
)

data class BusinessScenario(
    val slug: String,
    val name: String,
    val inputTokens: Int,
    val outputTokens: Int,
    val cacheHitRatio: Double,
    val monthlyRuns: Int,
    val suggestedPriceUsd: Double
)

data class ModelsCostBundle(
    val scenarios: List<BusinessScenario> = emptyList(),
    val models: List<LlmModelPricing> = emptyList()
)

data class SavedOpportunity(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val url: String
)
