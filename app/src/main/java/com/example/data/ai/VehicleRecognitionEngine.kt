package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.ImageProcessor
import com.example.core.PhotoQualityReport
import com.example.data.catalog.AutomotiveCatalog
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
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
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
import kotlin.math.abs

private const val TAG = "VehicleRecognition"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val REFINEMENT_TIMEOUT_MS = 14_000L
private const val STUDIO_IMAGE_TIMEOUT_MS = 60_000L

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

private val GENERIC_PLACEHOLDERS = setOf(
    "", "unknown", "unknown model", "none", "n/a", "na", "null", "car",
    "vehicle", "automobile", "sedan", "coupe", "suv", "truck", "unidentified",
    "not detected", "no car", "no vehicle", "imported", "gallery vehicle"
)

private val MANUFACTURER_ALIASES = mapOf(
    "mercedes" to "Mercedes-Benz",
    "mercedes benz" to "Mercedes-Benz",
    "mercedes-amg" to "Mercedes-Benz",
    "mercedes amg" to "Mercedes-Benz",
    "mb" to "Mercedes-Benz",
    "vw" to "Volkswagen",
    "chevy" to "Chevrolet",
    "rolls royce" to "Rolls-Royce",
    "aston" to "Aston Martin",
    "alfa" to "Alfa Romeo",
    "landrover" to "Land Rover",
    "range rover" to "Land Rover",
    "porsche ag" to "Porsche",
    "bayerische motoren werke" to "BMW",
    "lambo" to "Lamborghini"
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
            "model" to Schema.string("Exact model name e.g. CLS 63 AMG, 911 GT3, M4"),
            "generation" to Schema.string("Chassis or generation code e.g. C218, 992.1, G82"),
            "faceliftStatus" to Schema.string("Pre-facelift, Facelift / LCI, or Not applicable"),
            "yearRange" to Schema.string("Estimated production year or narrow range e.g. 2021-2024"),
            "trim" to Schema.string("Trim, performance variant, or drivetrain e.g. Competition xDrive"),
            "specialEdition" to Schema.string("Special or limited edition if applicable, else Standard"),
            "bodyConfig" to Schema.string("Factory body configuration e.g. Coupe, Sedan, 4-Door Coupe, SUV, Roadster"),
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
                description = "Concrete visual cues observed (headlights, taillights, grille, bumper, wheels, calipers, exhausts, badges, spoiler, mirrors)"
            ),
            "disambiguationNote" to Schema.string("Explicit visual reason it is this trim/generation instead of closely related sibling models"),
            "estimatedSpecs" to Schema.string("Concise factory engine, induction, HP, and drivetrain spec"),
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
            "visualInventory" to Schema.string("Brief literal description of primary objects visible in the image before classifying"),
            "subjectCategory" to Schema.enumeration(
                values = listOf("Automobile", "Motorcycle_Or_Bike", "Toy_Or_Diecast", "Non_Vehicle", "Unreadable_Blur"),
                description = "Strict subject gate: Automobile only if a real car, SUV, truck, van, coupe, or supercar is clearly recognizable"
            ),
            "photoCondition" to Schema.string("Angle, lighting, weather, and clarity assessment"),
            "isVehiclePresent" to Schema.boolean("True ONLY if subjectCategory is Automobile and at least one real automobile can be localized and identified"),
            "rejectionReason" to Schema.string("Empty string if isVehiclePresent is true; otherwise explain clearly why no car was detected"),
            "vehicles" to Schema.array(
                items = vehicleSchema,
                description = "All distinct automobiles detected in the frame; empty array when isVehiclePresent is false"
            )
        )
    )

    private val refinementSchema = Schema.obj(
        properties = mapOf(
            "confirmedAutomobile" to Schema.boolean("True if zoomed crop clearly depicts an automobile"),
            "manufacturer" to Schema.string("Verified manufacturer"),
            "model" to Schema.string("Verified exact model"),
            "generation" to Schema.string("Verified chassis/generation code"),
            "faceliftStatus" to Schema.string("Pre-facelift, Facelift / LCI, or Not applicable"),
            "yearRange" to Schema.string("Narrowed production year range"),
            "trim" to Schema.string("Verified trim/performance variant"),
            "specialEdition" to Schema.string("Special edition or Standard"),
            "bodyConfig" to Schema.string("Body configuration"),
            "visibleModifications" to Schema.string("Visible aftermarket mods or Stock"),
            "rarity" to Schema.enumeration(
                values = listOf("Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare"),
                description = "Calibrated collector rarity"
            ),
            "manufacturerConfidence" to Schema.integer("Refined confidence 0-100"),
            "modelConfidence" to Schema.integer("Refined confidence 0-100"),
            "generationConfidence" to Schema.integer("Refined confidence 0-100"),
            "variantConfidence" to Schema.integer("Refined confidence 0-100"),
            "visualEvidence" to Schema.array(items = Schema.string(), description = "Close-up badge, taillight, exhaust, diffuser, caliper, and wheel evidence"),
            "disambiguationNote" to Schema.string("How close-up cues confirm or correct the trim vs sibling models"),
            "estimatedSpecs" to Schema.string("Engine, power, and drivetrain spec"),
            "uncertaintyNotes" to Schema.string("Remaining ambiguity if any"),
            "badgeMismatchWarning" to Schema.string("Any badge vs hardware contradiction, else None"),
            "alternatives" to Schema.array(items = alternativeSchema, description = "Top alternatives if uncertain")
        )
    )

    private val systemPrompt = """
        You are CARING's master automotive recognition & forensic inspection specialist.
        Execute these steps strictly in order:
        1. SUBJECT GATE FIRST: Literally inspect what is in the image (visualInventory). Set subjectCategory = "Automobile" and isVehiclePresent = true ONLY if at least one automobile (car, coupe, sedan, hatchback, wagon, SUV, pickup truck, van, racecar, or supercar) is clearly visible and identifiable. If the image shows people, pets, food, scenery without cars, blank walls, interiors without identifiable vehicle exterior, motorcycles/bicycles only, small desk toys/die-cast models, or total blur, set isVehiclePresent = false, return vehicles = [], and write a clear rejectionReason.
        2. MULTI-VEHICLE ISOLATION: Detect every distinct automobile independently with accurate 0..1000 bounding boxes. Never blend details from nearby parked cars onto the target vehicle.
        3. FORENSIC HARDWARE ANALYSIS: Examine headlight/DRL projectors, taillight internal blades, grille geometry, bumper intakes, fender flares/vents, wheel design, brake rotor/caliper size, exhaust tip count & placement, diffuser fins, trunk/fender badges, spoilers/wings, and mirror stalks.
        4. DISTINGUISH LOOKALIKES: Separate performance trims from base cars (e.g., BMW M4 Competition vs 430i/M440i, BMW M3 vs 3 Series, Mercedes CLS 63 AMG vs CLS 350, Audi RS5 vs A5/S5, Porsche 911 GT3 vs Carrera, Lamborghini Huracán vs Aventador).
        5. NEVER TRUST FAKE BADGES BLINDLY: Cross-check badges against brake calipers, exhaust count, track width, and diffuser geometry. Flag mismatches in badgeMismatchWarning.
        6. CALIBRATED CONFIDENCE: Lower confidence scores honestly under night, glare, rain, distance, or occlusion, and surface plausible alternatives.
    """.trimIndent()

    private fun buildVisionConfig(level: ThinkingLevel, schema: Schema, maxTokens: Int = 8192) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVisionConfig(ThinkingLevel.LOW, multiVehicleResponseSchema),
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val fallbackVisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildVisionConfig(ThinkingLevel.MINIMAL, multiVehicleResponseSchema),
            systemInstruction = content { text(systemPrompt) }
        )
    }

    private val refinementModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVisionConfig(ThinkingLevel.LOW, refinementSchema, maxTokens = 4096),
            systemInstruction = content {
                text(
                    "You are performing a high-resolution crop-zoom forensic verification on ONE vehicle. " +
                        "Inspect close-up badges, exhaust geometry, diffuser, calipers, lights, and body creases " +
                        "to confirm or refine the exact generation, facelift/LCI status, trim, and confidence."
                )
            }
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

    private val studioImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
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
        qualityHint: PhotoQualityReport? = null,
        lowEndMode: Boolean = false,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.PREPROCESSING)
        if (ImageProcessor.isUnusableBlankFrame(bitmap)) {
            return MultiVehicleAnalysis(
                photoCondition = "Blank or low-detail frame",
                isVehiclePresent = false,
                vehicles = emptyList(),
                subjectCategory = "Unreadable_Blur",
                rejectionReason = "Image appears blank or has almost no visual detail. Capture a clear photo of a car."
            )
        }

        val quality = qualityHint ?: ImageProcessor.assessPhotoQuality(bitmap)
        onStageChanged(RecognitionStage.DETECTION)
        val scaledScene = ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 1024 else 1536)

        val qualityContext =
            "Image telemetry: lighting=${quality.lightingCondition}, sharpness=${quality.sharpnessLabel}, " +
                "resolution=${quality.resolutionLabel}, score=${quality.score}/100."

        val prompt = content {
            image(scaledScene)
            text(
                "$qualityContext\n" +
                    "Perform strict automobile presence gating first. If at least one real automobile is visible, " +
                    "localize every distinct car with accurate bounding boxes, identify exact manufacturer, model, " +
                    "generation, facelift status, trim, specs, disambiguation cues, and calibrated confidences."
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
        if (!hasConfirmedCar(parsed)) {
            return parsed.copy(isVehiclePresent = false, vehicles = emptyList())
        }

        onStageChanged(RecognitionStage.IDENTIFICATION)
        val hero = parsed.vehicles.first()
        // High-resolution crop directly from original full-res bitmap for Stage 2 & Stage 3
        val heroFullCrop = ImageProcessor.cropNormalizedBoxPadded(
            bitmap,
            hero.box.ymin,
            hero.box.xmin,
            hero.box.ymax,
            hero.box.xmax,
            padFraction = 0.08f
        )

        val boxAreaRatio = ((hero.box.xmax - hero.box.xmin) / 1000f) * ((hero.box.ymax - hero.box.ymin) / 1000f)
        val needsForensicZoom = boxAreaRatio < 0.62f || hero.modelConfidence < 92 || hero.variantConfidence < 88

        val refinedHero = if (needsForensicZoom) {
            refineCandidateWithCropZoom(hero, heroFullCrop, lowEndMode) ?: hero
        } else {
            hero
        }

        // Stage 4: Internet-connected automotive intelligence via Google Search Grounding
        onStageChanged(RecognitionStage.WEB_RESEARCH)
        val groundedHero = enrichWithOnlineResearch(refinedHero, heroFullCrop)
        val finalVehicles = listOf(groundedHero) + parsed.vehicles.drop(1)

        onStageChanged(RecognitionStage.COMPLETE)
        return parsed.copy(vehicles = finalVehicles)
    }

    suspend fun developStudioCarImage(
        sourceBitmap: Bitmap,
        manufacturer: String,
        model: String,
        generation: String,
        trim: String,
        yearRange: String
    ): Bitmap {
        val scaledInput = ImageProcessor.scaleForGemini(sourceBitmap, maxEdge = 1024)
        val vehicleSummary = listOf(
            manufacturer,
            model,
            generation.takeIf { it.isNotBlank() && !it.equals("Unverified", true) },
            trim.takeIf { it.isNotBlank() && !it.equals("Standard", true) },
            yearRange.takeIf { it.isNotBlank() && !it.equals("Unknown", true) }
        ).filterNotNull().joinToString(" ")

        val studioPrompt = """
            Transform this real car photograph of a $vehicleSummary into an ultra-clean, photorealistic
            collector-grade automotive studio hero portrait.
            Requirements:
            - Preserve the exact vehicle model, exact body proportions, paint color, wheels, calipers, trim details, and stance from the input photo.
            - Place the car cleanly centered on a dark matte charcoal automotive cyclorama studio floor with a subtle curved charcoal wall gradient behind it.
            - Use dramatic overhead softbox studio lighting that traces clean specular highlights along the bodywork and creates natural soft shadows and subtle reflection beneath the tires.
            - Remove all street clutter, trees, buildings, bystanders, adjacent parked cars, fences, sky, text, badges, borders, watermarks, or UI overlays.
            - Pure, crisp, museum-quality square studio photograph with zero text.
        """.trimIndent()

        return try {
            val response = withTimeout(STUDIO_IMAGE_TIMEOUT_MS) {
                studioImageModel.generateContent(
                    content {
                        image(scaledInput)
                        text(studioPrompt)
                    }
                )
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("AI studio did not return a generated image. Your coins were not deducted.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Studio image generation timed out after 60s. Your coins were not deducted.", e)
        } catch (e: QuotaExceededException) {
            throw IllegalStateException("AI quota limit reached. Please retry later — your coins were not deducted.", e)
        } catch (e: CancellationException) {
            throw e
        }
    }

    private suspend fun refineCandidateWithCropZoom(
        initial: DetectedVehicleCandidate,
        highResCrop: Bitmap,
        lowEndMode: Boolean = false
    ): DetectedVehicleCandidate? {
        return try {
            val zoomed = ImageProcessor.scaleForGemini(highResCrop, maxEdge = if (lowEndMode) 896 else 1280)
            val prompt = content {
                image(zoomed)
                text(
                    "Initial full-scene hypothesis: ${initial.manufacturer} ${initial.model} " +
                        "(Gen: ${initial.generation}, Trim: ${initial.trim}, Years: ${initial.yearRange}).\n" +
                        "Inspect this zoomed high-resolution crop closely: read any visible badges, check exhaust tips, " +
                        "rear diffuser, brake calipers, headlight/taillight signatures, mirror caps, and aero vents. " +
                        "Correct the trim/generation/year if the initial hypothesis missed performance hardware or facelift cues."
                )
            }
            val raw = withTimeout(REFINEMENT_TIMEOUT_MS) {
                val sb = StringBuilder()
                refinementModel.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (raw.isBlank()) return null
            val obj = JSONObject(raw.trim())
            if (!obj.optBoolean("confirmedAutomobile", true)) return null

            val normMake = normalizeManufacturer(obj.optString("manufacturer", initial.manufacturer))
            val normModel = obj.optString("model", initial.model).trim()
            if (isGenericOrBlank(normMake) || isGenericOrBlank(normModel)) return null

            val evidence = parseStringArray(obj, "visualEvidence").ifEmpty { initial.visualEvidence }
            val alts = parseAlternatives(obj).ifEmpty { initial.alternatives }
            val rawRarity = RarityTier.fromLabel(obj.optString("rarity", initial.rarity.label))
            val calibratedRarity = applyCatalogRarityFloor(normMake, normModel, rawRarity)

            val candidate = initial.copy(
                manufacturer = normMake,
                model = normModel,
                generation = obj.optString("generation", initial.generation).trim().ifBlank { initial.generation },
                faceliftStatus = obj.optString("faceliftStatus", initial.faceliftStatus).trim().ifBlank { initial.faceliftStatus },
                yearRange = obj.optString("yearRange", initial.yearRange).trim().ifBlank { initial.yearRange },
                trim = obj.optString("trim", initial.trim).trim().ifBlank { initial.trim },
                specialEdition = obj.optString("specialEdition", initial.specialEdition).trim().ifBlank { "Standard" },
                bodyConfig = obj.optString("bodyConfig", initial.bodyConfig).trim().ifBlank { initial.bodyConfig },
                visibleModifications = obj.optString("visibleModifications", initial.visibleModifications).trim().ifBlank { "Stock" },
                rarity = calibratedRarity,
                manufacturerConfidence = obj.optInt("manufacturerConfidence", initial.manufacturerConfidence).coerceIn(0, 100),
                modelConfidence = obj.optInt("modelConfidence", initial.modelConfidence).coerceIn(0, 100),
                generationConfidence = obj.optInt("generationConfidence", initial.generationConfidence).coerceIn(0, 100),
                variantConfidence = obj.optInt("variantConfidence", initial.variantConfidence).coerceIn(0, 100),
                visualEvidence = evidence,
                disambiguationNote = obj.optString("disambiguationNote", initial.disambiguationNote).trim(),
                estimatedSpecs = obj.optString("estimatedSpecs", initial.estimatedSpecs).trim(),
                uncertaintyNotes = obj.optString("uncertaintyNotes", initial.uncertaintyNotes).trim(),
                badgeMismatchWarning = obj.optString("badgeMismatchWarning", initial.badgeMismatchWarning).trim().ifBlank { "None" },
                alternatives = alts
            )
            calibrateCandidateConfidence(candidate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Crop-zoom refinement skipped, retaining Pass 1 result: ${e.message}")
            null
        }
    }

    suspend fun enrichWithOnlineResearch(
        candidate: DetectedVehicleCandidate,
        vehicleCrop: Bitmap? = null
    ): DetectedVehicleCandidate {
        return try {
            val queryPrompt = content {
                if (vehicleCrop != null) {
                    image(ImageProcessor.scaleForGemini(vehicleCrop, maxEdge = 896))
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
        val condition = root.optString("photoCondition", "Standard daylight capture").trim()
        val category = root.optString("subjectCategory", "Automobile").trim().ifBlank { "Automobile" }
        val presentFlag = root.optBoolean("isVehiclePresent", false)
        val rejection = root.optString("rejectionReason", "").trim()
        val arr = root.optJSONArray("vehicles")
        val rawList = mutableListOf<DetectedVehicleCandidate>()

        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val make = normalizeManufacturer(obj.optString("manufacturer", ""))
                val model = obj.optString("model", "").trim()
                if (isGenericOrBlank(make) || isGenericOrBlank(model)) continue

                val ymin = obj.optInt("ymin", 150).coerceIn(0, 990)
                val xmin = obj.optInt("xmin", 100).coerceIn(0, 990)
                val ymax = obj.optInt("ymax", 850).coerceIn(ymin + 10, 1000)
                val xmax = obj.optInt("xmax", 900).coerceIn(xmin + 10, 1000)
                if ((xmax - xmin) < 20 || (ymax - ymin) < 20) continue

                val makeConf = obj.optInt("manufacturerConfidence", 70).coerceIn(0, 100)
                val modelConf = obj.optInt("modelConfidence", 65).coerceIn(0, 100)
                if (makeConf < 35 || modelConf < 30) continue

                val rawRarity = RarityTier.fromLabel(obj.optString("rarity", "Common"))
                val calibratedRarity = applyCatalogRarityFloor(make, model, rawRarity)

                val candidate = DetectedVehicleCandidate(
                    index = rawList.size,
                    box = BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax),
                    manufacturer = make,
                    model = model,
                    generation = obj.optString("generation", "Unverified").trim().ifBlank { "Unverified" },
                    faceliftStatus = obj.optString("faceliftStatus", "Unknown").trim().ifBlank { "Unknown" },
                    yearRange = obj.optString("yearRange", "Unknown").trim().ifBlank { "Unknown" },
                    trim = obj.optString("trim", "Standard").trim().ifBlank { "Standard" },
                    specialEdition = obj.optString("specialEdition", "Standard").trim().ifBlank { "Standard" },
                    bodyConfig = obj.optString("bodyConfig", "Coupe/Sedan").trim().ifBlank { "Coupe/Sedan" },
                    visibleModifications = obj.optString("visibleModifications", "Stock").trim().ifBlank { "Stock" },
                    rarity = calibratedRarity,
                    manufacturerConfidence = makeConf,
                    modelConfidence = modelConf,
                    generationConfidence = obj.optInt("generationConfidence", 60).coerceIn(0, 100),
                    variantConfidence = obj.optInt("variantConfidence", 55).coerceIn(0, 100),
                    visualEvidence = parseStringArray(obj, "visualEvidence"),
                    uncertaintyNotes = obj.optString("uncertaintyNotes", "").trim(),
                    badgeMismatchWarning = obj.optString("badgeMismatchWarning", "None").trim().ifBlank { "None" },
                    alternatives = parseAlternatives(obj),
                    disambiguationNote = obj.optString("disambiguationNote", "").trim(),
                    estimatedSpecs = obj.optString("estimatedSpecs", "").trim()
                )
                rawList.add(candidate)
            }
        }

        return finalizeAnalysis(
            photoCondition = condition,
            subjectCategory = category,
            presentFlag = presentFlag,
            rejection = rejection,
            rawCandidates = rawList
        )
    }

    internal fun finalizeAnalysis(
        photoCondition: String,
        subjectCategory: String,
        presentFlag: Boolean,
        rejection: String,
        rawCandidates: List<DetectedVehicleCandidate>
    ): MultiVehicleAnalysis {
        val cleaned = rawCandidates.mapNotNull { raw ->
            val make = normalizeManufacturer(raw.manufacturer)
            val model = raw.model.trim()
            if (isGenericOrBlank(make) || isGenericOrBlank(model)) return@mapNotNull null
            if ((raw.box.xmax - raw.box.xmin) < 20 || (raw.box.ymax - raw.box.ymin) < 20) return@mapNotNull null
            if (raw.manufacturerConfidence < 35 || raw.modelConfidence < 30) return@mapNotNull null
            val calibratedRarity = applyCatalogRarityFloor(make, model, raw.rarity)
            calibrateCandidateConfidence(
                raw.copy(
                    manufacturer = make,
                    model = model,
                    rarity = calibratedRarity
                )
            )
        }

        // Rank by hero foreground salience (bounding box area + center bias + model confidence)
        val sortedList = cleaned.sortedByDescending { candidate ->
            val area = ((candidate.box.xmax - candidate.box.xmin) * (candidate.box.ymax - candidate.box.ymin)) / 1_000_000.0
            val centerX = (candidate.box.xmin + candidate.box.xmax) / 2000.0
            val centerY = (candidate.box.ymin + candidate.box.ymax) / 2000.0
            val centerScore = 1.0 - ((abs(centerX - 0.5) + abs(centerY - 0.55)) * 0.5).coerceIn(0.0, 0.5)
            (area * 60.0) + (centerScore * 20.0) + (candidate.modelConfidence * 0.20)
        }.mapIndexed { idx, c -> c.copy(index = idx) }

        val validCategory = subjectCategory.equals("Automobile", ignoreCase = true)
        val hasRealCar = presentFlag && validCategory && sortedList.isNotEmpty()
        val finalRejection = when {
            hasRealCar -> ""
            rejection.isNotBlank() -> rejection
            subjectCategory == "Motorcycle_Or_Bike" -> "Only a motorcycle or bicycle was detected. CARING tracks four-wheel automobiles."
            subjectCategory == "Toy_Or_Diecast" -> "Detected a toy/die-cast model rather than a full-size automobile."
            subjectCategory == "Unreadable_Blur" -> "Photo is too blurry or dark to reliably detect a vehicle."
            !presentFlag || !validCategory -> "No automobile detected in this photograph."
            else -> "Could not confidently identify any vehicle in the image. Try a clearer angle."
        }

        return MultiVehicleAnalysis(
            photoCondition = photoCondition,
            isVehiclePresent = hasRealCar,
            vehicles = if (hasRealCar) sortedList else emptyList(),
            subjectCategory = subjectCategory,
            rejectionReason = finalRejection
        )
    }

    private fun parseStringArray(obj: JSONObject, key: String): List<String> {
        val arr = obj.optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotBlank() }
    }

    private fun parseAlternatives(obj: JSONObject): List<AlternativeIdentification> {
        val altArr = obj.optJSONArray("alternatives") ?: return emptyList()
        return (0 until altArr.length()).mapNotNull { idx ->
            val a = altArr.optJSONObject(idx) ?: return@mapNotNull null
            AlternativeIdentification(
                manufacturer = normalizeManufacturer(a.optString("manufacturer", "")),
                model = a.optString("model", "").trim(),
                generation = a.optString("generation", "").trim(),
                trim = a.optString("trim", "").trim(),
                yearRange = a.optString("yearRange", "").trim(),
                confidence = a.optInt("confidence", 0).coerceIn(0, 100),
                reason = a.optString("reason", "").trim()
            )
        }
    }

    private fun calibrateCandidateConfidence(c: DetectedVehicleCandidate): DetectedVehicleCandidate {
        val sparseEvidenceCap = if (c.visualEvidence.size <= 1) 82 else 100
        val noteLower = c.uncertaintyNotes.lowercase()
        val lowQualityCap = if ("blur" in noteLower || "distant" in noteLower || "occlud" in noteLower || "obstruct" in noteLower || "dark" in noteLower) 88 else 100
        val cap = minOf(sparseEvidenceCap, lowQualityCap)
        return c.copy(
            manufacturerConfidence = c.manufacturerConfidence.coerceAtMost(cap),
            modelConfidence = c.modelConfidence.coerceAtMost(cap),
            generationConfidence = c.generationConfidence.coerceAtMost(cap),
            variantConfidence = c.variantConfidence.coerceAtMost(cap)
        )
    }

    private fun applyCatalogRarityFloor(make: String, model: String, raw: RarityTier): RarityTier {
        val match = AutomotiveCatalog.entries.firstOrNull { entry ->
            entry.manufacturer.equals(make, ignoreCase = true) &&
                model.contains(entry.model, ignoreCase = true)
        } ?: return raw
        return if (match.rarity.sortWeight > raw.sortWeight) match.rarity else raw
    }

    companion object {
        fun isGenericOrBlank(value: String?): Boolean {
            val clean = value.orEmpty().trim().lowercase()
            return clean.length < 2 || clean in GENERIC_PLACEHOLDERS
        }

        fun normalizeManufacturer(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val lower = trimmed.lowercase()
            MANUFACTURER_ALIASES[lower]?.let { return it }
            AutomotiveCatalog.allManufacturers.firstOrNull { it.equals(trimmed, ignoreCase = true) }?.let { return it }
            return trimmed
        }

        fun hasConfirmedCar(analysis: MultiVehicleAnalysis?): Boolean {
            if (analysis == null) return false
            if (!analysis.isVehiclePresent) return false
            if (!analysis.subjectCategory.equals("Automobile", ignoreCase = true)) return false
            val valid = analysis.vehicles.filter {
                !isGenericOrBlank(it.manufacturer) &&
                    !isGenericOrBlank(it.model) &&
                    it.manufacturerConfidence >= 35 &&
                    it.modelConfidence >= 30
            }
            return valid.isNotEmpty()
        }
    }
}
