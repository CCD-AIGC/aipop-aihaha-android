package news.aipop.studio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import news.aipop.studio.StudioUiState
import news.aipop.studio.domain.CreativeLabEngine
import news.aipop.studio.ui.components.SectionBanner
import news.aipop.studio.ui.components.StudioCard
import news.aipop.studio.ui.components.TagPill
import news.aipop.studio.ui.components.copyTextToast
import news.aipop.studio.ui.theme.StudioEmerald
import news.aipop.studio.ui.theme.StudioWarn
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreativeLabScreen(
    state: StudioUiState,
    onSetDims: (Int, Int) -> Unit,
    onSetVideo: (Double?, Int?) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onLoadSamplePhoto: () -> Unit,
    onUpdateWorkflowJson: (String) -> Unit,
    onImportJsonUri: (android.net.Uri) -> Unit
) {
    val context = LocalContext.current
    var toolTab by rememberSaveable { mutableStateOf("ASPECT") } // "ASPECT" | "PALETTE" | "AUDITOR"
    var widthInput by remember(state.labWidth) { mutableStateOf(state.labWidth.toString()) }
    var heightInput by remember(state.labHeight) { mutableStateOf(state.labHeight.toString()) }

    val aspectReport = remember(state.labWidth, state.labHeight) {
        CreativeLabEngine.evaluateAspectAlignment(state.labWidth, state.labHeight)
    }
    val videoReport = remember(state.videoSeconds, state.videoFps) {
        CreativeLabEngine.calculate4nPlus1Frames(state.videoSeconds, state.videoFps)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickGalleryUri(uri)
    }

    val jsonDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportJsonUri(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionBanner(
                eyebrow = "AIHAHA CREATIVE LAB · 纯本地内存计算（零文件上传）",
                title = "画幅步长对齐、相册取色与工作流排雷",
                subtitle = "生成前先对齐 16/32/64 潜空间步长与 4n+1 合法帧数，支持直接选取手机相册参考图提取 5 色主调色卡。"
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = toolTab == "ASPECT",
                    onClick = { toolTab = "ASPECT" },
                    label = { Text("⌗ 画幅 & 4n+1 帧数", fontSize = 12.5.sp) }
                )
                FilterChip(
                    selected = toolTab == "PALETTE",
                    onClick = { toolTab = "PALETTE" },
                    label = { Text("🎨 相册参考图 5 色提取", fontSize = 12.5.sp) }
                )
                FilterChip(
                    selected = toolTab == "AUDITOR",
                    onClick = { toolTab = "AUDITOR" },
                    label = { Text("🔍 ComfyUI JSON 排雷", fontSize = 12.5.sp) }
                )
            }
        }

        when (toolTab) {
            "ASPECT" -> {
                item {
                    StudioCard(highlightBorder = true) {
                        Text("热门多模态商业画幅预设", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("小红书 3:4", 864, 1152),
                                Triple("抖音竖屏 9:16", 768, 1344),
                                Triple("美区家装横屏", 1344, 896),
                                Triple("1:1 满贯整除", 1024, 1024),
                                Triple("Wan 480p 视频", 832, 480),
                                Triple("电商主图 4:5", 1088, 1344)
                            ).forEach { (label, w, h) ->
                                AssistChip(
                                    onClick = { onSetDims(w, h) },
                                    label = { Text("$label (${w}×$h)", fontSize = 11.5.sp) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = widthInput,
                                onValueChange = { v ->
                                    widthInput = v
                                    v.toIntOrNull()?.let { onSetDims(it, state.labHeight) }
                                },
                                label = { Text("宽度 W (px)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = heightInput,
                                onValueChange = { v ->
                                    heightInput = v
                                    v.toIntOrNull()?.let { onSetDims(state.labWidth, it) }
                                },
                                label = { Text("高度 H (px)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${aspectReport.ratioDisplay}  ·  ${String.format(Locale.US, "%.2f MP", aspectReport.megapixels)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Latent (÷8): ${aspectReport.width / 8} × ${aspectReport.height / 8}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    copyTextToast(context, "${aspectReport.width}x${aspectReport.height}", "${aspectReport.width}x${aspectReport.height}")
                                }
                            ) {
                                Icon(Icons.Outlined.ContentCopy, null, Modifier.size(15.dp))
                                Text(" 复制尺寸", fontSize = 12.sp)
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("÷16", aspectReport.div16Ok, aspectReport.snap16),
                                Triple("÷32", aspectReport.div32Ok, aspectReport.snap32),
                                Triple("÷64", aspectReport.div64Ok, aspectReport.snap64)
                            ).forEach { (lbl, ok, snap) ->
                                AssistChip(
                                    onClick = { if (!ok) onSetDims(snap.first, snap.second) },
                                    label = {
                                        Text(
                                            text = if (ok) "$lbl ✓ 已对齐" else "$lbl → 修正为 ${snap.first}×${snap.second}",
                                            fontSize = 11.5.sp,
                                            color = if (ok) StudioEmerald else StudioWarn
                                        )
                                    }
                                )
                            }
                        }

                        // Proportional visual preview box with Rule-of-Thirds lines
                        val clampedRatio = (aspectReport.width.toFloat() / aspectReport.height.toFloat()).coerceIn(0.5f, 2.2f)
                        val gridLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (clampedRatio < 1f) 0.58f else 0.88f)
                                    .aspectRatio(clampedRatio)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    drawLine(gridLineColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
                                    drawLine(gridLineColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1.5f)
                                    drawLine(gridLineColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
                                    drawLine(gridLineColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1.5f)
                                }
                                Text(
                                    text = "${aspectReport.width} × ${aspectReport.height}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Text(
                            text = aspectReport.vramTierAdvice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    StudioCard {
                        Text("AI 视频 4n+1 合法帧数换算 (Wan / Hunyuan / LTX)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = String.format(Locale.US, "目标时长: %.1f 秒  ·  帧率: %d FPS", state.videoSeconds, state.videoFps),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = state.videoSeconds.toFloat(),
                            onValueChange = { onSetVideo(it.toDouble(), null) },
                            valueRange = 1.0f..15.0f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(16, 24, 30).forEach { fps ->
                                FilterChip(
                                    selected = state.videoFps == fps,
                                    onClick = { onSetVideo(null, fps) },
                                    label = { Text("$fps FPS", fontSize = 12.sp) }
                                )
                            }
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "推荐合法总帧数: %d 帧 (实际 %.2fs)",
                                videoReport.recommendedFrames4n1,
                                videoReport.actualSeconds
                            ),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            "PALETTE" -> {
                item {
                    StudioCard(highlightBorder = true) {
                        Text("手机相册参考图无损尺寸检测与 5 色主调提取", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "调用 Android 系统隐私照片选择器（无需存储权限，绝不上传服务器），秒算保持构图的 ÷32 图生图尺寸与主色调。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, null, Modifier.size(16.dp))
                                Text(" 从手机相册选图", fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = onLoadSamplePhoto,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("✳ 工作室实验图", fontSize = 12.5.sp)
                            }
                        }

                        state.imageProbe?.let { probe ->
                            probe.previewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = probe.sourceLabel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${probe.sourceLabel} · 原图 ${probe.originalWidth}×${probe.originalHeight}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "推荐 ÷32 图生图画幅: ${probe.recommendedDiv32.first}×${probe.recommendedDiv32.second}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                AssistChip(
                                    onClick = {
                                        onSetDims(probe.recommendedDiv32.first, probe.recommendedDiv32.second)
                                        toolTab = "ASPECT"
                                    },
                                    label = { Text("应用尺寸", fontSize = 11.5.sp) }
                                )
                            }

                            Text("点击任意色块即可复制 #HEX 色值：", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                probe.swatches.forEach { sw ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { copyTextToast(context, sw.hex, sw.hex) }
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(38.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(sw.argb))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = sw.hex,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sw.sharePercent}%",
                                            fontSize = 9.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val css = probe.swatches.mapIndexed { i, s -> "--palette-${i + 1}: ${s.hex};" }.joinToString(" ")
                                    copyTextToast(context, "5色 CSS 色板", css)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("📋 一键复制完整 5 色 CSS 变量色卡", fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    val audit = state.workflowAudit
                    StudioCard(highlightBorder = true) {
                        Text("ComfyUI 双格式工作流 JSON 节点与版权排雷器", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AssistChip(
                                onClick = { onUpdateWorkflowJson(CreativeLabEngine.SAMPLE_SAFE_JSON) },
                                label = { Text("✳ 合规商拍样本", fontSize = 11.5.sp) }
                            )
                            AssistChip(
                                onClick = { onUpdateWorkflowJson(CreativeLabEngine.SAMPLE_RISKY_JSON) },
                                label = { Text("⚠️ 侵权/非整除缺陷样本", fontSize = 11.5.sp) }
                            )
                            AssistChip(
                                onClick = { jsonDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                label = { Text("📂 选择本地 .json", fontSize = 11.5.sp) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TagPill(text = audit.formatLabel)
                            TagPill(
                                text = audit.verdictLabel,
                                containerColor = if (audit.riskCount == 0) StudioEmerald.copy(alpha = 0.16f) else StudioWarn.copy(alpha = 0.18f),
                                contentColor = if (audit.riskCount == 0) StudioEmerald else StudioWarn
                            )
                        }

                        audit.findings.forEach { f ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = f.badge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = if (f.isSafe) StudioEmerald else StudioWarn
                                )
                                Text(
                                    text = f.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.workflowJsonText,
                            onValueChange = onUpdateWorkflowJson,
                            label = { Text("粘贴或编辑 ComfyUI JSON") },
                            minLines = 5,
                            maxLines = 9,
                            textStyle = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    copyTextToast(context, "ComfyUI 排雷体检单", audit.markdownSummary)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("复制排雷报告", fontSize = 12.5.sp)
                            }
                            audit.detectedDims?.let { (dw, dh) ->
                                OutlinedButton(
                                    onClick = {
                                        onSetDims(dw, dh)
                                        toolTab = "ASPECT"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("同步 ${dw}×$dh 画幅", fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}
