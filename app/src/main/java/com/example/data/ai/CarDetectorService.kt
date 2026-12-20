package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.core.ImageProcessor
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.AlternativeIdentification
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.MultiVehicleAnalysis
import com.example.data.model.RarityTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val ROBOFLOW_TAG = "CarDetectorService"

data class RoboflowPrediction(
    val className: String,
    val confidence: Double,
    val x: Double? = null,
    val y: Double? = null,
    val width: Double? = null,
    val height: Double? = null
) {
    val confidencePercent: Int
        get() = (confidence * 100.0).roundToInt().coerceIn(0, 100)
}

sealed interface CarDetectionResult {
    data class Success(
        val detectedCarName: String,
        val confidence: Double,
        val confidencePercent: Int,
        val box: BoundingBoxNorm? = null,
        val alternatives: List<RoboflowPrediction> = emptyList(),
        val rawPredictionCount: Int = 1
    ) : CarDetectionResult

    data class Unidentified(
        val message: String = CarDetectorService.UNIDENTIFIED_MESSAGE,
        val topCandidateName: String? = null,
        val topConfidencePercent: Int? = null
    ) : CarDetectionResult

    data class Error(
        val message: String,
        val isMissingApiKey: Boolean = false
    ) : CarDetectionResult
}

internal data class ParsedRoboflowVehicleLabel(
    val manufacturer: String,
    val model: String,
    val trim: String,
    val yearRange: String
)

/**
 * Reusable client for the Roboflow Universe Car Make & Model Recognition API:
 * https://detect.roboflow.com/car-make-and-model-recognition/2
 *
 * Enforces off-main-thread execution, ~800px / 80% JPEG Base64 encoding (Base64.NO_WRAP),
 * and a conservative 0.62 confidence abstention threshold; low-confidence matches remain subject to spotter review.
 */
