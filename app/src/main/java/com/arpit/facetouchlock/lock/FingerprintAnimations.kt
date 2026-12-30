package com.arpit.facetouchlock.lock

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class FingerprintIconStyle(val label: String) {
    CLASSIC("Classic"),
    HYPER_RINGS("Concentric"),
    NOTHING_DOTS("Nothing Dots"),
    SCIFI_RETICLE("Sci-Fi"),
    MINIMAL_RING("Minimal Ring"),
    CUSTOM_PNG("Custom PNG")
}

enum class FingerprintAnimationStyle(val label: String, val accent: Color) {
    LIQUID_WAVE("Liquid Wave", Color(0xFFE0F7FA)),
    HYPER_OS("HyperOS", Color(0xFF38BDF8)),
    QUANTUM("Quantum", Color(0xFF448AFF)),
    FLARE("Flare", Color(0xFF00E5FF)),
    FIZZ("Fizz", Color(0xFF29B6F6)),
    SPARKS("Sparks", Color(0xFF18FFFF)),
    RIPPLE("Ripple", Color(0xFF00B0FF)),
    HALO("Halo", Color(0xFFE0F7FA)),
    BUBBLE("Bubble", Color(0xFF2979FF)),
    SWIRL("Swirl", Color(0xFFCE93D8)),
    STARDUST("Stardust", Color(0xFF448AFF)),
    ETHEREAL("Ethereal", Color(0xFFE1BEE7)),
    PRISM("Prism", Color(0xFFFF4081))
}

private data class ParticleSeed(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val phaseOffset: Float,
    val isAccent: Boolean
)

