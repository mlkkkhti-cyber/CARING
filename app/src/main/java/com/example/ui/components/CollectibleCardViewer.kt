package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.CarKnowledgeEngine
import com.example.core.FeaturePrefs
import com.example.core.PosterGenerator
import com.example.core.StoryPosterExporter
import com.example.data.model.GameCatalog
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PushPin
import kotlinx.coroutines.launch
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import com.example.ui.viewmodel.DevelopState
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectibleCardViewerOverlay(
    item: VehicleSighting,
    userCoins: Long,
    developState: DevelopState,
    identifyingImportedId: String?,
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    spotterUsername: String = "Spotter",
    spotterLevel: Long = 1L,
    isWishlisted: Boolean = false,
    onToggleWishlist: (() -> Unit)? = null,
    onDevelopCar: () -> Unit,
    onDismissDevelopError: () -> Unit,
    onToggleFavorite: () -> Unit,
    onIdentifyImported: () -> Unit,
    onDeleteSighting: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val rarity = RarityTier.fromLabel(item.rarity)
    val hasStudioArt = item.studioPhotoBase64.isNotBlank()
    val isDeveloping = developState.developingSightingId == item.id
    val baseAccent = if (item.imported && !hasStudioArt) AmberWarning else rarity.color
    val skin = resolveCardSkinVisuals(activeCardSkin, item.craftedFoil, baseAccent)
    val accentColor = skin.accentColor

    val featurePrefs = remember(context) { FeaturePrefs.getInstance(context) }
    val proState by featurePrefs.state.collectAsState()
    val effectiveCoins = proState.effectiveCoins(userCoins)
    val scope = rememberCoroutineScope()
    var showingOriginalShot by remember(item.id, hasStudioArt) { mutableStateOf(!hasStudioArt) }
    var showBeforeAfterSlider by remember(item.id) { mutableStateOf(false) }
    var showBlueprint by remember(item.id) { mutableStateOf(false) }
    var showTelemetrySheet by remember(item.id) { mutableStateOf(false) }
    var showDeleteConfirm by remember(item.id) { mutableStateOf(false) }
    var shareBusy by remember(item.id) { mutableStateOf(false) }
    var viewerToast by remember(item.id) { mutableStateOf<String?>(null) }
    var appeared by remember { mutableStateOf(false) }
    val serialTag = remember(item.id, item.locationCity) {
        "#${(kotlin.math.abs(item.id.hashCode()) % 999 + 1).toString().padStart(4, '0')} ${item.locationCity.ifBlank { "GLOBAL" }.uppercase().take(12)}"
    }
    val prodNote = remember(item.rarity, item.model) { CarKnowledgeEngine.estimateProductionRarityNote(rarity, item.model) }
    val isPinnedGrail = proState.pinnedGrailSightingId == item.id

    LaunchedEffect(item.id) {
        appeared = true
    }

    val entranceScale by animateFloatAsState(
        targetValue = if (appeared || lowEndMode) 1f else 0.93f,
        animationSpec = if (lowEndMode) snap() else spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "cardViewerEntrance"
    )
    val flipRotation by animateFloatAsState(
        targetValue = if (hasStudioArt && showingOriginalShot) 180f else 0f,
        animationSpec = if (lowEndMode) snap() else tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "cardFlip"
    )

    val glowAlpha = if (!lowEndMode && (isDeveloping || hasStudioArt)) {
        val transition = rememberInfiniteTransition(label = "cardGlow")
        val pulse by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isDeveloping) 900 else 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowPulse"
        )
        pulse
    } else {
        0.72f
    }

    val caughtDate = item.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM dd yyyy", Locale.US).format(it).uppercase()
    } ?: "TODAY"
    val serialText = item.photoQualityScore.toString().padStart(3, '0')
    val displayStudioSide = hasStudioArt && flipRotation <= 90f
    val activePhotoBase64 = if (displayStudioSide) item.studioPhotoBase64 else item.photoBase64

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler {
            when {
                showTelemetrySheet -> showTelemetrySheet = false
                showDeleteConfirm -> showDeleteConfirm = false
                showBlueprint -> showBlueprint = false
                showBeforeAfterSlider -> showBeforeAfterSlider = false
                else -> onDismiss()
            }
        }

        CaringCarbonBackground(
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Coins badge on left + Machined X Close button on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = "Your coins",
                                tint = RarityLegendary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$effectiveCoins C",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    MachinedIconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("card_viewer_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close card viewer",
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Center Hero Collectible Card (scrollable so Slider & X-Ray never clip)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 400.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp)
                        .graphicsLayer {
                            scaleX = entranceScale
                            scaleY = entranceScale
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val outerModifier = if (lowEndMode) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 22.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = accentColor,
                                spotColor = accentColor
                            )
                    }

                    val skinBorder = if (!lowEndMode && skin.hasHoloSheen) {
                        BorderStroke(2.2.dp, skin.borderBrush)
                    } else {
                        BorderStroke(1.8.dp, accentColor.copy(alpha = glowAlpha))
                    }

                    CardHolderFrame(
                        holderId = activeCardHolder,
                        accentColor = accentColor,
                        compact = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            modifier = outerModifier
                                .border(
                                    skinBorder,
                                    RoundedCornerShape(24.dp)
                                )
                                .clip(RoundedCornerShape(24.dp))
                                .clickable(enabled = hasStudioArt && !isDeveloping) {
                                    showingOriginalShot = !showingOriginalShot
                                }
                                .testTag("collectible_card_frame"),
                            shape = RoundedCornerShape(24.dp),
                            color = palette.surface
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Top Hero Photo Canvas with 3D card flip between Studio Render & Original Shot
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.06f)
                                        .background(palette.background)
                                        .graphicsLayer {
                                            if (!lowEndMode && hasStudioArt) {
                                                rotationY = if (flipRotation <= 90f) flipRotation else flipRotation - 180f
                                                cameraDistance = 14f * density
                                            }
                                        }
                                ) {
                                    Base64VehicleImage(
                                        base64 = activePhotoBase64,
                                        contentDescription = "${item.manufacturer} ${item.displayModelTitle()}",
                                        contentScale = ContentScale.Crop,
                                        fullRes = true,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Top-left serial / quality pill (e.g. 348 / 097)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ObsidianBlack.copy(alpha = 0.80f),
                                        border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(12.dp)
                                    ) {
                                    Text(
                                        text = serialText,
                                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                                        color = PureWhiteBright,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }

                                // Subtle mode badge on top right when flipped or imported
                                if (displayStudioSide || item.imported) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ObsidianBlack.copy(alpha = 0.80f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (displayStudioSide) accentColor.copy(alpha = 0.8f) else AmberWarning.copy(alpha = 0.8f)
                                        ),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (displayStudioSide) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = accentColor,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                            Text(
                                                text = if (displayStudioSide) "STUDIO HERO" else "IMPORTED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.1.sp),
                                                color = if (displayStudioSide) PureWhiteBright else AmberWarning
                                            )
                                        }
                                    }
                                }

                                // Live Gemini Studio Rendering Overlay
                                if (isDeveloping) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(ObsidianBlack.copy(alpha = 0.76f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(20.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = accentColor,
                                                strokeWidth = 3.dp,
                                                modifier = Modifier.size(34.dp)
                                            )
                                            Text(
                                                text = "DEVELOPING STUDIO RENDER...",
                                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                                                color = PureWhiteBright,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "CARING AI Studio • Removing background clutter (20–50s)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TitaniumSilver,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }

                            // Rarity Bar + 7-Segment LED Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(accentColor.copy(alpha = 0.24f))
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rarity.label.uppercase().toCharArray().joinToString(" "),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, letterSpacing = 1.6.sp),
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                RaritySegmentMeter(rarity = rarity)
                            }

                            HorizontalDivider(thickness = 1.dp, color = accentColor.copy(alpha = 0.42f))

                            // Card Plate Body: Make + Bold Model + Hairline Divider + CAUGHT Date + CARING Emblem
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (lowEndMode) {
                                            Modifier.background(Color(0xFF151420).copy(alpha = 0.92f))
                                        } else {
                                            Modifier.background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        accentColor.copy(alpha = 0.14f),
                                                        Color(0xFF12131A)
                                                    )
                                                )
                                            )
                                        }
                                    )
                                    .padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = item.manufacturer.uppercase().toCharArray().joinToString(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.5.sp),
                                    color = TitaniumSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.displayModelTitle().ifBlank { "Vehicle" },
                                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                                    color = PureWhiteBright,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitleParts = listOfNotNull(
                                    item.generation.takeIf { it.isNotBlank() && !it.equals("Unverified", true) },
                                    item.trim.takeIf { it.isNotBlank() && !it.equals("Standard", true) && !it.equals("Uploaded Photo", true) }
                                )
                                if (subtitleParts.isNotEmpty()) {
                                    Text(
                                        text = subtitleParts.joinToString("  •  "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TitaniumMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (item.paintColor.isNotBlank() || item.craftedFoil) {
                                    val paintLabel = buildList {
                                        if (item.paintColor.isNotBlank()) {
                                            val fin = if (item.paintFinish.isNotBlank()) " (${item.paintFinish})" else ""
                                            add("Paint: ${item.paintColor}$fin")
                                        }
                                        if (item.craftedFoil) add("CRAFTED FOIL")
                                    }.joinToString("  •  ")
                                    Text(
                                        text = paintLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = skin.accentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(thickness = 1.dp, color = accentColor.copy(alpha = 0.30f))
                                Spacer(Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (item.imported) "IMPORTED" else "CAUGHT",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, letterSpacing = 1.4.sp),
                                                color = if (item.imported) AmberWarning else TitaniumMuted
                                            )
                                            Text(
                                                text = caughtDate,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.1.sp),
                                                color = TitaniumSilver
                                            )
                                        }
                                        CaringApexEmblem(
                                            modifier = Modifier.size(16.dp),
                                            tint = PureWhiteBright,
                                            sparkColor = accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Serial Number + Live Verified Badge + Production Rarity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = serialTag + if (!item.imported) " • LIVE ✓" else " • IMPORTED",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (!item.imported) com.example.ui.theme.EmeraldSuccess else AmberWarning,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = prodNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TitaniumMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Interactive Before/After Studio Slider (#13)
                    if (showBeforeAfterSlider && hasStudioArt) {
                        BeforeAfterSlider(
                            beforeBase64 = item.photoBase64,
                            afterBase64 = item.studioPhotoBase64,
                            contentDescription = "${item.manufacturer} ${item.model}",
                            modifier = Modifier.height(170.dp)
                        )
                    }

                    // Technical Blueprint X-Ray Spec Panel (#19)
                    if (showBlueprint) {
                        BlueprintSpecPanel(
                            sighting = item,
                            productionNote = prodNote,
                            serialLabel = serialTag
                        )
                    }

                    // Toggle Flip Hint + Pro Tools Strip (#13, #19, #46, #75, #97, #100)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasStudioArt) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (showBeforeAfterSlider) palette.accent.copy(alpha = 0.25f) else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (showBeforeAfterSlider) palette.accent else palette.border),
                                modifier = Modifier.weight(1f).tactilePress { showBeforeAfterSlider = !showBeforeAfterSlider }
                            ) {
                                Text("SLIDER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (showBlueprint) com.example.ui.theme.CyanTelemetry.copy(alpha = 0.22f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (showBlueprint) com.example.ui.theme.CyanTelemetry else palette.border),
                            modifier = Modifier.weight(1f).tactilePress { showBlueprint = !showBlueprint }
                        ) {
                            Text("X-RAY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isPinnedGrail) RarityLegendary.copy(alpha = 0.22f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (isPinnedGrail) RarityLegendary else palette.border),
                            modifier = Modifier.weight(1f).tactilePress {
                                val next = if (isPinnedGrail) "" else item.id
                                featurePrefs.setPinnedGrail(next)
                                viewerToast = if (next.isNotBlank()) "Pinned as your Profile Grail ★" else "Unpinned from Profile"
                            }
                        ) {
                            Text(if (isPinnedGrail) "PINNED" else "GRAIL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f).tactilePress(enabled = !shareBusy) {
                                shareBusy = true
                                scope.launch {
                                    val res = StoryPosterExporter.shareStoryOrPoster(context, item, spotterUsername, serialTag, isPoster = false)
                                    shareBusy = false
                                    res.onFailure { viewerToast = it.localizedMessage ?: "Story share failed." }
                                }
                            }
                        ) {
                            Text(if (shareBusy) "..." else "STORY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f).tactilePress(enabled = !shareBusy) {
                                shareBusy = true
                                scope.launch {
                                    val res = StoryPosterExporter.shareStoryOrPoster(context, item, spotterUsername, serialTag, isPoster = true)
                                    shareBusy = false
                                    res.onFailure { viewerToast = it.localizedMessage ?: "Poster export failed." }
                                }
                            }
                        ) {
                            Text("POSTER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f).tactilePress(enabled = !shareBusy) {
                                shareBusy = true
                                scope.launch {
                                    val res = StoryPosterExporter.shareInteractiveWebCard(context, item, spotterUsername, serialTag)
                                    shareBusy = false
                                    res.onFailure { viewerToast = it.localizedMessage ?: "Web card export failed." }
                                }
                            }
                        ) {
                            Text("WEB", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = PureWhite, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }

                    FloatingProToast(
                        message = viewerToast,
                        onDismiss = { viewerToast = null },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    if (hasStudioArt) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(enabled = !isDeveloping) { showingOriginalShot = !showingOriginalShot }
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                                .testTag("card_flip_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                tint = TitaniumSilver,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (showingOriginalShot) "T A P   F O R   H E R O   A R T" else "T A P   F O R   Y O U R   S H O T",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TitaniumSilver
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = developState.errorMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        developState.errorMessage?.let { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureWhite,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onDismissDevelopError) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = TitaniumSilver, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Circular Actions [Trash] [Pencil] [Star] + Wide White Pill CTA [DEVELOP THIS • 100 C] / [SHARE]
                Row(
                    modifier = Modifier
                        .widthIn(max = 400.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardActionCircleButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("card_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete sighting",
                            tint = TitaniumSilver,
                            modifier = Modifier.size(MachinedIconSizes.CardAction)
                        )
                    }

                    CardActionCircleButton(
                        onClick = { showTelemetrySheet = true },
                        modifier = Modifier.testTag("card_telemetry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "View telemetry and edit AI details",
                            tint = PureWhite,
                            modifier = Modifier.size(MachinedIconSizes.CardAction)
                        )
                    }

                    CardActionCircleButton(
                        onClick = onToggleFavorite,
                        highlighted = item.favorite,
                        highlightColor = RarityLegendary,
                        modifier = Modifier.testTag("card_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (item.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite sighting",
                            tint = if (item.favorite) RarityLegendary else PureWhite,
                            modifier = Modifier.size(MachinedIconSizes.CardAction)
                        )
                    }

                    if (onToggleWishlist != null) {
                        CardActionCircleButton(
                            onClick = onToggleWishlist,
                            highlighted = isWishlisted,
                            highlightColor = palette.accent,
                            modifier = Modifier.testTag("card_wishlist_button")
                        ) {
                            Icon(
                                imageVector = if (isWishlisted) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Toggle Grail Wishlist",
                                tint = if (isWishlisted) palette.accent else PureWhite,
                                modifier = Modifier.size(MachinedIconSizes.CardAction)
                            )
                        }
                    }

                    CardActionCircleButton(
                        onClick = {
                            PosterGenerator.shareVehiclePoster(
                                context = context,
                                sighting = item,
                                spotterUsername = spotterUsername,
                                spotterLevel = spotterLevel
                            )
                        },
                        modifier = Modifier.testTag("card_poster_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Export Story Poster PNG",
                            tint = PureWhite,
                            modifier = Modifier.size(MachinedIconSizes.CardAction)
                        )
                    }

                    Button(
                        onClick = {
                            PosterGenerator.shareVehiclePoster(
                                context = context,
                                sighting = item,
                                spotterUsername = spotterUsername,
                                spotterLevel = spotterLevel
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PureWhiteBright,
                            contentColor = ObsidianBlack,
                            disabledContainerColor = palette.innerTile,
                            disabledContentColor = TitaniumSilver
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .tactilePress()
                            .testTag("card_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "S H A R E",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Telemetry & Forensic Detail Sheet (Pencil Icon)
    if (showTelemetrySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTelemetrySheet = false },
            containerColor = palette.surfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VEHICLE TELEMETRY & AUDIT", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright)
                    Text(
                        text = if (item.imported) "0 XP • IMPORTED" else "+${item.xpAwarded} XP • +${item.coinsAwarded} C",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.imported) AmberWarning else RarityLegendary
                    )
                }

                Text(
                    text = "Generation: ${item.generation}  |  Years: ${item.yearEstimate}  |  Trim: ${item.trim}" +
                        (if (item.paintColor.isNotBlank()) "  |  Paint: ${item.paintColor} (${item.paintFinish.ifBlank { "OEM" }})" else ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceCard,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AI CONFIDENCE METERS", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                        ConfidenceMeterRow("Model Confidence", item.aiConfidenceModel.toInt())
                        ConfidenceMeterRow("Generation Confidence", item.aiConfidenceGeneration.toInt())
                        ConfidenceMeterRow("Variant / Trim Confidence", item.aiConfidenceVariant.toInt())
                        Text(
                            text = "Photo Quality: ${item.photoQualityScore}/100  •  dHash: ${item.perceptualHash}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumMuted
                        )
                    }
                }

                if (item.visualEvidence.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceCard,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("FORENSIC VISUAL EVIDENCE", style = MaterialTheme.typography.labelMedium, color = PureWhite)
                            Text(item.visualEvidence, style = MaterialTheme.typography.bodyMedium, color = TitaniumSilver)
                            if (item.researchSources.isNotBlank()) {
                                Text("Sources: ${item.researchSources}", style = MaterialTheme.typography.labelSmall, color = TitaniumMuted)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.surfaceElevated,
            title = { Text("REMOVE VEHICLE CARD?", style = MaterialTheme.typography.labelLarge, color = PureWhiteBright) },
            text = {
                Text(
                    "Remove ${item.manufacturer} ${item.displayModelTitle()} from your Garage?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TitaniumSilver
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteSighting()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("REMOVE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TitaniumSilver)
                }
            }
        )
    }
}

@Composable
private fun CardActionCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    highlightColor: Color = PureWhiteBright,
    content: @Composable () -> Unit
) {
    val palette = LocalCaringPalette.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .tactilePress(pressedScale = 0.91f, onClick = onClick),
        shape = CircleShape,
        color = palette.innerTile,
        border = BorderStroke(1.dp, if (highlighted) highlightColor else palette.borderHighlight)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
