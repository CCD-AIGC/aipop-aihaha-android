package news.aipop.studio.domain

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class AspectAlignmentReport(
    val width: Int,
    val height: Int,
    val ratioDisplay: String,
    val megapixels: Double,
    val vramTierAdvice: String,
    val div8Ok: Boolean,
    val div16Ok: Boolean,
    val div32Ok: Boolean,
    val div64Ok: Boolean,
    val snap16: Pair<Int, Int>,
    val snap32: Pair<Int, Int>,
    val snap64: Pair<Int, Int>
)

data class VideoFrameReport(
    val targetSeconds: Double,
    val fps: Int,
    val recommendedFrames4n1: Int,
    val actualSeconds: Double,
    val nearbyValidFrames: List<Int>
)

data class SwatchColor(
    val hex: String,
    val argb: Int,
    val sharePercent: Int
)

data class WorkflowAuditFinding(
    val badge: String,
    val isSafe: Boolean,
    val message: String
)

data class WorkflowAuditReport(
    val formatLabel: String,
    val totalNodes: Int,
    val customNodes: List<String>,
    val riskCount: Int,
    val verdictLabel: String,
    val detectedDims: Pair<Int, Int>?,
    val findings: List<WorkflowAuditFinding>,
    val markdownSummary: String
)

object CreativeLabEngine {

    private val CORE_COMFY_NODES = setOf(
        "LoadImage", "LoadImageMask", "SaveImage", "PreviewImage", "CheckpointLoaderSimple",
        "UNETLoader", "DualCLIPLoader", "CLIPLoader", "VAELoader", "LoraLoader", "LoraLoaderModelOnly",
        "ControlNetLoader", "ControlNetApply", "ControlNetApplyAdvanced", "CLIPTextEncode",
        "ConditioningZeroOut", "ConditioningCombine", "EmptyLatentImage", "EmptySD3LatentImage",
        "EmptyHunyuanLatentVideo", "KSampler", "KSamplerAdvanced", "SamplerCustomAdvanced",
        "VAEDecode", "VAEEncode", "VAEDecodeTiled", "LatentUpscale", "ImageScale", "ImageScaleBy",
        "ImageInvert", "MaskToImage", "ImageToMask", "SolidMask", "Note", "Reroute", "PrimitiveNode"
    )

    private val WEIGHT_FILE_REGEX = Regex("[A-Za-z0-9_./-]+\\.(?:safetensors|ckpt|gguf|pth|pt|onnx|bin)$", RegexOption.IGNORE_CASE)

    val SAMPLE_SAFE_JSON = """
        {
          "1": { "class_type": "LoadImage", "inputs": { "image": "cosmetics_sku_whitebg.png" } },
          "2": { "class_type": "BiRefNet_Hugo", "inputs": { "model": "BiRefNet-general.safetensors" } },
          "3": { "class_type": "ICLightConditioning", "inputs": { "multiplier": 0.85 } },
          "4": { "class_type": "CheckpointLoaderSimple", "inputs": { "ckpt_name": "qwen_image_edit_fp8_apache2.safetensors" } },
          "5": { "class_type": "EmptyLatentImage", "inputs": { "width": 1088, "height": 1344, "batch_size": 1 } },
          "6": { "class_type": "WanImageToVideo", "inputs": { "ckpt_name": "wan2.1_i2v_14b_apache2.safetensors", "width": 1088, "height": 1344, "length": 81 } }
        }
    """.trimIndent()

    val SAMPLE_RISKY_JSON = """
        {
          "version": 0.4,
          "nodes": [
            { "id": 10, "type": "UNETLoader", "widgets_values": ["flux1-dev-fp8.safetensors", "fp8_e4m3fn"] },
            { "id": 11, "type": "LoraLoader", "widgets_values": ["luxury_perfume_cc_by_nc_v2.safetensors", 0.85, 0.85] },
            { "id": 12, "type": "EmptyLatentImage", "widgets_values": [1080, 1920, 1] },
            { "id": 13, "type": "WanVideoSampler", "widgets_values": [50, 24, 6.0] }
          ]
        }
    """.trimIndent()

    fun gcd(aInput: Int, bInput: Int): Int {
        var a = abs(aInput)
        var b = abs(bInput)
        while (b != 0) {
            val t = a % b
            a = b
            b = t
        }
        return if (a == 0) 1 else a
    }

