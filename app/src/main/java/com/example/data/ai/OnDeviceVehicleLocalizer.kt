package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.BoundingBoxNorm
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.objects.DetectedObject
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MLKIT_TAG = "MlKitVehicleLocalizer"
private const val MLKIT_TIMEOUT_MS = 4_500L

internal data class MlKitLocalizedBox(
    val box: BoundingBoxNorm,
    val roughLabel: String,
    val trackingId: Int? = null
)

internal object OnDeviceVehicleLocalizer {

    suspend fun detectVehicleBoxes(bitmap: Bitmap): List<MlKitLocalizedBox> = withContext(Dispatchers.Default) {
        if (com.example.BuildConfig.IS_LITE_EDITION) return@withContext emptyList()
        if (bitmap.width < 32 || bitmap.height < 32) return@withContext emptyList()
        val options = ObjectDetectorOptions.Builder()
            .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
            .enableMultipleObjects()
            .enableClassification()
            .build()
        val detector = ObjectDetection.getClient(options)
        try {
            val objects: List<DetectedObject> = withTimeoutOrNull(MLKIT_TIMEOUT_MS) {
                val input = InputImage.fromBitmap(bitmap, 0)
                suspendCancellableCoroutine { cont ->
                    detector.process(input)
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result ?: emptyList())
                        }
                        .addOnFailureListener { err ->
                            Log.w(MLKIT_TAG, "ML Kit object detection failed: ${err.message}")
                            if (cont.isActive) cont.resume(emptyList())
                        }
                }
            } ?: emptyList()

            val mapped = objects.mapNotNull { obj ->
                val rect = obj.boundingBox
                val labelHint = obj.labels
                    .sortedByDescending { it.confidence }
                    .firstOrNull()?.text
                    ?.takeIf { it.isNotBlank() }
                    ?: "MLKit Subject"
                normalizeRectToBox(
                    left = rect.left,
                    top = rect.top,
                    right = rect.right,
                    bottom = rect.bottom,
                    imageWidth = bitmap.width,
                    imageHeight = bitmap.height,
                    roughLabel = labelHint,
                    trackingId = obj.trackingId
                )
            }
            rankLocalizedBoxes(mapped)
        } catch (e: Exception) {
            Log.w(MLKIT_TAG, "ML Kit localizer error: ${e.message}")
            emptyList()
        } finally {
            runCatching { detector.close() }
        }
    }

    internal fun normalizeRectToBox(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        imageWidth: Int,
        imageHeight: Int,
        roughLabel: String = "MLKit Subject",
        trackingId: Int? = null
    ): MlKitLocalizedBox? {
        if (imageWidth <= 0 || imageHeight <= 0) return null
        val xmin = ((left.toFloat() / imageWidth.toFloat()) * 1000f).roundToInt().coerceIn(0, 985)
        val ymin = ((top.toFloat() / imageHeight.toFloat()) * 1000f).roundToInt().coerceIn(0, 985)
        val xmax = ((right.toFloat() / imageWidth.toFloat()) * 1000f).roundToInt().coerceIn(xmin + 10, 1000)
        val ymax = ((bottom.toFloat() / imageHeight.toFloat()) * 1000f).roundToInt().coerceIn(ymin + 10, 1000)
        // Filter tiny specks smaller than 4% width or height
        if ((xmax - xmin) < 40 || (ymax - ymin) < 40) return null
        return MlKitLocalizedBox(
            box = BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax),
            roughLabel = roughLabel,
            trackingId = trackingId
        )
    }

    internal fun rankLocalizedBoxes(boxes: List<MlKitLocalizedBox>): List<MlKitLocalizedBox> {
        return boxes.sortedByDescending { sb ->
            val b = sb.box
            val area = ((b.xmax - b.xmin) * (b.ymax - b.ymin)) / 1_000_000.0
            val cx = (b.xmin + b.xmax) / 2000.0
            val cy = (b.ymin + b.ymax) / 2000.0
            val center = 1.0 - ((abs(cx - 0.5) + abs(cy - 0.55)) * 0.5).coerceIn(0.0, 0.5)
            (area * 70.0) + (center * 30.0)
        }
    }
}
