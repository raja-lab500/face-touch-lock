package com.arpit.facetouchlock.lock

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class WallpaperType(val label: String) {
    AURA_LIQUID("Aura Liquid"),
    SOLAR_DUSK("Solar Dusk"),
    CRIMSON_FLUID("Fluid Red/Blue"),
    AURORA_LIVE("Aurora Live"),
    NEON_MESH("Neon Mesh"),
    IPS_DEEP_BLACK("IPS Pure Dark"),
    PURE_OLED("AMOLED Dark"),
    CUSTOM_GALLERY("My Gallery")
}

enum class ClockStyle(val label: String) {
    AURA_BOLD("Aura Bold"),
    FROSTED_PILL("Frosted Pill"),
    CYBER_SPLIT("Cyber Split"),
    MOTO_STACKED("Moto Stacked"),
    CLASSIC_SINGLE("Classic"),
    MINIMAL_COMPACT("Minimal")
}

enum class ThemePreset(val label: String) {
    AURA_GLASS("Aura Glass"),
    SOLAR_DUSK("Solar Dusk"),
    MINIMAL_DARK("Minimal Dark"),
    NEON_CYBER("Neon Cyber"),
    STEALTH("Stealth")
}

enum class DateFormatStyle(val label: String, val pattern: String) {
    SHORT("Sun, 20 Dec", "EEE, d MMM"),
    FULL("Sunday, Dec 20", "EEEE, MMM d"),
    NUMERIC("20/12/2026", "dd/MM/yyyy")
}

enum class CornerShortcutAction(val label: String) {
    NONE("Removed"),
    PHONE("Phone"),
    CAMERA("Camera"),
    FLASHLIGHT("Flashlight"),
    MESSAGES("Messages")
}

enum class LockColorPreset(val label: String, val color: Color) {
    WHITE("White", Color(0xFFFFFFFF)),
    CYAN("Cyan", Color(0xFF80F0FF)),
    GOLD("Gold", Color(0xFFFFE082)),
    MINT("Mint", Color(0xFFA7FFEB)),
    LAVENDER("Lavender", Color(0xFFD1C4E9)),
    ROSE("Rose", Color(0xFFFFCDD2))
}

@Composable
fun LockWallpaperBackground(
    type: WallpaperType,
    customBitmap: Bitmap?,
    dimAlpha: Float = 0f,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wallpaper_motion")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when (type) {
            WallpaperType.CUSTOM_GALLERY -> {
                val img = remember(customBitmap) { customBitmap?.asImageBitmap() }
                if (img != null) {
                    Image(
                        bitmap = img,
                        contentDescription = "Custom lock wallpaper",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.24f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.34f)
                                    )
                                )
                            )
                    )
                } else {
                    AuraLiquidCanvas(t)
                }
            }

            WallpaperType.AURA_LIQUID -> AuraLiquidCanvas(t)
            WallpaperType.SOLAR_DUSK -> SolarDuskCanvas(t)
            WallpaperType.CRIMSON_FLUID -> FluidCrimsonCanvas(t)
            WallpaperType.AURORA_LIVE -> AuroraLiveCanvas(t)
            WallpaperType.NEON_MESH -> NeonMeshCanvas(t)
            WallpaperType.IPS_DEEP_BLACK -> {
                // True #000000 pitch black with zero grey gradient to minimize IPS LCD backlight glow
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF000000)))
            }
            WallpaperType.PURE_OLED -> {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF000000)))
            }
        }

        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.75f)))
            )
        }
    }
}

@Composable
private fun AuraLiquidCanvas(t: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF060B19), Color(0xFF0E1730), Color(0xFF050812))
            )
        )
        val orb1 = Offset(size.width * (0.24f + 0.16f * cos(t)), size.height * (0.26f + 0.08f * sin(t)))
        val orb2 = Offset(size.width * (0.78f + 0.12f * sin(t * 0.85f)), size.height * (0.56f + 0.10f * cos(t)))
        val orb3 = Offset(size.width * (0.48f + 0.14f * sin(t * 0.7f)), size.height * (0.82f + 0.06f * cos(t)))

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xCC00D2FF), Color(0x442563EB), Color.Transparent),
                center = orb1, radius = size.width * 0.90f
            ),
            radius = size.width * 0.90f, center = orb1
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xBB8B5CF6), Color(0x33D946EF), Color.Transparent),
                center = orb2, radius = size.width * 0.86f
            ),
            radius = size.width * 0.86f, center = orb2
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x9914B8A6), Color(0x220EA5E9), Color.Transparent),
                center = orb3, radius = size.width * 0.80f
            ),
            radius = size.width * 0.80f, center = orb3
        )

        val glassWave = Path().apply {
            moveTo(0f, size.height * 0.46f)
            cubicTo(
                size.width * 0.30f, size.height * (0.36f + 0.06f * sin(t)),
                size.width * 0.70f, size.height * (0.58f + 0.06f * cos(t)),
                size.width, size.height * 0.44f
            )
            lineTo(size.width, size.height * 0.70f)
            cubicTo(
                size.width * 0.68f, size.height * (0.78f + 0.05f * sin(t)),
                size.width * 0.32f, size.height * (0.56f + 0.05f * cos(t)),
                0f, size.height * 0.68f
            )
            close()
        }
        drawPath(
            path = glassWave,
            brush = Brush.linearGradient(
                listOf(Color(0x2EFFFFFF), Color(0x1A38BDF8), Color(0x24A855F7))
            )
        )
    }
}