class CarDetectorService(
    private val defaultApiKey: String = DEFAULT_ROBOFLOW_API_KEY,
    private val httpClient: OkHttpClient = sharedHttpClient
) {

    fun isConfigured(apiKey: String = defaultApiKey): Boolean {
        val clean = apiKey.trim()
        return clean.isNotEmpty() && !clean.equals(API_KEY_PLACEHOLDER, ignoreCase = true)
    }

    suspend fun detectCar(
        bitmap: Bitmap,
        apiKey: String = defaultApiKey
    ): CarDetectionResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (!isConfigured(cleanKey)) {
            return@withContext CarDetectionResult.Error(
                message = "Roboflow API key is not configured. Add ROBOFLOW_API_KEY in AI Studio Secrets.",
                isMissingApiKey = true
            )
        }

        val base64Image = try {
            prepareBase64Jpeg(bitmap)
        } catch (e: Exception) {
            Log.e(ROBOFLOW_TAG, "Failed to encode captured bitmap", e)
            return@withContext CarDetectionResult.Error(
                message = "Could not encode captured photo: ${e.localizedMessage ?: "encoding error"}"
            )
        }

        if (base64Image.isBlank()) {
            return@withContext CarDetectionResult.Error("Captured image is empty.")
        }

        postBase64ToRoboflow(base64Image, cleanKey)
    }

    suspend fun detectCar(
        imageFile: File,
        apiKey: String = defaultApiKey
    ): CarDetectionResult = withContext(Dispatchers.IO) {
        if (!imageFile.exists() || !imageFile.canRead() || imageFile.length() <= 0L) {
            return@withContext CarDetectionResult.Error("Image file does not exist or cannot be read.")
        }
        val cleanKey = apiKey.trim()
        if (!isConfigured(cleanKey)) {
            return@withContext CarDetectionResult.Error(
                message = "Roboflow API key is not configured. Add ROBOFLOW_API_KEY in AI Studio Secrets.",
                isMissingApiKey = true
            )
        }

        val decoded = decodeSampledBitmap(imageFile, maxEdge = MAX_IMAGE_DIMENSION * 2)
            ?: return@withContext CarDetectionResult.Error("Unable to decode image file.")

        return@withContext try {
            val base64Image = prepareBase64Jpeg(decoded)
            if (base64Image.isBlank()) {
                CarDetectionResult.Error("Encoded image file is empty.")
            } else {
                postBase64ToRoboflow(base64Image, cleanKey)
            }
        } catch (e: Exception) {
            CarDetectionResult.Error("Failed to process image file: ${e.localizedMessage ?: "error"}")
        } finally {
            decoded.recycle()
        }
    }

    fun detectCarAsync(
        bitmap: Bitmap,
        apiKey: String = defaultApiKey,
        scope: CoroutineScope = defaultAsyncScope,
        onResult: (CarDetectionResult) -> Unit
    ) {
        scope.launch {
            val result = detectCar(bitmap, apiKey)
            withContext(Dispatchers.Main) {
                onResult(result)
            }
        }
    }

    fun detectCarAsync(
        imageFile: File,
        apiKey: String = defaultApiKey,
        scope: CoroutineScope = defaultAsyncScope,
        onResult: (CarDetectionResult) -> Unit
    ) {
        scope.launch {
            val result = detectCar(imageFile, apiKey)
            withContext(Dispatchers.Main) {
                onResult(result)
            }
        }
    }

    private fun postBase64ToRoboflow(base64Body: String, apiKey: String): CarDetectionResult {
        val url = buildEndpointUrl(apiKey)
        val bodyBytes = base64Body.toByteArray(Charsets.US_ASCII)
        val requestBody = bodyBytes.toRequestBody(FORM_URLENCODED_MEDIA_TYPE)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .header("Content-Type", CONTENT_TYPE_FORM_URLENCODED)
            .header("Accept", "application/json")
            .header("User-Agent", "CARING-Android/${BuildConfig.VERSION_NAME}")
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val hint = when (response.code) {
                        401, 403 -> "Roboflow rejected the API key (HTTP ${response.code}). Verify ROBOFLOW_API_KEY."
                        413 -> "Image payload too large for Roboflow API (HTTP 413)."
                        429 -> "Roboflow API rate limit reached (HTTP 429). Retry shortly."
                        else -> "Roboflow API error (HTTP ${response.code})."
                    }
                    return CarDetectionResult.Error(hint)
                }
                parseRoboflowResponse(rawBody)
            }
        } catch (e: Exception) {
            Log.w(ROBOFLOW_TAG, "Roboflow network request failed: ${e.message}")
            CarDetectionResult.Error(
                message = "Network error contacting Roboflow: ${e.localizedMessage ?: "connection failed"}"
            )
        }
    }

    companion object {
        const val ROBOFLOW_ENDPOINT_BASE = "https://detect.roboflow.com/car-make-and-model-recognition/2"
        const val CONTENT_TYPE_FORM_URLENCODED = "application/x-www-form-urlencoded"
        const val CONFIDENCE_THRESHOLD = 0.62
        const val MAX_IMAGE_DIMENSION = 800
        const val JPEG_QUALITY = 80
        const val UNIDENTIFIED_MESSAGE = "Couldn't identify car — try a clearer angle"
        private const val API_KEY_PLACEHOLDER = "YOUR_ROBOFLOW_API_KEY"

        /**
         * Dedicated API key field backed by BuildConfig.ROBOFLOW_API_KEY
         * (configured via ROBOFLOW_API_KEY in AI Studio Secrets / .env).
         */
        const val DEFAULT_ROBOFLOW_API_KEY: String = BuildConfig.ROBOFLOW_API_KEY

        private val FORM_URLENCODED_MEDIA_TYPE = CONTENT_TYPE_FORM_URLENCODED.toMediaType()
        private val defaultAsyncScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.IO) }

        private val sharedHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
        }

        fun buildEndpointUrl(apiKey: String): String =
            "$ROBOFLOW_ENDPOINT_BASE?api_key=${Uri.encode(apiKey.trim())}"

        internal fun prepareBase64Jpeg(
            bitmap: Bitmap,
            maxDimension: Int = MAX_IMAGE_DIMENSION,
            quality: Int = JPEG_QUALITY
        ): String {
            val scaled = ImageProcessor.scaleForGemini(bitmap, maxEdge = maxDimension)
            val jpegBytes = ByteArrayOutputStream().use { baos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), baos)
                baos.toByteArray()
            }
            if (scaled !== bitmap) {
                scaled.recycle()
            }
            // Strict Base64.NO_WRAP with NO "data:image/jpeg;base64," prefix
            return Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        }

        private fun decodeSampledBitmap(file: File, maxEdge: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxEdge * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            return BitmapFactory.decodeFile(file.absolutePath, opts)
        }

        internal fun parseRoboflowResponse(
            rawJson: String,
            threshold: Double = CONFIDENCE_THRESHOLD
        ): CarDetectionResult {
            val root = VehicleRecognitionEngine.parseJsonObjectSafely(rawJson)
                ?: return CarDetectionResult.Error("Roboflow returned an invalid JSON response.")

            val imageObj = root.optJSONObject("image")
            val imgWidth = imageObj?.optDouble("width", 0.0)?.takeIf { it > 1.0 }
            val imgHeight = imageObj?.optDouble("height", 0.0)?.takeIf { it > 1.0 }

            val predictions = extractPredictions(root).sortedByDescending { it.confidence }
            if (predictions.isEmpty()) {
                return CarDetectionResult.Unidentified(
                    message = UNIDENTIFIED_MESSAGE,
                    topCandidateName = null,
                    topConfidencePercent = null
                )
            }

            val topPrediction = predictions.first()
            if (topPrediction.confidence < threshold ||
                topPrediction.className.isBlank() ||
                VehicleRecognitionEngine.isGenericOrBlank(topPrediction.className)
            ) {
                return CarDetectionResult.Unidentified(
                    message = UNIDENTIFIED_MESSAGE,
                    topCandidateName = topPrediction.className.takeIf { it.isNotBlank() },
                    topConfidencePercent = topPrediction.confidencePercent
                )
            }

            val box = normalizeBox(topPrediction, imgWidth, imgHeight)
            return CarDetectionResult.Success(
                detectedCarName = topPrediction.className,
                confidence = topPrediction.confidence,
                confidencePercent = topPrediction.confidencePercent,
                box = box,
                alternatives = predictions.drop(1).take(3),
                rawPredictionCount = predictions.size
            )
        }

        private fun extractPredictions(root: JSONObject): List<RoboflowPrediction> {
            val results = mutableListOf<RoboflowPrediction>()
            val predArray: JSONArray? = root.optJSONArray("predictions")
            if (predArray != null) {
                for (i in 0 until predArray.length()) {
                    val obj = predArray.optJSONObject(i) ?: continue
                    val rawClass = obj.optString("class", obj.optString("label", "")).trim()
                    val conf = obj.optDouble("confidence", Double.NaN)
                    if (rawClass.isNotBlank() && !conf.isNaN()) {
                        results += RoboflowPrediction(
                            className = rawClass,
                            confidence = conf.coerceIn(0.0, 1.0),
                            x = obj.optDouble("x", Double.NaN).takeIf { !it.isNaN() },
                            y = obj.optDouble("y", Double.NaN).takeIf { !it.isNaN() },
                            width = obj.optDouble("width", Double.NaN).takeIf { !it.isNaN() },
                            height = obj.optDouble("height", Double.NaN).takeIf { !it.isNaN() }
                        )
                    }
                }
                return results
            }

            // Optional classification fallback if endpoint returns predictions map or top field
            val predObj = root.optJSONObject("predictions")
            if (predObj != null) {
                val keys = predObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val entry = predObj.optJSONObject(key)
                    val conf = entry?.optDouble("confidence", Double.NaN) ?: Double.NaN
                    if (key.isNotBlank() && !conf.isNaN()) {
                        results += RoboflowPrediction(
                            className = key.trim(),
                            confidence = conf.coerceIn(0.0, 1.0)
                        )
                    }
                }
            } else if (root.has("top") && root.has("confidence")) {
                val topName = root.optString("top", "").trim()
                val conf = root.optDouble("confidence", Double.NaN)
                if (topName.isNotBlank() && !conf.isNaN()) {
                    results += RoboflowPrediction(
                        className = topName,
                        confidence = conf.coerceIn(0.0, 1.0)
                    )
                }
            }
            return results
        }

        private fun normalizeBox(
            pred: RoboflowPrediction,
            imageWidth: Double?,
            imageHeight: Double?
        ): BoundingBoxNorm? {
            val cx = pred.x ?: return null
            val cy = pred.y ?: return null
            val bw = pred.width ?: return null
            val bh = pred.height ?: return null
            val w = imageWidth ?: return null
            val h = imageHeight ?: return null
            if (w <= 1.0 || h <= 1.0 || bw <= 0.0 || bh <= 0.0) return null

            val xmin = (((cx - bw / 2.0) / w) * 1000.0).roundToInt().coerceIn(0, 960)
            val ymin = (((cy - bh / 2.0) / h) * 1000.0).roundToInt().coerceIn(0, 960)
            val xmax = (((cx + bw / 2.0) / w) * 1000.0).roundToInt().coerceIn(xmin + 20, 1000)
            val ymax = (((cy + bh / 2.0) / h) * 1000.0).roundToInt().coerceIn(ymin + 20, 1000)
            return BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax)
        }

        internal fun parseDetectedMakeAndModel(rawClassName: String): ParsedRoboflowVehicleLabel {
            var cleaned = rawClassName.trim()
                .replace('_', ' ')
                .replace(Regex("\\s+"), " ")
                .trim()

            // Extract leading or trailing 4-digit model year (e.g. "2020 BMW M4" or "BMW M4 2020")
            var extractedYear = "Unknown"
            val yearRegex = Regex("(?:^|\\s)((?:19|20)\\d{2})(?:\\s|$)")
            val yearMatch = yearRegex.find(cleaned)
            if (yearMatch != null) {
                extractedYear = yearMatch.groupValues[1]
                cleaned = cleaned.replaceRange(yearMatch.range, " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
            }

            // Try known manufacturers (longest multi-word names first)
            val knownMakes = (AutomotiveCatalog.allManufacturers + listOf(
                "Mercedes-Benz", "Mercedes Benz", "Aston Martin", "Alfa Romeo",
                "Land Rover", "Range Rover", "Rolls-Royce", "Rolls Royce",
                "Harley-Davidson", "BMW Motorrad", "Volkswagen", "Lamborghini",
                "Chevrolet", "Mitsubishi", "Porsche", "Ferrari", "McLaren",
                "Bugatti", "Koenigsegg", "Pagani", "Maserati", "Bentley",
                "Nissan", "Toyota", "Honda", "Subaru", "Mazda", "Lexus",
                "Acura", "Infiniti", "Hyundai", "Genesis", "Kia", "Ford",
                "Dodge", "Cadillac", "Corvette", "Jeep", "Tesla", "Rivian",
                "Lucid", "Audi", "BMW", "Volvo", "Polestar", "Mini", "MINI",
                "Jaguar", "Lotus", "Fiat", "Peugeot", "Renault", "Suzuki",
                "Skoda", "Seat", "Cupra", "Opel", "Chrysler", "Buick", "GMC",
                "Lincoln", "Ram", "Pontiac"
            )).distinctBy { it.lowercase(Locale.US) }
                .sortedByDescending { it.length }

            var rawMake = ""
            var rawModel = cleaned
            for (candidateMake in knownMakes) {
                val pattern = Regex(
                    "^${Regex.escape(candidateMake)}(?:\\s+|-|$)(.*)$",
                    RegexOption.IGNORE_CASE
                )
                val match = pattern.find(cleaned)
                if (match != null) {
                    rawMake = candidateMake
                    rawModel = match.groupValues[1].trim().ifBlank { candidateMake }
                    break
                }
            }

            if (rawMake.isBlank()) {
                val parts = cleaned.split(' ').filter { it.isNotBlank() }
                if (parts.size >= 2) {
                    rawMake = parts.first()
                    rawModel = parts.drop(1).joinToString(" ")
                } else {
                    rawMake = cleaned
                    rawModel = cleaned
                }
            }

            val normMake = VehicleRecognitionEngine.normalizeManufacturer(rawMake)
            val (normModel, normTrim) = VehicleRecognitionEngine.normalizeModelAndTrim(
                manufacturer = normMake,
                rawModel = rawModel,
                rawTrim = "Standard"
            )
            return ParsedRoboflowVehicleLabel(
                manufacturer = normMake.ifBlank { "Automobile" },
                model = normModel.ifBlank { rawModel.ifBlank { cleaned } },
                trim = normTrim,
                yearRange = extractedYear
            )
        }

        internal fun toMultiVehicleAnalysis(
            success: CarDetectionResult.Success,
            photoCondition: String = "Roboflow Universe AI"
        ): MultiVehicleAnalysis {
            val primary = buildCandidate(
                index = 0,
                rawClassName = success.detectedCarName,
                confidencePercent = success.confidencePercent,
                box = success.box ?: BoundingBoxNorm(ymin = 110, xmin = 90, ymax = 890, xmax = 910),
                alternatives = success.alternatives
            )
            return MultiVehicleAnalysis(
                photoCondition = photoCondition,
                isVehiclePresent = true,
                vehicles = listOf(primary),
                subjectCategory = "Automobile",
                rejectionReason = ""
            )
        }

        private fun buildCandidate(
            index: Int,
            rawClassName: String,
            confidencePercent: Int,
            box: BoundingBoxNorm,
            alternatives: List<RoboflowPrediction>
        ): DetectedVehicleCandidate {
            val parsed = parseDetectedMakeAndModel(rawClassName)
            val catalogRarity = AutomotiveCatalog.entries
                .filter { it.manufacturer.equals(parsed.manufacturer, ignoreCase = true) }
                .sortedByDescending { it.model.length }
                .firstOrNull { entry ->
                    parsed.model.contains(entry.model, ignoreCase = true) ||
                        entry.model.equals(parsed.model, ignoreCase = true)
                }?.rarity ?: RarityTier.COMMON

            val mappedAlternatives = alternatives.mapNotNull { alt ->
                if (alt.className.isBlank()) return@mapNotNull null
                val altParsed = parseDetectedMakeAndModel(alt.className)
                AlternativeIdentification(
                    manufacturer = altParsed.manufacturer,
                    model = altParsed.model,
                    generation = "Unverified",
                    trim = altParsed.trim,
                    yearRange = altParsed.yearRange,
                    confidence = alt.confidencePercent,
                    reason = "Roboflow class '${alt.className}' (${alt.confidencePercent}%)"
                )
            }

            return DetectedVehicleCandidate(
                index = index,
                box = box,
                manufacturer = parsed.manufacturer,
                model = parsed.model,
                generation = "Unverified",
                faceliftStatus = "Not applicable",
                yearRange = parsed.yearRange,
                trim = parsed.trim,
                specialEdition = "Standard",
                bodyConfig = "Automobile",
                visibleModifications = "Stock",
                rarity = catalogRarity,
                paintColor = "",
                paintFinish = "Gloss",
                isRareOemPaint = false,
                manufacturerConfidence = confidencePercent,
                modelConfidence = confidencePercent,
                generationConfidence = (confidencePercent - 8).coerceIn(35, 99),
                variantConfidence = (confidencePercent - 10).coerceIn(35, 99),
                visualEvidence = listOf(
                    "Roboflow Universe Car Recognition: $rawClassName ($confidencePercent%)"
                ),
                disambiguationNote = "Detected by Roboflow Universe (car-make-and-model-recognition/2) at $confidencePercent% confidence.",
                estimatedSpecs = "",
                uncertaintyNotes = "",
                badgeMismatchWarning = "None",
                alternatives = mappedAlternatives
            )
        }
    }
}
