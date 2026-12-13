package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.ImageProcessor
import com.example.data.model.AlternativeIdentification
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.CapturePipelineState
import com.example.ui.viewmodel.ImportDetectionState
import java.io.File

@Composable
fun CameraSpotScreen(
    captureState: CapturePipelineState,
    importState: ImportDetectionState,
    defaultShareLocation: Boolean,
    onBitmapCaptured: (android.graphics.Bitmap) -> Unit,
    onPhotoImported: (android.graphics.Bitmap) -> Unit,
    onDismissImportError: () -> Unit,
    onRotatePhoto: () -> Unit,
    onCropPhoto: (Float) -> Unit,
    onAnalyzePhoto: () -> Unit,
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
        userCorrected: Boolean,
        aiSuggestedName: String,
        locationCity: String,
        locationCountry: String,
        shareToDiscover: Boolean
    ) -> Unit,
    onResetCapture: () -> Unit,
    onNavigateToGarage: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant):
    // Uploaded gallery photos now pass through CARING AI detection before entering Garage as "Imported" (0 XP).
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            ImageProcessor.decodeAndOrientFromUri(context, it)?.let(onPhotoImported)
        }
    }

    if (captureState.analysis != null) {
        AiVerificationContent(
            state = captureState,
            defaultShareLocation = defaultShareLocation,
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

    // Photo Studio & Pre-AI Quality Audit Screen
    if (captureState.activeBitmap != null) {
        val bmp = captureState.activeBitmap
        val imgBmp = remember(bmp) { bmp.asImageBitmap() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Photography Studio", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                IconButton(onClick = onResetCapture) {
                    Icon(Icons.Default.Close, contentDescription = "Discard photo", tint = PureWhite)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(CarbonCard)
            ) {
                Image(
                    bitmap = imgBmp,
                    contentDescription = "Captured vehicle preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Rotate & Aspect Crop Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRotatePhoto,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rotate", color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(4f / 3f) },
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("4:3", color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(1f) },
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("1:1", color = PureWhite)
                }
            }

            // Quality & Perceptual Hash Assessment
            captureState.qualityReport?.let { q ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonCard,
                    border = BorderStroke(1.dp, GraphiteBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Photo Quality: ${q.score}/100", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("dHash: ${captureState.perceptualHash}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                        }
                        Text(
                            text = "${q.lightingCondition} • ${q.sharpnessLabel} • ${q.resolutionLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TitaniumSilver
                        )
                        Text(q.summaryTip, style = MaterialTheme.typography.bodyMedium, color = TitaniumMuted)
                    }
                }
            }

            if (captureState.duplicateMatch != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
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

            // Multi-Stage AI Pipeline Progress
            if (captureState.isAnalyzing) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CrimsonRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = CrimsonRed, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("CARING AI Engine Running...", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        val currentStep = captureState.currentStage?.stepNumber ?: 1
                        RecognitionStage.entries.forEach { stage ->
                            val done = stage.stepNumber < currentStep
                            val active = stage.stepNumber == currentStep
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = when {
                                        done -> EmeraldSuccess
                                        active -> CrimsonRed
                                        else -> GraphiteBorder
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stage.stepNumber}. ${stage.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (done || active) PureWhite else TitaniumMuted
                                )
                            }
                        }
                    }
                }
            }

            if (captureState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CrimsonRed)
                ) {
                    Text(
                        text = captureState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onAnalyzePhoto,
                enabled = !captureState.isAnalyzing,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("analyze_car_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Identify with CARING AI", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    // Full-screen CameraX Viewfinder + Photo Picker Fallback
    var flashOn by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lensToggleCount by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        if (hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(lifecycleOwner, useFrontCamera, flashOn, lensToggleCount) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val executor = ContextCompat.getMainExecutor(context)
                var provider: ProcessCameraProvider? = null
                cameraProviderFuture.addListener({
                    try {
                        provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val capture = ImageCapture.Builder()
                            .setFlashMode(if (flashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .build()
                        imageCapture = capture
                        val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        provider?.unbindAll()
                        provider?.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                    } catch (e: Exception) {
                        Log.e("CameraSpot", "CameraX bind failed", e)
                        cameraError = "Camera preview unavailable on this device. Use Upload Photo below."
                    }
                }, executor)
                onDispose {
                    runCatching { provider?.unbindAll() }
                }
            }

            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            // Precision automotive spotting reticle overlay
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val frameW = w * 0.84f
                val frameH = h * 0.44f
                val left = (w - frameW) / 2f
                val top = (h - frameH) / 2f
                val right = left + frameW
                val bottom = top + frameH
                val corner = 44f
                val stroke = 4f
                val reticleColor = CrimsonRed.copy(alpha = 0.85f)

                // Top-left
                drawLine(reticleColor, Offset(left, top), Offset(left + corner, top), stroke)
                drawLine(reticleColor, Offset(left, top), Offset(left, top + corner), stroke)
                // Top-right
                drawLine(reticleColor, Offset(right, top), Offset(right - corner, top), stroke)
                drawLine(reticleColor, Offset(right, top), Offset(right, top + corner), stroke)
                // Bottom-left
                drawLine(reticleColor, Offset(left, bottom), Offset(left + corner, bottom), stroke)
                drawLine(reticleColor, Offset(left, bottom), Offset(left, bottom - corner), stroke)
                // Bottom-right
                drawLine(reticleColor, Offset(right, bottom), Offset(right - corner, bottom), stroke)
                drawLine(reticleColor, Offset(right, bottom), Offset(right, bottom - corner), stroke)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(14.dp))
                Text("Spot Vehicles Live or Upload", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Grant camera access to photograph cars for full XP & rewards, or upload a car photo for AI verification into your Garage as Imported (0 XP).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Enable Camera Viewfinder", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top HUD Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, GraphiteBorder)
            ) {
                Text(
                    text = "AI SPOTTER CAM",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            if (hasCameraPermission) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = CircleShape, color = ObsidianBlack.copy(alpha = 0.72f)) {
                        IconButton(onClick = { flashOn = !flashOn }) {
                            Icon(
                                imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Toggle flash",
                                tint = if (flashOn) CrimsonRed else PureWhite
                            )
                        }
                    }
                    Surface(shape = CircleShape, color = ObsidianBlack.copy(alpha = 0.72f)) {
                        IconButton(onClick = {
                            useFrontCamera = !useFrontCamera
                            lensToggleCount++
                        }) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = PureWhite)
                        }
                    }
                }
            }
        }

        if (cameraError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBlack.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(cameraError!!, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.padding(14.dp))
            }
        }

        // Bottom Capture & Gallery Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(ObsidianBlack.copy(alpha = 0.78f))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    onDismissImportError()
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !importState.isDetecting,
                border = BorderStroke(1.dp, GraphiteBorder),
                modifier = Modifier.testTag("gallery_pick_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Upload photo", tint = PureWhite)
                Spacer(Modifier.width(6.dp))
                Text("Upload", color = PureWhite)
            }

            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .border(4.dp, PureWhite, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(CrimsonRed)
                        .clickable {
                            val capture = imageCapture ?: return@clickable
                            val outFile = File(context.cacheDir, "caring_spot_${System.currentTimeMillis()}.jpg")
                            val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                            capture.takePicture(
                                opts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        ImageProcessor.decodeAndOrientFromFile(outFile)?.let(onBitmapCaptured)
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        Log.e("CameraSpot", "Capture error", exception)
                                        cameraError = "Capture failed: ${exception.localizedMessage}"
                                    }
                                }
                            )
                        }
                        .testTag("camera_shutter_button")
                )
            } else {
                Spacer(Modifier.width(72.dp))
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonCard,
                border = BorderStroke(1.dp, GraphiteBorder)
            ) {
                Text(
                    text = "MULTI-CAR\nREADY",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonRed,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        if (importState.errorMessage != null && !importState.isDetecting) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonElevated,
                border = BorderStroke(1.5.dp, CrimsonRed),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 112.dp)
                    .testTag("import_detection_error_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "No Car Detected — Not Added to Garage",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrimsonRed,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = importState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite
                        )
                    }
                    IconButton(onClick = onDismissImportError) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss upload alert", tint = TitaniumSilver)
                    }
                }
            }
        }

        if (importState.isDetecting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CrimsonRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = CrimsonRed, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text("CARING AI Detecting Uploaded Car...", color = PureWhite, style = MaterialTheme.typography.titleMedium)
                        }
                        val currentStep = importState.currentStage?.stepNumber ?: 1
                        RecognitionStage.entries.forEach { stage ->
                            val done = stage.stepNumber < currentStep
                            val active = stage.stepNumber == currentStep
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = when {
                                        done -> EmeraldSuccess
                                        active -> CrimsonRed
                                        else -> GraphiteBorder
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${stage.stepNumber}. ${stage.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (done || active) PureWhite else TitaniumMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
