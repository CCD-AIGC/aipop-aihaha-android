package news.aipop.studio.domain

import news.aipop.studio.data.GrossingApp
import news.aipop.studio.data.LlmModelPricing
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class PaymentChannel(val label: String, val rate: Double, val fixedUsd: Double) {
    APPLE_SMALL_15("Apple 小微 15%", 0.15, 0.0),
    STRIPE_WEB("Stripe 3.5%+$0.30", 0.035, 0.30),
    APPLE_STD_30("Apple 标准 30%", 0.30, 0.0)
}

enum class PaywallStrategy(val label: String, val d35ConversionRate: Double, val monthlyChurnRate: Double) {
    HARD_PAYWALL("硬付费墙 + 试用 (10.7% 转化)", 0.107, 0.115),
    ANNUAL_HYBRID("年付主推锁客 (8.2% 转化 · 低流失)", 0.082, 0.055),
    FREEMIUM("免费增值 Freemium (2.1% 转化)", 0.021, 0.145)
}

data class MarginResult(
    val monthlyPriceUsd: Double,
    val monthlyApiCostUsd: Double,
    val paymentFeeUsd: Double,
    val netProfitPerUserUsd: Double,
    val grossMarginPercent: Double,
    val safePriceFor75MarginUsd: Double,
    val healthStatus: String // "healthy" | "tight" | "inverted"
)

data class OpcForecastResult(
    val strategy: PaywallStrategy,
    val breakevenPaidUsers: Int,
    val month12ActiveSubscribers: Int,
    val month12GrossMrrUsd: Double,
    val month12NetCashflowUsd: Double,
    val realizedLtvUsd: Double
)

object EconomicsEngine {

    fun evaluateMultimodalMargin(
        unitCostUsd: Double,
        monthlyRuns: Int,
        retryMultiplier: Double,
        monthlyPriceUsd: Double,
        channel: PaymentChannel
    ): MarginResult {
        val safePrice = max(0.99, monthlyPriceUsd)
        val apiMonthly = max(0.0, unitCostUsd) * max(1, monthlyRuns) * max(1.0, retryMultiplier)
        return computeFromApiCost(apiMonthly, safePrice, channel)
    }

    fun evaluateTokenMargin(
        model: LlmModelPricing,
        inputTokens: Int,
        outputTokens: Int,
        cacheHitRatio: Double,
        monthlyRuns: Int,
        monthlyPriceUsd: Double,
        channel: PaymentChannel
    ): MarginResult {
        val clampedCache = cacheHitRatio.coerceIn(0.0, 0.95)
        val cachedPrice = model.cachedInputUsdPer1M ?: model.inputUsdPer1M
        val inCostPerRun = (inputTokens * (1.0 - clampedCache) * model.inputUsdPer1M +
            inputTokens * clampedCache * cachedPrice) / 1_000_000.0
        val outCostPerRun = (outputTokens * model.outputUsdPer1M) / 1_000_000.0
        val apiMonthly = (inCostPerRun + outCostPerRun) * max(1, monthlyRuns)
        return computeFromApiCost(apiMonthly, max(0.99, monthlyPriceUsd), channel)
    }

    private fun computeFromApiCost(
        apiMonthlyUsd: Double,
        priceUsd: Double,
        channel: PaymentChannel
    ): MarginResult {
        val fee = priceUsd * channel.rate + channel.fixedUsd
        val net = priceUsd - apiMonthlyUsd - fee
        val marginPct = (net / priceUsd) * 100.0
        val denom = max(0.05, 1.0 - 0.75 - channel.rate)
        val safe75 = max(1.99, (apiMonthlyUsd + channel.fixedUsd) / denom)
        val health = when {
            marginPct >= 75.0 -> "healthy"
            marginPct >= 50.0 -> "tight"
            else -> "inverted"
        }
        return MarginResult(
            monthlyPriceUsd = priceUsd,
            monthlyApiCostUsd = apiMonthlyUsd,
            paymentFeeUsd = fee,
            netProfitPerUserUsd = net,
            grossMarginPercent = marginPct,
            safePriceFor75MarginUsd = safe75,
            healthStatus = health
        )
    }