    fun snapToMultiple(value: Int, mult: Int): Int {
        val snapped = ((value.toDouble() / mult).roundToInt() * mult)
        return snapped.coerceIn(mult, 16384)
    }

    fun evaluateAspectAlignment(widthInput: Int, heightInput: Int): AspectAlignmentReport {
        val w = widthInput.coerceIn(64, 16384)
        val h = heightInput.coerceIn(64, 16384)
        val d = gcd(w, h)
        val rw = w / d
        val rh = h / d
        val ratioDisplay = if (rw > 99 || rh > 99) {
            String.format("%.2f : 1", w.toDouble() / h.toDouble())
        } else {
            "$rw : $rh"
        }
        val mp = (w.toLong() * h.toLong()).toDouble() / 1_000_000.0
        val advice = when {
            mp <= 0.55 -> "轻量低显存区（≤0.55MP）：非常适合单卡跑 Wan 2.1 视频生成或高并发预览。"
            mp <= 1.35 -> "1MP 黄金甜点区：12GB 显卡可跑 GGUF 量化；24GB 显卡可流畅叠加 ControlNet + IC-Light。"
            mp <= 2.30 -> "2K 高清区：建议 24GB 显卡开启 Tiled VAE，避免注意力峰值爆显存。"
            else -> "超大幅面预警（>2.3MP）：直出易 OOM 且产生结构重影，建议先用 ~1MP 定构图再走超分。"
        }

        return AspectAlignmentReport(
            width = w,
            height = h,
            ratioDisplay = ratioDisplay,
            megapixels = mp,
            vramTierAdvice = advice,
            div8Ok = w % 8 == 0 && h % 8 == 0,
            div16Ok = w % 16 == 0 && h % 16 == 0,
            div32Ok = w % 32 == 0 && h % 32 == 0,
            div64Ok = w % 64 == 0 && h % 64 == 0,
            snap16 = snapToMultiple(w, 16) to snapToMultiple(h, 16),
            snap32 = snapToMultiple(w, 32) to snapToMultiple(h, 32),
            snap64 = snapToMultiple(w, 64) to snapToMultiple(h, 64)
        )
    }

    fun recommendAspectPreservingDiv32(origWidth: Int, origHeight: Int, targetMp: Double = 1.05): Pair<Int, Int> {
        val w = max(1, origWidth)
        val h = max(1, origHeight)
        val scale = sqrt((targetMp * 1_000_000.0) / (w.toDouble() * h.toDouble()))
        val recW = snapToMultiple((w * scale).roundToInt(), 32)
        val recH = snapToMultiple((h * scale).roundToInt(), 32)
        return recW to recH
    }

    fun calculate4nPlus1Frames(secondsInput: Double, fpsInput: Int): VideoFrameReport {
        val sec = secondsInput.coerceIn(0.5, 30.0)
        val fps = fpsInput.coerceIn(8, 60)
        val rawFrames = sec * fps
        val n = max(1, ((rawFrames - 1.0) / 4.0).roundToInt())
        val validFrames = 4 * n + 1
        val actualSec = validFrames.toDouble() / fps.toDouble()
        val nearby = listOf(max(1, n - 2), max(1, n - 1), n, n + 1, n + 2)
            .distinct()
            .map { 4 * it + 1 }
        return VideoFrameReport(
            targetSeconds = sec,
            fps = fps,
            recommendedFrames4n1 = validFrames,
            actualSeconds = actualSec,
            nearbyValidFrames = nearby
        )
    }

