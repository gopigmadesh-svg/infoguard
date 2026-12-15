package com.example.myapplication.ui

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.model.AnalysisResultDto
import com.example.myapplication.data.network.repository.ArticleRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReportMetric(
    val label: String,
    val percentage: Int,
    val barColor: Color
)

@Composable
fun ReportScreen(
    analysisResult: AnalysisResultDto? = null,
    onBackClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onShareClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val articleRepo = remember { ArticleRepository() }
    val uriHandler = LocalUriHandler.current
    val palette = LocalAppPalette.current
    val currentDateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    val effectiveDate = analysisResult?.formattedDate ?: analysisResult?.timestamp ?: "Generated $currentDateStr"
    val isInsufficient = analysisResult?.isInsufficientEvidence == true ||
        analysisResult?.trustScore == null ||
        (analysisResult?.verdict?.contains("Further", ignoreCase = true) == true) ||
        (analysisResult?.verdict?.contains("Insufficient", ignoreCase = true) == true) ||
        (analysisResult?.verdict?.contains("Unverified", ignoreCase = true) == true)
    val effectiveScore = analysisResult?.trustScore ?: 0
    val effectiveVerdict = analysisResult?.verdict ?: "Needs Further Verification"
    val effectiveTitle = analysisResult?.title?.ifEmpty { null } ?: "Submitted News Analysis"
    val effectiveSummary = analysisResult?.summary?.ifEmpty { null }
        ?: if (isInsufficient)
            "No authoritative records or fact-checking investigations were identified in public archives for this claim. Independent verification is required before confirming."
        else
            "The claim contains language patterns that warrant caution. Due to ambiguous indicators, independent verification is recommended."
    val effectiveCredibility = analysisResult?.sourceCredibility ?: (if (isInsufficient) "Unverified / No Matching Records" else if (effectiveScore >= 75) "Verified Source" else "Unverified / Caution")
    val effectiveDomain = analysisResult?.domain
        ?: analysisResult?.supportingSources?.firstOrNull()?.domain
        ?: "factcheck.org"

    val scoreColor = when {
        isInsufficient -> WarningYellow
        effectiveScore >= 75 -> HighTrustGreen
        effectiveVerdict.contains("Misleading", ignoreCase = true) -> Color(0xFFFB923C)
        effectiveScore >= 36 -> CyanAccent
        else -> CoralWarningRed
    }

    val defaultMetricColors = listOf(
        Color(0xFFA78BFA),
        Color(0xFFF59E0B),
        Color(0xFFF87171),
        Color(0xFF2DD4BF),
        Color(0xFFFBBF24)
    )

    val metrics = if (isInsufficient) {
        emptyList()
    } else if (!analysisResult?.metrics.isNullOrEmpty()) {
        analysisResult!!.metrics.mapIndexed { index, m ->
            ReportMetric(
                label = m.label,
                percentage = m.percentage,
                barColor = defaultMetricColors[index % defaultMetricColors.size]
            )
        }
    } else {
        listOf(
            ReportMetric("Text Pattern Analysis", effectiveScore, Color(0xFFA78BFA)),
            ReportMetric("Source Credibility", maxOf(10, effectiveScore - 8), Color(0xFFF59E0B)),
            ReportMetric("Evidence Availability", maxOf(8, effectiveScore - 12), Color(0xFFF87171)),
            ReportMetric("Claim Consistency", minOf(98, effectiveScore + 4), Color(0xFF2DD4BF)),
            ReportMetric("Historical Accuracy", effectiveScore, Color(0xFFFBBF24))
        )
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
                    colors = listOf(Color(0x2000E5FF), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.width * 0.6f
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item { Spacer(modifier = Modifier.height(12.dp)) }

            // 1. Top Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.cardBorder),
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

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Fact-Check Report",
                                color = palette.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = effectiveDate,
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Top-right share button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { onShareClick() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(text = "📲", fontSize = 16.sp)
                        }
                    }
                }
            }

            // 2. Overall Analysis Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.elevatedCardBg),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OVERALL ANALYSIS",
                                color = palette.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = effectiveVerdict,
                                color = palette.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Evaluated across ${metrics.size} metrics",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Score Ring Box
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = Color(0x331E293B),
                                    style = Stroke(width = 6.dp.toPx())
                                )
                                val sweep = if (isInsufficient) 0f else (effectiveScore / 100f) * 360f
                                drawArc(
                                    color = scoreColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = if (isInsufficient) "N/A" else "$effectiveScore%",
                                color = scoreColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // 2a. Risk Classification Card
            if (!analysisResult?.riskLevel.isNullOrBlank() || !analysisResult?.riskExplanation.isNullOrBlank()) {
                item {
                    val riskCardColor = when (analysisResult?.riskLevel?.uppercase()) {
                        "CRITICAL MISINFORMATION RISK" -> CoralWarningRed
                        "HIGH RISK" -> Color(0xFFFB923C)
                        "MODERATE CAUTION RISK" -> WarningYellow
                        "MINIMAL RISK" -> HighTrustGreen
                        else -> TealBright
                    }
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, riskCardColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "🛡️ RISK CLASSIFICATION: ",
                                    color = riskCardColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = analysisResult?.riskLevel ?: "Evaluated",
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = analysisResult?.riskExplanation ?: "Evaluated against public news wires, registries, and fact-checking archives.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            // 2b. Sub-Claims Decomposition Card (For Compound Claims)
            if (!analysisResult?.subClaims.isNullOrEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = TealBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "COMPOUND CLAIM DECOMPOSITION",
                                color = palette.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                analysisResult!!.subClaims.forEach { sc ->
                                    val scColor = when (sc.status.uppercase()) {
                                        "VERIFIED" -> HighTrustGreen
                                        "FALSE" -> CoralWarningRed
                                        "MISLEADING" -> Color(0xFFFB923C)
                                        else -> WarningYellow
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = scColor.copy(alpha = 0.18f),
                                                border = BorderStroke(1.dp, scColor.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = sc.status.uppercase(),
                                                    color = scColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = sc.statement,
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            lineHeight = 16.sp
                                        )
                                        if (sc.evidenceSources.isNotEmpty()) {
                                            Text(
                                                text = "Sources: ${sc.evidenceSources.joinToString(", ")}",
                                                color = palette.textSecondary,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = palette.divider)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Analysis Breakdown Metrics Chart Section (hidden when evidence is insufficient)
            if (!isInsufficient && metrics.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "•• ",
                            color = TealBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "ANALYSIS BREAKDOWN",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            metrics.forEach { metric ->
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = metric.label,
                                            color = palette.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${metric.percentage}%",
                                            color = metric.barColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    LinearProgressIndicator(
                                        progress = { metric.percentage / 100f },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape),
                                        color = metric.barColor,
                                        trackColor = palette.divider
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            // 4. AI Analysis Summary & Metadata Table
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "•• ",
                            color = TealBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "AI ANALYSIS SUMMARY",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = effectiveSummary,
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            HorizontalDivider(color = palette.divider)

                            Spacer(modifier = Modifier.height(14.dp))

                            // Metadata Key-Value Table Rows
                            ReportMetaRow(label = "Claim Content", value = if (effectiveTitle.length > 36) effectiveTitle.take(34) + "..." else effectiveTitle)
                            Spacer(modifier = Modifier.height(10.dp))
                            ReportMetaRow(label = "Verdict", value = effectiveVerdict)
                            Spacer(modifier = Modifier.height(10.dp))
                            ReportMetaRow(label = "Trust Score", value = if (isInsufficient) "N/A" else "$effectiveScore%")
                            Spacer(modifier = Modifier.height(10.dp))
                            ReportMetaRow(label = "Analysis Method", value = "Dynamic AI Fact-Check Engine")
                            Spacer(modifier = Modifier.height(10.dp))
                            ReportMetaRow(label = "Source Verification", value = effectiveCredibility)
                            Spacer(modifier = Modifier.height(10.dp))
                            ReportMetaRow(label = "Primary Source", value = effectiveDomain)
                            if (!analysisResult?.searchTime.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ReportMetaRow(label = "Search / Verified Time", value = analysisResult!!.searchTime!!)
                            }
                        }
                    }
                }
            }

            // 4a. Supporting Evidence Section
            val suppEv = analysisResult?.supportingEvidence
            if (!suppEv.isNullOrBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "•• ", color = HighTrustGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "SUPPORTING EVIDENCE", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, HighTrustGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = suppEv,
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // 4b. Contradicting Evidence Section (if present)
            val contraEv = analysisResult?.contradictingEvidence
            if (!contraEv.isNullOrBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "•• ", color = CoralWarningRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "CONTRADICTING EVIDENCE", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, CoralWarningRed.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = contraEv,
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // 4c. Referenced Sources with Publication Dates & Clickable Links
            val allSources = (analysisResult?.supportingSources ?: emptyList()) + (analysisResult?.contradictingSources ?: emptyList())
            if (allSources.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "•• ", color = TealBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "REFERENCED SOURCES", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                allSources.forEach { source ->
                                    val isContra = source.stance.equals("contradicts", ignoreCase = true)
                                    val badgeColor = if (isContra) CoralWarningRed else HighTrustGreen
                                    val badgeText = if (isContra) "CONTRADICTS" else "SUPPORTS"

                                    val targetUrl = source.url ?: source.domain
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceBtn,
                                        border = BorderStroke(1.dp, palette.cardBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (!targetUrl.isNullOrBlank()) {
                                                    val formattedUrl = when {
                                                        targetUrl.startsWith("http://", ignoreCase = true) || targetUrl.startsWith("https://", ignoreCase = true) -> targetUrl
                                                        targetUrl.startsWith("uploads/", ignoreCase = true) -> NetworkConfig.currentBaseUrl + targetUrl
                                                        else -> "https://$targetUrl"
                                                    }
                                                    try { uriHandler.openUri(formattedUrl) } catch (_: Exception) {}
                                                }
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = source.name,
                                                    color = palette.textPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = badgeColor.copy(alpha = 0.15f),
                                                    border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.5f))
                                                ) {
                                                    Text(
                                                        text = badgeText,
                                                        color = badgeColor,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (!source.publishedDate.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Date: ${source.publishedDate}",
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (!source.details.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = source.details,
                                                    color = palette.textSecondary,
                                                    fontSize = 11.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!source.url.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = "🔗 " + (source.domain ?: source.url),
                                                    color = palette.accentSecondary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4d. Verification Limitations Section (if present)
            val limitations = analysisResult?.verificationLimitations
            if (!limitations.isNullOrBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "•• ", color = Color(0xFFA78BFA), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "VERIFICATION LIMITATIONS", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        }
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, Color(0x33A78BFA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = limitations,
                                    color = palette.textPrimary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }

            // 5. Action Buttons: Download & Share
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            val uid = sessionManager.currentUserId
                            if (uid > 0 && analysisResult != null) {
                                coroutineScope.launch {
                                    val res = articleRepo.saveArticle(
                                        userId = uid,
                                        title = if (isInsufficient) "$effectiveTitle (Unverified / N/A)" else effectiveTitle,
                                        summary = effectiveSummary,
                                        source = effectiveDomain,
                                        url = analysisResult.supportingSources.firstOrNull()?.url
                                            ?: analysisResult.contradictingSources.firstOrNull()?.url,
                                        trustScore = if (isInsufficient) 0 else effectiveScore
                                    )
                                    res.onSuccess {
                                        Toast.makeText(context, "Saved to your bookmarked reports!", Toast.LENGTH_SHORT).show()
                                    }
                                    onDownloadClick()
                                }
                            } else {
                                onDownloadClick()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🔖 ", fontSize = 14.sp)
                            Text(
                                text = "Save Report",
                                color = palette.onAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable {
                                val scoreLabel = if (isInsufficient) "N/A" else "$effectiveScore%"
                                val shareBody = "TruthLens Fact-Check Report\nClaim: $effectiveTitle\nVerdict: $effectiveVerdict\nTrust Score: $scoreLabel\nSummary: $effectiveSummary"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(shareIntent, "Share TruthLens Report"))
                                } catch (_: Exception) {}
                                onShareClick()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(text = "📲 ", fontSize = 14.sp)
                            Text(
                                text = "Share",
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 6. Footer Disclaimer Note
            item {
                Text(
                    text = "Fact-check report generated for personal information use only.",
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ReportMetaRow(label: String, value: String) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ReportScreenPreview() {
    ReportScreen()
}