    fun simulate12MonthOpc(
        margin: MarginResult,
        monthlyVisitorDownloads: Int,
        fixedMonthlyInfraUsd: Double,
        cacPerInstallUsd: Double,
        strategy: PaywallStrategy
    ): OpcForecastResult {
        val uv = max(50, monthlyVisitorDownloads)
        val fixed = max(0.0, fixedMonthlyInfraUsd)
        val cac = max(0.0, cacPerInstallUsd)

        val breakevenUsers = if (margin.netProfitPerUserUsd <= 0.1) {
            99999
        } else {
            ceil(fixed / margin.netProfitPerUserUsd).toInt()
        }

        var activeSubs = 0.0
        val newPaidPerMonth = uv * strategy.d35ConversionRate
        for (month in 1..12) {
            activeSubs = activeSubs * (1.0 - strategy.monthlyChurnRate) + newPaidPerMonth
        }

        val m12Subs = activeSubs.roundToInt()
        val m12Gross = m12Subs * margin.monthlyPriceUsd
        val monthlyAcqSpend = uv * cac
        val m12Net = (m12Subs * margin.netProfitPerUserUsd) - fixed - monthlyAcqSpend
        val avgLifetimeMonths = (1.0 / max(0.02, strategy.monthlyChurnRate)).coerceAtMost(24.0)
        val netLtv = max(0.0, margin.netProfitPerUserUsd * avgLifetimeMonths)

        return OpcForecastResult(
            strategy = strategy,
            breakevenPaidUsers = breakevenUsers,
            month12ActiveSubscribers = m12Subs,
            month12GrossMrrUsd = m12Gross,
            month12NetCashflowUsd = m12Net,
            realizedLtvUsd = netLtv
        )
    }

    fun buildMvpPrompt(app: GrossingApp): String = buildString {
        appendLine("我要独立开发一款对标「${app.name}（${app.market} 畅销 #${app.rank} · ${app.wedge}）」的高毛利 AI 移动/Web MVP。")
        appendLine("市场验证背景：${app.takeaway}")
        appendLine("经营红线：采用硬付费墙或预充值点数包，扣除平台通道费后单户净毛利率需 ≥75%。")
        appendLine()
        appendLine("请你作为全栈架构师输出：")
        appendLine("1）能够在 7 天内上线的单点核心功能闭环（首屏 60 秒内让用户拿到第 1 份可用成果）；")
        appendLine("2）推荐选用的 MIT / Apache-2.0 纯正宽松开源底座与多模态/LLM 接口编排代码骨架；")
        appendLine("3）防刷量配额状态机与异常兜底重试机制。")
    }

    fun buildDesignMd(app: GrossingApp): String {
        val w = app.wedge
        val (vibe, tokens, hero) = when {
            w.contains("家装") || w.contains("空间") -> Triple(
                "Architectural Studio Linen（建筑杂志暖亚麻 + 胡桃木强调色）",
                "--bg: #F7F4EF; --surface: #FFFFFF; --ink: #1E1B18; --accent: #B45309;",
                "全宽 Before / After 滑动对比舞台 + 底部 6 枚室内材质胶囊"
            )
            w.contains("网漫") || w.contains("角色") || w.contains("OC") -> Triple(
                "Immersive Story HUD（暗夜沉浸叙事剧场 + 顶部好感度/世界观折叠栏）",
                "--bg: #101217; --surface: #181C24; --ink: #F3F4F6; --accent: #E11D48;",
                "阅读级剧情对话流 + 角色状态抽屉 + 关键章节果酱点数解锁"
            )
            w.contains("写真") || w.contains("商品") || w.contains("摄影") || w.contains("视频") -> Triple(
                "Darkroom Precision（专业暗房无色偏炭黑底座 + 荧光绿对齐标尺）",
                "--bg: #0E100D; --surface: #171A15; --ink: #F4F3EE; --accent: #C8FF62;",
                "16/32/64 潜空间对齐画布 + 光影前后对比滑尺 + 批处理队列条"
            )
            else -> Triple(
                "Editorial Warm Utility（克制纸感高密度工作台，严禁紫粉霓虹渐变）",
                "--bg: #FAF9F5; --surface: #FFFFFF; --ink: #171A1C; --accent: #0F766E;",
                "首屏预置 1 组官方示例一键体验 + 清晰年付对比硬付费墙"
            )
        }
        return buildString {
            appendLine("# DESIGN.md — ${app.name} 对标视觉与转化规范")
            appendLine("- **对标赛道**: ${app.wedge} (${app.market} #${app.rank})")
            appendLine("- **美学基调**: $vibe")
            appendLine("- **CSS Tokens**: `$tokens`")
            appendLine("- **首屏转化结构**: $hero")
            appendLine("- **禁用反模式**: 严禁蓝紫粉廉价渐变背景、严禁无意义发光边框、金额数字强制启用 `tabular-nums`。")
        }
    }
}