@Composable
private fun SolarDuskCanvas(t: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF140A10), Color(0xFF23111B), Color(0xFF0A070D))
            )
        )
        val sun = Offset(size.width * (0.50f + 0.14f * sin(t * 0.6f)), size.height * (0.30f + 0.06f * cos(t)))
        val dusk = Offset(size.width * (0.22f + 0.12f * cos(t)), size.height * 0.72f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xDDFF9E2C), Color(0x66FF4D6D), Color.Transparent),
                center = sun, radius = size.width * 0.88f
            ),
            radius = size.width * 0.88f, center = sun
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x997C3AED), Color(0x33F43F5E), Color.Transparent),
                center = dusk, radius = size.width * 0.82f
            ),
            radius = size.width * 0.82f, center = dusk
        )
    }
}

@Composable
private fun FluidCrimsonCanvas(t: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Color(0xFF090812))
        val blobs = listOf(
            Triple(Color(0xFFD51E3F), 0.25f + 0.12f * cos(t), 0.22f + 0.08f * sin(t)),
            Triple(Color(0xFF0F6BFF), 0.78f + 0.10f * sin(t), 0.35f + 0.10f * cos(t)),
            Triple(Color(0xFFFF3B30), 0.68f + 0.14f * cos(t * 0.8f), 0.72f + 0.08f * sin(t)),
            Triple(Color(0xFF00A8FF), 0.22f + 0.10f * sin(t * 1.1f), 0.80f + 0.07f * cos(t))
        )
        blobs.forEach { (color, rx, ry) ->
            val c = Offset(size.width * rx, size.height * ry)
            val rad = size.minDimension * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.25f), Color.Transparent),
                    center = c, radius = rad
                ),
                radius = rad, center = c
            )
        }
        val wave = Path().apply {
            moveTo(0f, size.height * 0.55f)
            cubicTo(
                size.width * 0.33f, size.height * (0.45f + 0.06f * sin(t)),
                size.width * 0.66f, size.height * (0.65f + 0.06f * cos(t)),
                size.width, size.height * 0.52f
            )
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(
            path = wave,
            brush = Brush.verticalGradient(listOf(Color(0x55080B18), Color(0xAA060812)))
        )
    }
}

@Composable
private fun AuroraLiveCanvas(t: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF030B14), Color(0xFF071B2B), Color(0xFF03070D))))
        val c1 = Offset(size.width * (0.3f + 0.25f * cos(t)), size.height * 0.32f)
        val c2 = Offset(size.width * (0.7f + 0.2f * sin(t)), size.height * 0.54f)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xAA00E676), Color(0x4400E5FF), Color.Transparent), center = c1, radius = size.width * 0.9f),
            radius = size.width * 0.9f, center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x997C4DFF), Color(0x3300B0FF), Color.Transparent), center = c2, radius = size.width * 0.85f),
            radius = size.width * 0.85f, center = c2
        )
    }
}

@Composable
private fun NeonMeshCanvas(t: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Color(0xFF070710))
        val c1 = Offset(size.width * (0.2f + 0.15f * sin(t)), size.height * (0.25f + 0.1f * cos(t)))
        val c2 = Offset(size.width * (0.8f + 0.12f * cos(t)), size.height * (0.75f + 0.1f * sin(t)))
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xAAFF007F), Color(0x33651FFF), Color.Transparent), center = c1, radius = size.width * 0.85f),
            radius = size.width * 0.85f, center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xAA00E5FF), Color(0x332979FF), Color.Transparent), center = c2, radius = size.width * 0.85f),
            radius = size.width * 0.85f, center = c2
        )
    }
}