    /**
     * Quantizes sampled ARGB pixels into 5 distinct dominant palette swatches in memory.
     */
    fun extractDominantPalette(argbPixels: IntArray, count: Int = 5): List<SwatchColor> {
        if (argbPixels.isEmpty()) return emptyList()
        data class Bucket(var rSum: Long = 0, var gSum: Long = 0, var bSum: Long = 0, var hits: Int = 0)

        val buckets = HashMap<Int, Bucket>(256)
        var validTotal = 0
        for (px in argbPixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            val bkt = buckets.getOrPut(key) { Bucket() }
            bkt.rSum += r
            bkt.gSum += g
            bkt.bSum += b
            bkt.hits += 1
            validTotal += 1
        }
        if (validTotal == 0) return emptyList()

        val ranked = buckets.values.sortedByDescending { it.hits }
        val chosen = mutableListOf<SwatchColor>()

        for (cand in ranked) {
            val r = (cand.rSum / cand.hits).toInt()
            val g = (cand.gSum / cand.hits).toInt()
            val b = (cand.bSum / cand.hits).toInt()
            val tooClose = chosen.any { existing ->
                val er = (existing.argb ushr 16) and 0xFF
                val eg = (existing.argb ushr 8) and 0xFF
                val eb = existing.argb and 0xFF
                val distSq = (r - er) * (r - er) + (g - eg) * (g - eg) + (b - eb) * (b - eb)
                distSq < 2100
            }
            if (!tooClose || chosen.size + (ranked.size - ranked.indexOf(cand)) <= count) {
                val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                val hex = String.format("#%02X%02X%02X", r, g, b)
                val pct = max(1, ((cand.hits.toDouble() / validTotal) * 100.0).roundToInt())
                chosen.add(SwatchColor(hex = hex, argb = argb, sharePercent = pct))
                if (chosen.size >= count) break
            }
        }
        return chosen
    }

    fun auditComfyWorkflowJson(rawText: String): WorkflowAuditReport {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return WorkflowAuditReport(
                formatLabel = "等待输入",
                totalNodes = 0,
                customNodes = emptyList(),
                riskCount = 0,
                verdictLabel = "请粘贴或载入样本",
                detectedDims = null,
                findings = emptyList(),
                markdownSummary = ""
            )
        }

        val root = try {
            JSONObject(trimmed)
        } catch (e: Exception) {
            return WorkflowAuditReport(
                formatLabel = "JSON 语法错误",
                totalNodes = 0,
                customNodes = emptyList(),
                riskCount = 1,
                verdictLabel = "⚠️ JSON 无法解析",
                detectedDims = null,
                findings = listOf(WorkflowAuditFinding("[语法错误]", false, e.message ?: "Invalid JSON")),
                markdownSummary = "JSON 解析失败"
            )
        }

        val nodeTypes = mutableListOf<String>()
        val weights = linkedSetOf<String>()
        val dimsFound = mutableListOf<Triple<Int, Int, String>>()
        val framesFound = mutableListOf<Pair<Int, String>>()

        fun scanAny(v: Any?) {
            when (v) {
                is String -> {
                    val s = v.trim()
                    if (WEIGHT_FILE_REGEX.containsMatchIn(s)) {
                        weights.add(s.substringAfterLast('/'))
                    }
                }
                is JSONArray -> for (i in 0 until v.length()) scanAny(v.opt(i))
                is JSONObject -> {
                    val keys = v.keys()
                    while (keys.hasNext()) scanAny(v.opt(keys.next()))
                }
            }
        }