@Composable
fun FingerprintAnimationCanvas(
    style: FingerprintAnimationStyle,
    isActive: Boolean,
    isMatched: Boolean = false,
    isFailed: Boolean = false,
    canvasSize: Dp = 280.dp,
    iconSize: Dp = 54.dp,
    showIcon: Boolean = true,
    showAnimation: Boolean = true,
    iconColor: Color = Color.White,
    iconOpacity: Float = 0.88f,
    iconStyle: FingerprintIconStyle = FingerprintIconStyle.CLASSIC,
    customIconBitmap: Bitmap? = null,
    showBatteryRing: Boolean = false,
    batteryPct: Int = 100,
    isCharging: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "udfps_engine")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 950 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cycle"
    )
    val breath by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val intensity by animateFloatAsState(
        targetValue = if (isActive || isMatched) 1f else 0f,
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "bloom_intensity"
    )

    val seeds = remember(style) {
        val rng = Random(style.ordinal * 9973 + 42)
        List(64) {
            ParticleSeed(
                angle = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.45f + rng.nextFloat() * 0.65f,
                size = 1.5f + rng.nextFloat() * 3.2f,
                phaseOffset = rng.nextFloat(),
                isAccent = rng.nextFloat() < 0.25f
            )
        }
    }

    val overrideColor = when {
        isMatched -> Color(0xFF00E676)
        isFailed -> Color(0xFFFF5252)
        else -> null
    }

    Box(modifier = modifier.size(canvasSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.49f
            val coreR = (iconSize.toPx() * 0.56f).coerceAtLeast(12f)

            if (showBatteryRing && showIcon) {
                val ringR = coreR * 1.18f
                val trackColor = Color.White.copy(alpha = 0.14f)
                val arcColor = when {
                    isCharging -> Color(0xFF00E676)
                    batteryPct <= 20 -> Color(0xFFFF5252)
                    else -> Color(0xFF38BDF8)
                }
                val sweep = (batteryPct.coerceIn(0, 100) / 100f) * 360f
                drawCircle(
                    color = trackColor,
                    radius = ringR,
                    center = center,
                    style = Stroke(width = 3.2f)
                )
                drawArc(
                    color = arcColor.copy(alpha = 0.88f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - ringR, center.y - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                )
            }

            if (intensity < 0.02f) {
                if (showIcon) {
                    val idleTint = overrideColor ?: iconColor
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(idleTint.copy(alpha = 0.14f * breath * iconOpacity), Color.Transparent),
                            center = center, radius = coreR * 1.45f
                        ),
                        radius = coreR * 1.45f, center = center
                    )
                }
            } else if (showAnimation) {
                val coreColor = overrideColor ?: Color.White
                val accentColor = overrideColor ?: style.accent
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.94f * intensity),
                            coreColor.copy(alpha = 0.72f * intensity),
                            accentColor.copy(alpha = 0.34f * intensity),
                            Color.Transparent
                        ),
                        center = center, radius = coreR * 2.25f
                    ),
                    radius = coreR * 2.25f, center = center, blendMode = BlendMode.Plus
                )

                when (style) {
                    FingerprintAnimationStyle.LIQUID_WAVE ->
                        drawLiquidWave(center, coreR, maxR, phase, intensity, overrideColor)
                    FingerprintAnimationStyle.HYPER_OS ->
                        drawHyperOsPulse(center, coreR, maxR, phase, intensity, overrideColor)
                    FingerprintAnimationStyle.QUANTUM ->
                        drawQuantum(center, coreR, maxR, phase, intensity, overrideColor)
                    FingerprintAnimationStyle.FLARE ->
                        drawFlare(center, coreR, maxR, phase, seeds, intensity, overrideColor)
                    FingerprintAnimationStyle.FIZZ ->
                        drawFizz(center, coreR, maxR, phase, seeds, intensity, overrideColor)
                    FingerprintAnimationStyle.SPARKS ->
                        drawSparks(center, coreR, maxR, phase, seeds, intensity, overrideColor)
                    FingerprintAnimationStyle.RIPPLE ->
                        drawRipple(center, coreR, maxR, phase, intensity, overrideColor ?: style.accent)
                    FingerprintAnimationStyle.HALO ->
                        drawHalo(center, coreR, maxR, phase, intensity, overrideColor ?: style.accent)
                    FingerprintAnimationStyle.BUBBLE ->
                        drawBubble(center, coreR, maxR, phase, intensity, overrideColor ?: style.accent)
                    FingerprintAnimationStyle.SWIRL ->
                        drawSwirl(center, coreR, maxR, phase, seeds, intensity, overrideColor)
                    FingerprintAnimationStyle.STARDUST ->
                        drawStardust(center, coreR, maxR, phase, seeds, intensity, overrideColor)
                    FingerprintAnimationStyle.ETHEREAL ->
                        drawEthereal(center, coreR, maxR, phase, intensity, overrideColor ?: style.accent)
                    FingerprintAnimationStyle.PRISM ->
                        drawPrism(center, coreR, maxR, phase, intensity, overrideColor)
                }
            }
        }

        if (showIcon) {
            val resolvedTint = when {
                isFailed -> Color(0xFFFF8A80)
                isMatched || isActive -> iconColor
                else -> iconColor.copy(alpha = iconOpacity.coerceIn(0.15f, 1f))
            }
            when (iconStyle) {
                FingerprintIconStyle.CLASSIC -> {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Fingerprint sensor",
                        tint = resolvedTint,
                        modifier = Modifier.size(iconSize)
                    )
                }
                FingerprintIconStyle.CUSTOM_PNG -> {
                    val bmpImg = remember(customIconBitmap) { customIconBitmap?.asImageBitmap() }
                    if (bmpImg != null) {
                        Image(
                            bitmap = bmpImg,
                            contentDescription = "Custom fingerprint icon",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (isFailed) ColorFilter.tint(Color(0xFFFF8A80)) else null,
                            modifier = Modifier.size(iconSize)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = "Fingerprint sensor",
                            tint = resolvedTint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
                FingerprintIconStyle.HYPER_RINGS -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rMax = size.minDimension * 0.44f
                        val sw = (size.minDimension * 0.052f).coerceAtLeast(2f)
                        listOf(0.34f, 0.58f, 0.82f, 1.0f).forEachIndexed { idx, frac ->
                            val r = rMax * frac
                            val gap = 22f
                            val baseAngle = if (idx % 2 == 0) 0f else 90f
                            drawArc(
                                color = resolvedTint,
                                startAngle = baseAngle + gap,
                                sweepAngle = 180f - gap * 2f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = resolvedTint,
                                startAngle = baseAngle + 180f + gap,
                                sweepAngle = 180f - gap * 2f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(color = resolvedTint, radius = sw * 0.8f, center = c)
                    }
                }
                FingerprintIconStyle.NOTHING_DOTS -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val rMax = size.minDimension * 0.44f
                        val dotR = (size.minDimension * 0.036f).coerceAtLeast(1.8f)
                        val rings = listOf(1 to 0f, 6 to 0.34f, 12 to 0.66f, 18 to 0.98f)
                        rings.forEach { (count, frac) ->
                            val r = rMax * frac
                            for (i in 0 until count) {
                                val a = (i.toFloat() / count) * (2f * PI.toFloat())
                                drawCircle(
                                    color = resolvedTint,
                                    radius = dotR,
                                    center = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
                                )
                            }
                        }
                    }
                }
                FingerprintIconStyle.SCIFI_RETICLE -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.44f
                        val sw = (size.minDimension * 0.055f).coerceAtLeast(2f)
                        for (q in 0 until 4) {
                            drawArc(
                                color = resolvedTint,
                                startAngle = q * 90f + 16f,
                                sweepAngle = 58f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = Size(r * 2f, r * 2f),
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(color = resolvedTint.copy(alpha = 0.65f), radius = r * 0.45f, center = c, style = Stroke(width = sw * 0.7f))
                        drawCircle(color = resolvedTint, radius = sw * 0.9f, center = c)
                    }
                }
                FingerprintIconStyle.MINIMAL_RING -> {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.42f
                        val sw = (size.minDimension * 0.06f).coerceAtLeast(2.2f)
                        drawCircle(color = resolvedTint, radius = r, center = c, style = Stroke(width = sw))
                        drawCircle(color = resolvedTint.copy(alpha = 0.35f), radius = r * 0.32f, center = c)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLiquidWave(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    intensity: Float, overrideColor: Color?
) {
    val tint = overrideColor ?: Color(0xFF80D8FF)
    val waveCount = 3
    val steps = 64
    for (w in 0 until waveCount) {
        val t = (phase + w.toFloat() / waveCount) % 1f
        val eased = 1f - (1f - t) * (1f - t)
        val baseR = coreR * 0.85f + (maxR - coreR * 0.85f) * eased
        val alpha = (1f - t) * (1f - t) * 0.92f * intensity
        val wobbleAmp = (6f + 10f * t) * (1f - t * 0.35f)
        val path = Path()
        for (i in 0..steps) {
            val theta = (i.toFloat() / steps) * (2f * PI.toFloat())
            val distortion =
                sin(theta * 3f + phase * 6.28f + w * 2.1f) * wobbleAmp +
                    cos(theta * 5f - phase * 6.28f) * (wobbleAmp * 0.45f)
            val r = baseR + distortion
            val x = center.x + cos(theta) * r
            val y = center.y + sin(theta) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = tint.copy(alpha = alpha * 0.42f), style = Stroke(width = 7.dp.toPx()), blendMode = BlendMode.Plus)
        drawPath(path = path, color = Color.White.copy(alpha = alpha), style = Stroke(width = 2.dp.toPx()), blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawQuantum(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    intensity: Float, overrideColor: Color?
) {
    val blue = overrideColor ?: Color(0xFF2979FF)
    val coral = overrideColor ?: Color(0xFFFF3D00)
    val cyan = overrideColor ?: Color(0xFF00E5FF)
    for (ring in 0 until 2) {
        val count = 24
        val ringR = coreR * 1.15f + (maxR * 0.52f) * (if (ring == 0) 0.72f else 1.0f)
        val rot = phase * (2f * PI.toFloat()) * (if (ring == 0) 1f else -1f)
        for (i in 0 until count) {
            val theta = (i.toFloat() / count) * (2f * PI.toFloat()) + rot
            val depth = (0.5f + 0.5f * sin(theta * 2f + phase * 6.28f))
            val r = ringR + cos(theta * 3f) * 6.dp.toPx()
            val pos = Offset(center.x + cos(theta) * r, center.y + sin(theta) * r)
            val dotColor = when {
                overrideColor != null -> overrideColor
                i % 3 == 0 -> cyan
                i % 2 == 0 -> blue
                else -> coral
            }
            drawCircle(
                color = dotColor.copy(alpha = (0.35f + 0.65f * depth) * intensity),
                radius = (2.2f + 2.4f * depth).dp.toPx(), center = pos, blendMode = BlendMode.Plus
            )
        }
    }
}

private fun DrawScope.drawFlare(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    seeds: List<ParticleSeed>, intensity: Float, overrideColor: Color?
) {
    val primary = overrideColor ?: Color(0xFF00E5FF)
    val gold = overrideColor ?: Color(0xFFFFD54F)
    val rayCount = 38
    for (i in 0 until rayCount) {
        val seed = seeds[i % seeds.size]
        val angle = (i.toFloat() / rayCount) * (2f * PI.toFloat()) + seed.phaseOffset * 0.14f
        val localP = (phase + seed.phaseOffset) % 1f
        val inner = coreR * (0.72f + localP * 0.45f)
        val outer = coreR + (maxR - coreR) * (0.35f + localP * 0.65f) * seed.speed
        val alpha = (1f - localP).coerceIn(0f, 1f) * 0.95f * intensity
        val start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
        val end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
        val rayColor = when {
            i % 5 == 0 -> gold
            i % 3 == 0 -> Color.White
            else -> primary
        }
        drawLine(
            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = alpha), rayColor.copy(alpha = alpha * 0.85f), Color.Transparent), start = start, end = end),
            start = start, end = end, strokeWidth = (if (i % 3 == 0) 2.8f else 1.7f).dp.toPx(), cap = StrokeCap.Round, blendMode = BlendMode.Plus
        )
    }
}

private fun DrawScope.drawFizz(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    seeds: List<ParticleSeed>, intensity: Float, overrideColor: Color?
) {
    val cyan = overrideColor ?: Color(0xFF00E5FF)
    val blue = overrideColor ?: Color(0xFF2979FF)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.78f * intensity), cyan.copy(alpha = 0.42f * intensity), blue.copy(alpha = 0.12f * intensity), Color.Transparent), center = center, radius = maxR * 0.88f),
        radius = maxR * 0.88f, center = center, blendMode = BlendMode.Plus
    )
    seeds.forEach { s ->
        val t = (phase + s.phaseOffset) % 1f
        val dist = coreR * 0.6f + (maxR - coreR * 0.6f) * t * s.speed
        val ang = s.angle + t * 0.7f
        val pos = Offset(center.x + cos(ang) * dist, center.y + sin(ang) * dist)
        val alpha = (sin(t * PI).toFloat()).coerceIn(0f, 1f) * intensity
        drawCircle(color = (if (s.isAccent) Color.White else cyan).copy(alpha = alpha * 0.9f), radius = s.size.dp.toPx() * (0.4f + 0.6f * (1f - t)), center = pos, blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawSparks(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    seeds: List<ParticleSeed>, intensity: Float, overrideColor: Color?
) {
    val sparkColor = overrideColor ?: Color(0xFF18FFFF)
    val accent = overrideColor ?: Color(0xFF40C4FF)
    seeds.forEach { s ->
        val t = (phase + s.phaseOffset) % 1f
        val headDist = coreR * 0.7f + (maxR - coreR * 0.5f) * t * s.speed
        val tailDist = (headDist - 20.dp.toPx() * (1f - t * 0.5f)).coerceAtLeast(coreR * 0.5f)
        val alpha = (1f - t).coerceIn(0f, 1f) * intensity
        val head = Offset(center.x + cos(s.angle) * headDist, center.y + sin(s.angle) * headDist)
        val tail = Offset(center.x + cos(s.angle) * tailDist, center.y + sin(s.angle) * tailDist)
        drawLine(color = (if (s.isAccent) Color.White else sparkColor).copy(alpha = alpha), start = tail, end = head, strokeWidth = (s.size * 0.55f).dp.toPx(), cap = StrokeCap.Round, blendMode = BlendMode.Plus)
        drawCircle(color = accent.copy(alpha = alpha), radius = (s.size * 0.4f).dp.toPx(), center = head, blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawRipple(center: Offset, coreR: Float, maxR: Float, phase: Float, intensity: Float, color: Color) {
    for (i in 0 until 4) {
        val t = (phase + i.toFloat() / 4f) % 1f
        val r = coreR * 0.8f + (maxR - coreR * 0.8f) * t
        val alpha = (1f - t) * (1f - t) * intensity
        drawCircle(color = color.copy(alpha = alpha * 0.92f), radius = r, center = center, style = Stroke(width = (3.4f * (1f - t * 0.5f)).dp.toPx()), blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawHalo(center: Offset, coreR: Float, maxR: Float, phase: Float, intensity: Float, color: Color) {
    val r1 = coreR + (maxR - coreR) * phase
    val alpha1 = (1f - phase).coerceIn(0f, 1f) * intensity
    drawCircle(brush = Brush.radialGradient(listOf(Color.Transparent, color.copy(alpha = alpha1 * 0.55f), Color.White.copy(alpha = alpha1 * 0.85f), Color.Transparent), center = center, radius = r1.coerceAtLeast(1f)), radius = r1, center = center, blendMode = BlendMode.Plus)
    drawCircle(color = Color.White.copy(alpha = alpha1 * 0.9f), radius = r1 * 0.85f, center = center, style = Stroke(width = 3.dp.toPx()), blendMode = BlendMode.Plus)
}

private fun DrawScope.drawBubble(center: Offset, coreR: Float, maxR: Float, phase: Float, intensity: Float, color: Color) {
    val r = coreR * 1.15f + (maxR * 0.72f - coreR) * sin(phase * PI).toFloat()
    drawCircle(brush = Brush.radialGradient(listOf(Color.Transparent, color.copy(alpha = 0.28f * intensity), color.copy(alpha = 0.75f * intensity)), center = center, radius = r), radius = r, center = center, blendMode = BlendMode.Plus)
    drawCircle(color = Color(0xFF80D8FF).copy(alpha = 0.85f * intensity), radius = r, center = center, style = Stroke(width = 2.6.dp.toPx()), blendMode = BlendMode.Plus)
    rotate(degrees = phase * 360f, pivot = center) {
        drawArc(color = Color.White.copy(alpha = 0.9f * intensity), startAngle = -55f, sweepAngle = 70f, useCenter = false, topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f), size = Size(r * 1.72f, r * 1.72f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawSwirl(center: Offset, coreR: Float, maxR: Float, phase: Float, seeds: List<ParticleSeed>, intensity: Float, overrideColor: Color?) {
    val violet = overrideColor ?: Color(0xFFCE93D8)
    val deep = overrideColor ?: Color(0xFF7C4DFF)
    rotate(degrees = phase * 360f, pivot = center) {
        for (arm in 0 until 3) {
            drawArc(brush = Brush.sweepGradient(listOf(Color.Transparent, deep.copy(alpha = 0.65f * intensity), violet.copy(alpha = intensity), Color.White.copy(alpha = intensity), Color.Transparent), center = center), startAngle = arm * 120f, sweepAngle = 95f, useCenter = false, topLeft = Offset(center.x - maxR * 0.65f, center.y - maxR * 0.65f), size = Size(maxR * 1.3f, maxR * 1.3f), style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round), blendMode = BlendMode.Plus)
        }
    }
    seeds.take(28).forEach { s ->
        val t = (phase + s.phaseOffset) % 1f
        val r = coreR + (maxR * 0.78f - coreR) * t
        val ang = s.angle + t * 4.5f
        drawCircle(color = Color.White.copy(alpha = (1f - t) * 0.85f * intensity), radius = (s.size * 0.55f).dp.toPx(), center = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawStardust(center: Offset, coreR: Float, maxR: Float, phase: Float, seeds: List<ParticleSeed>, intensity: Float, overrideColor: Color?) {
    val sapphire = overrideColor ?: Color(0xFF2962FF)
    val sky = overrideColor ?: Color(0xFF82B1FF)
    drawCircle(brush = Brush.radialGradient(listOf(sky.copy(alpha = 0.6f * intensity), sapphire.copy(alpha = 0.35f * intensity), Color.Transparent), center = center, radius = maxR * 0.92f), radius = maxR * 0.92f, center = center, blendMode = BlendMode.Plus)
    seeds.forEach { s ->
        val t = (phase + s.phaseOffset) % 1f
        val dist = coreR * 0.75f + (maxR - coreR * 0.75f) * s.speed * (0.4f + 0.6f * t)
        val pos = Offset(center.x + cos(s.angle) * dist, center.y + sin(s.angle) * dist)
        val twinkle = (0.3f + 0.7f * sin((phase * 2f + s.phaseOffset) * PI).toFloat()).coerceIn(0f, 1f) * intensity
        drawCircle(color = (if (s.isAccent) Color.White else sky).copy(alpha = twinkle), radius = (s.size * 0.65f).dp.toPx(), center = pos, blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawEthereal(center: Offset, coreR: Float, maxR: Float, phase: Float, intensity: Float, color: Color) {
    for (i in 0 until 2) {
        val t = (phase + i * 0.5f) % 1f
        val r = coreR + (maxR * 0.92f - coreR) * t
        val alpha = (1f - t) * 0.78f * intensity
        drawCircle(brush = Brush.radialGradient(listOf(Color.Transparent, color.copy(alpha = alpha * 0.45f), Color.White.copy(alpha = alpha), Color.Transparent), center = center, radius = r), radius = r, center = center, blendMode = BlendMode.Plus)
    }
}

private fun DrawScope.drawPrism(center: Offset, coreR: Float, maxR: Float, phase: Float, intensity: Float, overrideColor: Color?) {
    val colors = if (overrideColor != null) listOf(overrideColor, Color.White, overrideColor)
    else listOf(Color(0xFFFF4081), Color(0xFFFFD740), Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFFF4081))
    val r = coreR * 1.1f + (maxR * 0.85f - coreR) * phase
    val alpha = (1f - phase * 0.7f).coerceIn(0f, 1f) * intensity
    rotate(degrees = phase * 360f, pivot = center) {
        drawCircle(brush = Brush.sweepGradient(colors = colors.map { it.copy(alpha = alpha) }, center = center), radius = r, center = center, style = Stroke(width = 5.dp.toPx()), blendMode = BlendMode.Plus)
    }
}


private fun DrawScope.drawHyperOsPulse(
    center: Offset, coreR: Float, maxR: Float, phase: Float,
    intensity: Float, overrideColor: Color?
) {
    val primary = overrideColor ?: Color(0xFF38BDF8)
    val secondary = overrideColor ?: Color(0xFFE0F7FA)
    for (ring in 0 until 4) {
        val t = (phase + ring * 0.25f) % 1f
        val eased = 1f - (1f - t) * (1f - t)
        val r = coreR * 0.9f + (maxR - coreR * 0.9f) * eased
        val alpha = (1f - t) * 0.92f * intensity
        drawCircle(
            color = primary.copy(alpha = alpha * 0.65f),
            radius = r,
            center = center,
            style = Stroke(width = 7f * (1f - t * 0.5f)),
            blendMode = BlendMode.Plus
        )
        drawCircle(
            color = secondary.copy(alpha = alpha),
            radius = r,
            center = center,
            style = Stroke(width = 2.4f),
            blendMode = BlendMode.Plus
        )
    }
    rotate(degrees = phase * 360f, pivot = center) {
        for (i in 0 until 12) {
            val angle = (i * 30.0) * (PI / 180.0)
            val dist = coreR * (1.2f + 0.55f * phase)
            val pos = Offset(center.x + (cos(angle) * dist).toFloat(), center.y + (sin(angle) * dist).toFloat())
            drawCircle(
                color = secondary.copy(alpha = 0.8f * intensity),
                radius = 2.8f,
                center = pos,
                blendMode = BlendMode.Plus
            )
        }
    }
}
