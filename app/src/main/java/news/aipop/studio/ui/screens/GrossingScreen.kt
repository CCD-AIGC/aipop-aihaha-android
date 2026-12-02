package news.aipop.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import news.aipop.studio.StudioUiState
import news.aipop.studio.data.CalcPreset
import news.aipop.studio.data.GrossingApp
import news.aipop.studio.data.SavedOpportunity
import news.aipop.studio.domain.EconomicsEngine
import news.aipop.studio.ui.components.SectionBanner
import news.aipop.studio.ui.components.StudioCard
import news.aipop.studio.ui.components.TagPill
import news.aipop.studio.ui.components.copyTextToast
import news.aipop.studio.ui.components.formatCompactCount
import news.aipop.studio.ui.components.openExternalUrl
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GrossingScreen(
    state: StudioUiState,
    onApplyPreset: (CalcPreset, Boolean) -> Unit,
    onToggleSave: (SavedOpportunity) -> Unit
) {
    val context = LocalContext.current
    var marketKey by rememberSaveable { mutableStateOf("US") } // "US" | "JP" | "KR" | "HOT"
    var indieOnly by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeDossierApp by remember { mutableStateOf<GrossingApp?>(null) }
    var showDesignMdInSheet by remember { mutableStateOf(false) }

    val savedIds = remember(state.shortlist) { state.shortlist.map { it.id }.toSet() }

    val activeApps = remember(state.signals, marketKey, indieOnly, searchQuery) {
        val raw = when (marketKey) {
            "JP" -> state.signals.jpGrossing
            "KR" -> state.signals.krGrossing
            else -> state.signals.usGrossing
        }
        val q = searchQuery.trim().lowercase()
        raw.filter { app ->
            (!indieOnly || app.isIndie) &&
                (q.isEmpty() || "${app.name} ${app.wedge} ${app.takeaway} ${app.seller}".lowercase().contains(q))
        }
    }

    val filteredHotlist = remember(state.hotlist, searchQuery) {
        val q = searchQuery.trim().lowercase()
        state.hotlist.filter {
            q.isEmpty() || "${it.title} ${it.summary} ${it.source}".lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionBanner(
                eyebrow = "AIPOP LIVE CASHFLOW RADAR · 美日韩畅销实况",
                title = "不看大厂融资通稿，只看真金白银畅销榜",
                subtitle = "直采 Apple 官方畅销流水榜与 CCD-AIGC 每日精选，点开任意黑马即可一键导出 MVP 指令与 DESIGN.md 视觉规范。"
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "US" to "🇺🇸 美区畅销 (${state.signals.usGrossing.size})",
                    "JP" to "🇯🇵 日区高客单 (${state.signals.jpGrossing.size})",
                    "KR" to "🇰🇷 韩区吸金 (${state.signals.krGrossing.size})",
                    "HOT" to "⚡ 每日精选 (${state.hotlist.size})"
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = marketKey == k,
                        onClick = { marketKey = k },
                        label = { Text(label, fontSize = 12.5.sp) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("搜赛道：家装、口语、网漫、商品图…", fontSize = 13.sp) }
                )
                if (marketKey != "HOT") {
                    FilterChip(
                        selected = indieOnly,
                        onClick = { indieOnly = !indieOnly },
                        label = { Text("🔥 仅独立", fontSize = 12.sp) }
                    )
                }
            }
        }

        if (marketKey == "HOT") {
            if (filteredHotlist.isEmpty()) {
                item {
                    StudioCard {
                        Text(
                            text = if (state.isRefreshing) "正在拉取 CCD-AIGC 每日原创筛选流…" else "暂无匹配条目，可点击右上角刷新同步最新精选。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredHotlist, key = { it.id }) { item ->
                    val isSaved = "hot:${item.id}" in savedIds
                    StudioCard(modifier = Modifier.clickable { openExternalUrl(context, item.url) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TagPill(
                                    text = item.source,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                item.score?.let { sc ->
                                    TagPill(text = "${sc}分")
                                }
                            }
                            Text(
                                text = item.date,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = {
                                    onToggleSave(
                                        SavedOpportunity(
                                            id = "hot:${item.id}",
                                            title = item.title,
                                            subtitle = "[${item.source}] ${item.summary.take(100)}",
                                            tag = item.source,
                                            url = item.url
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "收藏备选",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AssistChip(
                                onClick = { openExternalUrl(context, item.url) },
                                label = { Text("原文", fontSize = 12.sp) },
                                trailingIcon = { Icon(Icons.Outlined.OpenInNew, null, Modifier.size(15.dp)) }
                            )
                        }
                    }
                }
            }
        } else {
            items(activeApps, key = { it.id }) { app ->
                val isSaved = app.id in savedIds
                val flag = when (app.market) {
                    "JP" -> "🇯🇵"
                    "KR" -> "🇰🇷"
                    else -> "🇺🇸"
                }
                StudioCard(
                    highlightBorder = app.isIndie && app.rank <= 10,
                    modifier = Modifier.clickable {
                        showDesignMdInSheet = false
                        activeDossierApp = app
                    }
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TagPill(
                            text = "$flag #${app.rank}",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TagPill(
                            text = app.studioTier,
                            containerColor = if (app.isIndie) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (app.isIndie) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TagPill(text = app.wedge)
                        app.rating?.let { r ->
                            TagPill(text = String.format(Locale.US, "★ %.2f (%s)", r, formatCompactCount(app.ratingCount)))
                        }
                    }

                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = app.takeaway,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.seller,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(
                                onClick = {
                                    showDesignMdInSheet = false
                                    activeDossierApp = app
                                },
                                label = { Text("⚡ 拆解", fontSize = 12.sp) }
                            )
                            AssistChip(
                                onClick = { onApplyPreset(app.preset, true) },
                                label = { Text("算毛利", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Outlined.Calculate, null, Modifier.size(15.dp)) }
                            )
                            IconButton(
                                onClick = {
                                    onToggleSave(
                                        SavedOpportunity(
                                            id = app.id,
                                            title = "$flag ${app.name} (#${app.rank})",
                                            subtitle = "${app.wedge} · ${app.takeaway.take(90)}",
                                            tag = "${app.market}畅销",
                                            url = app.url
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "加入备选",
                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    activeDossierApp?.let { app ->
        val mvpText = remember(app) { EconomicsEngine.buildMvpPrompt(app) }
        val designMdText = remember(app) { EconomicsEngine.buildDesignMd(app) }
        ModalBottomSheet(
            onDismissRequest = { activeDossierApp = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TagPill(
                    text = "${app.market} 畅销 #${app.rank} · ${app.wedge}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${app.name} — 1 分钟立项蓝图",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = app.takeaway,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (showDesignMdInSheet) designMdText else mvpText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            showDesignMdInSheet = false
                            copyTextToast(context, "${app.name} MVP 开发指令", mvpText)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp))
                        Text(" 复制 MVP 指令", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            showDesignMdInSheet = true
                            copyTextToast(context, "DESIGN.md 视觉规范", designMdText)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Palette, null, Modifier.size(16.dp))
                        Text(" 复制 DESIGN.md", fontSize = 12.5.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val p = app.preset
                            activeDossierApp = null
                            onApplyPreset(p, true)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("🧮 带入毛利计算器", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = { openExternalUrl(context, app.url) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("查看 App Store ↗", fontSize = 12.5.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}
