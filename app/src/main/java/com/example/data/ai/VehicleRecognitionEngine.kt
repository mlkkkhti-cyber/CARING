package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.ImageProcessor
import com.example.data.model.AlternativeIdentification
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.GroundingSource
import com.example.data.model.MultiVehicleAnalysis
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VehicleRecognition"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class OnlineSpecResearchResult(
    val summary: String,
    val searchQueries: List<String>,
    val sources: List<GroundingSource>
)

class VehicleRecognitionEngine {

    private val alternativeSchema = Schema.obj(
        properties = mapOf(
            "manufacturer" to Schema.string("Alternative manufacturer"),
            "model" to Schema.string("Alternative model"),
            "generation" to Schema.string("Alternative generation code"),
            "trim" to Schema.string("Alternative trim"),
            "yearRange" to Schema.string("Estimated production years"),
            "confidence" to Schema.integer("Confidence percentage 0-100"),
            "reason" to Schema.string("Why this alternative could match")
        )
    )

    private val vehicleSchema = Schema.obj(
        properties = mapOf(
            "ymin" to Schema.integer("Bounding box top 0-1000"),
            "xmin" to Schema.integer("Bounding box left 0-1000"),
            "ymax" to Schema.integer("Bounding box bottom 0-1000"),
            "xmax" to Schema.integer("Bounding box right 0-1000"),
            "manufacturer" to Schema.string("Exact manufacturer e.g. Mercedes-Benz, Porsche, BMW"),
            "model" to Schema.string("Exact model name e.g. CLS 63 AMG, 911 GT3, M3"),
            "generation" to Schema.string("Chassis or generation code e.g. C218, 992.1, E46"),
            "faceliftStatus" to Schema.string("Pre-facelift, Facelift / LCI, or Not applicable"),
            "yearRange" to Schema.string("Estimated production year or narrow range e.g. 2012-2014"),
            "trim" to Schema.string("Trim, performance variant, or drivetrain"),
            "specialEdition" to Schema.string("Special or limited edition if applicable, else Standard"),
            "bodyConfig" to Schema.string("Factory body configuration e.g. Coupe, 4-Door Coupe, Roadster"),
            "visibleModifications" to Schema.string("Aftermarket wheels, exhaust, aero, wrap, or Stock"),
            "rarity" to Schema.enumeration(
                values = listOf("Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare"),
                description = "Collector rarity classification"
            ),
            "manufacturerConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "modelConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "generationConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "variantConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "visualEvidence" to Schema.array(
                items = Schema.string(),
                description = "Concrete visual evidence observed (headlights, taillights, grille, bumpers, wheels, exhausts, badges, spoilers, mirrors)"
            ),
            "uncertaintyNotes" to Schema.string("Honest explanation of any visual uncertainty, angle, or obstruction"),
            "badgeMismatchWarning" to Schema.string("Warning if badges appear contradicted by body/exhaust/brake hardware, else None"),
            "alternatives" to Schema.array(
                items = alternativeSchema,
                description = "Top 1-3 alternative candidates if confidence < 95%"
            )
        )
    )

    private val multiVehicleResponseSchema = Schema.obj(
        properties = mapOf(
            "photoCondition" to Schema.string("Angle, lighting, weather, and clarity assessment"),
            "isVehiclePresent" to Schema.boolean("True if at least one real automobile is visible"),
            "vehicles" to Schema.array(
                items = vehicleSchema,
                description = "All distinct vehicles detected in the frame"
            )
        )
    )

    private val systemPrompt = """
        You are CARING's master automotive recognition specialist.
        Analyze the photograph with forensic visual precision:
        1. Detect EVERY visible automobile in the image independently. Never merge details from one car onto another.
        2. Inspect headlights, taillights, front grilles, bumper intakes, fender flares, body lines, wheels, brake calipers, exhaust tip geometry, badges, spoilers/wings, wing mirrors, and visible interior cues.
        3. Distinguish closely related trims and generations (e.g., Mercedes-Benz CLS 350 vs CLS 63 AMG C218; BMW M3 vs standard 3 Series; Audi RS5 vs A5; Porsche 911 Carrera vs GT3; Lamborghini Huracán vs Aventador).
        4. NEVER identify a vehicle solely from a badge if wider fenders, brake size, exhaust layout, or aero hardware contradict it—report any mismatch in badgeMismatchWarning.
        5. Under difficult conditions (night, rain, motion blur, distant, occluded), lower confidence scores honestly and provide alternative candidates rather than inventing unseen details.
        6. Return bounding coordinates normalized 0..1000 for each detected vehicle.
    """.trimIndent()

