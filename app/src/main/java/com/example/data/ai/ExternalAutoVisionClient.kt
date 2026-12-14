package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.core.ImageProcessor
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.GameCatalog
import com.example.data.model.MultiVehicleAnalysis
import com.example.data.model.RarityTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val VISION_API_TAG = "ExternalAutoVision"

internal sealed interface ExternalVisionResult {
    data class Success(val analysis: MultiVehicleAnalysis) : ExternalVisionResult
    data class Unconfigured(val reason: String) : ExternalVisionResult
    data class Failure(val reason: String) : ExternalVisionResult
}

internal object ExternalAutoVisionClient {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun isConfigured(endpointUrl: String = BuildConfig.CAR_VISION_API_URL): Boolean {
        val clean = endpointUrl.trim()
        return clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)
    }

    suspend fun recognizeVehicle(
        bitmap: Bitmap,
        endpointUrl: String = BuildConfig.CAR_VISION_API_URL,
        apiKey: String = BuildConfig.CAR_VISION_API_KEY
    ): ExternalVisionResult = withContext(Dispatchers.IO) {
        val url = endpointUrl.trim()
        if (!isConfigured(url)) {
            return@withContext ExternalVisionResult.Unconfigured(
                "CAR_VISION_API_URL not set in AI Studio Secrets"
            )
        }

        val scaled = ImageProcessor.scaleForGemini(bitmap, maxEdge = 1280)
        val jpegBytes = ByteArrayOutputStream().use { baos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
            baos.toByteArray()
        }
        if (scaled !== bitmap) scaled.recycle()

        val encoded = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("image_base64", encoded)
            put("image", encoded)
            put("detect_submodels", true)
            put("include_color", true)
        }.toString()

        val reqBuilder = Request.Builder()
            .url(url)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")
            .header("User-Agent", "CARING-Android/${BuildConfig.VERSION_NAME}")

        val cleanKey = apiKey.trim()
        if (cleanKey.isNotEmpty()) {
            reqBuilder.header("Authorization", "Bearer $cleanKey")
            reqBuilder.header("X-Api-Key", cleanKey)
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext ExternalVisionResult.Failure(
                        "External Auto Vision API HTTP ${response.code}"
                    )
                }
                val parsed = parseExternalVisionResponse(rawBody)
                if (parsed == null || parsed.vehicles.isEmpty()) {
                    return@withContext ExternalVisionResult.Failure(
                        parsed?.rejectionReason?.ifBlank { null }
                            ?: "External Auto Vision API returned no vehicle detections."
                    )
                }
                ExternalVisionResult.Success(parsed)
            }
        } catch (e: Exception) {
            Log.w(VISION_API_TAG, "External vision API call failed: ${e.message}")
            ExternalVisionResult.Failure(e.localizedMessage ?: "External Auto Vision request failed")
        }
    }

    /**
     * Parses common automotive recognition REST schemas (e.g. `vehicles`, `detections`, `cars`,
     * `results`, or top-level `make`/`manufacturer` + `model` + `generation`/`years`/`trim`/`confidence`).
     */
    internal fun parseExternalVisionResponse(rawJson: String): MultiVehicleAnalysis? {
        val root = VehicleRecognitionEngine.parseJsonObjectSafely(rawJson) ?: return null
        val listArray: JSONArray? = root.optJSONArray("vehicles")
            ?: root.optJSONArray("detections")
            ?: root.optJSONArray("cars")
            ?: root.optJSONArray("results")

        val items = mutableListOf<JSONObject>()
        if (listArray != null) {
            for (i in 0 until listArray.length()) {
                listArray.optJSONObject(i)?.let { items += it }
            }
        } else if (root.has("make") || root.has("manufacturer") || root.has("model")) {
            items += root
        }

        val candidates = items.mapIndexedNotNull { idx, obj ->
            val rawMake = obj.optString("manufacturer", obj.optString("make", obj.optString("brand", ""))).trim()
            val normMake = VehicleRecognitionEngine.normalizeManufacturer(rawMake)
            val rawModel = obj.optString("model", obj.optString("modelName", "")).trim()
            val rawTrim = obj.optString("trim", obj.optString("submodel", obj.optString("variant", "Standard"))).trim()
                .ifBlank { "Standard" }
            val (normModel, normTrim) = VehicleRecognitionEngine.normalizeModelAndTrim(normMake, rawModel, rawTrim)
            if (VehicleRecognitionEngine.isGenericOrBlank(normMake) ||
                VehicleRecognitionEngine.isGenericOrBlank(normModel)
            ) {
                return@mapIndexedNotNull null
            }

            val confRaw = when {
                obj.has("confidence") -> obj.optDouble("confidence", 0.85)
                obj.has("prob") -> obj.optDouble("prob", 0.85)
                obj.has("score") -> obj.optDouble("score", 0.85)
                else -> 0.85
            }
            val confPct = if (confRaw <= 1.0) (confRaw * 100.0).roundToInt() else confRaw.roundToInt()
            val safeConf = confPct.coerceIn(35, 99)

            val box = parseBox(obj)
            val paintColor = obj.optString("paintColor", obj.optString("color", "")).trim()
            val paintFinish = obj.optString("paintFinish", obj.optString("finish", "Metallic")).trim()
            val rarityLabel = obj.optString("rarity", "")
            val baseRarity = if (rarityLabel.isNotBlank()) RarityTier.fromLabel(rarityLabel) else RarityTier.COMMON

            DetectedVehicleCandidate(
                index = idx,
                box = box,
                manufacturer = normMake,
                model = normModel,
                generation = obj.optString("generation", obj.optString("chassis", "Unverified")).trim()
                    .ifBlank { "Unverified" },
                faceliftStatus = obj.optString("faceliftStatus", "Unknown").trim().ifBlank { "Unknown" },
                yearRange = obj.optString("yearRange", obj.optString("years", "Unknown")).trim()
                    .ifBlank { "Unknown" },
                trim = normTrim,
                specialEdition = obj.optString("specialEdition", "Standard").trim().ifBlank { "Standard" },
                bodyConfig = obj.optString("bodyConfig", obj.optString("bodyType", "Automobile")).trim()
                    .ifBlank { "Automobile" },
                visibleModifications = obj.optString("visibleModifications", "Stock").trim().ifBlank { "Stock" },
                rarity = baseRarity,
                paintColor = paintColor,
                paintFinish = paintFinish,
                isRareOemPaint = GameCatalog.isRareOemPaintSpec(paintColor, paintFinish),
                manufacturerConfidence = safeConf,
                modelConfidence = safeConf,
                generationConfidence = (safeConf - 6).coerceIn(35, 99),
                variantConfidence = (safeConf - 8).coerceIn(35, 99),
                visualEvidence = listOf("Identified via Dedicated Auto Vision API"),
                disambiguationNote = obj.optString("notes", "Matched by external automotive vision classifier.").trim(),
                estimatedSpecs = obj.optString("specs", "").trim(),
                uncertaintyNotes = "",
                badgeMismatchWarning = "None",
                alternatives = emptyList()
            )
        }

        val condition = root.optString("photoCondition", "External Auto Vision REST API").trim()
        val rejection = root.optString("rejectionReason", root.optString("error", "")).trim()
        return MultiVehicleAnalysis(
            photoCondition = condition,
            isVehiclePresent = candidates.isNotEmpty(),
            vehicles = candidates,
            subjectCategory = "Automobile",
            rejectionReason = if (candidates.isEmpty()) rejection.ifBlank { "No vehicle matched by external vision API." } else ""
        )
    }

    private fun parseBox(obj: JSONObject): BoundingBoxNorm {
        val boxObj = obj.optJSONObject("box") ?: obj.optJSONObject("bbox")
        if (boxObj != null) {
            val ymin = scaleCoord(boxObj.optDouble("ymin", boxObj.optDouble("top", 120.0)), 120)
            val xmin = scaleCoord(boxObj.optDouble("xmin", boxObj.optDouble("left", 100.0)), 100)
            val ymax = scaleCoord(boxObj.optDouble("ymax", boxObj.optDouble("bottom", 880.0)), 880)
                .coerceAtLeast(ymin + 25)
            val xmax = scaleCoord(boxObj.optDouble("xmax", boxObj.optDouble("right", 900.0)), 900)
                .coerceAtLeast(xmin + 25)
            return BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax)
        }
        return BoundingBoxNorm(ymin = 120, xmin = 100, ymax = 880, xmax = 900)
    }

    private fun scaleCoord(raw: Double, fallback: Int): Int {
        if (raw.isNaN()) return fallback
        return if (raw in 0.0..1.0) (raw * 1000.0).roundToInt().coerceIn(0, 1000)
        else raw.roundToInt().coerceIn(0, 1000)
    }
}
