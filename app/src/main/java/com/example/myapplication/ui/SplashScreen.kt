package com.example.myapplication.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

// Color Palette for Splash Overlay
val SplashDarkBg = Color(0xFF070D1A)
val SplashCyanAccent = Color(0xFF00E5FF)
val SplashTealBright = Color(0xFF2DD4BF)
val SplashBlueAccent = Color(0xFF38BDF8)
val SplashGlassFill = Color(0x331E293B)
val SplashGlassBorder = Color(0x4D00E5FF)

val DarkBg = SplashDarkBg
val CyanAccent = SplashCyanAccent
val BlueAccent = SplashBlueAccent
val GlassFill = SplashGlassFill
val GlassBorder = SplashGlassBorder

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit = {}
) {
    val palette = LocalAppPalette.current
    val isPreview = LocalInspectionMode.current

    // Entrance and Exit Animations
    val scaleAnim = remember { Animatable(if (isPreview) 1f else 0.88f) }
    val alphaAnim = remember { Animatable(if (isPreview) 1f else 0f) }
    val progressAnim = remember { Animatable(if (isPreview) 0.85f else 0f) }

    // Magnifying Glass Sweep Position Animation (-0.16f to +0.16f)
    val sweepXAnim = remember { Animatable(-0.16f) }
    val sweepYAnim = remember { Animatable(-0.08f) }

    // Infinite Transitions for Laser Beam & Pulse Glow
    val infiniteTransition = rememberInfiniteTransition(label = "scannerTransition")
    val scanBeamPos by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanBeamPos"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val checkmarkPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "checkmarkPulse"
    )

    if (!isPreview) {
        LaunchedEffect(Unit) {
            // 1. Entrance scale & fade-in (~350ms)
            coroutineScope {
                launch {
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    alphaAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 300)
                    )
                }
            }

            // 2. Magnifying glass glide & scan progress (~1000ms)
            coroutineScope {
                launch {
                    sweepXAnim.animateTo(
                        targetValue = 0.16f,
                        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    sweepYAnim.animateTo(
                        targetValue = 0.06f,
                        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    progressAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1000, easing = LinearEasing)
                    )
                }
            }

            // 3. Smooth fade & scale out (~250ms, total ~1.6s)
            coroutineScope {
                launch {
                    alphaAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    scaleAnim.animateTo(
                        targetValue = 1.06f,
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    )
                }
            }

            onSplashFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(SplashDarkBg, Color(0xFF0B1426), Color(0xFF0F172A))
                )
            )
    ) {
        // Ambient Radial Background Glows
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerOffset = Offset(size.width * 0.5f, size.height * 0.40f)

            // Top-Right Radial Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3338BDF8), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.width * 0.65f
            )

            // Center Cyan Scanner Glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3300E5FF), Color.Transparent),
                    center = centerOffset,
                    radius = size.width * 0.75f
                ),
                center = centerOffset,
                radius = size.width * 0.75f
            )

            // Outer Pulsing Glow Ring
            drawCircle(
                color = SplashCyanAccent.copy(alpha = 0.15f * checkmarkPulse),
                center = centerOffset,
                radius = (size.width * 0.38f) * pulseScale,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // Main Layout Container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
                .padding(horizontal = 24.dp, vertical = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Header Branding
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(alphaAnim.value),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SplashGlassFill,
                    border = BorderStroke(1.dp, SplashGlassBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawShieldPath(color = SplashCyanAccent, isStroke = true, strokeWidth = 3f)
                            drawCheckmarkPath(color = Color.White, strokeWidth = 3.5f)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "TruthLens",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "MISINFORMATION CHECKER",
                        color = SplashCyanAccent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            // 2. Central Hero Scanner Animation: Magnifying Glass Scanning Document Card
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .scale(scaleAnim.value)
                    .alpha(alphaAnim.value)
            ) {
                // Glassmorphism Scanner Box
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(175.dp)
                ) {
                    // Glass Card Frame
                    Surface(
                        shape = RoundedCornerShape(38.dp),
                        color = Color(0x330F172A),
                        border = BorderStroke(1.5.dp, SplashGlassBorder),
                        shadowElevation = 22.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            // Inner radial gradient
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0x3300E5FF), Color.Transparent)
                                        )
                                    )
                            )

                            // Canvas: Document Card + Magnifying Glass + Laser Beam
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            ) {
                                val w = size.width
                                val h = size.height

                                // A. Document / Verification Card Underneath
                                val docRect = RoundRect(
                                    rect = Rect(w * 0.18f, h * 0.20f, w * 0.82f, h * 0.86f),
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                                val docPath = Path().apply { addRoundRect(docRect) }

                                drawPath(path = docPath, color = Color(0x401E293B))
                                drawPath(
                                    path = docPath,
                                    color = Color(0x4D00E5FF),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )

                                // Document Text Line Placeholders
                                val lineX = w * 0.26f
                                val lineW = w * 0.48f
                                val lineStroke = 2.5.dp.toPx()
                                drawLine(
                                    color = Color(0x9900E5FF),
                                    start = Offset(lineX, h * 0.32f),
                                    end = Offset(lineX + lineW * 0.75f, h * 0.32f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0x5594A3B8),
                                    start = Offset(lineX, h * 0.44f),
                                    end = Offset(lineX + lineW, h * 0.44f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0x5594A3B8),
                                    start = Offset(lineX, h * 0.56f),
                                    end = Offset(lineX + lineW * 0.85f, h * 0.56f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0x5594A3B8),
                                    start = Offset(lineX, h * 0.68f),
                                    end = Offset(lineX + lineW * 0.50f, h * 0.68f),
                                    strokeWidth = lineStroke,
                                    cap = StrokeCap.Round
                                )

                                // B. Magnifying Glass Lens Center (Sweeping across document)
                                val lensCenterX = w * 0.50f + (w * sweepXAnim.value)
                                val lensCenterY = h * 0.48f + (h * sweepYAnim.value)
                                val lensRadius = w * 0.25f

                                // Outer Lens Glow
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x6600E5FF), Color(0x2000E5FF), Color.Transparent),
                                        center = Offset(lensCenterX, lensCenterY),
                                        radius = lensRadius * 1.5f
                                    ),
                                    center = Offset(lensCenterX, lensCenterY),
                                    radius = lensRadius * 1.5f
                                )

                                // Vertical Laser Beam Sweeping inside Lens
                                val beamY = lensCenterY - lensRadius + (lensRadius * 2f * scanBeamPos)
                                val beamW = lensRadius * 1.6f
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Transparent, Color(0xFF00E5FF), Color.Transparent),
                                        startX = lensCenterX - beamW / 2f,
                                        endX = lensCenterX + beamW / 2f
                                    ),
                                    start = Offset(lensCenterX - beamW / 2f, beamY),
                                    end = Offset(lensCenterX + beamW / 2f, beamY),
                                    strokeWidth = 3.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // Translucent Glass Lens
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0x3300E5FF), Color(0x1000E5FF)),
                                        center = Offset(lensCenterX, lensCenterY),
                                        radius = lensRadius
                                    ),
                                    center = Offset(lensCenterX, lensCenterY),
                                    radius = lensRadius
                                )

                                // Lens Outer Rim Rings
                                drawCircle(
                                    color = Color.White,
                                    center = Offset(lensCenterX, lensCenterY),
                                    radius = lensRadius,
                                    style = Stroke(width = 3.5.dp.toPx())
                                )
                                drawCircle(
                                    color = Color(0xFF00E5FF),
                                    center = Offset(lensCenterX, lensCenterY),
                                    radius = lensRadius,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )

                                // Magnifying Glass Handle (at 42-degree angle)
                                val handleAngle = Math.toRadians(42.0)
                                val hStartX = lensCenterX + (lensRadius * cos(handleAngle)).toFloat()
                                val hStartY = lensCenterY + (lensRadius * sin(handleAngle)).toFloat()
                                val hEndX = hStartX + (w * 0.20f * cos(handleAngle)).toFloat()
                                val hEndY = hStartY + (w * 0.20f * sin(handleAngle)).toFloat()

                                drawLine(
                                    color = Color.White,
                                    start = Offset(hStartX, hStartY),
                                    end = Offset(hEndX, hEndY),
                                    strokeWidth = 5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF00E5FF),
                                    start = Offset(hStartX, hStartY),
                                    end = Offset(hEndX, hEndY),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // C. Verification Checkmark Pulse Highlight inside Lens
                                val checkPath = Path().apply {
                                    moveTo(lensCenterX - lensRadius * 0.28f, lensCenterY)
                                    lineTo(lensCenterX - lensRadius * 0.05f, lensCenterY + lensRadius * 0.22f)
                                    lineTo(lensCenterX + lensRadius * 0.32f, lensCenterY - lensRadius * 0.20f)
                                }
                                drawPath(
                                    path = checkPath,
                                    color = Color(0xFF2DD4BF).copy(alpha = checkmarkPulse),
                                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                        }
                    }

                    // Sparkle Star Accent
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 16.dp, end = 16.dp)
                            .size(28.dp)
                    ) {
                        drawSparkleStar(
                            center = Offset(size.width * 0.7f, size.height * 0.3f),
                            sizePx = 10f,
                            color = SplashCyanAccent
                        )
                        drawSparkleStar(
                            center = Offset(size.width * 0.3f, size.height * 0.7f),
                            sizePx = 6f,
                            color = SplashBlueAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // App Title
                Text(
                    text = "TruthLens",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Subtitle: "Multimodal Fact & Media Verification"
                Text(
                    text = "Multimodal Fact & Media Verification",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SplashCyanAccent,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Pill Tag: "Think. Verify. Share."
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0x261E293B),
                    border = BorderStroke(1.dp, Color(0x4D38BDF8))
                ) {
                    Text(
                        text = "Think. Verify. Share.",
                        color = SplashBlueAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                    )
                }
            }

            // 3. Bottom Animated Progress Indicator & Footer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(alphaAnim.value)
            ) {
                // Animated Progress Bar
                LinearProgressIndicator(
                    progress = { progressAnim.value },
                    modifier = Modifier
                        .width(150.dp)
                        .height(3.dp)
                        .clip(CircleShape),
                    color = SplashCyanAccent,
                    trackColor = Color(0x331E293B)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Footer Text
                Text(
                    text = "ALL-IN-ONE DIGITAL TRUST",
                    color = Color(0xFF64748B),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreview() {
    SplashScreen()
}