        val formatLabel: String
        val nodesArray = root.optJSONArray("nodes")
        if (nodesArray != null) {
            formatLabel = "画布格式 (nodes[])"
            for (i in 0 until nodesArray.length()) {
                val n = nodesArray.optJSONObject(i) ?: continue
                val t = n.optString("type", "UnknownNode")
                nodeTypes.add(t)
                val wv = n.optJSONArray("widgets_values")
                scanAny(wv)
                if (t.contains("Empty", ignoreCase = true) && t.contains("Latent", ignoreCase = true) && wv != null && wv.length() >= 2) {
                    val w = wv.optInt(0, -1)
                    val h = wv.optInt(1, -1)
                    if (w > 64 && h > 64) dimsFound.add(Triple(w, h, t))
                }
                if ((t.contains("Video", ignoreCase = true) || t.contains("Wan", ignoreCase = true)) && wv != null && wv.length() >= 1) {
                    val f = wv.optInt(0, -1)
                    if (f in 9..401) framesFound.add(f to t)
                }
            }
        } else {
            val apiNodes = mutableListOf<JSONObject>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val child = root.optJSONObject(keys.next())
                if (child != null && child.optString("class_type").isNotBlank()) {
                    apiNodes.add(child)
                }
            }
            if (apiNodes.isEmpty()) {
                return WorkflowAuditReport(
                    formatLabel = "未识别结构",
                    totalNodes = 0,
                    customNodes = emptyList(),
                    riskCount = 1,
                    verdictLabel = "未检出节点",
                    detectedDims = null,
                    findings = listOf(WorkflowAuditFinding("[格式提示]", false, "未找到 ComfyUI nodes[] 数组或 API class_type 字段。")),
                    markdownSummary = ""
                )
            }
            formatLabel = "API 格式 (class_type)"
            for (n in apiNodes) {
                val t = n.optString("class_type")
                nodeTypes.add(t)
                val inp = n.optJSONObject("inputs")
                scanAny(inp)
                if (inp != null) {
                    val w = inp.optInt("width", -1)
                    val h = inp.optInt("height", -1)
                    if (w > 64 && h > 64) dimsFound.add(Triple(w, h, t))
                    val f = listOf("length", "frame_count", "num_frames")
                        .map { inp.optInt(it, -1) }
                        .firstOrNull { it in 9..401 }
                    if (f != null) framesFound.add(f to t)
                }
            }
        }

        val customNodes = nodeTypes.filter { it !in CORE_COMFY_NODES }.distinct()
        val findings = mutableListOf<WorkflowAuditFinding>()
        var risks = 0

        if (customNodes.isEmpty()) {
            findings.add(WorkflowAuditFinding("[插件依赖 ✓]", true, "全部为 ComfyUI 官方核心节点，零第三方插件依赖。"))
        } else {
            findings.add(WorkflowAuditFinding("[第三方节点]", true, "生产环境需固定安装：${customNodes.joinToString("、")}"))
        }

        for (wName in weights) {
            val low = wName.lowercase()
            val nonComm = low.contains("flux1-dev") || low.contains("flux.1-dev") ||
                low.contains("cc_by_nc") || low.contains("cc-by-nc") || low.contains("noncommercial")
            if (nonComm) {
                risks += 1
                findings.add(
                    WorkflowAuditFinding(
                        "[版权红线 ⚠️]",
                        false,
                        "$wName → 含非商业/受限许可限制，对外商业 SaaS 托管出图需取得商业授权或替换为 Apache-2.0 权重。"
                    )
                )
            } else {
                findings.add(
                    WorkflowAuditFinding(
                        "[权重核验 ✓]",
                        true,
                        "$wName → 商用友好开源权重（建议留存上游模型卡许可快照）。"
                    )
                )
            }
        }

        for ((w, h, node) in dimsFound) {
            val ok16 = w % 16 == 0 && h % 16 == 0
            val ok64 = w % 64 == 0 && h % 64 == 0
            val ok32 = w % 32 == 0 && h % 32 == 0
            if (!ok16) {
                risks += 1
                val sw = snapToMultiple(w, 32)
                val sh = snapToMultiple(h, 32)
                findings.add(WorkflowAuditFinding("[步长风险 ⚠️]", false, "$node: ${w}×${h} 无法被 16 整除，建议改为 ${sw}×${sh}"))
            } else {
                val lvl = when {
                    ok64 -> "÷64 满贯整除"
                    ok32 -> "÷32 整除"
                    else -> "÷16 整除"
                }
                findings.add(WorkflowAuditFinding("[画幅对齐 ✓]", true, "$node: ${w}×${h} ($lvl)"))
            }
        }

        for ((f, node) in framesFound) {
            val ok4n1 = (f - 1) % 4 == 0
            if (!ok4n1) {
                risks += 1
                val nearest = max(5, ((f - 1.0) / 4.0).roundToInt() * 4 + 1)
                findings.add(WorkflowAuditFinding("[尾帧抖动 ⚠️]", false, "$node: ${f} 帧不满足 4n+1，建议改为 $nearest 帧"))
            } else {
                findings.add(WorkflowAuditFinding("[4n+1 帧数 ✓]", true, "$node: ${f} 帧符合 4n+1 时序压缩规范"))
            }
        }

        val verdict = if (risks == 0) "✅ 通过商用预检" else "⚠️ 发现 $risks 项隐患"
        val md = buildString {
            appendLine("# ComfyUI 工作流商用排雷报告 (AIPOP × AIHAHA Android)")
            appendLine("- 格式: $formatLabel · 共 ${nodeTypes.size} 个节点（第三方插件 ${customNodes.size} 类）")
            appendLine("- 结论: $verdict")
            findings.forEach { appendLine("- ${it.badge} ${it.message}") }
        }

        return WorkflowAuditReport(
            formatLabel = formatLabel,
            totalNodes = nodeTypes.size,
            customNodes = customNodes,
            riskCount = risks,
            verdictLabel = verdict,
            detectedDims = dimsFound.firstOrNull()?.let { it.first to it.second },
            findings = findings,
            markdownSummary = md
        )
    }
}
