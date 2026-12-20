package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.DetectorMethod
import com.example.core.ImageProcessor
import com.example.core.PhotoQualityReport
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.catalog.CatalogCategory
import com.example.data.model.AlternativeIdentification
import com.example.data.model.BoundingBoxNorm
import com.example.data.model.DetectedVehicleCandidate
import com.example.data.model.GameCatalog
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
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.abs

private const val TAG = "VehicleRecognition"
private const val SCOUT_TIMEOUT_MS = 14_000L
private const val SPECIALIST_TIMEOUT_MS = 22_000L
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val REFINEMENT_TIMEOUT_MS = 12_000L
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
    "lambo" to "Lamborghini",
    "ducati corse" to "Ducati",
    "bmw moto" to "BMW Motorrad",
    "bmw motorcycle" to "BMW Motorrad",
    "bmw bikes" to "BMW Motorrad",
    "yamaha motor" to "Yamaha",
    "yamaha racing" to "Yamaha",
    "kawasaki heavy industries" to "Kawasaki",
    "honda motorcycles" to "Honda Moto",
    "honda motorcycle" to "Honda Moto",
    "suzuki motorcycles" to "Suzuki Moto",
    "suzuki motorcycle" to "Suzuki Moto",
    "harley davidson" to "Harley-Davidson",
    "harley" to "Harley-Davidson",
    "indian motorcycle" to "Indian",
    "piaggio vespa" to "Vespa",
    "specialized bicycles" to "Specialized",
    "cervelo" to "Cervélo",
    "trek bicycles" to "Trek",
    "polestar" to "Polestar",
    "genesis motors" to "Genesis",
    "yangwang" to "BYD"
)

data class OnlineSpecResearchResult(
    val summary: String,
    val searchQueries: List<String>,
    val sources: List<GroundingSource>
)