    private fun buildVisionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = multiVehicleResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVisionConfig(ThinkingLevel.LOW),
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val fallbackVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildVisionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzePhotograph(
        bitmap: Bitmap,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val scaled = ImageProcessor.scaleForGemini(bitmap, maxEdge = 1280)

        val prompt = content {
            image(scaled)
            text(
                "Perform multi-vehicle detection, generation/facelift analysis, trim verification, " +
                    "visual cue extraction, and calibrated confidence scoring for every visible car."
            )
        }

        val jsonText = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            var stageAdvanced = false
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    if (!stageAdvanced) {
                        stageAdvanced = true
                        onStageChanged(RecognitionStage.IDENTIFICATION)
                    }
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI detection returned an empty response.")
        }

        val parsed = parseMultiVehicleJson(jsonText)
        if (!parsed.isVehiclePresent || parsed.vehicles.isEmpty()) {
            return parsed
        }

        // Stage 3: Internet-connected automotive intelligence via Google Search Grounding
        onStageChanged(RecognitionStage.WEB_RESEARCH)
        val lead = parsed.vehicles.first()
        val crop = ImageProcessor.cropNormalizedBox(
            scaled,
            lead.box.ymin,
            lead.box.xmin,
            lead.box.ymax,
            lead.box.xmax
        )
        val groundedLead = enrichWithOnlineResearch(lead, crop)
        val enrichedList = listOf(groundedLead) + parsed.vehicles.drop(1)

