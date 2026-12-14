package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Garage
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.catalog.CatalogCategory
import com.example.data.model.LeagueTier
import com.example.data.model.RarityTier
import com.example.data.model.VehicleSighting
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val ROUTE_HOME = "home"
const val ROUTE_COLLECTION = "collection"
const val ROUTE_CAMERA = "camera"
const val ROUTE_EVENTS = "events"
const val ROUTE_RIVALS = "rivals"

object MachinedIconSizes {
    val Small = 16.dp
    val Toolbar = 18.dp
    val TopBar = 20.dp
    val CardAction = 20.dp
    val Dock = 22.dp
}

val LocalLowEndMode = compositionLocalOf { false }

/**
 * Tactile spring press modifier for smooth micro-interaction on buttons, chips, and cards.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    pressedScale: Float = 0.955f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val lowEndMode = LocalLowEndMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !lowEndMode) pressedScale else 1f,
        animationSpec = if (lowEndMode) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactilePressScale"
    )
    val base = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    if (onClick != null) {
        base.clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        base
    }
}

@Composable
fun MachinedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accented: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !lowEndMode) 0.96f else 1f,
        animationSpec = if (lowEndMode) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "actionBtnScale"
    )
    val containerBrush = when {
        !enabled -> Brush.linearGradient(listOf(Color(0xFF282B33), Color(0xFF20232A)))
        accented -> Brush.horizontalGradient(listOf(palette.accent, palette.accentBright))
        else -> Brush.verticalGradient(listOf(PureWhiteBright, Color(0xFFD5DAE3)))
    }
    val contentColor = when {
        !enabled -> TitaniumMuted
        accented -> PureWhiteBright
        else -> ObsidianBlack
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .background(containerBrush)
            .border(
                width = 1.dp,
                color = if (accented) PureWhiteBright.copy(alpha = 0.24f) else palette.borderHighlight,
                shape = RoundedCornerShape(999.dp)
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MachinedPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.surfaceCard,
        animationSpec = if (lowEndMode) snap() else tween(180),
        label = "pillBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.border,
        animationSpec = if (lowEndMode) snap() else tween(180),
        label = "pillBorder"
    )
    Surface(
        modifier = modifier.tactilePress(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PureWhiteBright else TitaniumSilver,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

/**
 * Full-bleed themed carbon background with a subtle diagonal perforated micro-dot weave.
 * In Low-End Performance Mode, skips the Canvas dot-matrix loop for zero overdraw.
 */
@Composable
fun CaringCarbonBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        if (!lowEndMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spacing = 11.dp.toPx()
                val dotRadius = 1.dp.toPx()
                var row = 0
                var y = 0f
                while (y < size.height) {
                    val xOffset = if (row % 2 == 0) 0f else spacing * 0.5f
                    var x = xOffset
                    while (x < size.width) {
                        drawCircle(
                            color = palette.dotColor,
                            radius = dotRadius,
                            center = Offset(x, y)
                        )
                        x += spacing
                    }
                    y += spacing * 0.72f
                    row++
                }
            }
        }
        content()
    }
}

/**
 * Machined dark gunmetal panel with specular top-edge sheen and crisp hairline border.
 */
@Composable
fun MachinedPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    highlightTop: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val resolvedBorder = borderColor ?: palette.border
    val shape = RoundedCornerShape(cornerRadius)

    val clickModifier = if (onClick != null) {
        if (lowEndMode) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier.tactilePress(pressedScale = 0.985f, onClick = onClick)
        }
    } else Modifier

    if (lowEndMode) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(palette.surfaceElevated, shape)
                .border(BorderStroke(1.dp, resolvedBorder), shape)
                .then(clickModifier),
            content = content
        )
    } else {
        val baseGradient = Brush.verticalGradient(
            listOf(
                palette.surfaceCard.copy(alpha = 0.96f),
                palette.surfaceElevated,
                palette.surface
            )
        )
        val borderBrush = if (highlightTop) {
            Brush.verticalGradient(
                listOf(
                    palette.borderHighlight,
                    resolvedBorder,
                    palette.surfaceElevated
                )
            )
        } else {
            Brush.linearGradient(listOf(resolvedBorder, resolvedBorder))
        }

        Box(
            modifier = modifier
                .clip(shape)
                .background(baseGradient, shape)
                .border(BorderStroke(1.dp, borderBrush), shape)
                .then(clickModifier),
            content = content
        )
    }
}

/**
 * Bespoke geometric CARING Apex Emblem ('C' speed-blade + telemetry spark).
 */
