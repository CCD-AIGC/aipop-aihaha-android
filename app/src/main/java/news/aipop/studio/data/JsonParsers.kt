package news.aipop.studio.data

import org.json.JSONArray
import org.json.JSONObject

object JsonParsers {

    fun parseGlobalSignals(rawJson: String): GlobalSignalsBundle {
        val root = JSONObject(rawJson)
        val comfyObj = root.optJSONObject("comfy_multimodal") ?: JSONObject()

        val mktCombined = mutableListOf<MarketplaceGapItem>()
        root.optJSONArray("marketplace_dist")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                mktCombined.add(
                    MarketplaceGapItem(
                        id = "mkt:${o.optString("item_id", i.toString())}",
                        name = o.optString("name"),
                        channel = o.optString("channel"),
                        installs = o.optInt("installs", 0),
                        rating = o.optNullableDouble("rating_5"),
                        ratingCount = o.optInt("rating_count", 0),
                        gapSignal = o.optString("gap_signal", "商业插件切口"),
                        url = o.optString("url")
                    )
                )
            }
        }
        root.optJSONArray("browser_ai_extensions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                mktCombined.add(
                    MarketplaceGapItem(
                        id = o.optString("id", "ext:$i"),
                        name = o.optString("name"),
                        channel = "Browser Extension (DAU)",
                        installs = o.optInt("daily_users", 0),
                        rating = o.optNullableDouble("rating_5"),
                        ratingCount = o.optInt("rating_count", 0),
                        gapSignal = o.optString("gap_signal", "浏览器侧边栏切口"),
                        url = o.optString("store_url")
                    )
                )
            }
        }

        return GlobalSignalsBundle(
            generatedAt = root.optString("generated_at", ""),
            usGrossing = parseGrossingArray(root.optJSONArray("apple_grossing_ai"), "US"),
            jpGrossing = parseGrossingArray(root.optJSONArray("japan_grossing_ai"), "JP"),
            krGrossing = parseGrossingArray(root.optJSONArray("korea_grossing_ai"), "KR"),
            githubCoss = parseGithubCoss(root.optJSONArray("github_coss_audit")),
            comfyNodes = parseComfyNodes(comfyObj.optJSONArray("nodes")),
            civitaiLoras = parseCivitaiLoras(root.optJSONArray("civitai_loras")),
            smitheryMcp = parseSmithery(root.optJSONArray("smithery_mcp")),
            marketplaceGaps = mktCombined
        )
    }

    private fun parseGrossingArray(arr: JSONArray?, fallbackMarket: String): List<GrossingApp> {
        if (arr == null) return emptyList()
        val list = mutableListOf<GrossingApp>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val pObj = o.optJSONObject("calc_preset")
            val preset = if (pObj != null) {
                CalcPreset(
                    mode = pObj.optString("mode", "multimodal"),
                    unitCost = pObj.optDouble("unitCost", 0.035),
                    inTokens = pObj.optInt("inTokens", 18000),
                    outTokens = pObj.optInt("outTokens", 2200),
                    runs = pObj.optInt("runs", 80),
                    price = pObj.optDouble("price", 19.9)
                )
            } else {
                CalcPreset()
            }
            list.add(
                GrossingApp(
                    id = o.optString("id", "$fallbackMarket:$i"),
                    market = o.optString("market", fallbackMarket),
                    name = o.optString("name"),
                    seller = o.optString("seller"),
                    isIndie = o.optBoolean("is_indie", false),
                    studioTier = o.optString("studio_tier", "工作室"),
                    genre = o.optString("genre", "AI"),
                    rank = o.optInt("grossing_rank", i + 1),
                    wedge = o.optString("wedge", "AI 订阅产品"),
                    takeaway = o.optString("takeaway"),
                    rating = o.optNullableDouble("rating_5"),
                    ratingCount = o.optInt("rating_count", 0),
                    url = o.optString("url"),
                    preset = preset
                )
            )
        }
        return list
    }

    private fun parseGithubCoss(arr: JSONArray?): List<GithubCossItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<GithubCossItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                GithubCossItem(
                    id = o.optString("id", "coss:$i"),
                    fullName = o.optString("full_name"),
                    stars = o.optInt("stars", 0),
                    forks = o.optInt("forks", 0),
                    spdxId = o.optString("spdx_id", "CUSTOM"),
                    pushedDate = o.optString("pushed_date"),
                    saasSafe = o.optBoolean("saas_safe", false),
                    licenseLabel = o.optString("license_label"),
                    verdict = o.optString("verdict"),
                    wedge = o.optString("wedge"),
                    url = o.optString("url")
                )
            )
        }
        return out
    }

    private fun parseComfyNodes(arr: JSONArray?): List<ComfyNodeItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<ComfyNodeItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                ComfyNodeItem(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    role = o.optString("role"),
                    scenario = o.optString("scenario"),
                    downloads = o.optInt("downloads", 0),
                    stars = o.optInt("stars", 0),
                    version = o.optString("version", "latest"),
                    url = o.optString("url")
                )
            )
        }
        return out
    }

    private fun parseCivitaiLoras(arr: JSONArray?): List<CivitaiLoraItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<CivitaiLoraItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                CivitaiLoraItem(
                    id = o.optString("id", "lora:$i"),
                    name = o.optString("name"),
                    baseModel = o.optString("base_model"),
                    downloads = o.optInt("downloads", 0),
                    commercialSafe = o.optBoolean("commercial_safe", false),
                    licenseAudit = o.optString("license_audit"),
                    url = o.optString("url")
                )
            )
        }
        return out
    }

    private fun parseSmithery(arr: JSONArray?): List<SmitheryMcpItem> {
        if (arr == null) return emptyList()
        val out = mutableListOf<SmitheryMcpItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(
                SmitheryMcpItem(
                    id = o.optString("id", "mcp:$i"),
                    name = o.optString("name"),
                    qualifiedName = o.optString("qualified_name"),
                    description = o.optString("description"),
                    useCount = o.optInt("use_count", 0),
                    verified = o.optBoolean("verified", false),
                    url = o.optString("url")
                )
            )
        }
        return out
    }

    fun parseModelsCost(rawJson: String): ModelsCostBundle {
        val root = JSONObject(rawJson)
        val scArr = root.optJSONArray("scenarios") ?: JSONArray()
        val mArr = root.optJSONArray("models") ?: JSONArray()
        val scenarios = mutableListOf<BusinessScenario>()
        for (i in 0 until scArr.length()) {
            val o = scArr.optJSONObject(i) ?: continue
            scenarios.add(
                BusinessScenario(
                    slug = o.optString("slug"),
                    name = o.optString("name"),
                    inputTokens = o.optInt("input_tokens", 12000),
                    outputTokens = o.optInt("output_tokens", 1800),
                    cacheHitRatio = o.optDouble("cache_hit_ratio", 0.4),
                    monthlyRuns = o.optInt("monthly_runs_per_user", 60),
                    suggestedPriceUsd = o.optDouble("suggested_monthly_price_usd", 19.0)
                )
            )
        }

        val models = mutableListOf<LlmModelPricing>()
        for (i in 0 until mArr.length()) {
            val o = mArr.optJSONObject(i) ?: continue
            models.add(
                LlmModelPricing(
                    id = o.optString("model_id", o.optString("id", "model-$i")),
                    displayName = o.optString("display_name", o.optString("name", "Model")),
                    provider = o.optString("provider", "API"),
                    licenseType = o.optString("license_type", "proprietary"),
                    inputUsdPer1M = o.optDouble("input_usd_per_1m", 1.0),
                    outputUsdPer1M = o.optDouble("output_usd_per_1m", 4.0),
                    cachedInputUsdPer1M = o.optNullableDouble("cached_input_usd_per_1m")
                )
            )
        }
        return ModelsCostBundle(scenarios = scenarios, models = models)
    }

    fun parseHotlistFeed(rawJson: String): List<HotlistArticle> {
        val root = JSONObject(rawJson)
        val items = root.optJSONArray("items") ?: return emptyList()
        val sourceLabels = mapOf(
            "ai-intel" to "AI 商业情报",
            "repo-radar" to "GitHub 雷达",
            "content-radar" to "内容雷达",
            "indie" to "AI 独立站"
        )
        val out = mutableListOf<HotlistArticle>()
        for (i in 0 until items.length()) {
            val o = items.optJSONObject(i) ?: continue
            val link = o.optString("source_url").ifBlank { o.optString("link") }
            val title = o.optString("title").trim()
            if (title.isEmpty() || !link.startsWith("https://")) continue
            val srcKey = o.optString("source", "ai-intel")
            val scoreVal = if (o.isNull("score")) null else o.optInt("score", -1).takeIf { it >= 0 }
            out.add(
                HotlistArticle(
                    id = o.optString("id", "hot:$i"),
                    title = title,
                    summary = o.optString("summary").replace(Regex("\\s+"), " ").trim(),
                    source = sourceLabels[srcKey] ?: srcKey,
                    date = o.optString("date"),
                    score = scoreVal,
                    url = link
                )
            )
            if (out.size >= 30) break
        }
        return out
    }

    fun serializeShortlist(items: List<SavedOpportunity>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("tag", item.tag)
                    put("url", item.url)
                }
            )
        }
        return arr.toString()
    }

    fun deserializeShortlist(raw: String?): List<SavedOpportunity> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isNotBlank()) {
                        add(
                            SavedOpportunity(
                                id = id,
                                title = o.optString("title"),
                                subtitle = o.optString("subtitle"),
                                tag = o.optString("tag"),
                                url = o.optString("url")
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (isNull(key) || !has(key)) return null
        val d = optDouble(key, Double.NaN)
        return if (d.isNaN() || d.isInfinite()) null else d
    }
}