class VehicleRecognitionEngine(
    internal val carDetectorService: CarDetectorService = CarDetectorService()
) {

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
            "manufacturer" to Schema.string("Exact manufacturer (car/bike brand e.g. Mercedes-Benz, BMW, Ducati, Specialized, or horse breed e.g. Arabian, Friesian, Thoroughbred)"),
            "model" to Schema.string("Exact model INCLUDING variant suffix when present (e.g. M4 Competition, CLS 63 AMG, 911 GT3, CLS-Class, Panigale V4 S, or Bay Thoroughbred)"),
            "generation" to Schema.string("Chassis or generation code (e.g. C218, 992.1, G82, V4), frame year/gen, or 'Equine' for horses"),
            "faceliftStatus" to Schema.string("Pre-facelift, Facelift / LCI, or Not applicable"),
            "yearRange" to Schema.string("Estimated production year/range e.g. 2021-2024, or Adult/Foal for horses"),
            "trim" to Schema.string("Specific badge, engine/class variant, or drivetrain e.g. Competition xDrive, CLS 350, V4 S, Purebred Stallion"),
            "specialEdition" to Schema.string("Special or limited edition if applicable, else Standard"),
            "bodyConfig" to Schema.string("Factory configuration e.g. Coupe, Sedan, 4-Door Coupe, SUV, Superbike, Naked, Road Bike, Horse"),
            "visibleModifications" to Schema.string("Aftermarket wheels, exhaust, aero, wrap, racing livery, tack/saddle, or Stock"),
            "paintColor" to Schema.string("Primary exterior paint or coat color, preferring exact OEM name when identifiable (e.g. Isle of Man Green, Chalk, Guards Red, Obsidian Black, Rosso Corsa)"),
            "paintFinish" to Schema.enumeration(
                values = listOf("Gloss", "Metallic", "Matte", "Satin", "Pearl", "Carbon", "Two-Tone"),
                description = "Surface paint finish"
            ),
            "isRareOemPaint" to Schema.boolean("True if Paint-to-Sample (PTS), factory Matte/Frozen/Magno, exposed carbon, or rare halo OEM paint"),
            "rarity" to Schema.enumeration(
                values = listOf("Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare"),
                description = "Realistic collector rarity: BMW M4 Competition = Rare, M4 CSL / CLS 63 AMG / 911 Turbo S = Epic, 911 GT3 / F40 = Legendary+"
            ),
            "manufacturerConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "modelConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "generationConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "variantConfidence" to Schema.integer("Calibrated confidence 0-100"),
            "visualEvidence" to Schema.array(
                items = Schema.string(),
                description = "Concrete visual cues observed (headlights, taillights, grille, wheels, calipers, exhausts, badges, fairings, conformation, coat)"
            ),
            "disambiguationNote" to Schema.string("Explicit visual reason it is this exact model/trim instead of closely related sibling models"),
            "estimatedSpecs" to Schema.string("Concise factory engine, power, drivetrain, or breed height/origin spec"),
            "uncertaintyNotes" to Schema.string("Honest explanation of any visual uncertainty, angle, or obstruction"),
            "badgeMismatchWarning" to Schema.string("Warning if badges appear contradicted by hardware, else None"),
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
                values = listOf("Automobile", "Motorcycle_Or_Bike", "Horse", "Toy_Or_Diecast", "Non_Vehicle", "Unreadable_Blur"),
                description = "Strict subject gate: Automobile (real car/SUV/truck/van), Motorcycle_Or_Bike (real motorcycle, superbike, scooter, or bicycle), or Horse (real horse/equine/pony)"
            ),
            "photoCondition" to Schema.string("Angle, lighting, weather, and clarity assessment"),
            "isVehiclePresent" to Schema.boolean("True if subjectCategory is Automobile, Motorcycle_Or_Bike, or Horse and at least one real subject can be localized and identified"),
            "rejectionReason" to Schema.string("Empty string if isVehiclePresent is true; otherwise explain clearly why no valid car, bike, or spot subject was detected"),
            "vehicles" to Schema.array(
                items = vehicleSchema,
                description = "All distinct real automobiles, motorcycles, bicycles, or horses detected in the frame; empty array when isVehiclePresent is false"
            )
        )
    )

    private val refinementSchema = Schema.obj(
        properties = mapOf(
            "confirmedAutomobile" to Schema.boolean("True if zoomed crop clearly depicts a real automobile, motorcycle, bicycle, or horse"),
            "manufacturer" to Schema.string("Verified manufacturer or horse breed"),
            "model" to Schema.string("Verified exact model INCLUDING performance variant when applicable (e.g. M4 Competition, CLS 63 AMG, Panigale V4 S)"),
            "generation" to Schema.string("Verified chassis/generation code or Equine"),
            "faceliftStatus" to Schema.string("Pre-facelift, Facelift / LCI, or Not applicable"),
            "yearRange" to Schema.string("Narrowed production year range"),
            "trim" to Schema.string("Verified trim/performance variant"),
            "specialEdition" to Schema.string("Special edition or Standard"),
            "bodyConfig" to Schema.string("Body or subject configuration"),
            "visibleModifications" to Schema.string("Visible aftermarket mods, livery, tack, or Stock"),
            "paintColor" to Schema.string("Refined exterior paint or coat color name"),
            "paintFinish" to Schema.enumeration(
                values = listOf("Gloss", "Metallic", "Matte", "Satin", "Pearl", "Carbon", "Two-Tone"),
                description = "Refined paint finish"
            ),
            "isRareOemPaint" to Schema.boolean("True if rare factory PTS, matte/frozen, or exposed carbon finish"),
            "rarity" to Schema.enumeration(
                values = listOf("Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Ultra Rare"),
                description = "Calibrated realistic collector rarity"
            ),
            "manufacturerConfidence" to Schema.integer("Refined confidence 0-100"),
            "modelConfidence" to Schema.integer("Refined confidence 0-100"),
            "generationConfidence" to Schema.integer("Refined confidence 0-100"),
            "variantConfidence" to Schema.integer("Refined confidence 0-100"),
            "visualEvidence" to Schema.array(items = Schema.string(), description = "Close-up badge, taillight, exhaust, diffuser, caliper, fairing, or conformation evidence"),
            "disambiguationNote" to Schema.string("How close-up cues confirm or correct the trim vs sibling models"),
            "estimatedSpecs" to Schema.string("Engine, power, drivetrain, or breed spec"),
            "uncertaintyNotes" to Schema.string("Remaining ambiguity if any"),
            "badgeMismatchWarning" to Schema.string("Any badge vs hardware contradiction, else None"),
            "alternatives" to Schema.array(items = alternativeSchema, description = "Top alternatives if uncertain")
        )
    )

    private val scoutBoxSchema = Schema.obj(
        properties = mapOf(
            "ymin" to Schema.integer("Bounding box top 0-1000"),
            "xmin" to Schema.integer("Bounding box left 0-1000"),
            "ymax" to Schema.integer("Bounding box bottom 0-1000"),
            "xmax" to Schema.integer("Bounding box right 0-1000"),
            "roughLabel" to Schema.string("Brief rough subject label e.g. white sports coupe, dark SUV, red superbike")
        )
    )

    private val scoutResponseSchema = Schema.obj(
        properties = mapOf(
            "visualInventory" to Schema.string("Literal description of primary objects visible"),
            "subjectCategory" to Schema.enumeration(
                values = listOf("Automobile", "Motorcycle_Or_Bike", "Horse", "Toy_Or_Diecast", "Non_Vehicle", "Unreadable_Blur"),
                description = "Strict subject gate before identification"
            ),
            "photoCondition" to Schema.string("Angle, lighting, and clarity"),
            "isVehiclePresent" to Schema.boolean("True only for real Automobile, Motorcycle_Or_Bike, or Horse"),
            "rejectionReason" to Schema.string("Reason if no real subject present, else empty"),
            "boxes" to Schema.array(
                items = scoutBoxSchema,
                description = "Tight 0-1000 bounding boxes for up to 3 distinct real subjects"
            )
        )
    )

    private val systemPrompt = """
        You are CARING's master vehicle, superbike & spot-subject recognition specialist.
        Execute these steps strictly in order:
        1. SUBJECT GATE FIRST: Inspect visualInventory literally before classifying.
           Set isVehiclePresent = true ONLY when subjectCategory is one of:
           - "Automobile": real car, coupe, sedan, hatchback, wagon, SUV, pickup, van, racecar, or supercar.
           - "Motorcycle_Or_Bike": real motorcycle, superbike, naked/cruiser/adventure moto, scooter, or road/gravel/MTB/track bicycle.
           - "Horse": real live horse, pony, or equine (put breed in manufacturer e.g. "Arabian", "Friesian", "Thoroughbred", "Andalusian", "Quarter Horse", coat+type in model e.g. "Black Friesian", "Equine" in generation, coat/markings in trim).
           Reject desk toys/die-cast/figurines ("Toy_Or_Diecast"), dogs/cats/people alone/food/scenery/interiors without vehicle ("Non_Vehicle"), or total blur ("Unreadable_Blur") with isVehiclePresent = false and vehicles = [].
        2. FULL PERFORMANCE MODEL NAMING (CRITICAL):
           - NEVER truncate BMW M performance trims! If a car shows a black Competition badge, Competition forged wheels, Competition exhaust tips, or G82/F82/G80/F90 Competition cues, set model = "M4 Competition" (or "M3 Competition", "M2 Competition", "M5 Competition", "M8 Competition"), NOT bare "M4"! Same for "M4 CSL", "M4 CS", "M3 Touring", "911 GT3", "911 GT3 RS", "911 Turbo S", "Civic Type R", "Corvette Z06".
           - MERCEDES-BENZ CLASS RULE: Group non-AMG standard Mercedes models by Class as model ("CLS-Class", "C-Class", "E-Class", "S-Class", "CLA-Class", "CLK-Class", "A-Class", "G-Class", "GLC-Class", "GLE-Class", "GLS-Class") and place engine designation (e.g. "CLS 350", "CLS 550", "C 300") into trim. Keep special AMGs & heritage icons standalone in model ("CLS 63 AMG", "CLS 53 AMG", "C 63 AMG", "E 55 AMG", "E 63 S AMG", "G 63 AMG", "A 45 S AMG", "CLK 63 AMG Black Series", "190E 2.5-16 Evo II", "300 SEL 6.3", "300 SL Gullwing").
        3. REALISTIC COLLECTOR RARITY:
           - Common: everyday commuter sedans/hatches/crossovers (C-Class, 3 Series, Civic, Golf, standard bicycles).
           - Uncommon: sporty daily/luxury models (Golf GTI, Golf R, CLS-Class, S-Class, Mustang GT, base Boxster).
           - Rare: true M / RS / Blackwing / V8 muscle / flagship sports cars & superbikes (BMW M4 Competition, M3 Competition, M4, RS 5, Panigale V4, S 1000 RR, Ninja ZX-10R, Corvette C8, Arabian/Friesian Horse).
           - Epic: bespoke halo AMGs, V8/V10 exotics, flagship limited bikes (CLS 63 AMG, C 63 AMG, M4 CSL, 911 Turbo S, Huracán, F8 Tributo, 720S, Ninja H2, M 1000 RR).
           - Legendary / Mythic / Ultra Rare: track/hyper/homologation legends (911 GT3, 911 GT3 RS, SF90, F40, LaFerrari, Chiron, Jesko, CLK GTR, Superleggera V4, Akhal-Teke).
        4. MULTI-SUBJECT ISOLATION & HARDWARE CHECK:
           Locate every distinct subject independently with 0..1000 boxes, verify badges vs brake calipers, exhaust count, fairings, diffusers, or anatomy, and calibrate honest confidences.
        5. EVIDENCE-BASED CONFIDENCE (NEVER GUESS):
           - 95-100: unmistakable identity supported by at least 3 independent, visible factory cues.
           - 85-94: at least 2 distinctive cues strongly separate this model from siblings.
           - 70-84: body/headlight/rear design supports the model, but close siblings remain plausible.
           - 50-69: broad family is plausible but exact model/trim/generation is uncertain; include alternatives.
           - Below 50: do not present an exact model as verified; use the broadest defensible identification and explain uncertainty.
           - Do not treat a badge alone as proof; badges can be aftermarket, removed, or unreadable. Cross-check badges against hardware and body details.
           - Never infer a chassis code, facelift, engine, special edition, or exact OEM paint from color or model year alone. If cues are not visible, use "Unverified"/"Unknown" and low confidence.
           - visualEvidence must contain only cues actually visible in this photo, not general facts about that model. Keep each cue separate and specific.
           - When two sibling models cannot be separated from this angle, name the broader family, lower modelConfidence, and list plausible alternatives with reasons.
    """.trimIndent()

    private fun buildVisionConfig(level: ThinkingLevel, schema: Schema, maxTokens: Int = 8192) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val specialistInstruction = """
        You are CARING's dual-input tight-crop identification specialist.
        You are given BOTH a high-resolution padded crop of ONE detected target AND full scene context.
        Identify with surgical precision:
        1. FULL PERFORMANCE MODEL NAMING: Include Competition/CSL/CS/Touring/GT3/GT3 RS/Type R/63 AMG directly in model. Group standard non-AMG Mercedes into Class ("CLS-Class", "C-Class", "E-Class", "S-Class", etc.) and put engine badge (e.g. "CLS 550") into trim.
        2. READ MICRO-CUES: Inspect grille slats, headlights/DRLs, taillights, wheel spokes, brake calipers, exhaust count, badges, fairings, and paint sheen.
        3. OEM PAINT & REALISTIC RARITY: Report exact paintColor & paintFinish (flag PTS/Matte/Carbon as isRareOemPaint = true). Calibrate rarity realistically (BMW M4 Competition = Rare; CLS 63 AMG / M4 CSL / 911 Turbo S = Epic; 911 GT3 / F40 = Legendary+).
        4. EVIDENCE RULE: A badge alone is never enough to confirm a trim. Require at least two independent visible cues for high confidence; describe only details visible in the crop. If the generation or trim cannot be separated from a sibling, keep it Unverified/Standard as appropriate, lower its confidence, and provide alternatives. Never invent a chassis code or year range.
    """.trimIndent()

    private val scoutBoxModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildVisionConfig(ThinkingLevel.MINIMAL, scoutResponseSchema, maxTokens = 2048),
            systemInstruction = content {
                text(
                    "Fast visual subject gate & bounding-box scout. Reject toys/die-cast, non-vehicles, and unreadable blur immediately. " +
                        "Return tight 0..1000 bounding boxes for real cars, motorcycles/bicycles, or horses."
                )
            }
        )
    }

    private val specialistCropModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = buildVisionConfig(ThinkingLevel.LOW, refinementSchema, maxTokens = 4096),
            systemInstruction = content { text(specialistInstruction) }
        )
    }

    private val specialistFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildVisionConfig(ThinkingLevel.LOW, refinementSchema, maxTokens = 4096),
            systemInstruction = content { text(specialistInstruction) }
        )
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
        if (e is RequestTimeoutException || e is QuotaExceededException || e is ResponseStoppedException) return true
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

    private fun isRetryableModelFailure(e: Exception): Boolean =
        isTransientAiFailure(e) || e is JSONException || e is MalformedAiResponseException

    private class MalformedAiResponseException(message: String, cause: Throwable? = null) :
        IllegalStateException(message, cause)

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
            if (!isRetryableModelFailure(e)) throw e
            Log.w(TAG, "Primary model hit retryable error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzePhotograph(
        bitmap: Bitmap,
        qualityHint: PhotoQualityReport? = null,
        lowEndMode: Boolean = false,
        detectorMethod: DetectorMethod = DetectorMethod.CROP_ENSEMBLE_38,
        burstBitmaps: List<Bitmap> = emptyList(),
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.PREPROCESSING)
        if (ImageProcessor.isUnusableBlankFrame(bitmap)) {
            return MultiVehicleAnalysis(
                photoCondition = "Blank or low-detail frame",
                isVehiclePresent = false,
                vehicles = emptyList(),
                subjectCategory = "Unreadable_Blur",
                rejectionReason = "Image appears blank or has almost no visual detail. Capture a clear photo of a car or bike."
            )
        }

        val quality = qualityHint ?: ImageProcessor.assessPhotoQuality(bitmap)
        return try {
            when (detectorMethod) {
                DetectorMethod.ROBOFLOW_UNIVERSE -> analyzeWithRoboflow(bitmap, quality, onStageChanged)
                DetectorMethod.CROP_ENSEMBLE_38 -> analyzeWithCropEnsemble(bitmap, quality, lowEndMode, onStageChanged)
                DetectorMethod.ML_KIT_HYBRID -> analyzeWithMlKitHybrid(bitmap, quality, lowEndMode, onStageChanged)
                DetectorMethod.BURST_FUSION -> analyzeWithBurstFusion(bitmap, burstBitmaps, quality, lowEndMode, onStageChanged)
                DetectorMethod.MULTI_CROP_BADGE -> analyzeWithMultiCropBadge(bitmap, quality, lowEndMode, onStageChanged)
                DetectorMethod.EXTERNAL_AUTO_VISION_API -> analyzeWithExternalAutoVision(bitmap, quality, lowEndMode, onStageChanged)
                DetectorMethod.TURBO_LITE_35 -> analyzeSinglePass(
                    bitmap = bitmap,
                    quality = quality,
                    lowEndMode = lowEndMode,
                    primary = fallbackVisionModel,
                    fallback = primaryVisionModel,
                    allowZoomRefinement = false,
                    onStageChanged = onStageChanged
                )
                DetectorMethod.SINGLE_SHOT_HYDROGEN -> analyzeSinglePass(
                    bitmap = bitmap,
                    quality = quality,
                    lowEndMode = lowEndMode,
                    primary = primaryVisionModel,
                    fallback = fallbackVisionModel,
                    allowZoomRefinement = true,
                    onStageChanged = onStageChanged
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isAppCheckFailure(e) || detectorMethod == DetectorMethod.ROBOFLOW_UNIVERSE) throw e
            Log.w(TAG, "Firebase App Check rejected the AI request; switching to the independent vision provider.", e)
            analyzeWithoutFirebase(bitmap, quality, onStageChanged)
        }
    }

    suspend fun detectViaRoboflow(bitmap: Bitmap): CarDetectionResult =
        carDetectorService.detectCar(bitmap)

    private fun isAppCheckFailure(error: Throwable): Boolean {
        var current: Throwable? = error
        val seen = HashSet<Throwable>()
        while (current != null && seen.add(current)) {
            val message = current.message.orEmpty().lowercase()
            if (
                "app check" in message ||
                "appcheck" in message ||
                "invalid app check token" in message ||
                "attestation token" in message
            ) return true
            current = current.cause
        }
        return false
    }

    /**
     * Independent fallback path: Roboflow first, then a user-configured automotive
     * REST endpoint. This path deliberately never calls Firebase AI again.
     */
    private suspend fun analyzeWithoutFirebase(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val roboflow = carDetectorService.detectCar(bitmap)
        if (roboflow is CarDetectionResult.Success) {
            onStageChanged(RecognitionStage.IDENTIFICATION)
            val mapped = CarDetectorService.toMultiVehicleAnalysis(
                success = roboflow,
                photoCondition = "${quality.lightingCondition} • Roboflow fallback (${roboflow.confidencePercent}%)"
            )
            onStageChanged(RecognitionStage.COMPLETE)
            return mapped.copy(
                vehicles = mapped.vehicles.map { vehicle ->
                    vehicle.copy(
                        rarity = applyCatalogRarityFloor(
                            vehicle.manufacturer, vehicle.model, vehicle.trim, vehicle.rarity
                        )
                    )
                }
            )
        }

        val externalConfigured = ExternalAutoVisionClient.isConfigured()
        if (externalConfigured) {
            when (val external = ExternalAutoVisionClient.recognizeVehicle(bitmap)) {
                is ExternalVisionResult.Success -> {
                    val finalized = finalizeAnalysis(
                        photoCondition = "${quality.lightingCondition} • Independent Auto Vision API",
                        subjectCategory = external.analysis.subjectCategory,
                        presentFlag = true,
                        rejection = "",
                        rawCandidates = external.analysis.vehicles
                    )
                    if (hasConfirmedCar(finalized)) {
                        onStageChanged(RecognitionStage.COMPLETE)
                        return finalized
                    }
                }
                is ExternalVisionResult.Failure -> {
                    Log.w(TAG, "Independent Auto Vision API failed: ${external.reason}")
                }
                is ExternalVisionResult.Unconfigured -> Unit
            }
        }

        val reason = when (roboflow) {
            is CarDetectionResult.Error -> if (roboflow.isMissingApiKey) {
                "Firebase App Check rejected the AI request. The independent Roboflow detector is not configured: add ROBOFLOW_API_KEY in the build secrets, or configure CAR_VISION_API_URL for your own vision endpoint. No car was saved."
            } else {
                "Firebase App Check rejected the AI request, and the independent Roboflow detector failed: ${roboflow.message}. No car was saved."
            }
            is CarDetectionResult.Unidentified ->
                "The independent Roboflow detector could not confidently identify a vehicle (${roboflow.message}). No car was saved."
            is CarDetectionResult.Success -> ""
        }
        return MultiVehicleAnalysis(
            photoCondition = "${quality.lightingCondition} • Independent detector fallback",
            isVehiclePresent = false,
            vehicles = emptyList(),
            subjectCategory = "Automobile",
            rejectionReason = reason
        )
    }

    private suspend fun analyzeWithRoboflow(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        return when (val result = carDetectorService.detectCar(bitmap)) {
            is CarDetectionResult.Success -> {
                onStageChanged(RecognitionStage.IDENTIFICATION)
                val baseAnalysis = CarDetectorService.toMultiVehicleAnalysis(
                    success = result,
                    photoCondition = "${quality.lightingCondition} • Roboflow (${result.confidencePercent}%)"
                )
                val calibrated = baseAnalysis.vehicles.map { v ->
                    v.copy(rarity = applyCatalogRarityFloor(v.manufacturer, v.model, v.trim, v.rarity))
                }
                onStageChanged(RecognitionStage.COMPLETE)
                baseAnalysis.copy(vehicles = calibrated)
            }
            is CarDetectionResult.Unidentified -> MultiVehicleAnalysis(
                photoCondition = quality.lightingCondition,
                isVehiclePresent = false,
                vehicles = emptyList(),
                subjectCategory = "Automobile",
                rejectionReason = result.message
            )
            is CarDetectionResult.Error -> MultiVehicleAnalysis(
                photoCondition = quality.lightingCondition,
                isVehiclePresent = false,
                vehicles = emptyList(),
                subjectCategory = "Automobile",
                rejectionReason = result.message
            )
        }
    }

    private suspend fun analyzeWithMlKitHybrid(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val mlKitBoxes = OnDeviceVehicleLocalizer.detectVehicleBoxes(bitmap)
        if (mlKitBoxes.isEmpty()) {
            Log.i(TAG, "ML Kit returned no bounding boxes; escalating cleanly to Crop Ensemble.")
            return analyzeWithCropEnsemble(bitmap, quality, lowEndMode, onStageChanged)
        }

        onStageChanged(RecognitionStage.IDENTIFICATION)
        val targetBoxes = mlKitBoxes.filterIndexed { idx, mb ->
            if (idx == 0) true
            else if (idx == 1) {
                val area = ((mb.box.xmax - mb.box.xmin) / 1000f) * ((mb.box.ymax - mb.box.ymin) / 1000f)
                area >= 0.08f
            } else false
        }.map { ScoutBox(box = it.box, roughLabel = it.roughLabel) }

        val sceneContext = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 640 else 896)
        }
        val identified = coroutineScope {
            targetBoxes.mapIndexed { idx, scoutBox ->
                async {
                    identifyBoxWithSpecialist(
                        fullBitmap = bitmap,
                        sceneContext = sceneContext,
                        scoutBox = scoutBox,
                        index = idx,
                        category = "Automobile",
                        quality = quality,
                        lowEndMode = lowEndMode
                    )
                }
            }.awaitAll().filterNotNull()
        }

        if (identified.isEmpty()) {
            Log.i(TAG, "ML Kit crops did not yield a confirmed subject; escalating to Hydrogen single-pass.")
            return analyzeSinglePass(
                bitmap = bitmap,
                quality = quality,
                lowEndMode = lowEndMode,
                primary = primaryVisionModel,
                fallback = fallbackVisionModel,
                allowZoomRefinement = false,
                onStageChanged = onStageChanged
            )
        }

        val finalized = finalizeAnalysis(
            photoCondition = "${quality.lightingCondition} • ML Kit On-Device Localized (${mlKitBoxes.size} box)",
            subjectCategory = "Automobile",
            presentFlag = true,
            rejection = "",
            rawCandidates = identified
        )
        onStageChanged(RecognitionStage.COMPLETE)
        return finalized
    }

    private suspend fun analyzeWithBurstFusion(
        primaryBitmap: Bitmap,
        burstBitmaps: List<Bitmap>,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val rankedFrames = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val pool = (burstBitmaps.ifEmpty { listOf(primaryBitmap) })
                .filterNot { ImageProcessor.isUnusableBlankFrame(it) }
                .ifEmpty { listOf(primaryBitmap) }
            ImageProcessor.rankBurstFrames(pool).take(3)
        }
        val bestFrame = rankedFrames.firstOrNull()?.bitmap ?: primaryBitmap
        val bestQuality = rankedFrames.firstOrNull()?.quality ?: quality

        val viewBitmaps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val maxEdge = if (lowEndMode) 768 else 1024
            if (rankedFrames.size >= 2) {
                rankedFrames.map { ImageProcessor.scaleForGemini(it.bitmap, maxEdge = maxEdge) }
            } else {
                // Single-image upload while in Burst mode: send full scene + tight center crop
                val full = ImageProcessor.scaleForGemini(bestFrame, maxEdge = maxEdge)
                val centerZoom = ImageProcessor.cropNormalizedBoxPadded(bestFrame, 160, 120, 860, 880, padFraction = 0.04f)
                listOf(full, ImageProcessor.scaleForGemini(centerZoom, maxEdge = maxEdge))
            }
        }

        val fusionPrompt = content {
            viewBitmaps.forEach { img -> image(img) }
            text(
                "3-FRAME BURST CONSENSUS PASS (${rankedFrames.size} captured frame(s), " +
                    "best quality=${bestQuality.score}/100, ${bestQuality.lightingCondition}, ${bestQuality.sharpnessLabel}).\n" +
                    "Image 1 is the sharpest ranked frame; subsequent images are rapid burst angles or close crops.\n" +
                    "Cross-reference every frame to eliminate motion blur or glare when reading badges, grille slats, headlights, " +
                    "and trim hardware (include Competition/CSL/GT3/63 AMG in model; group base Mercedes as Class). " +
                    "Apply strict subject gate first and return calibrated confidences."
            )
        }

        val parsed = runWithFallback(primaryVisionModel, fallbackVisionModel) { model ->
            val buffer = StringBuilder()
            var stageAdvanced = false
            model.generateContentStream(fusionPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    if (!stageAdvanced) {
                        stageAdvanced = true
                        onStageChanged(RecognitionStage.IDENTIFICATION)
                    }
                    buffer.append(delta)
                }
            }
            val jsonText = buffer.toString()
            if (jsonText.isBlank()) throw MalformedAiResponseException("Burst fusion returned empty JSON.")
            parseMultiVehicleJson(jsonText)
        }

        if (!hasConfirmedCar(parsed)) {
            return parsed.copy(isVehiclePresent = false, vehicles = emptyList())
        }
        onStageChanged(RecognitionStage.COMPLETE)
        return parsed.copy(
            photoCondition = "${bestQuality.lightingCondition} • ${rankedFrames.size}-Frame Burst Consensus (Top ${bestQuality.score}/100)"
        )
    }

    private suspend fun analyzeWithMultiCropBadge(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val scoutResult = try {
            val preview768 = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 640 else 768)
            }
            val scoutJson = withTimeout(SCOUT_TIMEOUT_MS) {
                val sb = StringBuilder()
                scoutBoxModel.generateContentStream(
                    content {
                        image(preview768)
                        text(
                            "Quality=${quality.lightingCondition}/${quality.sharpnessLabel}. " +
                                "Locate the primary vehicle's tight 0..1000 bounding box for multi-crop badge/grille/wheel zoom."
                        )
                    }
                ).collect { chunk -> sb.append(chunk.text.orEmpty()) }
                sb.toString()
            }
            if (scoutJson.isBlank()) null else parseScoutResult(scoutJson)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isRetryableModelFailure(e)) throw e
            null
        }

        val heroBox = if (scoutResult != null &&
            scoutResult.isVehiclePresent &&
            isAcceptedSubjectCategory(scoutResult.subjectCategory) &&
            scoutResult.boxes.isNotEmpty()
        ) {
            scoutResult.boxes.first().box
        } else {
            BoundingBoxNorm(ymin = 120, xmin = 80, ymax = 880, xmax = 920)
        }
        val category = scoutResult?.subjectCategory?.takeIf { isAcceptedSubjectCategory(it) } ?: "Automobile"

        onStageChanged(RecognitionStage.IDENTIFICATION)
        val scaledCrops = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val sub = ImageProcessor.extractDetailSubCrops(
                source = bitmap,
                ymin = heroBox.ymin,
                xmin = heroBox.xmin,
                ymax = heroBox.ymax,
                xmax = heroBox.xmax
            )
            val profileEdge = if (lowEndMode) 800 else 1080
            val detailEdge = if (lowEndMode) 640 else 840
            listOf(
                ImageProcessor.scaleForGemini(sub.profileCrop, maxEdge = profileEdge),
                ImageProcessor.scaleForGemini(sub.frontGrilleCrop, maxEdge = detailEdge),
                ImageProcessor.scaleForGemini(sub.rearBadgeCrop, maxEdge = detailEdge),
                ImageProcessor.scaleForGemini(sub.wheelAeroCrop, maxEdge = detailEdge)
            )
        }

        val prompt = content {
            scaledCrops.forEach { image(it) }
            text(
                "MULTI-CROP BADGE & TRIM FORENSICS ($category, lighting=${quality.lightingCondition}, score=${quality.score}/100).\n" +
                    "Image 1: Full vehicle profile crop.\n" +
                    "Image 2: Front grille, splitter & headlight detail crop.\n" +
                    "Image 3: Rear decklid, badge, taillight & diffuser/exhaust crop.\n" +
                    "Image 4: Lower wheel spokes, brake caliper & aero skirt crop.\n" +
                    "Correlate hardware and badges across all 4 crops (set confirmedAutomobile=false if no real car/bike/horse is shown)."
            )
        }

        val specialistObj = try {
            val sb = StringBuilder()
            withTimeout(SPECIALIST_TIMEOUT_MS) {
                specialistCropModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            }
            parseJsonObjectSafely(sb.toString())
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isRetryableModelFailure(e)) throw e
            null
        } ?: try {
            val sb = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                specialistFallbackModel.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
            }
            parseJsonObjectSafely(sb.toString())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (specialistObj == null || !specialistObj.optBoolean("confirmedAutomobile", true)) {
            return analyzeSinglePass(
                bitmap = bitmap,
                quality = quality,
                lowEndMode = lowEndMode,
                primary = primaryVisionModel,
                fallback = fallbackVisionModel,
                allowZoomRefinement = false,
                onStageChanged = onStageChanged
            )
        }

        val normMake = normalizeManufacturer(specialistObj.optString("manufacturer", ""))
        val rawModel = specialistObj.optString("model", "").trim()
        val rawTrim = specialistObj.optString("trim", "Standard").trim().ifBlank { "Standard" }
        val (normModel, normTrim) = normalizeModelAndTrim(normMake, rawModel, rawTrim, category)
        if (isGenericOrBlank(normMake) || isGenericOrBlank(normModel)) {
            return analyzeSinglePass(
                bitmap = bitmap,
                quality = quality,
                lowEndMode = lowEndMode,
                primary = primaryVisionModel,
                fallback = fallbackVisionModel,
                allowZoomRefinement = false,
                onStageChanged = onStageChanged
            )
        }

        val rawRarity = RarityTier.fromLabel(specialistObj.optString("rarity", "Common"))
        val paintColor = specialistObj.optString("paintColor", "").trim()
        val paintFinish = specialistObj.optString("paintFinish", "").trim()
        val candidate = DetectedVehicleCandidate(
            index = 0,
            box = heroBox,
            manufacturer = normMake,
            model = normModel,
            generation = specialistObj.optString("generation", "Unverified").trim().ifBlank { "Unverified" },
            faceliftStatus = specialistObj.optString("faceliftStatus", "Unknown").trim().ifBlank { "Unknown" },
            yearRange = specialistObj.optString("yearRange", "Unknown").trim().ifBlank { "Unknown" },
            trim = normTrim,
            specialEdition = specialistObj.optString("specialEdition", "Standard").trim().ifBlank { "Standard" },
            bodyConfig = specialistObj.optString("bodyConfig", "Coupe/Sedan").trim().ifBlank { "Coupe/Sedan" },
            visibleModifications = specialistObj.optString("visibleModifications", "Stock").trim().ifBlank { "Stock" },
            rarity = applyCatalogRarityFloor(normMake, normModel, normTrim, rawRarity, category),
            paintColor = paintColor,
            paintFinish = paintFinish,
            isRareOemPaint = specialistObj.optBoolean("isRareOemPaint", false) ||
                GameCatalog.isRareOemPaintSpec(paintColor, paintFinish),
            manufacturerConfidence = specialistObj.optInt("manufacturerConfidence", 50).coerceIn(0, 100),
            modelConfidence = specialistObj.optInt("modelConfidence", 45).coerceIn(0, 100),
            generationConfidence = specialistObj.optInt("generationConfidence", 35).coerceIn(0, 100),
            variantConfidence = specialistObj.optInt("variantConfidence", 35).coerceIn(0, 100),
            visualEvidence = parseStringArray(specialistObj, "visualEvidence"),
            uncertaintyNotes = specialistObj.optString("uncertaintyNotes", "").trim(),
            badgeMismatchWarning = specialistObj.optString("badgeMismatchWarning", "None").trim().ifBlank { "None" },
            alternatives = parseAlternatives(specialistObj),
            disambiguationNote = specialistObj.optString("disambiguationNote", "").trim(),
            estimatedSpecs = specialistObj.optString("estimatedSpecs", "").trim()
        )
        val finalized = finalizeAnalysis(
            photoCondition = "${quality.lightingCondition} • 4-Zone Badge & Grille Multi-Crop",
            subjectCategory = category,
            presentFlag = true,
            rejection = "",
            rawCandidates = listOf(candidate)
        )
        onStageChanged(RecognitionStage.COMPLETE)
        return finalized
    }

    private suspend fun analyzeWithExternalAutoVision(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        when (val external = ExternalAutoVisionClient.recognizeVehicle(bitmap)) {
            is ExternalVisionResult.Success -> {
                onStageChanged(RecognitionStage.IDENTIFICATION)
                val finalized = finalizeAnalysis(
                    photoCondition = external.analysis.photoCondition,
                    subjectCategory = external.analysis.subjectCategory,
                    presentFlag = true,
                    rejection = "",
                    rawCandidates = external.analysis.vehicles
                )
                if (hasConfirmedCar(finalized)) {
                    onStageChanged(RecognitionStage.COMPLETE)
                    return finalized
                }
            }
            is ExternalVisionResult.Unconfigured -> {
                Log.i(TAG, "External Vision API unconfigured (${external.reason}); falling back cleanly to Gemini Crop Ensemble.")
                val fallback = analyzeWithCropEnsemble(bitmap, quality, lowEndMode, onStageChanged)
                val annotated = fallback.vehicles.map { v ->
                    v.copy(
                        uncertaintyNotes = listOfNotNull(
                            "CAR_VISION_API_URL not set in AI Studio Secrets — verified via Gemini Crop fallback.",
                            v.uncertaintyNotes.takeIf { it.isNotBlank() }
                        ).joinToString(" ")
                    )
                }
                return fallback.copy(vehicles = annotated)
            }
            is ExternalVisionResult.Failure -> {
                Log.w(TAG, "External Vision API failed (${external.reason}); falling back to Gemini Crop Ensemble.")
                val fallback = analyzeWithCropEnsemble(bitmap, quality, lowEndMode, onStageChanged)
                val annotated = fallback.vehicles.map { v ->
                    v.copy(
                        uncertaintyNotes = listOfNotNull(
                            "External Auto Vision fallback (${external.reason}).",
                            v.uncertaintyNotes.takeIf { it.isNotBlank() }
                        ).joinToString(" ")
                    )
                }
                return fallback.copy(vehicles = annotated)
            }
        }
        return analyzeWithCropEnsemble(bitmap, quality, lowEndMode, onStageChanged)
    }

    internal data class ScoutBox(
        val box: BoundingBoxNorm,
        val roughLabel: String
    )

    internal data class ScoutGateResult(
        val photoCondition: String,
        val subjectCategory: String,
        val isVehiclePresent: Boolean,
        val rejectionReason: String,
        val boxes: List<ScoutBox>
    )

    internal fun parseScoutResult(rawJson: String): ScoutGateResult {
        val root = parseJsonObjectSafely(rawJson)
            ?: throw MalformedAiResponseException("Scout returned malformed JSON")
        val condition = root.optString("photoCondition", "Standard daylight capture").trim()
        val category = root.optString("subjectCategory", "Automobile").trim().ifBlank { "Automobile" }
        val present = root.optBoolean("isVehiclePresent", false)
        val rejection = root.optString("rejectionReason", "").trim()
        val arr = root.optJSONArray("boxes")
        val boxes = mutableListOf<ScoutBox>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ymin = o.optInt("ymin", 120).coerceIn(0, 990)
                val xmin = o.optInt("xmin", 80).coerceIn(0, 990)
                val ymax = o.optInt("ymax", 880).coerceIn(ymin + 15, 1000)
                val xmax = o.optInt("xmax", 920).coerceIn(xmin + 15, 1000)
                if ((xmax - xmin) < 25 || (ymax - ymin) < 25) continue
                boxes += ScoutBox(
                    box = BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax),
                    roughLabel = o.optString("roughLabel", "").trim()
                )
            }
        }
        val sortedBoxes = boxes.sortedByDescending { sb ->
            val b = sb.box
            val area = ((b.xmax - b.xmin) * (b.ymax - b.ymin)) / 1_000_000.0
            val cx = (b.xmin + b.xmax) / 2000.0
            val cy = (b.ymin + b.ymax) / 2000.0
            val center = 1.0 - ((abs(cx - 0.5) + abs(cy - 0.55)) * 0.5).coerceIn(0.0, 0.5)
            (area * 70.0) + (center * 30.0)
        }
        return ScoutGateResult(
            photoCondition = condition,
            subjectCategory = category,
            isVehiclePresent = present,
            rejectionReason = rejection,
            boxes = sortedBoxes
        )
    }

    private suspend fun analyzeWithCropEnsemble(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val scoutResult = try {
            val preview768 = ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 640 else 768)
            val scoutJson = withTimeout(SCOUT_TIMEOUT_MS) {
                val sb = StringBuilder()
                scoutBoxModel.generateContentStream(
                    content {
                        image(preview768)
                        text(
                            "Quality=${quality.lightingCondition}/${quality.sharpnessLabel}. " +
                                "Locate every real car, motorcycle/bicycle, or horse with tight 0..1000 boxes, or reject if non-vehicle/toy/blur."
                        )
                    }
                ).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (scoutJson.isBlank()) null else parseScoutResult(scoutJson)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Stage 1 Scout timed out; falling back to single-pass detector", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isRetryableModelFailure(e)) throw e
            Log.w(TAG, "Stage 1 Scout hit retryable error; falling back to single-pass", e)
            null
        }

        val validCategory = scoutResult != null && isAcceptedSubjectCategory(scoutResult.subjectCategory)
        if (scoutResult == null || !scoutResult.isVehiclePresent || !validCategory || scoutResult.boxes.isEmpty()) {
            // Let the flagship single-pass vision pipeline make the authoritative judgment on edge angles,
            // tight crops, dark shots, or missed scout boxes instead of prematurely aborting.
            if (scoutResult != null) {
                Log.i(
                    TAG,
                    "Scout missed/rejected (${scoutResult.subjectCategory}, boxes=${scoutResult.boxes.size}); escalating to Hydrogen single-pass"
                )
            }
            return analyzeSinglePass(
                bitmap = bitmap,
                quality = quality,
                lowEndMode = lowEndMode,
                primary = primaryVisionModel,
                fallback = fallbackVisionModel,
                allowZoomRefinement = false,
                onStageChanged = onStageChanged
            )
        }

        onStageChanged(RecognitionStage.IDENTIFICATION)
        val targetBoxes = scoutResult.boxes.filterIndexed { idx, sb ->
            if (idx == 0) true
            else if (idx == 1) {
                val area = ((sb.box.xmax - sb.box.xmin) / 1000f) * ((sb.box.ymax - sb.box.ymin) / 1000f)
                area >= 0.08f
            } else false
        }

        val sceneContext = ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 640 else 896)
        val identified = coroutineScope {
            targetBoxes.mapIndexed { idx, scoutBox ->
                async {
                    identifyBoxWithSpecialist(
                        fullBitmap = bitmap,
                        sceneContext = sceneContext,
                        scoutBox = scoutBox,
                        index = idx,
                        category = scoutResult.subjectCategory,
                        quality = quality,
                        lowEndMode = lowEndMode
                    )
                }
            }.awaitAll().filterNotNull()
        }

        if (identified.isEmpty()) {
            return analyzeSinglePass(
                bitmap = bitmap,
                quality = quality,
                lowEndMode = lowEndMode,
                primary = primaryVisionModel,
                fallback = fallbackVisionModel,
                allowZoomRefinement = false,
                onStageChanged = onStageChanged
            )
        }

        val finalized = finalizeAnalysis(
            photoCondition = scoutResult.photoCondition,
            subjectCategory = scoutResult.subjectCategory,
            presentFlag = true,
            rejection = "",
            rawCandidates = identified
        )
        onStageChanged(RecognitionStage.COMPLETE)
        return finalized
    }

    private suspend fun identifyBoxWithSpecialist(
        fullBitmap: Bitmap,
        sceneContext: Bitmap,
        scoutBox: ScoutBox,
        index: Int,
        category: String,
        quality: PhotoQualityReport,
        lowEndMode: Boolean
    ): DetectedVehicleCandidate? {
        val rawCrop = ImageProcessor.cropNormalizedBoxPadded(
            fullBitmap,
            scoutBox.box.ymin,
            scoutBox.box.xmin,
            scoutBox.box.ymax,
            scoutBox.box.xmax,
            padFraction = 0.10f
        )
        val cropEdge = when {
            lowEndMode -> 900
            index == 0 -> 1360
            else -> 1024
        }
        val crispCrop = ImageProcessor.scaleForGemini(rawCrop, maxEdge = cropEdge)

        val prompt = content {
            image(crispCrop)
            image(sceneContext)
            text(
                "Target #$index (rough scout hint: '${scoutBox.roughLabel.ifBlank { category }}', " +
                    "category=$category, lighting=${quality.lightingCondition}, score=${quality.score}/100).\n" +
                    "Image 1 is the tight high-resolution crop of the target; Image 2 is full scene context.\n" +
                    "Identify exact manufacturer/breed, full model+variant name, chassis generation, yearRange, trim, " +
                    "OEM paintColor & paintFinish, realistic rarity, specs, disambiguationNote, visualEvidence, and calibrated confidences."
            )
        }

        suspend fun streamSpecialist(model: GenerativeModel, timeoutMs: Long): JSONObject? {
            val sb = StringBuilder()
            withTimeout(timeoutMs) {
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
            }
            val raw = sb.toString()
            if (raw.isBlank()) return null
            return parseJsonObjectSafely(raw)
        }

        var obj = try {
            streamSpecialist(specialistCropModel, SPECIALIST_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Gemini 3.8 Flash specialist timed out; failing over to Hydrogen", e)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isRetryableModelFailure(e)) throw e
            Log.w(TAG, "Gemini 3.8 Flash specialist hit retryable error; failing over to Hydrogen", e)
            null
        }

        if (obj == null) {
            obj = try {
                streamSpecialist(specialistFallbackModel, FALLBACK_TIMEOUT_MS)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Hydrogen specialist fallback timed out for box #$index", e)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isRetryableModelFailure(e)) throw e
                Log.w(TAG, "Hydrogen specialist fallback failed for box #$index", e)
                null
            }
        }

        if (obj == null) return null
        if (!obj.optBoolean("confirmedAutomobile", false)) return null

        val normMake = normalizeManufacturer(obj.optString("manufacturer", ""))
        val rawModel = obj.optString("model", "").trim()
        val rawTrim = obj.optString("trim", "Standard").trim().ifBlank { "Standard" }
        val (normModel, normTrim) = normalizeModelAndTrim(normMake, rawModel, rawTrim, category)
        if (isGenericOrBlank(normMake) || isGenericOrBlank(normModel)) return null

        val makeConf = obj.optInt("manufacturerConfidence", 50).coerceIn(0, 100)
        val modelConf = obj.optInt("modelConfidence", 45).coerceIn(0, 100)
        if (makeConf < 35 || modelConf < 30) return null

        val rawRarity = RarityTier.fromLabel(obj.optString("rarity", "Common"))
        val calibratedRarity = applyCatalogRarityFloor(normMake, normModel, normTrim, rawRarity, category)
        val paintColor = obj.optString("paintColor", "").trim()
        val paintFinish = obj.optString("paintFinish", "").trim()
        val rarePaint = obj.optBoolean("isRareOemPaint", false) ||
            GameCatalog.isRareOemPaintSpec(paintColor, paintFinish)

        return DetectedVehicleCandidate(
            index = index,
            box = scoutBox.box,
            manufacturer = normMake,
            model = normModel,
            generation = obj.optString("generation", "Unverified").trim().ifBlank {
                if (category.equals("Horse", true)) "Equine" else "Unverified"
            },
            faceliftStatus = obj.optString("faceliftStatus", "Unknown").trim().ifBlank { "Unknown" },
            yearRange = obj.optString("yearRange", "Unknown").trim().ifBlank { "Unknown" },
            trim = normTrim.ifBlank { "Standard" },
            specialEdition = obj.optString("specialEdition", "Standard").trim().ifBlank { "Standard" },
            bodyConfig = obj.optString("bodyConfig", "Coupe/Sedan").trim().ifBlank { "Coupe/Sedan" },
            visibleModifications = obj.optString("visibleModifications", "Stock").trim().ifBlank { "Stock" },
            rarity = calibratedRarity,
            paintColor = paintColor,
            paintFinish = paintFinish,
            isRareOemPaint = rarePaint,
            manufacturerConfidence = makeConf,
            modelConfidence = modelConf,
            generationConfidence = obj.optInt("generationConfidence", 35).coerceIn(0, 100),
            variantConfidence = obj.optInt("variantConfidence", 35).coerceIn(0, 100),
            visualEvidence = parseStringArray(obj, "visualEvidence"),
            uncertaintyNotes = obj.optString("uncertaintyNotes", "").trim(),
            badgeMismatchWarning = obj.optString("badgeMismatchWarning", "None").trim().ifBlank { "None" },
            alternatives = parseAlternatives(obj),
            disambiguationNote = obj.optString("disambiguationNote", "").trim(),
            estimatedSpecs = obj.optString("estimatedSpecs", "").trim()
        )
    }

    private suspend fun analyzeSinglePass(
        bitmap: Bitmap,
        quality: PhotoQualityReport,
        lowEndMode: Boolean,
        primary: GenerativeModel,
        fallback: GenerativeModel,
        allowZoomRefinement: Boolean,
        onStageChanged: (RecognitionStage) -> Unit
    ): MultiVehicleAnalysis {
        onStageChanged(RecognitionStage.DETECTION)
        val scaledScene = ImageProcessor.scaleForGemini(bitmap, maxEdge = if (lowEndMode) 960 else 1280)

        val qualityContext =
            "Image telemetry: lighting=${quality.lightingCondition}, sharpness=${quality.sharpnessLabel}, " +
                "resolution=${quality.resolutionLabel}, score=${quality.score}/100."

        val prompt = content {
            image(scaledScene)
            text(
                "$qualityContext\n" +
                    "Perform strict subject gating first (Automobile, Motorcycle_Or_Bike, or Horse). " +
                    "Localize every distinct valid subject with accurate 0..1000 bounding boxes, read badges closely " +
                    "(e.g. include Competition/CSL/GT3/63 AMG directly in model, group standard Mercedes as Class), " +
                    "identify exterior paint color/finish (noting PTS/matte/carbon OEM colors), " +
                    "calibrate realistic collector rarity, specs, disambiguation cues, and confidences."
            )
        }

        val parsed = runWithFallback(primary, fallback) { model ->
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
            val jsonText = buffer.toString()
            if (jsonText.isBlank()) {
                throw MalformedAiResponseException("AI detection returned an empty response.")
            }
            parseMultiVehicleJson(jsonText)
        }
        if (!hasConfirmedCar(parsed)) {
            return parsed.copy(isVehiclePresent = false, vehicles = emptyList())
        }

        onStageChanged(RecognitionStage.IDENTIFICATION)
        val hero = parsed.vehicles.first()
        val boxAreaRatio = ((hero.box.xmax - hero.box.xmin) / 1000f) * ((hero.box.ymax - hero.box.ymin) / 1000f)
        val needsForensicZoom = allowZoomRefinement && (boxAreaRatio < 0.35f || hero.modelConfidence < 80 || hero.variantConfidence < 76)

        val refinedHero = if (needsForensicZoom) {
            val heroFullCrop = ImageProcessor.cropNormalizedBoxPadded(
                bitmap,
                hero.box.ymin,
                hero.box.xmin,
                hero.box.ymax,
                hero.box.xmax,
                padFraction = 0.08f
            )
            refineCandidateWithCropZoom(hero, heroFullCrop, lowEndMode) ?: hero
        } else {
            hero
        }

        val finalVehicles = listOf(refinedHero) + parsed.vehicles.drop(1)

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

        val isEquineSubject = generation.equals("Equine", ignoreCase = true) ||
            listOf("horse", "equine", "arabian", "friesian", "thoroughbred", "andalusian", "mustang", "clydesdale", "akhal", "lipizzaner")
                .any { kw ->
                    (manufacturer.equals(kw, true) || model.contains(kw, true) || trim.contains(kw, true)) &&
                        !manufacturer.equals("Ford", true) &&
                        !manufacturer.equals("Ferrari", true)
                }
        val isBikeSubject = !isEquineSubject && (
            AutomotiveCatalog.entries.any { it.category == CatalogCategory.BIKE && it.manufacturer.equals(manufacturer, true) } ||
                listOf("panigale", "superbike", "ninja", "s 1000 rr", "r1", "gsx", "hayabusa", "harley", "vespa", "tarmac", "dogma", "bicycle", "motorcycle")
                    .any { model.contains(it, true) || trim.contains(it, true) }
            )

        val studioPrompt = when {
            isEquineSubject -> """
                Transform this real horse photograph of a $vehicleSummary into an ultra-clean, photorealistic
                collector-grade fine-art studio portrait.
                Requirements:
                - Preserve the exact horse conformation, coat color, markings, mane, tail, expression, pose, and any bridle/tack from the input photo.
                - Place the horse cleanly centered on a dark matte charcoal studio cyclorama floor with a subtle curved charcoal wall gradient behind it.
                - Use dramatic overhead softbox studio lighting that sculpts muscular highlights along the coat and creates soft natural shadows beneath the hooves.
                - Remove all fences, stalls, riders, fields, trees, buildings, sky, text, borders, watermarks, or UI overlays.
                - Pure, crisp, museum-quality square studio photograph with zero text.
            """.trimIndent()
            isBikeSubject -> """
                Transform this real motorcycle/bicycle photograph of a $vehicleSummary into an ultra-clean, photorealistic
                collector-grade motorsport studio hero portrait.
                Requirements:
                - Preserve the exact motorcycle or bicycle model, frame geometry, livery/paint, wheels, spokes, brake calipers, exhaust, and stance from the input photo.
                - Place it cleanly centered on a dark matte charcoal studio cyclorama floor with a subtle curved charcoal wall gradient behind it.
                - Use dramatic overhead softbox studio lighting that traces crisp specular highlights along the fairings/frame and creates natural shadows beneath the tires.
                - Remove all street clutter, trees, buildings, riders, parked cars, sky, text, badges, borders, watermarks, or UI overlays.
                - Pure, crisp, museum-quality square studio photograph with zero text.
            """.trimIndent()
            else -> """
                Transform this real car photograph of a $vehicleSummary into an ultra-clean, photorealistic
                collector-grade automotive studio hero portrait.
                Requirements:
                - Preserve the exact vehicle model, exact body proportions, paint color, wheels, calipers, trim details, and stance from the input photo.
                - Place the car cleanly centered on a dark matte charcoal automotive cyclorama studio floor with a subtle curved charcoal wall gradient behind it.
                - Use dramatic overhead softbox studio lighting that traces clean specular highlights along the bodywork and creates natural soft shadows and subtle reflection beneath the tires.
                - Remove all street clutter, trees, buildings, bystanders, adjacent parked cars, fences, sky, text, badges, borders, watermarks, or UI overlays.
                - Pure, crisp, museum-quality square studio photograph with zero text.
            """.trimIndent()
        }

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
            val zoomed = ImageProcessor.scaleForGemini(highResCrop, maxEdge = if (lowEndMode) 768 else 1024)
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
            val obj = parseJsonObjectSafely(raw) ?: return null
            if (!obj.optBoolean("confirmedAutomobile", false)) return null

            val normMake = normalizeManufacturer(obj.optString("manufacturer", initial.manufacturer))
            val rawModel = obj.optString("model", initial.model).trim()
            val rawTrim = obj.optString("trim", initial.trim).trim()
            val (normModel, normTrim) = normalizeModelAndTrim(normMake, rawModel, rawTrim)
            if (isGenericOrBlank(normMake) || isGenericOrBlank(normModel)) return null

            val evidence = parseStringArray(obj, "visualEvidence").ifEmpty { initial.visualEvidence }
            val alts = parseAlternatives(obj).ifEmpty { initial.alternatives }
            val rawRarity = RarityTier.fromLabel(obj.optString("rarity", initial.rarity.label))
            val calibratedRarity = applyCatalogRarityFloor(normMake, normModel, normTrim, rawRarity)

            val paintColor = obj.optString("paintColor", initial.paintColor).trim().ifBlank { initial.paintColor }
            val paintFinish = obj.optString("paintFinish", initial.paintFinish).trim().ifBlank { initial.paintFinish }
            val rarePaint = obj.optBoolean("isRareOemPaint", initial.isRareOemPaint) ||
                GameCatalog.isRareOemPaintSpec(paintColor, paintFinish)

            val candidate = initial.copy(
                manufacturer = normMake,
                model = normModel,
                generation = obj.optString("generation", initial.generation).trim().ifBlank { initial.generation },
                faceliftStatus = obj.optString("faceliftStatus", initial.faceliftStatus).trim().ifBlank { initial.faceliftStatus },
                yearRange = obj.optString("yearRange", initial.yearRange).trim().ifBlank { initial.yearRange },
                trim = normTrim.ifBlank { initial.trim },
                specialEdition = obj.optString("specialEdition", initial.specialEdition).trim().ifBlank { "Standard" },
                bodyConfig = obj.optString("bodyConfig", initial.bodyConfig).trim().ifBlank { initial.bodyConfig },
                visibleModifications = obj.optString("visibleModifications", initial.visibleModifications).trim().ifBlank { "Stock" },
                rarity = calibratedRarity,
                paintColor = paintColor,
                paintFinish = paintFinish,
                isRareOemPaint = rarePaint,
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
        val root = parseJsonObjectSafely(rawJson)
            ?: throw MalformedAiResponseException("AI detection returned unreadable JSON. Please retry.")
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
                val rawModel = obj.optString("model", "").trim()
                val rawTrim = obj.optString("trim", "Standard").trim().ifBlank { "Standard" }
                val (model, trim) = normalizeModelAndTrim(make, rawModel, rawTrim, category)
                if (isGenericOrBlank(make) || isGenericOrBlank(model)) continue

                val ymin = obj.optInt("ymin", 150).coerceIn(0, 990)
                val xmin = obj.optInt("xmin", 100).coerceIn(0, 990)
                val ymax = obj.optInt("ymax", 850).coerceIn(ymin + 10, 1000)
                val xmax = obj.optInt("xmax", 900).coerceIn(xmin + 10, 1000)
                if ((xmax - xmin) < 20 || (ymax - ymin) < 20) continue

                val makeConf = obj.optInt("manufacturerConfidence", 50).coerceIn(0, 100)
                val modelConf = obj.optInt("modelConfidence", 45).coerceIn(0, 100)
                if (makeConf < 35 || modelConf < 30) continue

                val rawRarity = RarityTier.fromLabel(obj.optString("rarity", "Common"))
                val calibratedRarity = applyCatalogRarityFloor(make, model, trim, rawRarity, category)

                val paintColor = obj.optString("paintColor", "").trim()
                val paintFinish = obj.optString("paintFinish", "").trim()
                val rarePaint = obj.optBoolean("isRareOemPaint", false) ||
                    GameCatalog.isRareOemPaintSpec(paintColor, paintFinish)

                val candidate = DetectedVehicleCandidate(
                    index = rawList.size,
                    box = BoundingBoxNorm(ymin = ymin, xmin = xmin, ymax = ymax, xmax = xmax),
                    manufacturer = make,
                    model = model,
                    generation = obj.optString("generation", "Unverified").trim().ifBlank {
                        if (category.equals("Horse", true)) "Equine" else "Unverified"
                    },
                    faceliftStatus = obj.optString("faceliftStatus", "Unknown").trim().ifBlank { "Unknown" },
                    yearRange = obj.optString("yearRange", "Unknown").trim().ifBlank { "Unknown" },
                    trim = trim,
                    specialEdition = obj.optString("specialEdition", "Standard").trim().ifBlank { "Standard" },
                    bodyConfig = obj.optString("bodyConfig", "Coupe/Sedan").trim().ifBlank { "Coupe/Sedan" },
                    visibleModifications = obj.optString("visibleModifications", "Stock").trim().ifBlank { "Stock" },
                    rarity = calibratedRarity,
                    paintColor = paintColor,
                    paintFinish = paintFinish,
                    isRareOemPaint = rarePaint,
                    manufacturerConfidence = makeConf,
                    modelConfidence = modelConf,
                    generationConfidence = obj.optInt("generationConfidence", 35).coerceIn(0, 100),
                    variantConfidence = obj.optInt("variantConfidence", 35).coerceIn(0, 100),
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
            val (model, trim) = normalizeModelAndTrim(make, raw.model.trim(), raw.trim.trim(), subjectCategory)
            if (isGenericOrBlank(make) || isGenericOrBlank(model)) return@mapNotNull null
            if ((raw.box.xmax - raw.box.xmin) < 20 || (raw.box.ymax - raw.box.ymin) < 20) return@mapNotNull null
            if (raw.manufacturerConfidence < 35 || raw.modelConfidence < 30) return@mapNotNull null
            val calibratedRarity = applyCatalogRarityFloor(make, model, trim, raw.rarity, subjectCategory)
            calibrateCandidateConfidence(
                raw.copy(
                    manufacturer = make,
                    model = model,
                    trim = trim,
                    rarity = calibratedRarity
                )
            )
        }

        val sortedList = cleaned.sortedByDescending { candidate ->
            val area = ((candidate.box.xmax - candidate.box.xmin) * (candidate.box.ymax - candidate.box.ymin)) / 1_000_000.0
            val centerX = (candidate.box.xmin + candidate.box.xmax) / 2000.0
            val centerY = (candidate.box.ymin + candidate.box.ymax) / 2000.0
            val centerScore = 1.0 - ((abs(centerX - 0.5) + abs(centerY - 0.55)) * 0.5).coerceIn(0.0, 0.5)
            (area * 60.0) + (centerScore * 20.0) + (candidate.modelConfidence * 0.20)
        }.mapIndexed { idx, c -> c.copy(index = idx) }

        val validCategory = isAcceptedSubjectCategory(subjectCategory)
        val hasConfirmedSubject = presentFlag && validCategory && sortedList.isNotEmpty()
        val finalRejection = when {
            hasConfirmedSubject -> ""
            rejection.isNotBlank() -> rejection
            subjectCategory == "Toy_Or_Diecast" -> "Detected a toy/die-cast model rather than a real subject."
            subjectCategory == "Unreadable_Blur" -> "Photo is too blurry or dark to reliably detect anything."
            !presentFlag || !validCategory -> "No car or bike detected in this photograph."
            else -> "Could not confidently identify any vehicle in the image. Try a clearer angle."
        }

        return MultiVehicleAnalysis(
            photoCondition = photoCondition,
            isVehiclePresent = hasConfirmedSubject,
            vehicles = if (hasConfirmedSubject) sortedList else emptyList(),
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
            val normMake = normalizeManufacturer(a.optString("manufacturer", ""))
            val (normModel, normTrim) = normalizeModelAndTrim(
                normMake,
                a.optString("model", "").trim(),
                a.optString("trim", "").trim()
            )
            AlternativeIdentification(
                manufacturer = normMake,
                model = normModel,
                generation = a.optString("generation", "").trim(),
                trim = normTrim,
                yearRange = a.optString("yearRange", "").trim(),
                confidence = a.optInt("confidence", 0).coerceIn(0, 100),
                reason = a.optString("reason", "").trim()
            )
        }
    }

    private fun calibrateCandidateConfidence(c: DetectedVehicleCandidate): DetectedVehicleCandidate {
        // Confidence is capped by evidence quality so a fluent model response cannot
        // turn a guess into a near-certain identification.
        val evidenceCount = c.visualEvidence
            .map { it.trim().lowercase() }
            .filter { it.length >= 4 }
            .distinct()
            .size
        val evidenceCap = when {
            evidenceCount == 0 -> 48
            evidenceCount == 1 -> 62
            evidenceCount == 2 -> 78
            evidenceCount == 3 -> 90
            else -> 96
        }

        val noteLower = c.uncertaintyNotes.lowercase()
        val severeUncertainty = listOf(
            "unclear", "uncertain", "ambiguous", "possible", "maybe", "cannot determine",
            "not visible", "not enough", "guess", "unreadable"
        ).any { it in noteLower }
        val imageQualityCap = when {
            severeUncertainty -> 68
            listOf("blur", "distant", "occlud", "obstruct", "dark", "low resolution", "glare")
                .any { it in noteLower } -> 76
            else -> 100
        }

        val boxArea = ((c.box.xmax - c.box.xmin).coerceAtLeast(0) *
            (c.box.ymax - c.box.ymin).coerceAtLeast(0)) / 1_000_000.0
        val distanceCap = when {
            boxArea < 0.015 -> 52
            boxArea < 0.04 -> 66
            boxArea < 0.08 -> 78
            else -> 100
        }
        val evidenceQualityCap = minOf(evidenceCap, imageQualityCap, distanceCap)
        val badgeMismatch = c.badgeMismatchWarning.isNotBlank() &&
            !c.badgeMismatchWarning.equals("none", ignoreCase = true)
        val hasCompetingCandidates = c.alternatives.isNotEmpty()
        val generationUnverified = c.generation.isBlank() ||
            c.generation.equals("unknown", ignoreCase = true) ||
            c.generation.equals("unverified", ignoreCase = true)

        return c.copy(
            manufacturerConfidence = c.manufacturerConfidence.coerceAtMost(evidenceQualityCap),
            modelConfidence = c.modelConfidence.coerceAtMost(
                minOf(evidenceQualityCap, if (hasCompetingCandidates) 88 else 100, if (badgeMismatch) 55 else 100)
            ),
            generationConfidence = c.generationConfidence.coerceAtMost(
                minOf(evidenceQualityCap, if (generationUnverified) 25 else 100)
            ),
            variantConfidence = c.variantConfidence.coerceAtMost(
                minOf(evidenceQualityCap, if (hasCompetingCandidates) 82 else 100, if (badgeMismatch) 55 else 100)
            )
        )
    }

    private fun applyCatalogRarityFloor(
        make: String,
        model: String,
        trim: String = "",
        raw: RarityTier,
        subjectCategory: String = "Automobile"
    ): RarityTier {
        val combined = "$model $trim".trim()
        val combinedLower = combined.lowercase()

        val catalogMatches = AutomotiveCatalog.entries.filter { entry ->
            entry.manufacturer.equals(make, ignoreCase = true) && (
                combined.contains(entry.model, ignoreCase = true) ||
                    entry.model.equals(model, ignoreCase = true) ||
                    entry.trims.any { t -> model.equals(t, ignoreCase = true) || trim.contains(t, ignoreCase = true) }
                )
        }
        val bestCatalogMatch = catalogMatches.maxByOrNull { entry ->
            val modelHitBonus = if (combined.contains(entry.model, ignoreCase = true)) 100 else 0
            modelHitBonus + entry.model.length
        }

        var floor = bestCatalogMatch?.rarity ?: RarityTier.COMMON

        val keywordFloor = when {
            subjectCategory.equals("Horse", ignoreCase = true) -> when {
                listOf("akhal-teke", "akhal teke", "marwari", "knapstrupper").any { it in combinedLower || make.contains(it, true) } -> RarityTier.EPIC
                listOf("arabian", "friesian", "andalusian", "lusitano", "lipizzaner", "gypsy vanner", "shire", "clydesdale", "percheron").any { it in combinedLower || make.contains(it, true) } -> RarityTier.RARE
                listOf("thoroughbred", "warmblood", "hanoverian", "morgan", "paso fino").any { it in combinedLower || make.contains(it, true) } -> RarityTier.UNCOMMON
                else -> RarityTier.COMMON
            }
            subjectCategory.equals("Motorcycle_Or_Bike", ignoreCase = true) -> when {
                listOf("superleggera", "h2r", "desmosedici", "hp4", "rc213v-s").any { it in combinedLower } -> RarityTier.LEGENDARY
                listOf("v4 r", "v4r", "ninja h2", "r1m", "m 1000 rr", "brutale 1000", "rush 1000", "f4", "rsv4 factory").any { it in combinedLower } -> RarityTier.EPIC
                listOf("panigale", "s 1000 rr", "zx-10r", "yzf-r1", "gsx-r1000", "hayabusa", "fireblade", "super duke", "streetfighter v4", "diavel", "speed triple", "s-works", "dogma").any { it in combinedLower } -> RarityTier.RARE
                else -> RarityTier.COMMON
            }
            else -> when {
                listOf("clk gtr", "f40", "f50", "enzo", "laferrari", "250 gto", "carrera gt", "918 spyder", "959", "chiron", "bolide", "jesko", "regera", "zonda", "huayra", "utopia", "valkyrie", "speedtail", "p1", "senna", "amg one", "daytona sp3", "veneno", "sian", "sián", "countach", "miura").any { it in combinedLower } -> RarityTier.ULTRA_RARE
                listOf("gt3 rs", "gt2 rs", "aventador svj", "sf90", "812 competizione", "murciélago", "murcielago", "599 gto", "black series").any { it in combinedLower } -> RarityTier.LEGENDARY
                listOf("gt3", "cls 63", "c 63", "e 63", "g 63", "s 63", "m4 csl", "m3 touring", "rs 6", "rs 7", "911 turbo s", "gt4 rs", "huracán", "huracan", "f8 tributo", "296 gtb", "488 pista", "458 speciale", "720s", "750s", "765lt", "r8 v10", "viper acr", "lfa", "nsx", "gtr nismo").any { it in combinedLower } -> RarityTier.EPIC
                listOf("competition", "m4", "m3", "m2", "m5", "m8", "x5 m", "x6 m", "cls 53", "a 45", "cla 45", "rs 3", "rs 4", "rs 5", "rs q8", "tt rs", "911", "corvette", "shelby", "gt500", "gt350", "hellcat", "demon", "type r", "nismo", "sti", "evo", "amg gt", "g-class", "g 500", "g 550").any { it in combinedLower } -> RarityTier.RARE
                else -> RarityTier.COMMON
            }
        }
        if (keywordFloor.sortWeight > floor.sortWeight) {
            floor = keywordFloor
        }
        return if (floor.sortWeight > raw.sortWeight) floor else raw
    }

    companion object {
        private val ACCEPTED_SUBJECT_CATEGORIES = setOf("Automobile", "Motorcycle_Or_Bike", "Horse")

        fun isAcceptedSubjectCategory(category: String?): Boolean {
            val clean = category.orEmpty().trim()
            return ACCEPTED_SUBJECT_CATEGORIES.any { it.equals(clean, ignoreCase = true) }
        }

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

        fun normalizeModelAndTrim(
            manufacturer: String,
            rawModel: String,
            rawTrim: String = "Standard",
            subjectCategory: String = "Automobile"
        ): Pair<String, String> {
            var model = rawModel.trim()
            var trim = rawTrim.trim().ifBlank { "Standard" }
            if (model.isBlank()) return "" to trim

            val makeLower = manufacturer.trim().lowercase()
            val modelLower = model.lowercase()
            val trimLower = trim.lowercase()

            if (makeLower == "bmw") {
                val baseM = model
                    .replace(Regex("\\s*\\((?:E30|E36|E46|E90|E92|E39|E60|E60\\s+V10|F80|F82|F87|F90|G80|G82|G87|G90)\\)", RegexOption.IGNORE_CASE), "")
                    .trim()
                val isBaseM = baseM.equals("M2", true) || baseM.equals("M3", true) ||
                    baseM.equals("M4", true) || baseM.equals("M5", true) ||
                    baseM.equals("M8", true) || baseM.equals("X5 M", true) ||
                    baseM.equals("X6 M", true)
                if (isBaseM) {
                    model = when {
                        "csl" in trimLower -> "$baseM CSL"
                        "gts" in trimLower -> "$baseM GTS"
                        baseM.equals("M3", true) && "touring" in trimLower -> "M3 Touring"
                        "competition" in trimLower -> "$baseM Competition"
                        Regex("\\bcs\\b").containsMatchIn(trimLower) -> "$baseM CS"
                        else -> baseM
                    }
                } else if (Regex("^M4\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(baseM)) {
                    model = "M4 Competition"
                } else if (Regex("^M3\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(baseM)) {
                    model = "M3 Competition"
                } else if (Regex("^M2\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(baseM)) {
                    model = "M2 Competition"
                } else if (Regex("^M5\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(baseM)) {
                    model = "M5 Competition"
                } else if (Regex("^M8\\s+Competition.*$", RegexOption.IGNORE_CASE).matches(baseM)) {
                    model = "M8 Competition"
                }
            }

            if (makeLower == "porsche") {
                if (model.equals("911", true)) {
                    model = when {
                        "gt3 rs" in trimLower -> "911 GT3 RS"
                        "gt2 rs" in trimLower -> "911 GT2 RS"
                        "gt3" in trimLower -> "911 GT3"
                        "turbo" in trimLower -> "911 Turbo"
                        "dakar" in trimLower -> "911 Dakar"
                        else -> "911 Carrera"
                    }
                } else if (model.equals("911 Turbo (964)", true) || model.equals("911 Turbo S", true)) {
                    if (model.equals("911 Turbo S", true) && trim.equals("Standard", true)) {
                        trim = "Turbo S"
                    }
                    model = "911 Turbo"
                }
            }

            if (makeLower == "nissan" && Regex(".*skyline\\s+gt-?r.*", RegexOption.IGNORE_CASE).matches(modelLower)) {
                model = "Skyline GT-R"
            }

            if (makeLower == "toyota" && (modelLower == "gr supra" || Regex("^supra\\s*\\(.*\\)$", RegexOption.IGNORE_CASE).matches(modelLower))) {
                model = "Supra"
            }

            if (makeLower == "honda" && Regex("^nsx\\s*\\(.*\\)$", RegexOption.IGNORE_CASE).matches(modelLower)) {
                model = "NSX"
            }

            if (makeLower == "ford" && Regex("^gt\\s*\\(.*\\)$", RegexOption.IGNORE_CASE).matches(modelLower)) {
                model = "GT"
            }

            if (makeLower.startsWith("mercedes")) {
                val combined = "$model $trim".lowercase()
                val hasSpecialAmgNumber = Regex("(?:^|\\D)(63|55|53|45|65|680)(?:\\D|$)").containsMatchIn(modelLower) ||
                    (Regex("(?:^|\\D)(63|55|53|45|65|680)(?:\\D|$)").containsMatchIn(trimLower) && !trimLower.equals("amg line", true))
                val hasSpecialAmgKeyword = listOf(
                    "amg", "maybach", "gtr", "gt r", "sls", "slr", "190e", "300 sl", "300 sel", "500e", "black series", "amg one", "project one"
                ).any { it in modelLower || (it in trimLower && !trimLower.equals("amg line", true)) }
                val hasSpecialAmg = (hasSpecialAmgNumber || hasSpecialAmgKeyword) &&
                    !(trimLower.equals("amg line", true) && !hasSpecialAmgNumber && !modelLower.contains("amg"))

                if (hasSpecialAmg) {
                    when {
                        "cls 63" in combined || "cls63" in combined -> model = "CLS 63 AMG"
                        "cls 53" in combined || "cls53" in combined -> model = "CLS 53 AMG"
                        "c 63" in combined || "c63" in combined -> model = "C 63 AMG"
                        "e 63" in combined || "e63" in combined -> model = "E 63 S AMG"
                        "e 55" in combined || "e55" in combined -> model = "E 55 AMG"
                        "g 63" in combined && "6x6" !in combined -> model = "G 63 AMG"
                        "s 63" in combined || "s63" in combined -> model = "S 63 AMG"
                        "a 45" in combined || "a45" in combined -> model = "A 45 S AMG"
                        "cla 45" in combined || "cla45" in combined -> model = "CLA 45 S AMG"
                    }
                } else {
                    val classModel = when {
                        Regex("^cls\\s*\\d{3}.*").matches(modelLower) -> "CLS-Class"
                        Regex("^cla\\s*\\d{3}.*").matches(modelLower) -> "CLA-Class"
                        Regex("^clk\\s*\\d{3}.*").matches(modelLower) -> "CLK-Class"
                        Regex("^cle\\s*\\d{3}.*").matches(modelLower) -> "CLE-Class"
                        Regex("^gla\\s*\\d{3}.*").matches(modelLower) -> "GLA-Class"
                        Regex("^glb\\s*\\d{3}.*").matches(modelLower) -> "GLB-Class"
                        Regex("^glc\\s*\\d{3}.*").matches(modelLower) -> "GLC-Class"
                        Regex("^gle\\s*\\d{3}.*").matches(modelLower) -> "GLE-Class"
                        Regex("^glk\\s*\\d{3}.*").matches(modelLower) -> "GLK-Class"
                        Regex("^gls\\s*\\d{3}.*").matches(modelLower) -> "GLS-Class"
                        Regex("^sl[kc]\\s*\\d{3}.*").matches(modelLower) -> "SLK / SLC-Class"
                        Regex("^cl\\s*\\d{3}.*").matches(modelLower) -> "CL-Class"
                        Regex("^sl\\s*\\d{3}.*").matches(modelLower) -> "SL-Class"
                        Regex("^a\\s*\\d{3}.*").matches(modelLower) -> "A-Class"
                        Regex("^b\\s*\\d{3}.*").matches(modelLower) -> "B-Class"
                        Regex("^c\\s*\\d{3}.*").matches(modelLower) -> "C-Class"
                        Regex("^e\\s*\\d{3}.*").matches(modelLower) -> "E-Class"
                        Regex("^g\\s*\\d{3}.*").matches(modelLower) -> "G-Class"
                        Regex("^s\\s*\\d{3}.*").matches(modelLower) -> "S-Class"
                        else -> null
                    }
                    if (classModel != null) {
                        if (trim.equals("Standard", true) || trim.isBlank()) {
                            trim = model
                        }
                        model = classModel
                    }
                }
            }

            if (!subjectCategory.equals("Horse", ignoreCase = true)) {
                val combined = "$model $trim"
                val exactEntry = AutomotiveCatalog.entries
                    .filter { it.manufacturer.equals(manufacturer, ignoreCase = true) }
                    .sortedByDescending { it.model.length }
                    .firstOrNull { entry ->
                        model.equals(entry.model, ignoreCase = true) ||
                            combined.equals(entry.model, ignoreCase = true)
                    }
                if (exactEntry != null) {
                    model = exactEntry.model
                }
            }

            return model to trim
        }

        fun hasConfirmedCar(analysis: MultiVehicleAnalysis?): Boolean {
            if (analysis == null) return false
            if (!analysis.isVehiclePresent) return false
            if (!isAcceptedSubjectCategory(analysis.subjectCategory)) return false
            val valid = analysis.vehicles.filter {
                !isGenericOrBlank(it.manufacturer) &&
                    !isGenericOrBlank(it.model) &&
                    it.manufacturerConfidence >= 35 &&
                    it.modelConfidence >= 30
            }
            return valid.isNotEmpty()
        }

        internal fun extractJsonObject(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) return trimmed
            val fenceStripped = trimmed
                .removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val start = fenceStripped.indexOf('{')
            val end = fenceStripped.lastIndexOf('}')
            return if (start >= 0 && end > start) {
                fenceStripped.substring(start, end + 1)
            } else {
                fenceStripped
            }
        }

        internal fun parseJsonObjectSafely(raw: String): JSONObject? {
            if (raw.isBlank()) return null
            val candidate = extractJsonObject(raw)
            return try {
                JSONObject(candidate)
            } catch (_: JSONException) {
                null
            }
        }
    }
}
