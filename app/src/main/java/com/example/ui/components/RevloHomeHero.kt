package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val HeroInk = Color(0xFF101316)
private val HeroLime = Color(0xFFD7FF54)
private val HeroMint = Color(0xFFB6F4D0)

/**
 * A compact, high-contrast garage spotlight inspired by modern car-spotting apps.
 * All artwork is drawn locally so the banner works offline and adds no image/API dependency.
 */
@Composable
fun RevloHomeHero(
    username: String,
    spotCount: Int,
    streak: Long,
    onStartHunt: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val motion = rememberInfiniteTransition(label = "caringHeroMotion")
    val glow by motion.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "heroGlow"
    )
    val drift by motion.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "heroDrift"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onStartHunt),
        shape = RoundedCornerShape(26.dp),
        color = HeroInk,
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF20292B), Color(0xFF111719), Color(0xFF080B0D))
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 38.dp, y = (-52).dp)
                    .size(190.dp)
                    .graphicsLayer { alpha = glow * 0.28f }
                    .background(
                        Brush.radialGradient(listOf(HeroLime, Color.Transparent)),
                        CircleShape
                    )
            )

            // Locally-rendered coupe silhouette: crisp and available without network images.
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(0.54f)
                    .graphicsLayer { translationY = drift }
            ) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = HeroLime.copy(alpha = 0.10f * glow),
                    radius = w * 0.39f,
                    center = androidx.compose.ui.geometry.Offset(w * 0.62f, h * 0.53f)
                )
                val body = Brush.linearGradient(
                    colors = listOf(Color(0xFFE7F0D7), Color(0xFF8B9B8C), Color(0xFF34433E)),
                    start = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.4f),
                    end = androidx.compose.ui.geometry.Offset(w, h * 0.8f)
                )
                drawRoundRect(
                    brush = body,
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.10f, h * 0.57f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.20f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.08f)
                )
                val roof = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.29f, h * 0.57f)
                    lineTo(w * 0.43f, h * 0.36f)
                    quadraticTo(w * 0.48f, h * 0.31f, w * 0.61f, h * 0.34f)
                    lineTo(w * 0.77f, h * 0.57f)
                    close()
                }
                drawPath(roof, Color(0xFFB8C8B8))
                drawCircle(Color(0xFF0A0D0E), h * 0.095f, androidx.compose.ui.geometry.Offset(w * 0.31f, h * 0.76f))
                drawCircle(Color(0xFF0A0D0E), h * 0.095f, androidx.compose.ui.geometry.Offset(w * 0.76f, h * 0.76f))
                drawCircle(HeroLime, h * 0.035f, androidx.compose.ui.geometry.Offset(w * 0.31f, h * 0.76f))
                drawCircle(HeroLime, h * 0.035f, androidx.compose.ui.geometry.Offset(w * 0.76f, h * 0.76f))
                drawRoundRect(
                    color = HeroLime.copy(alpha = 0.9f),
                    topLeft = androidx.compose.ui.geometry.Offset(w * 0.83f, h * 0.60f),
                    size = androidx.compose.ui.geometry.Size(w * 0.09f, h * 0.035f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.67f)
                    .padding(start = 18.dp, top = 16.dp, bottom = 15.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(HeroLime)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "CARING SPOTTER CLUB",
                        color = HeroMint,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "THE STREETS\nARE YOUR GARAGE.",
                        color = Color.White,
                        fontSize = 22.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.6).sp
                    )
                    Text(
                        "Catch rare cars. Build your Cardex.",
                        color = Color(0xFFB8C1BE),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HeroLime)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = HeroInk, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("START SPOTTING", color = HeroInk, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = HeroInk, modifier = Modifier.size(13.dp))
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 13.dp, end = 13.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(onClick = onOpenProfile)
                    .padding(start = 7.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(23.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HeroLime, HeroMint)))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(username.firstOrNull()?.uppercase() ?: "C", color = HeroInk, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    username.uppercase().take(12),
                    color = Color.White,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 13.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniHeroStat(Icons.Default.Bolt, spotCount.toString(), "SPOTS")
                MiniHeroStat(Icons.Default.LocalFireDepartment, streak.toString(), "STREAK")
            }
        }
    }
}

@Composable
private fun MiniHeroStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = HeroLime, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Text(value, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = Color(0xFFB4C0BA), fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        }
    }
}
