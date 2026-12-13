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
import androidx.compose.material.icons.filled.Bolt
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.ImageProcessor
import com.example.data.model.AlternativeIdentification
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.RecognitionStage
import com.example.ui.components.LocalLowEndMode
import com.example.ui.components.MachinedIconButton
import com.example.ui.components.MachinedPanel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.GraphiteSpecHighlight
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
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
    totalSpots: Long = 0L,
    userCoins: Long = 0L,
    weeklyCaptureCount: Long = 0L,
    weeklyCaptureLimit: Long = GameCatalog.WEEKLY_CAPTURE_LIMIT,
    weeklyResetCountdown: String = GameCatalog.formatWeeklyResetCountdown(),
    todayQuestTitle: String = "DAILY RECONNAISSANCE",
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
    val lowEndMode = LocalLowEndMode.current
    val weeklyLimitReached = weeklyCaptureCount >= weeklyCaptureLimit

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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            ImageProcessor.decodeAndOrientFromUri(
                context = context,
                uri = it,
                maxDimLimit = if (lowEndMode) 1280 else 2048
            )?.let(onPhotoImported)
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

    // Machined Photography Studio & Pre-AI Quality Audit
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
                    Text("FRAME CALIBRATION & AUDIT", style = MaterialTheme.typography.labelSmall, color = CrimsonRed)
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
                        .background(Color(0xFF0A0B0D))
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
                    border = BorderStroke(1.dp, GraphiteBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ROTATE", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(4f / 3f) },
                    border = BorderStroke(1.dp, GraphiteBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("4:3", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                }
                OutlinedButton(
                    onClick = { onCropPhoto(1f) },
                    border = BorderStroke(1.dp, GraphiteBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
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

            if (captureState.isAnalyzing) {
                MachinedPanel(cornerRadius = 18.dp, borderColor = CrimsonRed, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = CrimsonRed, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("CARING AI TELEMETRY...", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (done || active) PureWhite else TitaniumMuted
                                )
                            }
                        }
                    }
                }
            }

            if (captureState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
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
                colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("analyze_car_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CrimsonRed)
                Spacer(Modifier.width(8.dp))
                Text("IDENTIFY WITH CARING AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    // Minimalist Machined Viewfinder (Cloned from Revlo Camera Viewfinder + CARING HUD)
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
                        cameraError = "Camera preview unavailable. Use Upload below."
                    }
                }, executor)
                onDispose {
                    runCatching { provider?.unbindAll() }
                }
            }

            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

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
                    color = CrimsonRed.copy(alpha = 0.85f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(w / 2f, h / 2f)
                )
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
                Text("SPOT VEHICLES LIVE OR UPLOAD", style = MaterialTheme.typography.headlineSmall, color = PureWhiteBright, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Enable camera access to earn XP & Coins, or upload a car photo for AI verification into your Garage as Imported (0 XP).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhiteBright, contentColor = ObsidianBlack),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("ENABLE CAMERA VIEWFINDER", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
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
                        border = BorderStroke(1.dp, GraphiteBorder)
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
                        border = BorderStroke(1.dp, GraphiteBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("$userCoins", style = MaterialTheme.typography.labelMedium, color = PureWhiteBright)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianBlack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (weeklyLimitReached) CrimsonRed else GraphiteBorder)
                    ) {
                        Text(
                            text = "$weeklyCaptureCount/$weeklyCaptureLimit WK",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (weeklyLimitReached) CrimsonRed else TitaniumSilver,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                if (hasCameraPermission) {
                    MachinedIconButton(
                        onClick = {
                            useFrontCamera = !useFrontCamera
                            lensToggleCount++
                        }
                    ) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = PureWhite, modifier = Modifier.size(19.dp))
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
                        border = BorderStroke(1.dp, CrimsonRed),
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
                                color = CrimsonRed,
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
                border = BorderStroke(1.dp, CrimsonRed),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(cameraError!!, style = MaterialTheme.typography.bodyMedium, color = PureWhite, modifier = Modifier.padding(14.dp))
            }
        }

        // Bottom Controls Bar Floating Above the Navigation Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 28.dp, end = 28.dp, bottom = 104.dp),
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

            // Tactile Shutter Trigger (locked if 250/wk quota reached)
            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(ObsidianBlack.copy(alpha = 0.45f))
                        .border(2.5.dp, if (weeklyLimitReached) TitaniumMuted else PureWhiteBright, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (weeklyLimitReached) GraphiteBorder else CrimsonRed)
                        .clickable(enabled = !weeklyLimitReached) {
                            val capture = imageCapture ?: return@clickable
                            val outFile = File(context.cacheDir, "caring_spot_${System.currentTimeMillis()}.jpg")
                            val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                            capture.takePicture(
                                opts,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        ImageProcessor.decodeAndOrientFromFile(
                                            file = outFile,
                                            maxDimLimit = if (lowEndMode) 1280 else 2048
                                        )?.let(onBitmapCaptured)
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
                Spacer(Modifier.width(66.dp))
            }

            // Flash Toggle Square
            MachinedIconButton(onClick = { flashOn = !flashOn }) {
                Icon(
                    imageVector = if (flashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                    contentDescription = "Toggle flash",
                    tint = if (flashOn) CrimsonRed else PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (importState.errorMessage != null && !importState.isDetecting) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonElevated,
                border = BorderStroke(1.2.dp, CrimsonRed),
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
                            text = "No Car Detected — Not Added to Garage",
                            style = MaterialTheme.typography.titleSmall,
                            color = CrimsonRed,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                MachinedPanel(
                    cornerRadius = 20.dp,
                    borderColor = CrimsonRed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
