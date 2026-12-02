package news.aipop.studio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import news.aipop.studio.StudioUiState
import news.aipop.studio.data.SavedOpportunity
import news.aipop.studio.ui.components.SectionBanner
import news.aipop.studio.ui.components.StudioCard
import news.aipop.studio.ui.components.TagPill
import news.aipop.studio.ui.components.formatCompactCount
import news.aipop.studio.ui.components.openExternalUrl
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadarScreen(
    state: StudioUiState,
    onToggleSave: (SavedOpportunity) -> Unit
) {
    val context = LocalContext.current
    var section by rememberSaveable { mutableStateOf("COSS") } // "COSS" | "COMFY" | "MCP_MKT"
    var cossFilter by rememberSaveable { mutableStateOf("ALL") } // "ALL" | "SAFE" | "RESTRICTED"
    val savedIds = remember(state.shortlist) { state.shortlist.map { it.id }.toSet() }

    val filteredCoss = remember(state.signals.githubCoss, cossFilter) {
        state.signals.githubCoss.filter {
            when (cossFilter) {
                "SAFE" -> it.saasSafe
                "RESTRICTED" -> !it.saasSafe
                else -> true
            }
        }
    }

    val maxNodeDl = remember(state.signals.comfyNodes) {
        (state.signals.comfyNodes.maxOfOrNull { it.downloads } ?: 1).coerceAtLeast(1)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionBanner(
                eyebrow = "GITHUB SAAS LICENSE AUDIT & STACK TELEMETRY",
                title = "开源底座商用排雷与真实装机底座",
                subtitle = "区分 MIT / Apache-2.0 白牌友好仓库与 NOASSERTION 多租户红线，同步追踪 ComfyUI 百万节点、Smithery MCP 与低分插件切口。"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = section == "COSS",
                    onClick = { section = "COSS" },
                    label = { Text("🐙 GitHub 商用排雷 (${state.signals.githubCoss.size})", fontSize = 12.5.sp) }
                )
                FilterChip(
                    selected = section == "COMFY",
                    onClick = { section = "COMFY" },
                    label = { Text("🎨 ComfyUI 节点 & LoRA", fontSize = 12.5.sp) }
                )
                FilterChip(
                    selected = section == "MCP_MKT",
                    onClick = { section = "MCP_MKT" },
                    label = { Text("🔌 高频 MCP & 插件差评榜", fontSize = 12.5.sp) }
                )
            }
        }

        when (section) {
            "COSS" -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = cossFilter == "ALL",
                            onClick = { cossFilter = "ALL" },
                            label = { Text("全部高星仓库", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = cossFilter == "SAFE",
                            onClick = { cossFilter = "SAFE" },
                            label = { Text("✅ 可闭源多租户 SaaS", fontSize = 12.sp) }
                        )
                        FilterChip(
                            selected = cossFilter == "RESTRICTED",
                            onClick = { cossFilter = "RESTRICTED" },
                            label = { Text("⚠️ 多租户/改标受限", fontSize = 12.sp) }
                        )
                    }
                }

                items(filteredCoss, key = { it.id }) { repo ->
                    val isSaved = repo.id in savedIds
                    StudioCard(
                        highlightBorder = repo.saasSafe,
                        modifier = Modifier.clickable { openExternalUrl(context, repo.url) }
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TagPill(
                                text = "★ ${formatCompactCount(repo.stars)}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            TagPill(
                                text = repo.verdict,
                                containerColor = if (repo.saasSafe) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                contentColor = if (repo.saasSafe) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.error
                            )
                            TagPill(text = repo.licenseLabel)
                        }
                        Text(
                            text = repo.fullName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = repo.wedge,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SPDX: ${repo.spdxId} · Fork ${formatCompactCount(repo.forks)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onToggleSave(
                                            SavedOpportunity(
                                                id = repo.id,
                                                title = "${repo.fullName} (★${formatCompactCount(repo.stars)})",
                                                subtitle = "${repo.verdict} · ${repo.wedge}",
                                                tag = "GitHub排雷",
                                                url = repo.url
                                            )
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "收藏",
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AssistChip(
                                    onClick = { openExternalUrl(context, repo.url) },
                                    label = { Text("GitHub", fontSize = 12.sp) },
                                    trailingIcon = { Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            "COMFY" -> {
                items(state.signals.comfyNodes, key = { it.id }) { node ->
                    val isSaved = "comfy:${node.id}" in savedIds
                    StudioCard(modifier = Modifier.clickable { openExternalUrl(context, node.url) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TagPill(
                                text = node.role,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "↓ ${formatCompactCount(node.downloads)} · ★ ${formatCompactCount(node.stars)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${node.name} (v${node.version})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        LinearProgressIndicator(
                            progress = { (node.downloads.toFloat() / maxNodeDl.toFloat()).coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = node.scenario,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = {
                                    onToggleSave(
                                        SavedOpportunity(
                                            id = "comfy:${node.id}",
                                            title = "${node.name} (↓${formatCompactCount(node.downloads)})",
                                            subtitle = "${node.role} · ${node.scenario}",
                                            tag = "ComfyUI底座",
                                            url = node.url
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "收藏",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(state.signals.civitaiLoras, key = { it.id }) { lora ->
                    StudioCard(modifier = Modifier.clickable { openExternalUrl(context, lora.url) }) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = "Base: ${lora.baseModel}")
                            TagPill(
                                text = lora.licenseAudit,
                                containerColor = if (lora.commercialSafe) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                contentColor = if (lora.commercialSafe) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.error
                            )
                        }
                        Text(text = lora.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "累计下载 ${formatCompactCount(lora.downloads)} · 点击查看 Civitai 模型页与上游商用授权声明",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                items(state.signals.smitheryMcp, key = { it.id }) { mcp ->
                    StudioCard(modifier = Modifier.clickable { openExternalUrl(context, mcp.url) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TagPill(
                                text = if (mcp.verified) "官方认证 MCP" else "Remote MCP",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${formatCompactCount(mcp.useCount)} 次真实调用",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(text = mcp.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = mcp.description.ifBlank { mcp.qualifiedName },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3
                        )
                    }
                }

                items(state.signals.marketplaceGaps, key = { it.id }) { mkt ->
                    val lowRating = (mkt.rating ?: 5.0) < 3.85
                    StudioCard(
                        highlightBorder = lowRating,
                        modifier = Modifier.clickable { openExternalUrl(context, mkt.url) }
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TagPill(text = mkt.channel)
                            TagPill(
                                text = mkt.rating?.let { String.format(Locale.US, "★ %.2f (%d评)", it, mkt.ratingCount) } ?: "暂无评分",
                                containerColor = if (lowRating) MaterialTheme.colorScheme.error.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (lowRating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TagPill(text = "规模 ${formatCompactCount(mkt.installs)}")
                        }
                        Text(text = mkt.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${mkt.gapSignal} · 高装机低评分往往代表现有工具臃肿或贵，适合做极简平替。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