        onStageChanged(RecognitionStage.COMPLETE)
        return parsed.copy(vehicles = enrichedList)
    }

    suspend fun enrichWithOnlineResearch(
        candidate: DetectedVehicleCandidate,
        vehicleCrop: Bitmap? = null
    ): DetectedVehicleCandidate {
        return try {
            val queryPrompt = content {
                if (vehicleCrop != null) {
                    image(ImageProcessor.scaleForGemini(vehicleCrop, maxEdge = 768))
                }
                text(
                    "Search official automotive specifications and reference distinctions for: " +
                        "${candidate.manufacturer} ${candidate.model} (${candidate.generation}, " +
                        "${candidate.yearRange}, trim: ${candidate.trim}). " +
                        "Verify facelift vs pre-facelift cues, key trim identifiers, factory output, " +
                        "and whether any special edition criteria match. Provide a concise 2-3 sentence verification."
                )
            }

            val response = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
                model.generateContent(queryPrompt)
            }
            val summary = response.text?.trim().orEmpty()
            val grounding = response.candidates.firstOrNull()?.groundingMetadata
            val queries = grounding?.webSearchQueries.orEmpty()
            val sources = grounding?.groundingChunks.orEmpty().mapNotNull { chunk ->
                val web = chunk.web
                val url = web?.uri.orEmpty()
                val title = web?.title.orEmpty().ifBlank { url }
                if (url.isNotBlank()) GroundingSource(title = title, url = url) else null
            }.distinctBy { it.url }.take(5)

            candidate.copy(
                webVerificationSummary = summary,
                webSearchQueries = queries,
                webSources = sources
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Online grounding verification skipped/unavailable: ${e.message}")
            candidate.copy(
                webVerificationSummary = "Offline or search unavailable — visual identification retained.",
                webSearchQueries = emptyList(),
                webSources = emptyList()
            )
        }
    }

    suspend fun researchVehicleOnline(query: String): OnlineSpecResearchResult {
        val response = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            model.generateContent(
                "Using automotive reference databases and manufacturer sources, provide detailed " +
                    "spotter intelligence for '$query': generations/chassis codes, production years, " +
                    "engine & performance specs, key visual differences across trims/facelifts, and rarity."
            )
        }
        val text = response.text?.trim().orEmpty()
        if (text.isBlank()) throw IllegalStateException("No online research returned.")
        val grounding = response.candidates.firstOrNull()?.groundingMetadata
        val queries = grounding?.webSearchQueries.orEmpty()
        val sources = grounding?.groundingChunks.orEmpty().mapNotNull { chunk ->
            val web = chunk.web
            val url = web?.uri.orEmpty()
            val title = web?.title.orEmpty().ifBlank { url }
            if (url.isNotBlank()) GroundingSource(title = title, url = url) else null
        }.distinctBy { it.url }.take(6)

        return OnlineSpecResearchResult(
            summary = text,
            searchQueries = queries,
            sources = sources
        )
    }

    internal fun parseMultiVehicleJson(rawJson: String): MultiVehicleAnalysis {
        val root = JSONObject(rawJson.trim())
        val condition = root.optString("photoCondition", "Standard daylight capture")
        val present = root.optBoolean("isVehiclePresent", false)
        val arr = root.optJSONArray("vehicles")
        val list = mutableListOf<DetectedVehicleCandidate>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val evidenceArr = obj.optJSONArray("visualEvidence")
                val evidence = if (evidenceArr != null) {
                    (0 until evidenceArr.length()).map { evidenceArr.optString(it) }.filter { it.isNotBlank() }
                } else emptyList()

                val altArr = obj.optJSONArray("alternatives")
                val alts = if (altArr != null) {
                    (0 until altArr.length()).map { idx ->
                        val a = altArr.getJSONObject(idx)
                        AlternativeIdentification(
                            manufacturer = a.optString("manufacturer", ""),
                            model = a.optString("model", ""),
                            generation = a.optString("generation", ""),
                            trim = a.optString("trim", ""),
                            yearRange = a.optString("yearRange", ""),
                            confidence = a.optInt("confidence", 0).coerceIn(0, 100),
                            reason = a.optString("reason", "")
                        )
                    }
                } else emptyList()

                list.add(
                    DetectedVehicleCandidate(
                        index = i,
                        box = BoundingBoxNorm(
                            ymin = obj.optInt("ymin", 150).coerceIn(0, 990),
                            xmin = obj.optInt("xmin", 100).coerceIn(0, 990),
                            ymax = obj.optInt("ymax", 850).coerceIn(10, 1000),
                            xmax = obj.optInt("xmax", 900).coerceIn(10, 1000)
                        ),
                        manufacturer = obj.optString("manufacturer", "Unknown"),
                        model = obj.optString("model", "Unknown Model"),
                        generation = obj.optString("generation", "Unverified"),
                        faceliftStatus = obj.optString("faceliftStatus", "Unknown"),
                        yearRange = obj.optString("yearRange", "Unknown"),
                        trim = obj.optString("trim", "Standard"),
                        specialEdition = obj.optString("specialEdition", "Standard"),
                        bodyConfig = obj.optString("bodyConfig", "Coupe/Sedan"),
                        visibleModifications = obj.optString("visibleModifications", "Stock"),
                        rarity = RarityTier.fromLabel(obj.optString("rarity", "Common")),
                        manufacturerConfidence = obj.optInt("manufacturerConfidence", 70).coerceIn(0, 100),
                        modelConfidence = obj.optInt("modelConfidence", 65).coerceIn(0, 100),
                        generationConfidence = obj.optInt("generationConfidence", 60).coerceIn(0, 100),
                        variantConfidence = obj.optInt("variantConfidence", 55).coerceIn(0, 100),
                        visualEvidence = evidence,
                        uncertaintyNotes = obj.optString("uncertaintyNotes", ""),
                        badgeMismatchWarning = obj.optString("badgeMismatchWarning", "None"),
                        alternatives = alts
                    )
                )
            }
        }
        return MultiVehicleAnalysis(
            photoCondition = condition,
            isVehiclePresent = present && list.isNotEmpty(),
            vehicles = list
        )
    }
}
