package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.os.SystemClock
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.DetectorMethod
import com.example.core.DeviceLocationHelper
import com.example.core.DevicePosition
import com.example.core.ImageProcessor
import com.example.data.ai.CarDetectorService
import com.example.data.catalog.AutomotiveCatalog
import com.example.data.model.AlternativeIdentification
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.MachinedActionButton
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedPanel
import com.example.ui.components.PhotoScanOverlay
import com.example.ui.components.tactilePress
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.CapturePipelineState
import com.example.ui.viewmodel.ImportDetectionState
import com.example.data.model.RecognitionStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.math.abs

private enum class FocusReticleState {
    AUTO_CONTINUOUS,
    FOCUSING,
    LOCKED,
    FAILED
}

@Composable
fun CameraSpotScreen(
    captureState: CapturePipelineState,
    importState: ImportDetectionState,
    shutterTrigger: Int = 0,
    detectorMethod: DetectorMethod = DetectorMethod.CROP_ENSEMBLE_38,
    defaultShareLocation: Boolean,
    hasCameraPermissionFromApp: Boolean = false,
    hasLocationPermission: Boolean = false,
    initialDevicePosition: DevicePosition? = null,
    onRequestStartupPermissions: () -> Unit = {},
    onLocationPermissionChanged: (Boolean) -> Unit = {},
    totalSpots: Long = 0L,
    userCoins: Long = 0L,
    userLevel: Long = 1L,
    userXp: Long = 0L,
    garage: List<VehicleSighting> = emptyList(),
    weeklyCaptureCount: Long = 0L,
    weeklyCaptureLimit: Long = GameCatalog.WEEKLY_CAPTURE_LIMIT,
    weeklyResetCountdown: String = GameCatalog.formatWeeklyResetCountdown(),
    todayQuestTitle: String = "DAILY RECONNAISSANCE",
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    wishlistModels: List<String> = emptyList(),
    spotterUsername: String = "Spotter",
    onBitmapCaptured: (android.graphics.Bitmap) -> Unit,
    onBurstCaptured: (List<android.graphics.Bitmap>) -> Unit = { frames -> frames.firstOrNull()?.let(onBitmapCaptured) },
    onPhotoImported: (android.graphics.Bitmap) -> Unit,
    onDismissImportError: () -> Unit,
    onRotatePhoto: () -> Unit,
    onCropPhoto: (Float) -> Unit,
    onAnalyzePhoto: () -> Unit,
    onAnalyzeWithGeminiFallback: () -> Unit = {},
    onManualVehicleSelected: (
        manufacturer: String,
        model: String,
        trim: String,
        yearEstimate: String,
        generation: String
    ) -> Unit = { _, _, _, _, _ -> },
    onSelectVehicle: (Int) -> Unit,
    onRunOnlineResearch: (Int) -> Unit,
    onApplyAlternative: (AlternativeIdentification) -> Unit,
    onReportIncorrectAi: (String, String, String) -> Unit,
    onSubmitSighting: (
        manufacturer: String,
        model: String,
        generation: String,
        yearEstimate: String,
        trim: String,
        rarity: RarityTier,
        paintColor: String,
        paintFinish: String,
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        latitude: Double?,
        longitude: Double?,
        shareToDiscover: Boolean
    ) -> Unit,
    onResetCapture: () -> Unit,
    onNavigateToGarage: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val uiScope = rememberCoroutineScope()
    val liveDetector = remember { CarDetectorService() }
    val weeklyLimitReached = weeklyCaptureCount >= weeklyCaptureLimit

    var cameraError by remember { mutableStateOf<String?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            hasCameraPermissionFromApp || DeviceLocationHelper.hasCameraPermission(context)
        )
    }

    LaunchedEffect(hasCameraPermissionFromApp) {
        if (hasCameraPermissionFromApp) {
            hasCameraPermission = true
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasCameraPermission = DeviceLocationHelper.hasCameraPermission(context)
        onLocationPermissionChanged(DeviceLocationHelper.hasLocationPermission(context))
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedUri ->
            uiScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    ImageProcessor.decodeAndOrientFromUri(
                        context = context,
                        uri = pickedUri,
                        maxDimLimit = if (lowEndMode) 1280 else 2048
                    )
                }
                if (decoded != null) {
                    cameraError = null
                    onPhotoImported(decoded)
                } else {
                    cameraError = "Could not read the selected photo. Pick a valid JPEG or PNG image."
                }
            }
        }
    }

    if (captureState.analysis != null) {
        AiVerificationContent(
            state = captureState,
            defaultShareLocation = defaultShareLocation,
            hasLocationPermission = hasLocationPermission,
            initialDevicePosition = initialDevicePosition,
            userLevel = userLevel,
            userXp = userXp,
            verifiedGarage = garage.filter { !it.imported },
            activeCardSkin = activeCardSkin,
            activeCardHolder = activeCardHolder,
            wishlistModels = wishlistModels,
            spotterUsername = spotterUsername,
            onSelectVehicle = onSelectVehicle,
            onRunOnlineResearch = onRunOnlineResearch,
            onApplyAlternative = onApplyAlternative,
            onReportIncorrectAi = onReportIncorrectAi,
            onSubmitSighting = onSubmitSighting,
            onDoneReset = onResetCapture,
            onNavigateToGarage = onNavigateToGarage
        )
        return
    }

    if (captureState.isAnalyzing && captureState.activeBitmap != null) {
        PhotoScanOverlay(
            bitmap = captureState.activeBitmap,
            statusLabel = when (captureState.currentStage) {
                RecognitionStage.PREPROCESSING -> "PREPARING PHOTO..."
                RecognitionStage.DETECTION -> "FINDING VEHICLES..."
                RecognitionStage.IDENTIFICATION -> "IDENTIFYING MAKE & MODEL..."
                RecognitionStage.WEB_RESEARCH -> "RESEARCHING VEHICLE DETAILS..."
                RecognitionStage.COMPLETE -> "SCAN COMPLETE"
                null -> "SCANNING..."
            },
            onCancel = onResetCapture
        )
        return
    }

    // Recovery & Calibration Studio (shown only when auto-scan fails/rejects or user adjusts framing)
    if (captureState.activeBitmap != null) {
        val bmp = captureState.activeBitmap
        val imgBmp = remember(bmp) { bmp.asImageBitmap() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("S T U D I O", style = MaterialTheme.typography.headlineSmall, color = PureWhiteBright)
                    Text("FRAME CALIBRATION & AUDIT", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
                MachinedIconButton(onClick = onResetCapture) {
                    Icon(Icons.Default.Close, contentDescription = "Discard photo", tint = PureWhite, modifier = Modifier.size(18.dp))
                }
            }

            MachinedPanel(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .background(palette.background)
                ) {
                    Image(
                        bitmap = imgBmp,
                        contentDescription = "Captured vehicle preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRotatePhoto,
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).tactilePress()
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ROTATE", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(4f / 3f) },
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).tactilePress()
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("4:3", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(1f) },
                    border = BorderStroke(1.dp, palette.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).tactilePress()
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("1:1", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
            }

            captureState.qualityReport?.let { q ->
                MachinedPanel(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("QUALITY: ${q.score}/100", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                            Text("dHash: ${captureState.perceptualHash}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                        }
                        Text(
                            text = "${q.lightingCondition} • ${q.sharpnessLabel} • ${q.resolutionLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver
                        )
                        Text(q.summaryTip, style = MaterialTheme.typography.bodySmall, color = TitaniumMuted)
                    }
                }
            }

            if (captureState.duplicateMatch != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning)
                ) {
                    Text(
                        text = "Duplicate Warning: This image closely matches '${captureState.duplicateMatch.manufacturer} ${captureState.duplicateMatch.model}' already in your garage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (captureState.errorMessage != null || captureState.isUnidentified) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, palette.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unidentified_car_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (captureState.missingRoboflowKey) {
                                "ROBOFLOW KEY REQUIRED"
                            } else {
                                "UNIDENTIFIED CAR"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accentBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = captureState.errorMessage ?: CarDetectorService.UNIDENTIFIED_MESSAGE,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PureWhiteBright,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (captureState.unidentifiedTopGuess != null) {
                            Text(
                                text = "Closest prediction: ${captureState.unidentifiedTopGuess} (${captureState.unidentifiedTopConfidence ?: 0}% confidence)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumSilver
                            )
                        }
                    }
                }
            }

            var showManualPicker by remember { mutableStateOf(false) }

            MachinedActionButton(
                text = "RETRY SCAN",
                onClick = onAnalyzePhoto,
                enabled = !captureState.isAnalyzing,
                leadingIcon = Icons.Default.AutoAwesome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("analyze_car_button")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showManualPicker = true },
                    border = BorderStroke(1.2.dp, palette.accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .tactilePress()
                        .testTag("manual_car_select_button")
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SELECT MANUALLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (detectorMethod == DetectorMethod.ROBOFLOW_UNIVERSE) {
                    OutlinedButton(
                        onClick = onAnalyzeWithGeminiFallback,
                        enabled = !captureState.isAnalyzing,
                        border = BorderStroke(1.dp, palette.borderHighlight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .tactilePress()
                            .testTag("gemini_fallback_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TitaniumSilver, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "TRY GEMINI AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showManualPicker) {
                ManualCarPickerSheet(
                    suggestedGuess = captureState.unidentifiedTopGuess.orEmpty(),
                    onDismiss = { showManualPicker = false },
                    onConfirm = { make, model, trim, year, gen ->
                        showManualPicker = false
                        onManualVehicleSelected(make, model, trim, year, gen)
                    }
                )
            }
        }
        return
    }

    // Minimalist Machined Viewfinder (Center dock Apex button acts as Shutter)
    var flashOn by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var lensToggleCount by remember { mutableIntStateOf(0) }
    var lastHandledTrigger by remember { mutableIntStateOf(shutterTrigger) }
    var burstProgress by remember { mutableIntStateOf(0) }
    var liveDetectionEnabled by remember { mutableStateOf(true) }
    var liveDetectionStatus by remember { mutableStateOf("LIVE AI READY") }
    var liveDetectionResult by remember { mutableStateOf("") }
    val liveDetectionBusy = remember { AtomicBoolean(false) }
    val lastLiveDetectionAt = remember { AtomicLong(0L) }

    // Camera Zoom & Focus telemetry state
    var minZoomRatio by remember { mutableFloatStateOf(1f) }
    var maxZoomRatio by remember { mutableFloatStateOf(1f) }
    var currentZoomRatio by remember { mutableFloatStateOf(1f) }
    var currentLinearZoom by remember { mutableFloatStateOf(0f) }
    var zoomAnimJob by remember { mutableStateOf<Job?>(null) }

    var focusStatus by remember { mutableStateOf(FocusReticleState.AUTO_CONTINUOUS) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var showFocusReticle by remember { mutableStateOf(false) }
    var focusTapNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(boundCamera, lifecycleOwner) {
        val cam = boundCamera
        if (cam == null) {
            minZoomRatio = 1f
            maxZoomRatio = 1f
            currentZoomRatio = 1f
            currentLinearZoom = 0f
            onDispose { }
        } else {
            val zoomLiveData = cam.cameraInfo.zoomState
            val observer = Observer<ZoomState> { zs ->
                minZoomRatio = zs.minZoomRatio
                maxZoomRatio = zs.maxZoomRatio
                currentZoomRatio = zs.zoomRatio
                currentLinearZoom = zs.linearZoom
            }
            zoomLiveData.observe(lifecycleOwner, observer)
            onDispose {
                zoomLiveData.removeObserver(observer)
            }
        }
    }

    LaunchedEffect(focusTapNonce) {
        if (focusTapNonce > 0) {
            delay(2_100L)
            showFocusReticle = false
            delay(1_900L)
            if (focusStatus != FocusReticleState.FOCUSING) {
                focusStatus = FocusReticleState.AUTO_CONTINUOUS
            }
        }
    }

    fun animateZoomTo(targetRatio: Float) {
        val cam = boundCamera ?: return
        val clamped = targetRatio.coerceIn(minZoomRatio, maxZoomRatio)
        zoomAnimJob?.cancel()
        zoomAnimJob = uiScope.launch {
            val anim = Animatable(currentZoomRatio)
            anim.animateTo(
                targetValue = clamped,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) {
                cam.cameraControl.setZoomRatio(value)
            }
        }
    }

    suspend fun captureSingleFrame(capture: ImageCapture, suffix: String): android.graphics.Bitmap? {
        val outFile = File(context.cacheDir, "caring_spot_${System.currentTimeMillis()}_$suffix.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
        val saved = suspendCancellableCoroutine<Boolean> { cont ->
            capture.takePicture(
                opts,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        if (cont.isActive) cont.resume(true)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        Log.e("CameraSpot", "Capture error", exception)
                        if (cont.isActive) cont.resume(false)
                    }
                }
            )
        }
        if (!saved) {
            runCatching { outFile.delete() }
            return null
        }
        return withContext(Dispatchers.IO) {
            try {
                ImageProcessor.decodeAndOrientFromFile(
                    file = outFile,
                    maxDimLimit = if (lowEndMode) 1280 else 2048
                )
            } finally {
                runCatching { outFile.delete() }
            }
        }
    }

    LaunchedEffect(shutterTrigger) {
        if (shutterTrigger > lastHandledTrigger) {
            lastHandledTrigger = shutterTrigger
            if (weeklyLimitReached || burstProgress > 0) return@LaunchedEffect
            if (!hasCameraPermission) {
                cameraPermissionLauncher.launch(
                    DeviceLocationHelper.missingStartupPermissions(context)
                        .ifEmpty { arrayOf(Manifest.permission.CAMERA) }
                )
                return@LaunchedEffect
            }
            val capture = imageCapture
            if (capture == null) {
                cameraError = "Camera initializing — please tap again."
                return@LaunchedEffect
            }
            cameraError = null
            if (detectorMethod == DetectorMethod.BURST_FUSION) {
                val frames = mutableListOf<android.graphics.Bitmap>()
                try {
                    for (idx in 1..3) {
                        burstProgress = idx
                        val frame = captureSingleFrame(capture, "burst$idx")
                        if (frame != null) frames += frame
                        if (idx < 3) delay(85L)
                    }
                } finally {
                    burstProgress = 0
                }
                if (frames.isNotEmpty()) {
                    onBurstCaptured(frames)
                } else {
                    cameraError = "Could not capture burst frames. Please try again."
                }
            } else {
                val decoded = captureSingleFrame(capture, "single")
                if (decoded != null) {
                    onBitmapCaptured(decoded)
                } else {
                    cameraError = "Capture failed — please hold steady and try again."
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (hasCameraPermission) {
            val previewView = remember(lowEndMode) {
                PreviewView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = if (lowEndMode) {
                        PreviewView.ImplementationMode.COMPATIBLE
                    } else {
                        PreviewView.ImplementationMode.PERFORMANCE
                    }
                }
            }

            DisposableEffect(lifecycleOwner, useFrontCamera, flashOn, lensToggleCount, liveDetectionEnabled) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                var provider: ProcessCameraProvider? = null
                var analysisExecutor: java.util.concurrent.ExecutorService? = null
                var disposed = false
                cameraError = null
                cameraProviderFuture.addListener({
                    if (disposed) return@addListener
                    try {
                        provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val effectiveFlash = if (!useFrontCamera && flashOn) {
                            ImageCapture.FLASH_MODE_ON
                        } else {
                            ImageCapture.FLASH_MODE_OFF
                        }
                        val capture = ImageCapture.Builder()
                            .setFlashMode(effectiveFlash)
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        imageCapture = capture
                        val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        provider?.unbindAll()
                        analysisExecutor = Executors.newSingleThreadExecutor()
                        val analysis = ImageAnalysis.Builder()
                            .setTargetResolution(android.util.Size(640, 480))
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                        if (liveDetectionEnabled && !useFrontCamera && liveDetector.isConfigured()) {
                            analysis.setAnalyzer(analysisExecutor!!) { imageProxy ->
                                val now = SystemClock.elapsedRealtime()
                                if (now - lastLiveDetectionAt.get() < 2_800L || !liveDetectionBusy.compareAndSet(false, true)) {
                                    imageProxy.close()
                                } else {
                                    lastLiveDetectionAt.set(now)
                                    val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                                    val rawFrameBitmap = try {
                                        imageProxy.toBitmap()
                                    } catch (e: Exception) {
                                        Log.w("CameraSpot", "Live frame conversion failed: ${e.message}")
                                        null
                                    } finally {
                                        imageProxy.close()
                                    }
                                    val frameBitmap = rawFrameBitmap?.let { raw ->
                                        if (rotationDegrees == 0) raw else {
                                            runCatching {
                                                ImageProcessor.rotateBitmap(raw, rotationDegrees.toFloat()).also { raw.recycle() }
                                            }.getOrElse { raw }
                                        }
                                    }
                                    if (frameBitmap == null) {
                                        liveDetectionBusy.set(false)
                                    } else {
                                        uiScope.launch {
                                            liveDetectionStatus = "ANALYZING FRAME"
                                            try {
                                                when (val result = liveDetector.detectCar(frameBitmap)) {
                                                    is com.example.data.ai.CarDetectionResult.Success -> {
                                                        liveDetectionStatus = "VEHICLE DETECTED"
                                                        liveDetectionResult = "${result.detectedCarName} • ${result.confidencePercent}%"
                                                    }
                                                    is com.example.data.ai.CarDetectionResult.Unidentified -> {
                                                        liveDetectionStatus = "SEARCHING FOR VEHICLE"
                                                        liveDetectionResult = result.topCandidateName?.let { "$it • ${result.topConfidencePercent ?: 0}%" }.orEmpty()
                                                    }
                                                    is com.example.data.ai.CarDetectionResult.Error -> {
                                                        liveDetectionStatus = if (result.isMissingApiKey) "ROBOFLOW KEY REQUIRED" else "LIVE AI UNAVAILABLE"
                                                        liveDetectionResult = result.message
                                                    }
                                                }
                                            } catch (e: Exception) {
                                                liveDetectionStatus = "LIVE AI RETRYING"
                                                liveDetectionResult = e.localizedMessage.orEmpty()
                                            } finally {
                                                runCatching { frameBitmap.recycle() }
                                                liveDetectionBusy.set(false)
                                            }
                                        }
                                    }
                                }
                            }
                            liveDetectionStatus = "LIVE AI ACTIVE"
                        } else {
                            liveDetectionStatus = when {
                                useFrontCamera -> "SWITCH TO REAR CAMERA FOR LIVE AI"
                                liveDetectionEnabled && !liveDetector.isConfigured() -> "ROBOFLOW KEY REQUIRED"
                                else -> "LIVE AI PAUSED"
                            }
                            liveDetectionResult = if (liveDetectionEnabled && !liveDetector.isConfigured()) {
                                "Add ROBOFLOW_API_KEY to enable live vehicle recognition."
                            } else ""
                        }
                        boundCamera = if (liveDetectionEnabled && !useFrontCamera && liveDetector.isConfigured()) {
                            try {
                                provider?.bindToLifecycle(lifecycleOwner, selector, preview, capture, analysis)
                            } catch (analysisError: Exception) {
                                Log.w("CameraSpot", "Live analysis use case unavailable; keeping photo camera active.", analysisError)
                                runCatching { analysis.clearAnalyzer() }
                                runCatching { analysisExecutor?.shutdown() }
                                liveDetectionStatus = "LIVE AI NOT SUPPORTED ON THIS CAMERA"
                                provider?.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                            }
                        } else {
                            provider?.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                        }
                    } catch (e: Exception) {
                        Log.e("CameraSpot", "CameraX bind failed", e)
                        cameraError = "Camera preview unavailable. Use Upload below."
                    }
                }, executor)
                onDispose {
                    disposed = true
                    imageCapture = null
                    boundCamera = null
                    runCatching { provider?.unbindAll() }
                    runCatching { analysisExecutor?.shutdown() }
                }
            }

            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            // Interactive Viewfinder Surface: Single-Tap Manual Focus + Multi-Touch Smooth Pinch Zoom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("camera_viewfinder_touch_surface")
                    .pointerInput(boundCamera, useFrontCamera) {
                        detectTapGestures { tapOffset ->
                            val cam = boundCamera ?: return@detectTapGestures
                            focusTapOffset = tapOffset
                            focusStatus = FocusReticleState.FOCUSING
                            showFocusReticle = true
                            focusTapNonce++
                            try {
                                val point = previewView.meteringPointFactory.createPoint(tapOffset.x, tapOffset.y)
                                val action = FocusMeteringAction.Builder(
                                    point,
                                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                )
                                    .setAutoCancelDuration(4, TimeUnit.SECONDS)
                                    .build()
                                val future = cam.cameraControl.startFocusAndMetering(action)
                                future.addListener({
                                    val locked = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
                                    focusStatus = if (locked) FocusReticleState.LOCKED else FocusReticleState.FAILED
                                }, ContextCompat.getMainExecutor(context))
                            } catch (e: Exception) {
                                Log.w("CameraSpot", "Manual focus unsupported/failed: ${e.message}")
                                focusStatus = FocusReticleState.FAILED
                            }
                        }
                    }
                    .pointerInput(boundCamera, minZoomRatio, maxZoomRatio) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    val zoomFactor = event.calculateZoom()
                                    if (abs(zoomFactor - 1f) > 0.002f) {
                                        val cam = boundCamera
                                        if (cam != null && maxZoomRatio > minZoomRatio) {
                                            zoomAnimJob?.cancel()
                                            val nextZoom = (currentZoomRatio * zoomFactor).coerceIn(minZoomRatio, maxZoomRatio)
                                            cam.cameraControl.setZoomRatio(nextZoom)
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            )

            // Rounded L-Bracket Aiming Reticle + Center Telemetry Dot
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val frameW = w * 0.62f
                val frameH = h * 0.28f
                val left = (w - frameW) / 2f
                val top = (h - frameH) / 2f
                val right = left + frameW
                val bottom = top + frameH
                val cornerLen = 36.dp.toPx()
                val arcRadius = 10.dp.toPx()
                val stroke = 2.dp.toPx()
                val reticleColor = PureWhite.copy(alpha = 0.55f)

                // Top-left bracket
                drawLine(reticleColor, Offset(left + arcRadius, top), Offset(left + cornerLen, top), stroke, cap = StrokeCap.Round)
                drawLine(reticleColor, Offset(left, top + arcRadius), Offset(left, top + cornerLen), stroke, cap = StrokeCap.Round)
                drawArc(reticleColor, 180f, 90f, false, Offset(left, top), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

                // Top-right bracket
                drawLine(reticleColor, Offset(right - cornerLen, top), Offset(right - arcRadius, top), stroke, cap = StrokeCap.Round)
                drawLine(reticleColor, Offset(right, top + arcRadius), Offset(right, top + cornerLen), stroke, cap = StrokeCap.Round)
                drawArc(reticleColor, 270f, 90f, false, Offset(right - arcRadius * 2, top), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

                // Bottom-left bracket
                drawLine(reticleColor, Offset(left + arcRadius, bottom), Offset(left + cornerLen, bottom), stroke, cap = StrokeCap.Round)
                drawLine(reticleColor, Offset(left, bottom - cornerLen), Offset(left, bottom - arcRadius), stroke, cap = StrokeCap.Round)
                drawArc(reticleColor, 90f, 90f, false, Offset(left, bottom - arcRadius * 2), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

                // Bottom-right bracket
                drawLine(reticleColor, Offset(right - cornerLen, bottom), Offset(right - arcRadius, bottom), stroke, cap = StrokeCap.Round)
                drawLine(reticleColor, Offset(right, bottom - cornerLen), Offset(right, bottom - arcRadius), stroke, cap = StrokeCap.Round)
                drawArc(reticleColor, 0f, 90f, false, Offset(right - arcRadius * 2, bottom - arcRadius * 2), Size(arcRadius * 2, arcRadius * 2), style = Stroke(stroke))

                // Tiny Center Aim Dot
                drawCircle(
                    color = palette.accent.copy(alpha = 0.85f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(w / 2f, h / 2f)
                )
            }

            // Animated Tap-to-Focus Reticle Overlay
            val targetReticleScale = when (focusStatus) {
                FocusReticleState.FOCUSING -> 1.24f
                FocusReticleState.LOCKED -> 0.94f
                else -> 1.0f
            }
            val reticleScale by animateFloatAsState(
                targetValue = if (showFocusReticle) targetReticleScale else 1.4f,
                animationSpec = if (lowEndMode) tween(80) else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                label = "focusReticleScale"
            )
            val reticleAlpha by animateFloatAsState(
                targetValue = if (showFocusReticle) 1f else 0f,
                animationSpec = tween(durationMillis = if (showFocusReticle) 140 else 320),
                label = "focusReticleAlpha"
            )
            val reticleCenter = focusTapOffset
            if (reticleCenter != null && reticleAlpha > 0.01f) {
                val ringColor = when (focusStatus) {
                    FocusReticleState.LOCKED -> EmeraldSuccess
                    FocusReticleState.FAILED -> AmberWarning
                    else -> PureWhiteBright
                }.copy(alpha = reticleAlpha)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val halfBox = 34.dp.toPx() * reticleScale
                    val seg = 11.dp.toPx() * reticleScale
                    val strokeW = 2.2.dp.toPx()
                    val cx = reticleCenter.x
                    val cy = reticleCenter.y
                    val l = cx - halfBox
                    val t = cy - halfBox
                    val r = cx + halfBox
                    val b = cy + halfBox

                    // Outer corner ticks
                    drawLine(ringColor, Offset(l, t), Offset(l + seg, t), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(l, t), Offset(l, t + seg), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(r - seg, t), Offset(r, t), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(r, t), Offset(r, t + seg), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(l, b), Offset(l + seg, b), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(l, b - seg), Offset(l, b), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(r - seg, b), Offset(r, b), strokeW, cap = StrokeCap.Round)
                    drawLine(ringColor, Offset(r, b - seg), Offset(r, b), strokeW, cap = StrokeCap.Round)

                    // Center AF precision ring
                    drawCircle(
                        color = ringColor.copy(alpha = reticleAlpha * 0.7f),
                        radius = 4.dp.toPx(),
                        center = reticleCenter,
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(14.dp))
                Text("SPOT VEHICLES LIVE OR UPLOAD", style = MaterialTheme.typography.headlineSmall, color = PureWhiteBright, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Enable camera access to earn XP & Coins, or upload a car photo for AI verification into your Garage as Imported (0 XP).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                MachinedActionButton(
                    text = "ENABLE CAMERA VIEWFINDER",
                    onClick = {
                        val missing = DeviceLocationHelper.missingStartupPermissions(context)
                        if (missing.isNotEmpty()) {
                            cameraPermissionLauncher.launch(missing)
                        } else {
                            onRequestStartupPermissions()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Top Viewfinder Telemetry Bar (Camera Counter + Coins + Flash/Flip)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = TitaniumSilver, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("$totalSpots", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$userCoins", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (weeklyLimitReached) palette.accent else palette.border)
                    ) {
                        Text(
                            text = "$weeklyCaptureCount/$weeklyCaptureLimit WK",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weeklyLimitReached) palette.accent else TitaniumSilver,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                if (hasCameraPermission) {
                    MachinedIconButton(
                        onClick = {
                            val nextFront = !useFrontCamera
                            useFrontCamera = nextFront
                            if (nextFront) flashOn = false
                            lensToggleCount++
                        }
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = PureWhite, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Centered TODAY'S QUEST Prompt above Reticle (or Weekly Limit Alert)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (weeklyLimitReached) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBlack.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, palette.accent),
                        modifier = Modifier.testTag("weekly_limit_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "WEEKLY CAPTURE LIMIT REACHED ($weeklyCaptureCount/$weeklyCaptureLimit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "RESETS MONDAY AT 00:00 ($weeklyResetCountdown)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = PureWhiteBright,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Text(
                        text = "TODAY'S QUEST",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumSilver
                    )
                    Text(
                        text = todayQuestTitle.uppercase(),
                        style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 2.5.sp),
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "+120 XP  •  RESETS IN $weeklyResetCountdown",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            }
        }

        if (cameraError != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBlack.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, palette.accent),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(cameraError!!, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.padding(14.dp))
            }
        }

        // Live AI recognition status and one-tap pause/resume control.
        if (hasCameraPermission) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianBlack.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, if (liveDetectionStatus == "VEHICLE DETECTED") EmeraldSuccess else palette.border),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 190.dp, start = 20.dp, end = 20.dp)
                    .fillMaxWidth(0.88f)
                    .testTag("live_ai_status_panel")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "Live AI scanner", tint = if (liveDetectionEnabled) palette.accentBright else TitaniumMuted, modifier = Modifier.size(17.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(liveDetectionStatus, style = MaterialTheme.typography.labelSmall, color = if (liveDetectionStatus == "VEHICLE DETECTED") EmeraldSuccess else PureWhiteBright, fontWeight = FontWeight.Bold)
                        Text(liveDetectionResult.ifBlank { "Point the rear camera at a car" }, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TitaniumSilver, maxLines = 2)
                        Text("Live frames are sent to Roboflow while this is enabled.", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TitaniumMuted, maxLines = 1)
                    }
                    TextButton(onClick = {
                        liveDetectionEnabled = !liveDetectionEnabled
                        liveDetectionStatus = if (liveDetectionEnabled) "STARTING LIVE AI" else "LIVE AI PAUSED"
                        if (!liveDetectionEnabled) liveDetectionResult = ""
                    }) {
                        Text(if (liveDetectionEnabled) "PAUSE" else "START", color = palette.accentBright, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Focus Mode & Active Detector Method Telemetry Strip
        if (hasCameraPermission) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 224.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val focusColor = when (focusStatus) {
                    FocusReticleState.LOCKED -> EmeraldSuccess
                    FocusReticleState.FOCUSING -> PureWhiteBright
                    FocusReticleState.FAILED -> AmberWarning
                    FocusReticleState.AUTO_CONTINUOUS -> TitaniumSilver
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianBlack.copy(alpha = 0.74f),
                    border = BorderStroke(
                        1.dp,
                        if (focusStatus == FocusReticleState.LOCKED) EmeraldSuccess else palette.border
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            boundCamera?.cameraControl?.cancelFocusAndMetering()
                            focusStatus = FocusReticleState.AUTO_CONTINUOUS
                            showFocusReticle = false
                        }
                        .testTag("camera_focus_mode_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = "Focus mode",
                            tint = focusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when (focusStatus) {
                                FocusReticleState.AUTO_CONTINUOUS -> "AF AUTO • TAP FOCUS"
                                FocusReticleState.FOCUSING -> "FOCUSING..."
                                FocusReticleState.LOCKED -> "AF LOCKED"
                                FocusReticleState.FAILED -> "AF RETRY"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = focusColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianBlack.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Text(
                        text = if (burstProgress > 0) "BURST $burstProgress/3" else if (liveDetectionEnabled) "LIVE AI • ${detectorMethod.badgeLabel}" else detectorMethod.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (burstProgress > 0) palette.accentBright else TitaniumSilver,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                val hasLoc = hasLocationPermission || DeviceLocationHelper.hasLocationPermission(context)
                val gpsLabel = when {
                    !hasLoc -> "ENABLE GPS"
                    initialDevicePosition?.city?.isNotBlank() == true -> initialDevicePosition.city.uppercase()
                    else -> "GPS READY"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianBlack.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, if (hasLoc) EmeraldSuccess.copy(alpha = 0.7f) else AmberWarning),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            if (!hasLoc) {
                                cameraPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                            }
                        }
                        .testTag("camera_gps_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location status",
                            tint = if (hasLoc) EmeraldSuccess else AmberWarning,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = gpsLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (hasLoc) EmeraldSuccess else AmberWarning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Smooth Zoom Control Capsule (Quick Optical Presets + Fluid Linear Zoom Slider)
        if (hasCameraPermission && maxZoomRatio > minZoomRatio) {
            val presets = remember(minZoomRatio, maxZoomRatio) {
                buildList {
                    if (minZoomRatio <= 0.75f) add(minZoomRatio)
                    add(1.0f)
                    if (maxZoomRatio >= 1.95f) add(2.0f)
                    if (maxZoomRatio >= 2.95f) add(3.0f)
                    if (maxZoomRatio >= 4.95f) add(5.0f)
                }.distinctBy { String.format(Locale.US, "%.1f", it) }
            }
            val displayZoom by animateFloatAsState(
                targetValue = currentZoomRatio,
                animationSpec = tween(durationMillis = 80),
                label = "zoomReadoutAnim"
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianBlack.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 166.dp)
                    .testTag("camera_zoom_panel")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1fx", displayZoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentBright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(38.dp)
                    )
                    Slider(
                        value = currentLinearZoom.coerceIn(0f, 1f),
                        onValueChange = { nextLinear ->
                            zoomAnimJob?.cancel()
                            currentLinearZoom = nextLinear
                            boundCamera?.cameraControl?.setLinearZoom(nextLinear.coerceIn(0f, 1f))
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = PureWhiteBright,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = TitaniumMuted.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("camera_zoom_slider")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        presets.take(3).forEach { preset ->
                            val isSelected = abs(currentZoomRatio - preset) < 0.16f
                            val label = if (preset < 1f) String.format(Locale.US, ".%.0f", preset * 10)
                            else "${preset.toInt()}x"
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { animateZoomTo(preset) }
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) palette.accent else palette.surfaceElevated.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, if (isSelected) PureWhiteBright else palette.border),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = PureWhiteBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = burstProgress > 0,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianBlack.copy(alpha = 0.85f),
                border = BorderStroke(1.2.dp, palette.accent)
            ) {
                Text(
                    text = "CAPTURING BURST $burstProgress / 3",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhiteBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom Controls Bar Floating Above the Navigation Dock (Center dock Apex button fires shutter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 28.dp, end = 28.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Upload Gallery Icon Square (AI-detected before Garage!)
            MachinedIconButton(
                onClick = {
                    onDismissImportError()
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.testTag("gallery_pick_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Upload photo for AI detection", tint = PureWhite, modifier = Modifier.size(20.dp))
            }

            Text(
                text = when {
                    weeklyLimitReached -> "QUOTA REACHED"
                    burstProgress > 0 -> "HOLD STEADY..."
                    hasCameraPermission && detectorMethod == DetectorMethod.BURST_FUSION -> "TAP CENTER • 3X AUTO SCAN"
                    hasCameraPermission -> "TAP CENTER • AUTO SCAN ON"
                    else -> "CAMERA DISABLED"
                },
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = if (weeklyLimitReached) palette.accent else TitaniumSilver
            )

            // Flash Toggle Square
            MachinedIconButton(onClick = { flashOn = !flashOn }) {
                Icon(
                    imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Toggle flash",
                    tint = if (flashOn) palette.accent else PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (importState.errorMessage != null && !importState.isDetecting) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.2.dp, palette.accent),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 182.dp)
                    .testTag("import_detection_error_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Not Detected — Not Added to Garage",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(importState.errorMessage, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    }
                    IconButton(onClick = onDismissImportError) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss upload alert", tint = TitaniumSilver)
                    }
                }
            }
        }

        if (importState.isDetecting) {
            PhotoScanOverlay(
                bitmap = importState.pendingBitmap,
                statusLabel = "S C A N N I N G . . ."
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualCarPickerSheet(
    suggestedGuess: String,
    onDismiss: () -> Unit,
    onConfirm: (
        manufacturer: String,
        model: String,
        trim: String,
        yearEstimate: String,
        generation: String
    ) -> Unit
) {
    val palette = LocalCaringPalette.current
    val initialParsed = remember(suggestedGuess) {
        if (suggestedGuess.isNotBlank()) {
            CarDetectorService.parseDetectedMakeAndModel(suggestedGuess)
        } else {
            null
        }
    }
    var searchQuery by remember { mutableStateOf("") }
    var manufacturer by remember { mutableStateOf(initialParsed?.manufacturer.orEmpty()) }
    var model by remember { mutableStateOf(initialParsed?.model.orEmpty()) }
    var trim by remember { mutableStateOf(initialParsed?.trim ?: "Standard") }
    var yearEstimate by remember { mutableStateOf(initialParsed?.yearRange ?: "Unknown") }
    var generation by remember { mutableStateOf("Unverified") }

    val filteredCatalog = remember(searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val source = if (q.isBlank()) {
            AutomotiveCatalog.entries.take(16)
        } else {
            AutomotiveCatalog.entries.filter { entry ->
                entry.manufacturer.lowercase(Locale.US).contains(q) ||
                    entry.model.lowercase(Locale.US).contains(q) ||
                    entry.generation.lowercase(Locale.US).contains(q) ||
                    entry.trims.any { it.lowercase(Locale.US).contains(q) }
            }.take(20)
        }
        source
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MANUAL CAR SELECTION",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pick a catalog match or type exact Make & Model",
                        style = MaterialTheme.typography.bodySmall,
                        color = TitaniumMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close manual picker", tint = TitaniumSilver)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Cardex Make or Model") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TitaniumSilver) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_car_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = PureWhiteBright,
                    unfocusedTextColor = PureWhiteBright
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredCatalog.take(6).forEach { entry ->
                    val selected = manufacturer.equals(entry.manufacturer, ignoreCase = true) &&
                        model.equals(entry.model, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) palette.accent.copy(alpha = 0.18f) else palette.innerTile,
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                manufacturer = entry.manufacturer
                                model = entry.model
                                trim = entry.trims.firstOrNull() ?: "Standard"
                                generation = entry.generation.ifBlank { "Unverified" }
                                yearEstimate = entry.productionYears.ifBlank { "Unknown" }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (selected) palette.accentBright else TitaniumSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = "${entry.manufacturer} ${entry.model}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhiteBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${entry.productionYears} • ${entry.rarity.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted
                                    )
                                }
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = palette.accentBright, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.border)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Make (e.g. BMW)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_make_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhiteBright,
                        unfocusedTextColor = PureWhiteBright
                    )
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model (e.g. M4)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_model_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhiteBright,
                        unfocusedTextColor = PureWhiteBright
                    )
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = trim,
                    onValueChange = { trim = it },
                    label = { Text("Trim") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhiteBright,
                        unfocusedTextColor = PureWhiteBright
                    )
                )
                OutlinedTextField(
                    value = yearEstimate,
                    onValueChange = { yearEstimate = it },
                    label = { Text("Year") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhiteBright,
                        unfocusedTextColor = PureWhiteBright
                    )
                )
            }

            val canSubmit = manufacturer.trim().length >= 2 && model.trim().length >= 2
            MachinedActionButton(
                text = "CONFIRM VEHICLE",
                onClick = { onConfirm(manufacturer, model, trim, yearEstimate, generation) },
                enabled = canSubmit,
                accented = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_manual_car_button")
            )
        }
    }
}