@Composable
fun CaringApexEmblem(
    modifier: Modifier = Modifier,
    tint: Color = ObsidianBlack,
    sparkColor: Color = LocalCaringPalette.current.accent
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.14f

        val cPath = Path().apply {
            moveTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.34f, h * 0.24f)
            lineTo(w * 0.18f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.76f)
            lineTo(w * 0.78f, h * 0.76f)
        }
        drawPath(
            path = cPath,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        drawLine(
            color = sparkColor,
            start = Offset(w * 0.44f, h * 0.50f),
            end = Offset(w * 0.84f, h * 0.50f),
            strokeWidth = stroke * 0.82f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Tactile 44-48dp square machined button used in TopBar & HUD controls.
 */
@Composable
fun MachinedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadgeDot: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalCaringPalette.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .tactilePress(pressedScale = 0.92f, onClick = onClick)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.verticalGradient(listOf(palette.surfaceCard, palette.surfaceElevated))
            )
            .border(1.dp, palette.borderHighlight.copy(alpha = 0.75f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        content()
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .border(1.dp, palette.background, CircleShape)
            )
        }
    }
}

/**
 * Matching 44dp height machined toolbar button (icon + label) that aligns flush next to MachinedIconButton.
 */
@Composable
fun MachinedToolbarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color = LocalCaringPalette.current.accent,
    leadingIcon: ImageVector? = null,
    label: String? = null,
    trailingIcon: ImageVector? = null
) {
    val palette = LocalCaringPalette.current
    val borderCol = if (highlighted) accentColor else palette.borderHighlight.copy(alpha = 0.75f)
    val contentTint = if (highlighted) accentColor else PureWhite
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .tactilePress(pressedScale = 0.94f, onClick = onClick)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.verticalGradient(listOf(palette.surfaceCard, palette.surfaceElevated))
            )
            .border(1.dp, borderCol, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = if (label == null) "Toolbar action" else null,
                    tint = contentTint,
                    modifier = Modifier.size(MachinedIconSizes.Toolbar)
                )
            }
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentTint,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = if (highlighted) accentColor else TitaniumMuted,
                    modifier = Modifier.size(MachinedIconSizes.Small)
                )
            }
        }
    }
}

/**
 * Framed 38dp square inner icon tile used in Shop, System cards, Notifications & Messages rows.
 */
