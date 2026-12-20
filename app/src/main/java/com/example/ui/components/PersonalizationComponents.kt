package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GameCatalog
import com.example.data.model.VehicleSighting
import com.example.ui.theme.CaringAppTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalCaringPalette
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PureWhiteBright
import com.example.ui.theme.RarityLegendary
import com.example.ui.theme.TitaniumMuted
import com.example.ui.theme.TitaniumSilver

enum class ShopCategoryFilter(val label: String, val categoryKey: String?) {
    ALL("ALL", null),
    BANNERS("BANNERS", "Background"),
    PFPS("PFPs", "ProPfp"),
    FLOORS("FLOORS", "ProFloor"),
    CARD_HOLDERS("HOLDERS", "CardHolder"),
    APP_THEMES("THEMES", "AppTheme"),
    CARD_SKINS("SKINS", "CardSkin"),
    FRAMES("FRAMES", "Frame"),
    TITLES("TITLES", "Title")
}

@Composable
fun ThemeChooserSection(
    activeTheme: CaringAppTheme,
    unlockedCosmetics: List<String>,
    userCoins: Long,
    onSelectOrUnlockTheme: (CaringAppTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_chooser_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MachinedIconBadge(
                    icon = Icons.Outlined.Palette,
                    tint = palette.accent,
                    highlighted = true,
                    size = 34.dp,
                    iconSize = MachinedIconSizes.Toolbar
                )
                Column {
                    Text(
                        text = "THEME CHOOSER",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhiteBright
                    )
                    Text(
                        text = "Transform cockpit carbon, borders & telemetry accents",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.innerTile,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = activeTheme.displayName.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.accentBright,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        CaringAppTheme.entries.forEach { theme ->
            val isActive = theme == activeTheme
            val owned = theme.costCoins == 0L || theme.id in unlockedCosmetics
            val canAfford = userCoins >= theme.costCoins
            val cardBorder by animateColorAsState(
                targetValue = if (isActive) theme.accent else palette.border,
                animationSpec = if (lowEndMode) snap() else tween(220),
                label = "themeCardBorder"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePress(pressedScale = 0.98f) { onSelectOrUnlockTheme(theme) }
                    .testTag("theme_option_${theme.id}"),
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceCard,
                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    theme.surfaceElevated.copy(alpha = 0.9f),
                                    palette.surfaceCard
                                )
                            )
                        )
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mini live palette swatch badge
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(listOf(theme.surfaceElevated, theme.background))
                            )
                            .border(1.4.dp, theme.accent, RoundedCornerShape(14.dp))
                            .padding(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopStart),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(theme.accent))
                            Box(Modifier.size(10.dp).clip(CircleShape).background(theme.secondaryAccent))
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.borderHighlight)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (theme.limitedEdition) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = RarityLegendary.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "LIMITED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = RarityLegendary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = theme.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TitaniumSilver,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isActive -> EmeraldSuccess.copy(alpha = 0.2f)
                            owned -> PureWhiteBright
                            canAfford -> theme.accent
                            else -> palette.innerTile
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isActive -> EmeraldSuccess
                                owned -> PureWhiteBright
                                canAfford -> theme.accent
                                else -> palette.border
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Active theme",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else if (!owned && !canAfford) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = TitaniumMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isActive -> "ACTIVE"
                                    owned -> "EQUIP"
                                    else -> "${theme.costCoins} C"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isActive -> EmeraldSuccess
                                    owned -> ObsidianBlack
                                    canAfford -> PureWhiteBright
                                    else -> TitaniumMuted
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardHolderChooserSection(
    activeHolderId: String,
    activeCardSkin: String,
    showcaseCar: VehicleSighting?,
    unlockedCosmetics: List<String>,
    userCoins: Long,
    onSelectOrUnlockHolder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCaringPalette.current
    val lowEndMode = LocalLowEndMode.current
    val holders = remember { GameCatalog.cosmetics.filter { it.category == "CardHolder" } }
    val previewCar = remember(showcaseCar) {
        showcaseCar ?: VehicleSighting(
            id = "preview_showcase",
            manufacturer = "Porsche",
            model = "911 GT3 RS",
            generation = "992",
            trim = "Weissach",
            rarity = "Legendary",
            photoQualityScore = 97,
            paintColor = "Arctic Grey"
        )
    }
    val activeHolderVisuals = remember(activeHolderId) { resolveCardHolderVisuals(activeHolderId) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_holder_chooser_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MachinedIconBadge(
                    icon = Icons.Outlined.Style,
                    tint = palette.accent,
                    highlighted = true,
                    size = 34.dp,
                    iconSize = MachinedIconSizes.Toolbar
                )
                Column {
                    Text(
                        text = "CARD HOLDER CHOOSER",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhiteBright
                    )
                    Text(
                        text = "Live collector casing applied across Garage & Cardex",
                        style = MaterialTheme.typography.labelSmall,
                        color = TitaniumMuted
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.innerTile,
                border = BorderStroke(1.dp, activeHolderVisuals.claspColor.copy(alpha = 0.7f))
            ) {
                Text(
                    text = activeHolderVisuals.shortBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = PureWhiteBright,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Live Interactive Holder Showcase
        MachinedPanel(cornerRadius = 18.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "LIVE CASING PREVIEW  •  ${activeHolderVisuals.label.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TitaniumSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(modifier = Modifier.width(174.dp)) {
                    CollectibleCarCard(
                        sighting = previewCar,
                        activeCardSkin = activeCardSkin,
                        activeCardHolder = activeHolderId,
                        onClick = {}
                    )
                }
            }
        }

        // 2-column Holder Selector Grid
        holders.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    val isActive = item.id == activeHolderId
                    val owned = item.costCoins == 0L || item.id in unlockedCosmetics
                    val canAfford = userCoins >= item.costCoins
                    val visuals = remember(item.id) { resolveCardHolderVisuals(item.id) }
                    val borderCol by animateColorAsState(
                        targetValue = if (isActive) visuals.claspColor else palette.border,
                        animationSpec = if (lowEndMode) snap() else tween(200),
                        label = "holderBorder"
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .tactilePress(pressedScale = 0.965f) { onSelectOrUnlockHolder(item.id) }
                            .testTag("holder_option_${item.id}"),
                        shape = RoundedCornerShape(15.dp),
                        color = palette.surfaceCard,
                        border = BorderStroke(if (isActive) 1.6.dp else 1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.innerTile,
                                    border = BorderStroke(1.dp, visuals.claspColor.copy(alpha = 0.75f))
                                ) {
                                    Text(
                                        text = visuals.shortBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = visuals.claspColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                if (item.limitedEdition) {
                                    Text(
                                        text = "LTD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = RarityLegendary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhiteBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = TitaniumMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.height(28.dp)
                            )

                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isActive -> EmeraldSuccess.copy(alpha = 0.18f)
                                    owned -> PureWhiteBright
                                    canAfford -> palette.accent
                                    else -> palette.innerTile
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isActive -> EmeraldSuccess
                                        owned -> PureWhiteBright
                                        canAfford -> palette.accent
                                        else -> palette.border
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when {
                                            isActive -> "EQUIPPED"
                                            owned -> "EQUIP"
                                            else -> "${item.costCoins} C"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = when {
                                            isActive -> EmeraldSuccess
                                            owned -> ObsidianBlack
                                            canAfford -> PureWhiteBright
                                            else -> TitaniumMuted
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
