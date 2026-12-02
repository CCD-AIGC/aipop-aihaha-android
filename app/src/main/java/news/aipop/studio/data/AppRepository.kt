package news.aipop.studio.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import news.aipop.studio.domain.CreativeLabEngine
import news.aipop.studio.domain.SwatchColor
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import kotlin.math.max

data class ImageProbeAnalysis(
    val sourceLabel: String,
    val originalWidth: Int,
    val originalHeight: Int,
    val recommendedDiv32: Pair<Int, Int>,
    val swatches: List<SwatchColor>,
    val previewBitmap: Bitmap?
)

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("aipop_studio_prefs", Context.MODE_PRIVATE)
    private val cacheDir = File(context.filesDir, "intel_cache").apply { mkdirs() }

    companion object {
        private const val SIGNALS_URL = "https://aipop.news/global-signals.json"
        private const val MODELS_URL = "https://aipop.news/models-cost.json"
        private const val HOTLIST_URL = "https://ccd-aigc.github.io/daily-hotlist/api/v1/latest.json"
    }

    fun loadDarkThemePref(): Boolean = prefs.getBoolean("dark_mode", true)

    fun saveDarkThemePref(dark: Boolean) {
        prefs.edit().putBoolean("dark_mode", dark).apply()
    }

    fun loadShortlist(): List<SavedOpportunity> =
        JsonParsers.deserializeShortlist(prefs.getString("shortlist_v1", null))

    fun saveShortlist(items: List<SavedOpportunity>) {
        prefs.edit().putString("shortlist_v1", JsonParsers.serializeShortlist(items)).apply()
    }

    suspend fun loadInitialSignals(): GlobalSignalsBundle = withContext(Dispatchers.IO) {
        val cached = File(cacheDir, "global-signals.json")
        val raw = if (cached.exists() && cached.length() > 100) {
            cached.readText()
        } else {
            readAssetText("seed_signals.json")
        }
        runCatching { JsonParsers.parseGlobalSignals(raw) }.getOrDefault(GlobalSignalsBundle())
    }

    suspend fun loadInitialModels(): ModelsCostBundle = withContext(Dispatchers.IO) {
        val cached = File(cacheDir, "models-cost.json")
        val raw = if (cached.exists() && cached.length() > 100) {
            cached.readText()
        } else {
            readAssetText("seed_models.json")
        }
        runCatching { JsonParsers.parseModelsCost(raw) }.getOrDefault(ModelsCostBundle())
    }

    suspend fun loadCachedHotlist(): List<HotlistArticle> = withContext(Dispatchers.IO) {
        val cached = File(cacheDir, "hotlist-latest.json")
        if (!cached.exists()) return@withContext emptyList()
        runCatching { JsonParsers.parseHotlistFeed(cached.readText()) }.getOrDefault(emptyList())
    }

    suspend fun refreshLiveAll(): Triple<GlobalSignalsBundle?, ModelsCostBundle?, List<HotlistArticle>?> =
        withContext(Dispatchers.IO) {
            val freshSignals = runCatching {
                val txt = httpGetText(SIGNALS_URL)
                val parsed = JsonParsers.parseGlobalSignals(txt)
                if (parsed.usGrossing.isNotEmpty()) {
                    File(cacheDir, "global-signals.json").writeText(txt)
                }
                parsed
            }.getOrNull()

            val freshModels = runCatching {
                val txt = httpGetText(MODELS_URL)
                val parsed = JsonParsers.parseModelsCost(txt)
                if (parsed.models.isNotEmpty()) {
                    File(cacheDir, "models-cost.json").writeText(txt)
                }
                parsed
            }.getOrNull()

            val freshHotlist = runCatching {
                val txt = httpGetText(HOTLIST_URL)
                val parsed = JsonParsers.parseHotlistFeed(txt)
                if (parsed.isNotEmpty()) {
                    File(cacheDir, "hotlist-latest.json").writeText(txt)
                }
                parsed
            }.getOrNull()

            Triple(freshSignals, freshModels, freshHotlist)
        }

    suspend fun analyzeGalleryUri(uri: Uri): ImageProbeAnalysis? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return@withContext null

            val previewSample = calculateInSampleSize(origW, origH, 640, 640)
            val previewBmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply {
                        inSampleSize = previewSample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
            } ?: return@withContext null

            buildProbeFromBitmap("手机相册参考图", origW, origH, previewBmp)
        }.getOrNull()
    }

    suspend fun analyzeStudioSample(): ImageProbeAnalysis? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open("studio_sample.jpg").use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            val sample = calculateInSampleSize(origW, origH, 640, 640)
            val bmp = context.assets.open("studio_sample.jpg").use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
            } ?: return@withContext null
            buildProbeFromBitmap("AIHAHA 金属漫反射实验图", origW, origH, bmp)
        }.getOrNull()
    }

    suspend fun readDocumentText(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
    }

    private fun buildProbeFromBitmap(label: String, origW: Int, origH: Int, previewBmp: Bitmap): ImageProbeAnalysis {
        val smallBmp = Bitmap.createScaledBitmap(previewBmp, 72, 72, true)
        val pixels = IntArray(72 * 72)
        smallBmp.getPixels(pixels, 0, 72, 0, 0, 72, 72)
        if (smallBmp !== previewBmp) smallBmp.recycle()

        val swatches = CreativeLabEngine.extractDominantPalette(pixels, 5)
        val rec = CreativeLabEngine.recommendAspectPreservingDiv32(origW, origH)
        return ImageProbeAnalysis(
            sourceLabel = label,
            originalWidth = origW,
            originalHeight = origH,
            recommendedDiv32 = rec,
            swatches = swatches,
            previewBitmap = previewBmp
        )
    }

    private fun calculateInSampleSize(w: Int, h: Int, reqW: Int, reqH: Int): Int {
        var sample = 1
        if (h > reqH || w > reqW) {
            val halfH = h / 2
            val halfW = w / 2
            while ((halfH / sample) >= reqH && (halfW / sample) >= reqW) {
                sample *= 2
            }
        }
        return max(1, sample)
    }

    private fun readAssetText(name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    private fun httpGetText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Encoding", "gzip")
            setRequestProperty("User-Agent", "AIPOP-AIHAHA-Android/1.0.0 (+https://aipop.news)")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val rawStream: InputStream = conn.inputStream
            val decoded = if ("gzip".equals(conn.contentEncoding, ignoreCase = true)) {
                GZIPInputStream(rawStream)
            } else {
                rawStream
            }
            return decoded.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