@Composable
fun MachinedIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentDescription: String? = null,
    size: Dp = 38.dp,
    iconSize: Dp = MachinedIconSizes.TopBar
) {
    val palette = LocalCaringPalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(if (highlighted) tint.copy(alpha = 0.14f) else palette.innerTile)
            .border(
                width = 1.dp,
                color = if (highlighted) tint.copy(alpha = 0.72f) else palette.borderHighlight.copy(alpha = 0.55f),
                shape = RoundedCornerShape(11.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Shared Top Bar across main tabs:
 * Wide-tracked uppercase section title on the left + Messages, Notifications (crimson dot), and Profile initial square on the right.
 */
@Composable
fun CaringTopBar(
    title: String,
    userInitial: String,
    hasUnreadNotifications: Boolean = true,
    onOpenMessages: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val spacedTitle = title.trim().uppercase().toCharArray().joinToString(" ")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = spacedTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "CARING  •  AI TELEMETRY",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.accent
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MachinedIconButton(
                onClick = onOpenMessages,
                modifier = Modifier.testTag("topbar_messages_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Community Messages & Appeals",
                    tint = PureWhite,
                    modifier = Modifier.size(MachinedIconSizes.TopBar)
                )
            }
            MachinedIconButton(
                onClick = onOpenNotifications,
                showBadgeDot = hasUnreadNotifications,
                modifier = Modifier.testTag("topbar_notifications_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications & Updates",
                    tint = PureWhite,
                    modifier = Modifier.size(MachinedIconSizes.TopBar)
                )
            }
            MachinedIconButton(
                onClick = onOpenProfile,
                modifier = Modifier.testTag("nav_profile")
            ) {
                Text(
                    text = userInitial.take(1).uppercase().ifBlank { "C" },
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Floating machined capsule bottom navigation dock with elevated center CARING Apex button.
 */
@Composable
fun CaringBottomDock(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    hasClaimableEvents: Boolean = false,
    isShutterArmed: Boolean = false,
    isShutterEnabled: Boolean = true,
    onCenterClick: () -> Unit = { onNavigate(ROUTE_CAMERA) },
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Capsule bar
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surfaceElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, palette.borderHighlight.copy(alpha = 0.85f)),
            shadowElevation = if (lowEndMode) 0.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DockTabItem(
                    selected = currentRoute == ROUTE_HOME,
                    selectedIcon = Icons.Filled.Garage,
                    unselectedIcon = Icons.Outlined.Garage,
                    contentDescription = "Garage",
                    onClick = { onNavigate(ROUTE_HOME) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_home")
                )
                DockTabItem(
                    selected = currentRoute == ROUTE_COLLECTION,
                    selectedIcon = Icons.Filled.Style,
                    unselectedIcon = Icons.Outlined.Style,
                    contentDescription = "Cardex",
                    onClick = { onNavigate(ROUTE_COLLECTION) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_collection")
                )

                // Spacer reserved for elevated center floating button
                Spacer(modifier = Modifier.width(74.dp))

                DockTabItem(
                    selected = currentRoute == ROUTE_EVENTS,
                    selectedIcon = Icons.Filled.Flag,
                    unselectedIcon = Icons.Outlined.Flag,
                    contentDescription = "Events",
                    showDot = hasClaimableEvents,
                    onClick = { onNavigate(ROUTE_EVENTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_events")
                )
                DockTabItem(
                    selected = currentRoute == ROUTE_RIVALS,
                    selectedIcon = Icons.Filled.Groups,
                    unselectedIcon = Icons.Outlined.Groups,
                    contentDescription = "Rivals",
                    onClick = { onNavigate(ROUTE_RIVALS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_rivals")
                )
            }
        }

        // Elevated center machined circular Spotter / Shutter emblem button
        val cameraSelected = currentRoute == ROUTE_CAMERA
        val emblemScale by animateFloatAsState(
            targetValue = if (cameraSelected && !lowEndMode) 1.07f else 1f,
            animationSpec = if (lowEndMode) snap() else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "cameraBtnScale"
        )
        val centerFill = when {
            isShutterArmed && isShutterEnabled -> Brush.radialGradient(
                listOf(palette.accent, palette.accent.copy(alpha = 0.8f))
            )
            isShutterArmed && !isShutterEnabled -> Brush.linearGradient(
                listOf(palette.surfaceCard, palette.innerTile)
            )
            lowEndMode -> Brush.linearGradient(listOf(Color(0xFFE8EAEE), Color(0xFFD0D4DC)))
            else -> Brush.radialGradient(
                listOf(
                    if (cameraSelected) PureWhiteBright else Color(0xFFECEEF2),
                    Color(0xFFC4C8D0)
                )
            )
        }
        Box(
            modifier = Modifier
                .offset(y = (-6).dp)
                .graphicsLayer {
                    scaleX = emblemScale
                    scaleY = emblemScale
                }
                .size(66.dp)
                .tactilePress(
                    enabled = !isShutterArmed || isShutterEnabled,
                    pressedScale = 0.91f,
                    onClick = onCenterClick
                )
                .clip(CircleShape)
                .background(centerFill)
                .border(
                    width = if (cameraSelected) 3.dp else 2.dp,
                    color = when {
                        isShutterArmed && isShutterEnabled -> PureWhiteBright
                        cameraSelected -> palette.accent
                        else -> palette.borderHighlight
                    },
                    shape = CircleShape
                )
                .testTag("nav_camera"),
            contentAlignment = Alignment.Center
        ) {
            CaringApexEmblem(
                modifier = Modifier.size(32.dp),
                tint = if (isShutterArmed) PureWhiteBright else ObsidianBlack,
                sparkColor = if (isShutterArmed && isShutterEnabled) ObsidianBlack else palette.accent
            )
        }
    }
}

@Composable
private fun DockTabItem(
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    showDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.surfaceCard else Color.Transparent,
        animationSpec = if (lowEndMode) snap() else tween(200),
        label = "dockTabBg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !lowEndMode) 1.08f else 1f,
        animationSpec = if (lowEndMode) snap() else spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "dockIconScale"
    )
    Box(
        modifier = modifier
            .height(50.dp)
            .tactilePress(pressedScale = 0.92f, onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) palette.borderHighlight else Color.Transparent,
                shape = RoundedCornerShape(18.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = contentDescription,
            tint = if (selected) PureWhiteBright else TitaniumMuted,
            modifier = Modifier
                .size(MachinedIconSizes.Dock)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        if (showDot && !selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 16.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .width(16.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
            )
        }
    }
}

/**
 * Tactile dark capsule segmented toggle (used for SETS | MAKES | ALL and FEED | BOARD | CREWS).
 */
@Composable
fun <T> SegmentedCapsuleTabs(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val bg by animateColorAsState(
                    targetValue = if (isSelected) palette.surfaceCard else Color.Transparent,
                    animationSpec = if (lowEndMode) snap() else tween(180),
                    label = "segTabBg"
                )
                val borderCol by animateColorAsState(
                    targetValue = if (isSelected) palette.borderHighlight else Color.Transparent,
                    animationSpec = if (lowEndMode) snap() else tween(180),
                    label = "segTabBorder"
                )
                Box(
                    modifier = Modifier
                        .tactilePress(pressedScale = 0.95f) { onSelect(option) }
                        .clip(RoundedCornerShape(999.dp))
                        .background(bg)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = borderCol,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) PureWhiteBright else TitaniumMuted,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Circular segmented LED tick gauge around the player's current level.
 */
@Composable
fun CircularTickLevelGauge(
    level: Long,
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val targetProgress = progress.coerceIn(0f, 1f)
    val clamped by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (lowEndMode) snap() else tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "gaugeProgress"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val center = Offset(w / 2f, w / 2f)
            val outerRadius = w * 0.48f
            val innerRadius = w * 0.37f

            drawCircle(
                color = palette.background,
                radius = outerRadius,
                center = center
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(palette.borderHighlight, palette.innerTile)),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            val totalTicks = 28
            val litTicks = (clamped * totalTicks).toInt().coerceAtLeast(if (clamped > 0f) 1 else 0)
            for (i in 0 until totalTicks) {
                val angleDeg = -90.0 + (i.toDouble() / totalTicks) * 360.0
                val rad = angleDeg * PI / 180.0
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val start = Offset(center.x + innerRadius * cosA, center.y + innerRadius * sinA)
                val end = Offset(center.x + (outerRadius - 5.dp.toPx()) * cosA, center.y + (outerRadius - 5.dp.toPx()) * sinA)
                val isLit = i < litTicks
                val tickColor = when {
                    !isLit -> palette.innerTile
                    i == litTicks - 1 -> palette.accent
                    else -> PureWhiteBright
                }
                drawLine(
                    color = tickColor,
                    start = start,
                    end = end,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$level",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                color = PureWhiteBright,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "L V",
                style = MaterialTheme.typography.labelSmall,
                color = TitaniumMuted
            )
        }
    }
}

/**
 * 7-segment horizontal rarity LED meter matching the collectible cards.
 */
@Composable
fun RaritySegmentMeter(
    rarity: RarityTier,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..7) {
            val active = i <= rarity.segmentCount
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (active) rarity.color else rarity.color.copy(alpha = 0.22f))
            )
        }
    }
}

/**
 * Machined Collectible Vehicle Card (cloned from Revlo collectible cards with CARING rarity, STUDIO hero showcase, & telemetry polish).
 */
@Composable
fun CollectibleCarCard(
    sighting: VehicleSighting,
    duplicateCount: Int = 1,
    serialLabel: String? = null,
    activeCardSkin: String = "skin_carbon",
    activeCardHolder: String = "holder_sleeve",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowEndMode = LocalLowEndMode.current
    val palette = LocalCaringPalette.current
    val rarity = RarityTier.fromLabel(sighting.rarity)
    val isDeveloped = sighting.studioPhotoBase64.isNotBlank()
    val baseAccent = if (sighting.imported && !isDeveloped) AmberWarning else rarity.color
    val skin = resolveCardSkinVisuals(activeCardSkin, sighting.craftedFoil, baseAccent)
    val accentColor = skin.accentColor
    val dateLabel = sighting.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM d", Locale.US).format(it).uppercase()
    } ?: "NEW"
    val serialText = serialLabel ?: sighting.photoQualityScore.toString().padStart(3, '0')
    val displayPhoto = sighting.studioPhotoBase64.ifBlank { sighting.photoBase64 }

    val cardModifier = if (lowEndMode) {
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    } else {
        Modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.965f, onClick = onClick)
    }

    val cardBorder = if (!lowEndMode && skin.hasHoloSheen) {
        BorderStroke(1.6.dp, skin.borderBrush)
    } else {
        BorderStroke(if (isDeveloped || sighting.craftedFoil) 1.5.dp else 1.2.dp, accentColor.copy(alpha = if (isDeveloped) 0.88f else 0.72f))
    }

    CardHolderFrame(
        holderId = activeCardHolder,
        accentColor = accentColor,
        compact = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            modifier = cardModifier,
            shape = RoundedCornerShape(14.dp),
            color = palette.surface,
            border = cardBorder
        ) {
            Column {
                // Vehicle Studio Image Header (shows Studio AI render when developed)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .background(palette.background)
                ) {
                    Base64VehicleImage(
                        base64 = displayPhoto,
                        contentDescription = "${sighting.manufacturer} ${sighting.displayModelTitle()}",
                        modifier = Modifier.fillMaxSize()
                    )
                    // Serial / AI Quality Pill (Top Left)
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = ObsidianBlack.copy(alpha = 0.78f),
                        border = BorderStroke(0.8.dp, palette.border),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = serialText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    // Studio badge &/or Duplicate Count Badge (Top Right)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isDeveloped) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ObsidianBlack.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.8f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "Developed Studio Card",
                                    tint = accentColor,
                                    modifier = Modifier
                                        .padding(3.dp)
                                        .size(10.dp)
                                )
                            }
                        }
                        if (duplicateCount > 1) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ObsidianBlack.copy(alpha = 0.82f),
                                border = BorderStroke(0.8.dp, palette.border)
                            ) {
                                Text(
                                    text = "×$duplicateCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Rarity Strip + 7-segment LEDs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = rarity.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.sp),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    RaritySegmentMeter(rarity = rarity)
                }

                HorizontalDivider(thickness = 0.8.dp, color = accentColor.copy(alpha = 0.35f))

                // Make, Model & Capture Status Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (lowEndMode) {
                                Modifier.background(palette.surface)
                            } else {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            accentColor.copy(alpha = 0.08f),
                                            palette.surface
                                        )
                                    )
                                )
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = sighting.manufacturer.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
                        color = TitaniumMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = sighting.displayModelTitle().ifBlank { "Vehicle" },
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                        color = PureWhiteBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sighting.paintColor.isNotBlank()) {
                        Text(
                            text = sighting.paintColor,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = TitaniumSilver.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                sighting.imported -> "IMPORTED"
                                sighting.craftedFoil -> "FOIL  $dateLabel"
                                else -> "CAUGHT  $dateLabel"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, letterSpacing = 0.8.sp),
                            color = if (sighting.imported) AmberWarning else TitaniumMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        CaringApexEmblem(
                            modifier = Modifier.size(10.dp),
                            tint = PureWhite.copy(alpha = 0.7f),
                            sparkColor = if (sighting.imported) AmberWarning else palette.accent
                        )
                    }
                }
            }
        }
    }
}

