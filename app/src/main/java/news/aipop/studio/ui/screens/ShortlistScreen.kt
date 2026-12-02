package news.aipop.studio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import news.aipop.studio.ui.components.copyTextToast
import news.aipop.studio.ui.components.openExternalUrl
import news.aipop.studio.ui.components.sharePlainText

@Composable
fun ShortlistScreen(
    state: StudioUiState,
    onRemoveItem: (SavedOpportunity) -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current

    fun buildAgentBriefPrompt(): String = buildString {
        appendLine("你现在担任我的 AI 独立产品立项与多模态架构顾问。请先读取 https://aipop.news/llms-full.txt 的核验数据，针对我在手机端挑选的以下备选信号做立项评估：")
        appendLine()
        if (state.shortlist.isEmpty()) {
            appendLine("（请结合美日韩 App Store 畅销独立黑马榜与插件评分差，推荐 3 个净毛利 ≥75% 的一人公司切口）")
        } else {
            state.shortlist.forEachIndexed { idx, item ->
                appendLine("${idx + 1}. [${item.tag}] ${item.title} — ${item.subtitle} (${item.url})")
            }
        }
        appendLine()
        appendLine("请输出：")
        appendLine("1）真实付费刚需强度与同质化竞争壁垒排序；")
        appendLine("2）适合 1–2 人在 14 天内上线的 MVP 核心闭环与 MIT/Apache-2.0 合规开源底座；")
        appendLine("3）扣除 Apple 15% 小微抽成或 Stripe 通道费后的安全定价与硬付费墙设计。")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionBanner(
                eyebrow = "FOUNDER SHORTLIST & STUDIO ECOSYSTEM",
                title = "我的立项备选库 (${state.shortlist.size})",
                subtitle = "所有收藏均保存在手机本地，可一键汇总生成交给 Claude Code / Cursor / 微信电脑端的立项尽调指令。"
            )
        }

        item {
            StudioCard(highlightBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            sharePlainText(context, "AIPOP × AIHAHA 立项尽调指令", buildAgentBriefPrompt())
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Share, null, Modifier.size(16.dp))
                        Text(" 系统分享尽调指令", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            copyTextToast(context, "Claude Code 尽调指令", buildAgentBriefPrompt())
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null, Modifier.size(16.dp))
                        Text(" 复制指令", fontSize = 12.5.sp)
                    }
                }
                if (state.shortlist.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearAll,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("清空全部备选 (${state.shortlist.size})", fontSize = 12.sp)
                    }
                }
            }
        }

        if (state.shortlist.isEmpty()) {
            item {
                StudioCard {
                    Text(
                        text = "暂未加入备选信号。在「吸金榜」或「开源排雷」点击书签图标，即可把心仪的独立黑马或开源仓库收入此处横向对比。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.shortlist, key = { it.id }) { item ->
                StudioCard(modifier = Modifier.clickable { openExternalUrl(context, item.url) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagPill(
                            text = item.tag,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(onClick = { onRemoveItem(item) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "移除")
                        }
                    }
                    Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            StudioCard {
                Text("双站完整 Web 版与 Agent 接口直达", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openExternalUrl(context, "https://aipop.news/") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("aipop.news", fontSize = 12.sp)
                        Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp))
                    }
                    OutlinedButton(
                        onClick = { openExternalUrl(context, "https://aihaha.app/") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("aihaha.app", fontSize = 12.sp)
                        Icon(Icons.Outlined.OpenInNew, null, Modifier.size(14.dp))
                    }
                }
                OutlinedButton(
                    onClick = {
                        copyTextToast(
                            context,
                            "Claude Code SKILL.md 安装命令",
                            "mkdir -p ~/.claude/skills/aipop-monetization-intel && curl -fsSL https://aipop.news/SKILL.md -o ~/.claude/skills/aipop-monetization-intel/SKILL.md"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("⚡ 复制电脑端 Claude Code SKILL.md 安装命令", fontSize = 12.sp)
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
