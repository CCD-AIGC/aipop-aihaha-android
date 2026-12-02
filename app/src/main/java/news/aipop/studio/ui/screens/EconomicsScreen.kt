package news.aipop.studio.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import news.aipop.studio.StudioUiState
import news.aipop.studio.data.LlmModelPricing
import news.aipop.studio.domain.EconomicsEngine
import news.aipop.studio.domain.PaymentChannel
import news.aipop.studio.domain.PaywallStrategy
import news.aipop.studio.ui.components.SectionBanner
import news.aipop.studio.ui.components.StudioCard
import news.aipop.studio.ui.components.TagPill
import news.aipop.studio.ui.theme.StudioAmber
import news.aipop.studio.ui.theme.StudioEmerald
import news.aipop.studio.ui.theme.StudioWarn
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EconomicsScreen(
    state: StudioUiState,
    onModeChange: (String) -> Unit,
    onChannelChange: (PaymentChannel) -> Unit,
    onUpdateMultimodal: (Double?, Int?, Double?) -> Unit,
    onUpdateToken: (Int?, Int?, Int?, Int?, Double?) -> Unit,
    onUpdateOpc: (Int?, Double?, Double?) -> Unit
) {
    val activeModel = state.modelsBundle.models.getOrNull(state.selectedModelIndex)
        ?: LlmModelPricing(
            id = "deepseek/deepseek-chat",
            displayName = "DeepSeek V3 / R1",
            provider = "DeepSeek",
            licenseType = "open_weights",
            inputUsdPer1M = 0.27,
            outputUsdPer1M = 1.10,
            cachedInputUsdPer1M = 0.07
        )

    val margin = remember(
        state.calcMode,
        state.paymentChannel,
        state.mmUnitCost,
        state.mmRuns,
        state.mmRetryFactor,
        state.subPriceUsd,
        activeModel,
        state.inTokens,
        state.outTokens,
        state.cacheHitRatio,
        state.tokenRuns
    ) {
        if (state.calcMode == "token") {
            EconomicsEngine.evaluateTokenMargin(
                model = activeModel,
                inputTokens = state.inTokens,
                outputTokens = state.outTokens,
                cacheHitRatio = state.cacheHitRatio,
                monthlyRuns = state.tokenRuns,
                monthlyPriceUsd = state.subPriceUsd,
                channel = state.paymentChannel
            )
        } else {
            EconomicsEngine.evaluateMultimodalMargin(
                unitCostUsd = state.mmUnitCost,
                monthlyRuns = state.mmRuns,
                retryMultiplier = state.mmRetryFactor,
                monthlyPriceUsd = state.subPriceUsd,
                channel = state.paymentChannel
            )
        }
    }

    val forecasts = remember(margin, state.monthlyVisitorDownloads, state.fixedMonthlyInfraUsd, state.cacPerInstallUsd) {
        PaywallStrategy.entries.map { strat ->
            EconomicsEngine.simulate12MonthOpc(
                margin = margin,
                monthlyVisitorDownloads = state.monthlyVisitorDownloads,
                fixedMonthlyInfraUsd = state.fixedMonthlyInfraUsd,
                cacPerInstallUsd = state.cacPerInstallUsd,
                strategy = strat
            )
        }
    }

    val healthColor = when (margin.healthStatus) {
        "healthy" -> StudioEmerald
        "tight" -> StudioAmber
        else -> StudioWarn
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionBanner(
                eyebrow = "UNIT ECONOMICS & PAYWALL SIMULATOR",
                title = "订阅净毛利与 12 个月回本沙盘",
                subtitle = "告别“每收一笔会员费倒贴算力与苹果抽成”：实时对比多模态按张计费、大模型 Token 成本与硬付费墙转化率。"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.calcMode == "multimodal",
                    onClick = { onModeChange("multimodal") },
                    label = { Text("🎨 多模态按张/条计费", fontSize = 12.5.sp) }
                )
                FilterChip(
                    selected = state.calcMode == "token",
                    onClick = { onModeChange("token") },
                    label = { Text("💬 大模型 Token 计费", fontSize = 12.5.sp) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentChannel.entries.forEach { ch ->
                    FilterChip(
                        selected = state.paymentChannel == ch,
                        onClick = { onChannelChange(ch) },
                        label = { Text(ch.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        item {
            StudioCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TagPill(text = "单付费户月度净毛利")
                    TagPill(
                        text = when (margin.healthStatus) {
                            "healthy" -> "健康 ≥75%"
                            "tight" -> "偏紧 50–74%"
                            else -> "倒挂预警 <50%"
                        },
                        containerColor = healthColor.copy(alpha = 0.16f),
                        contentColor = healthColor
                    )
                }

                Text(
                    text = String.format(
                        Locale.US,
                        "%s$%.2f / 月  (%.1f%%)",
                        if (margin.netProfitPerUserUsd >= 0) "+" else "-",
                        kotlin.math.abs(margin.netProfitPerUserUsd),
                        margin.grossMarginPercent
                    ),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = healthColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "算力成本: $%.2f/月", margin.monthlyApiCostUsd),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "通道抽成: $%.2f", margin.paymentFeeUsd),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = String.format(Locale.US, "保 75%% 安全毛利建议最低定价: $%.2f / 月", margin.safePriceFor75MarginUsd),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item {
            StudioCard {
                if (state.calcMode == "multimodal") {
                    Text("多模态赛道快捷定锚", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = { onUpdateMultimodal(0.035, 80, 19.9) },
                            label = { Text("家装重绘 ($0.035×80)", fontSize = 11.5.sp) }
                        )
                        AssistChip(
                            onClick = { onUpdateMultimodal(0.025, 100, 14.9) },
                            label = { Text("电商商品打光 ($0.025×100)", fontSize = 11.5.sp) }
                        )
                        AssistChip(
                            onClick = { onUpdateMultimodal(0.22, 25, 29.9) },
                            label = { Text("5s 短视频 ($0.22×25)", fontSize = 11.5.sp) }
                        )
                    }

                    Text(
                        text = String.format(Locale.US, "单张/单次 API 成本: $%.3f", state.mmUnitCost),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = state.mmUnitCost.toFloat(),
                        onValueChange = { onUpdateMultimodal(it.toDouble(), null, null) },
                        valueRange = 0.005f..0.40f
                    )

                    Text(
                        text = "单户月均生成次数: ${state.mmRuns} 次 (含 1.15x 废片重抽冗余)",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = state.mmRuns.toFloat(),
                        onValueChange = { onUpdateMultimodal(null, it.roundToInt(), null) },
                        valueRange = 10f..300f
                    )
                } else {
                    Text("切换对比大模型 (${state.modelsBundle.models.size} 款实时单价)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.modelsBundle.models.take(12).forEachIndexed { idx, m ->
                            FilterChip(
                                selected = state.selectedModelIndex == idx,
                                onClick = { onUpdateToken(idx, null, null, null, null) },
                                label = { Text(m.displayName, fontSize = 11.5.sp) }
                            )
                        }
                    }
                    Text(
                        text = String.format(
                            Locale.US,
                            "当前模型单价: 输入 $%.2f/1M · 输出 $%.2f/1M",
                            activeModel.inputUsdPer1M,
                            activeModel.outputUsdPer1M
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "单次输入 ${state.inTokens} tok · 月调用 ${state.tokenRuns} 次",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = state.inTokens.toFloat(),
                        onValueChange = { onUpdateToken(null, it.roundToInt(), null, null, null) },
                        valueRange = 2000f..64000f
                    )
                    Slider(
                        value = state.tokenRuns.toFloat(),
                        onValueChange = { onUpdateToken(null, null, null, it.roundToInt(), null) },
                        valueRange = 15f..250f
                    )
                }

                Text(
                    text = String.format(Locale.US, "订阅月费定价: $%.2f / 月", state.subPriceUsd),
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = state.subPriceUsd.toFloat(),
                    onValueChange = {
                        if (state.calcMode == "token") onUpdateToken(null, null, null, null, it.toDouble())
                        else onUpdateMultimodal(null, null, it.toDouble())
                    },
                    valueRange = 4.9f..79.0f
                )
            }
        }

        item {
            StudioCard {
                Text("OPC 一人公司 12 个月付费墙转化对比", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "月自然下载/访客: ${state.monthlyVisitorDownloads} 人 · 月固定服务器开销: $${state.fixedMonthlyInfraUsd.roundToInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = state.monthlyVisitorDownloads.toFloat(),
                    onValueChange = { onUpdateOpc(it.roundToInt(), null, null) },
                    valueRange = 300f..20000f
                )

                forecasts.forEachIndexed { idx, f ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = f.strategy.label,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "保本订户: ${f.breakevenPaidUsers} 人 · M12 在订: ${f.month12ActiveSubscribers} 人",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "M12 净现金流 %s$%.0f",
                                    if (f.month12NetCashflowUsd >= 0) "+" else "-",
                                    kotlin.math.abs(f.month12NetCashflowUsd)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (f.month12NetCashflowUsd >= 0) StudioEmerald else StudioWarn
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