/**
 * Uncollected Ghost Silhouette Card for Cardex sets & makes completion tracking.
 */
@Composable
fun GhostCarCard(
    manufacturer: String,
    model: String,
    rarity: RarityTier,
    category: CatalogCategory = CatalogCategory.CAR,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactilePress(pressedScale = 0.965f, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.75f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(palette.background),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (category == CatalogCategory.BIKE) Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                    contentDescription = "$manufacturer $model uncollected",
                    tint = palette.innerTile,
                    modifier = Modifier.size(44.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rarity.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.sp),
                    color = rarity.color.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                RaritySegmentMeter(rarity = rarity)
            }
            HorizontalDivider(thickness = 0.8.dp, color = palette.border.copy(alpha = 0.5f))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = manufacturer.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
                    color = TitaniumMuted.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = model,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                    color = TitaniumSilver.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "UNCOLLECTED",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, letterSpacing = 0.8.sp),
                    color = TitaniumMuted.copy(alpha = 0.5f)
                )
            }
        }
    }
}

/**
 * Hexagonal / Shield League Crest Emblem for Profile, Leaderboards, and Leagues timeline.
 */
@Composable
fun LeagueCrestBadge(
    tier: LeagueTier,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.90f, h * 0.24f)
                lineTo(w * 0.82f, h * 0.70f)
                lineTo(w * 0.50f, h * 0.94f)
                lineTo(w * 0.18f, h * 0.70f)
                lineTo(w * 0.10f, h * 0.24f)
                close()
            }
            drawPath(
                path = shield,
                brush = Brush.verticalGradient(
                    listOf(
                        tier.color.copy(alpha = 0.34f),
                        Color(0xFF14161B)
                    )
                )
            )
            drawPath(
                path = shield,
                color = tier.color,
                style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
            )
        }
        CaringApexEmblem(
            modifier = Modifier.size(size * 0.44f),
            tint = PureWhiteBright,
            sparkColor = tier.color
        )
    }
}

/**
 * Inner sunken stat tile used across Garage & Profile panels.
 */
@Composable
fun MachinedStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PureWhiteBright
) {
    val palette = LocalCaringPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.innerTile,
        border = BorderStroke(1.dp, palette.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.4.sp),
                color = TitaniumMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
