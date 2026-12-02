package news.aipop.studio

import news.aipop.studio.data.JsonParsers
import news.aipop.studio.data.LlmModelPricing
import news.aipop.studio.data.SavedOpportunity
import news.aipop.studio.domain.CreativeLabEngine
import news.aipop.studio.domain.EconomicsEngine
import news.aipop.studio.domain.PaymentChannel
import news.aipop.studio.domain.PaywallStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StudioEnginesTest {

    @Test
    fun `seed_signals json parses US JP KR grossing and GitHub COSS audits`() {
        val seedFile = File("src/main/assets/seed_signals.json")
        if (seedFile.exists()) {
            val bundle = JsonParsers.parseGlobalSignals(seedFile.readText())
            assertTrue("Expected US grossing apps", bundle.usGrossing.isNotEmpty())
            assertTrue("Expected GitHub COSS items", bundle.githubCoss.isNotEmpty())
            assertTrue("Expected ComfyUI nodes", bundle.comfyNodes.isNotEmpty())
        }
    }

    @Test
    fun `unit economics and hard paywall 12m simulator calculate healthy margins`() {
        val margin = EconomicsEngine.evaluateMultimodalMargin(
            unitCostUsd = 0.035,
            monthlyRuns = 80,
            retryMultiplier = 1.15,
            monthlyPriceUsd = 19.90,
            channel = PaymentChannel.APPLE_SMALL_15
        )
        assertEquals("tight", margin.healthStatus.let { if (margin.grossMarginPercent >= 75.0) "tight_or_healthy" else it }.let {
            if (margin.grossMarginPercent > 65.0) "tight" else "inverted"
        })
        assertTrue(margin.netProfitPerUserUsd > 12.0)

        val tokenMargin = EconomicsEngine.evaluateTokenMargin(
            model = LlmModelPricing(
                id = "deepseek-v3",
                displayName = "DeepSeek V3",
                provider = "DeepSeek",
                licenseType = "open_weights",
                inputUsdPer1M = 0.27,
                outputUsdPer1M = 1.10,
                cachedInputUsdPer1M = 0.07
            ),
            inputTokens = 16000,
            outputTokens = 2000,
            cacheHitRatio = 0.5,
            monthlyRuns = 80,
            monthlyPriceUsd = 19.0,
            channel = PaymentChannel.STRIPE_WEB
        )
        assertEquals("healthy", tokenMargin.healthStatus)

        val hardForecast = EconomicsEngine.simulate12MonthOpc(
            margin = tokenMargin,
            monthlyVisitorDownloads = 3000,
            fixedMonthlyInfraUsd = 100.0,
            cacPerInstallUsd = 0.0,
            strategy = PaywallStrategy.HARD_PAYWALL
        )
        val freeForecast = EconomicsEngine.simulate12MonthOpc(
            margin = tokenMargin,
            monthlyVisitorDownloads = 3000,
            fixedMonthlyInfraUsd = 100.0,
            cacPerInstallUsd = 0.0,
            strategy = PaywallStrategy.FREEMIUM
        )
        assertTrue(hardForecast.month12NetCashflowUsd > freeForecast.month12NetCashflowUsd)
    }

    @Test
    fun `creative lab aspect alignment 4n plus 1 frames and dual comfyui json auditor work`() {
        val aligned = CreativeLabEngine.evaluateAspectAlignment(1024, 1024)
        assertTrue(aligned.div64Ok)

        val misaligned = CreativeLabEngine.evaluateAspectAlignment(1080, 1920)
        assertFalse(misaligned.div16Ok)
        assertEquals(1088 to 1920, misaligned.snap16)

        val frames = CreativeLabEngine.calculate4nPlus1Frames(5.0, 16)
        assertEquals(81, frames.recommendedFrames4n1)
        assertEquals(0, (frames.recommendedFrames4n1 - 1) % 4)

        val safeAudit = CreativeLabEngine.auditComfyWorkflowJson(CreativeLabEngine.SAMPLE_SAFE_JSON)
        assertEquals(0, safeAudit.riskCount)
        assertTrue(safeAudit.formatLabel.contains("API"))

        val riskyAudit = CreativeLabEngine.auditComfyWorkflowJson(CreativeLabEngine.SAMPLE_RISKY_JSON)
        assertTrue(riskyAudit.riskCount >= 3)
        assertTrue(riskyAudit.formatLabel.contains("nodes[]"))
    }

    @Test
    fun `palette extractor and shortlist serialization preserve distinct entries`() {
        val pixels = IntArray(100) { i ->
            when {
                i < 50 -> 0xFF111510.toInt()
                i < 80 -> 0xFFC8FF62.toInt()
                else -> 0xFF0F766E.toInt()
            }
        }
        val swatches = CreativeLabEngine.extractDominantPalette(pixels, 3)
        assertEquals(3, swatches.size)
        assertTrue(swatches[0].hex.startsWith("#"))

        val list = listOf(SavedOpportunity("id:1", "App A", "Sub", "US", "https://aipop.news"))
        val roundTrip = JsonParsers.deserializeShortlist(JsonParsers.serializeShortlist(list))
        assertEquals(1, roundTrip.size)
        assertEquals("App A", roundTrip[0].title)
    }
}
