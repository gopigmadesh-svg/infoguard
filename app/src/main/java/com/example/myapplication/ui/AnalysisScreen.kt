package com.example.myapplication.ui

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.OcrProcessor
import com.example.myapplication.data.network.model.AnalysisResultDto
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.data.network.repository.TrendScoreStore
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AnalysisScreen(
    claimText: String = "",
    imageUri: Uri? = null,
    userId: Int? = null,
    onBackClick: () -> Unit = {},
    onAnalysisComplete: () -> Unit = {},
    onAnalysisSuccess: (AnalysisResultDto) -> Unit = { _ -> },
    onError: (String) -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isPreview = LocalInspectionMode.current
    val palette = LocalAppPalette.current
    val analysisRepository = remember { AnalysisRepository() }
    val sessionManager = remember { SessionManager(context) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var noClaimMessage by remember { mutableStateOf<String?>(null) }
    var manualClaimInput by remember { mutableStateOf("") }
    var submittedClaimOverride by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableStateOf(0) }
    var receivedResult by remember { mutableStateOf<AnalysisResultDto?>(null) }

    // Progress counter animation from 0% to 68% to 100%
    val progressAnim = remember { Animatable(if (isPreview) 0.68f else 0f) }

    // Pulse animation for central glowing rings
    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    if (!isPreview) {
        // Run API request and progress animation concurrently so UI reacts immediately
        LaunchedEffect(retryTrigger, claimText, imageUri) {
            errorMessage = null
            noClaimMessage = null
            receivedResult = null
            progressAnim.snapTo(0f)

            val repoResult = coroutineScope {
                val animJob = launch {
                    progressAnim.animateTo(
                        targetValue = 0.92f,
                        animationSpec = tween(durationMillis = 8000, easing = FastOutSlowInEasing)
                    )
                }

                val result = if (imageUri != null) {
                    val manualOrPassedInput = submittedClaimOverride?.trim()?.takeIf { it.isNotBlank() } ?: claimText.trim()
                    val safeUserClaim = if (manualOrPassedInput.isNotBlank()) {
                        OcrProcessor.evaluateExtractedText(manualOrPassedInput).validClaimText
                    } else null
                    val extractedOcrEval = if (safeUserClaim == null) {
                        OcrProcessor.evaluateExtractedText(OcrProcessor.extractTextFromImage(context, imageUri).trim())
                    } else null
                    val safeOcrClaim = extractedOcrEval?.validClaimText
                    analysisRepository.analyzeImageUri(
                        context = context,
                        userId = userId,
                        imageUri = imageUri,
                        claim = safeUserClaim ?: safeOcrClaim,
                        ocrText = safeOcrClaim
                    )
                } else {
                    val trimmed = claimText.trim()
                    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                        analysisRepository.analyzeUrl(userId, trimmed)
                    } else {
                        val textToAnalyze = claimText.ifBlank { "Unspecified News Claim" }
                        analysisRepository.analyzeClaim(userId, textToAnalyze)
                    }
                }

                animJob.cancel()
                result
            }

            if (repoResult.isSuccess) {
                receivedResult = repoResult.getOrNull()
                // Complete animation to 100%
                progressAnim.animateTo(
                    targetValue = 1.00f,
                    animationSpec = tween(durationMillis = 500, easing = LinearEasing)
                )
                delay(150.milliseconds)
                receivedResult?.let {
                    TrendScoreStore.invalidateCache()
                    TruthLensNotificationHelper.notifyScanComplete(
                        context = context,
                        sessionManager = sessionManager,
                        claimTitle = it.title,
                        verdict = it.verdict,
                        trustScore = it.trustScore
                    )
                    onAnalysisSuccess(it)
                } ?: run {
                    onAnalysisComplete()
                }
            } else {
                val err = repoResult.exceptionOrNull()?.message ?: "Could not connect to TruthLens analysis server"
                val isNoClaim = err.contains("No verifiable factual claim", ignoreCase = true) ||
                    err.contains("No readable factual claim", ignoreCase = true) ||
                    err.contains("incomplete or unreadable text", ignoreCase = true) ||
                    err.contains("Unable to extract a verifiable claim", ignoreCase = true) ||
                    err.contains("identification questions", ignoreCase = true) ||
                    err.contains("face-recognition", ignoreCase = true)
                if (isNoClaim) {
                    progressAnim.snapTo(0f)
                    noClaimMessage = err
                } else {
                    errorMessage = err
                    onError(err)
                }
            }
        }
    }

    val isAwaitingClaim = noClaimMessage != null
    val isFailed = errorMessage != null
    val activePulseScale = if (isFailed || isAwaitingClaim || isPreview) 1f else pulseScale
    val currentProgress = (progressAnim.value * 100).toInt()
    val effectiveImageClaim = submittedClaimOverride?.trim()?.takeIf { it.isNotBlank() }
        ?: claimText.trim().takeIf { OcrProcessor.isValidClaimText(it) }
    val displayClaim = when {
        imageUri != null && !effectiveImageClaim.isNullOrBlank() ->
            if (effectiveImageClaim.length > 55) effectiveImageClaim.take(52) + "..." else effectiveImageClaim
        imageUri != null -> "Visual Forensics & Media Analysis"
        claimText.isNotBlank() -> if (claimText.length > 55) claimText.take(52) + "..." else claimText
        else -> "Submitted news article claim..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = palette.bgColors
                )
            )
    ) {
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x3300E5FF), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.30f),
                radius = size.width * 0.75f
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { Spacer(modifier = Modifier.height(12.dp)) }

            // 1. Top Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { onBackClick() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawBackArrowIcon(color = palette.textPrimary, strokeWidth = 3.5f)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = when {
                                isAwaitingClaim -> "Add Claim to Verify"
                                errorMessage != null -> "Verification Failed"
                                else -> "Analyzing Information..."
                            },
                            color = palette.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when {
                                isAwaitingClaim -> "No verifiable claim text found in photo."
                                errorMessage != null -> "Could not complete backend verification."
                                else -> "Deep claim verification & source cross-check."
                            },
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Friendly guidance + manual claim entry if plain photo has no readable claim
            if (noClaimMessage != null) {
                item {
                    val isManualValid = OcrProcessor.isValidClaimText(manualClaimInput)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x2600E5FF)),
                        border = BorderStroke(1.dp, CyanAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ℹ️ No Verifiable Claim Detected",
                                color = CyanAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = noClaimMessage ?: "",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            OutlinedTextField(
                                value = manualClaimInput,
                                onValueChange = { manualClaimInput = it },
                                placeholder = {
                                    Text(
                                        text = "Enter a claim related to this photo (4+ words)...",
                                        color = palette.textSecondary,
                                        fontSize = 11.sp
                                    )
                                },
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    color = palette.textPrimary,
                                    fontSize = 12.sp
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.accentSecondary,
                                    unfocusedBorderColor = palette.cardBorder,
                                    cursorColor = palette.accentSecondary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        if (isManualValid) {
                                            submittedClaimOverride = manualClaimInput.trim()
                                            noClaimMessage = null
                                            retryTrigger++
                                        }
                                    },
                                    enabled = isManualValid,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = "Verify Claim", color = palette.onAccent, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onBackClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = "Go Back", color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // Error Notice Banner if failure occurs
            if (errorMessage != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x33F87171)),
                        border = BorderStroke(1.dp, CoralWarningRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "⚠️ Verification Error",
                                color = CoralWarningRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = errorMessage ?: "Unknown server error occurred",
                                color = palette.textPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        retryTrigger++
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = "Retry", color = palette.onAccent, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onBackClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = "Go Back", color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Central Radar Animation Scanner
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(240.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f

                            // Outer diffuse ripple ring
                            drawCircle(
                                color = Color(0x1A00E5FF),
                                radius = 110.dp.toPx() * activePulseScale,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = 1.dp.toPx())
                            )

                            // Middle glowing ring
                            drawCircle(
                                color = Color(0x3300E5FF),
                                radius = 85.dp.toPx() * activePulseScale,
                                center = Offset(centerX, centerY),
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            // Innermost active glow disk
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x3300E5FF), Color.Transparent),
                                    center = Offset(centerX, centerY),
                                    radius = 65.dp.toPx()
                                ),
                                center = Offset(centerX, centerY),
                                radius = 65.dp.toPx()
                            )
                        }

                        // Central Badge Circle
                        Surface(
                            shape = CircleShape,
                            color = palette.cardBg,
                            border = BorderStroke(2.dp, palette.accent),
                            modifier = Modifier.size(86.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.size(38.dp)) {
                                    drawShieldPath(color = Color(0x3300E5FF), isStroke = false)
                                    drawShieldPath(color = palette.textPrimary, isStroke = true, strokeWidth = 3f)
                                    drawCheckmarkPath(color = palette.accentSecondary, strokeWidth = 4f)
                                }
                            }
                        }

                        // Orbiting Sparkle Star Pill
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF00E5FF),
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = "✨", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Percentage Display
                    Text(
                        text = when {
                            isAwaitingClaim -> "Ready"
                            errorMessage != null -> "Stopped"
                            else -> "$currentProgress%"
                        },
                        color = when {
                            isAwaitingClaim -> CyanAccent
                            errorMessage != null -> CoralWarningRed
                            else -> Color(0xFF38BDF8)
                        },
                        fontSize = if (isFailed) 28.sp else 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = when {
                            isAwaitingClaim -> "enter a claim above to verify"
                            errorMessage != null -> "verification stopped at $currentProgress%"
                            else -> "analysis in progress"
                        },
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // 3. Current Submission Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x2600E5FF))
                            ) {
                                Text(text = if (imageUri != null) "🖼️" else "📄", fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = displayClaim,
                                    color = palette.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (imageUri != null) "Analyzing visual forensics & manipulation signals" else "Analyzing NLP semantics and sources",
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Animated Progress Indicator
                        LinearProgressIndicator(
                            progress = { progressAnim.value },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = when {
                                isFailed -> CoralWarningRed
                                isAwaitingClaim -> palette.accentSecondary
                                else -> palette.accent
                            },
                            trackColor = palette.divider
                        )
                    }
                }
            }

            // 4. Timeline Step-by-Step Checklist
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AnalysisStepRow(
                        title = "Text Pattern Analysis",
                        subtitle = when {
                            currentProgress >= 30 -> "Completed"
                            isAwaitingClaim -> "Awaiting Claim"
                            isFailed -> "Stopped"
                            else -> "In Progress..."
                        },
                        isCompleted = currentProgress >= 30,
                        isInProgress = !isFailed && !isAwaitingClaim && currentProgress < 30
                    )
                    AnalysisStepRow(
                        title = "Source Credibility Check",
                        subtitle = when {
                            currentProgress >= 60 -> "Completed"
                            isAwaitingClaim -> "Pending Claim"
                            isFailed -> "Stopped"
                            currentProgress >= 30 -> "In Progress..."
                            else -> "Pending"
                        },
                        isCompleted = currentProgress >= 60,
                        isInProgress = !isFailed && !isAwaitingClaim && currentProgress in 30..59
                    )
                    AnalysisStepRow(
                        title = "Claims and Evidence Review",
                        subtitle = when {
                            currentProgress >= 90 -> "Completed"
                            isAwaitingClaim -> "Pending Claim"
                            isFailed -> "Stopped"
                            currentProgress >= 60 -> "In Progress..."
                            else -> "Pending"
                        },
                        isCompleted = currentProgress >= 90,
                        isInProgress = !isFailed && !isAwaitingClaim && currentProgress in 60..89
                    )
                    AnalysisStepRow(
                        title = "Cross-Source Aggregation",
                        subtitle = when {
                            currentProgress >= 100 -> "Completed"
                            isAwaitingClaim -> "Pending Claim"
                            isFailed -> "Stopped"
                            currentProgress >= 90 -> "In Progress..."
                            else -> "Pending"
                        },
                        isCompleted = currentProgress >= 100,
                        isInProgress = !isFailed && !isAwaitingClaim && currentProgress in 90..99
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun AnalysisStepRow(
    title: String,
    subtitle: String,
    isCompleted: Boolean,
    isInProgress: Boolean
) {
    val palette = LocalAppPalette.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        border = BorderStroke(
            width = 1.dp,
            color = if (isInProgress) palette.accent.copy(alpha = 0.5f) else palette.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = when {
                    isCompleted -> HighTrustGreen.copy(alpha = 0.2f)
                    isInProgress -> palette.accent.copy(alpha = 0.2f)
                    else -> palette.surfaceBtn
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isCompleted -> HighTrustGreen
                        isInProgress -> palette.accent
                        else -> palette.cardBorder
                    }
                ),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCompleted) {
                        Canvas(modifier = Modifier.size(10.dp)) {
                            drawCheckmarkPath(color = HighTrustGreen, strokeWidth = 2.5f)
                        }
                    } else if (isInProgress) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = if (isInProgress) palette.accent else palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AnalysisScreenPreview() {
    AnalysisScreen()
}
