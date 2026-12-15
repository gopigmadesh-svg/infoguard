package com.example.myapplication.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.network.model.TrendInsightsDto
import com.example.myapplication.data.network.model.TrendTopicItemDto
import com.example.myapplication.data.network.model.TrendingClaimItemDto
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.data.network.repository.TrendScoreStore
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

data class TrendingClaimItem(
    val id: String,
    val title: String,
    val categoryAndSearches: String,
    val statusText: String,
    val statusColor: Color,
    val iconEmoji: String,
    val iconBgColor: Color
)

private fun TrendingClaimItemDto.toUiClaim(): TrendingClaimItem {
    val isFalse = verdict.contains("False", ignoreCase = true) || verdict.contains("Fake", ignoreCase = true)
    val isMisleading = verdict.contains("Misleading", ignoreCase = true)
    val isInsuff = isInsufficientEvidence || trustScore == null ||
        verdict.contains("Further", ignoreCase = true) || verdict.contains("Unverified", ignoreCase = true)

    val (statusLabel, color) = when {
        isFalse -> "FALSE" to LowTrustRed
        isMisleading -> "MISLEADING" to WarningYellow
        isInsuff -> "NEEDS CONTEXT" to WarningYellow
        else -> "VERIFIED" to HighTrustGreen
    }
    val (emoji, bg) = when (topic.lowercase()) {
        "health" -> "💊" to Color(0x26F59E0B)
        "technology" -> "🤖" to Color(0x267C3AED)
        "science" -> "🌱" to Color(0x2610B981)
        "politics" -> "🏛️" to Color(0x2600E5FF)
        "economy" -> "📈" to Color(0x262DD4BF)
        else -> "📰" to Color(0x2600E5FF)
    }
    val scoreText = trustScore?.let { "Trust Score: $it%" } ?: "Trust Score: N/A"
    return TrendingClaimItem(
        id = id.toString(),
        title = title,
        categoryAndSearches = "$topic • $scoreText",
        statusText = statusLabel,
        statusColor = color,
        iconEmoji = emoji,
        iconBgColor = bg
    )
}

@Composable
fun TopicInsightsScreen(
    onBackClick: () -> Unit = {},
    onClaimClick: (TrendingClaimItem) -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val palette = LocalAppPalette.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val analysisRepo = remember { AnalysisRepository() }
    val currentUserId = remember(sessionManager.currentUserId) { sessionManager.currentUserId }

    var insights by remember {
        mutableStateOf<TrendInsightsDto?>(
            if (isPreview) {
                TrendInsightsDto(
                    mostCheckedTopic = "Health",
                    mostCheckedCount = 4,
                    totalChecks = 7,
                    averageTrustScore = 64,
                    topicBreakdown = listOf(
                        TrendTopicItemDto("Health", 4, 57, 62),
                        TrendTopicItemDto("Science", 2, 29, 78),
                        TrendTopicItemDto("Technology", 1, 14, 50)
                    ),
                    trendingClaims = listOf(
                        TrendingClaimItemDto(1, "Vitamin supplements and immunity", "Health", "news", "Needs Further Verification", null, true)
                    )
                )
            } else {
                TrendScoreStore.getCachedSnapshot(currentUserId)
            }
        )
    }
    var lastUpdatedAtMs by remember { mutableLongStateOf(TrendScoreStore.getLastFetchedMillis(currentUserId)) }
    var isRefreshing by remember { mutableStateOf(false) }
    var staleErrorBanner by remember { mutableStateOf<String?>(null) }

    fun refreshInsights(forceRefresh: Boolean) {
        if (isPreview || currentUserId <= 0 || isRefreshing) return
        isRefreshing = true
        coroutineScope.launch {
            val res = TrendScoreStore.fetchInsights(
                repo = analysisRepo,
                userId = currentUserId,
                forceRefresh = forceRefresh
            )
            isRefreshing = false
            if (res.insights != null) {
                insights = res.insights
                if (res.updatedTimestampMs > 0L) {
                    lastUpdatedAtMs = res.updatedTimestampMs
                }
            }
            staleErrorBanner = if (res.errorMessage != null) {
                if (res.isStaleOnError) "Refresh failed (${res.errorMessage}). Showing last valid data."
                else res.errorMessage
            } else null
        }
    }

    LaunchedEffect(currentUserId) {
        refreshInsights(forceRefresh = false)
    }

    val activeInsights = insights
    val topicScore = activeInsights?.averageTrustScore
    val mostTopic = activeInsights?.mostCheckedTopic ?: if (currentUserId <= 0) "Sign In Required" else "No Topics Yet"
    val mostCount = activeInsights?.mostCheckedCount ?: 0
    val totalChecks = activeInsights?.totalChecks ?: 0
    val topicsList = activeInsights?.topicBreakdown.orEmpty()
    val trendingClaims = remember(activeInsights) {
        activeInsights?.trendingClaims?.map { it.toUiClaim() }.orEmpty()
    }
    val updatedLabel = if (lastUpdatedAtMs > 0L) {
        "Updated ${TruthLensNotificationHelper.formatRelativeTime(lastUpdatedAtMs)}"
    } else if (isRefreshing) {
        "Updating TrendScore..."
    } else {
        "14-day scan insights"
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
                    colors = listOf(palette.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.width * 0.6f
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(36.dp)) }

                // 1. Top Header Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "TrendScore & Insights",
                                    color = palette.textPrimary,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = updatedLabel,
                                    color = palette.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Refresh Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(42.dp)
                                .clickable(enabled = !isRefreshing) { refreshInsights(forceRefresh = true) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        color = palette.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(text = "↻", color = palette.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (!staleErrorBanner.isNullOrBlank()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, WarningYellow.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = staleErrorBanner ?: "",
                                color = WarningYellow,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 2. Most Checked Topic Banner Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "MOST CHECKED TOPIC",
                                        color = palette.accent,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = mostTopic,
                                    color = palette.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = if (totalChecks > 0) {
                                        "$mostCount of $totalChecks checks in past 14 days"
                                    } else {
                                        "Scan news, URLs, or images to populate TrendScore"
                                    },
                                    color = palette.textSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            // Circular Score Ring Box
                            val sweep = if (topicScore != null) (topicScore.coerceIn(0, 100) / 100f) * 360f else 0f
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(
                                        color = palette.cardBorder,
                                        style = Stroke(width = 5.dp.toPx())
                                    )
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = palette.accent,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Text(
                                    text = topicScore?.let { "$it%" } ?: "N/A",
                                    color = palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // 3. YOUR ACTIVITY Progress Bars
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = palette.accentSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "YOUR ACTIVITY",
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
                                if (topicsList.isEmpty()) {
                                    Text(
                                        text = if (isRefreshing) "Calculating topic distribution..." else "No verification activity in the past 14 days yet.",
                                        color = palette.textSecondary,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    topicsList.forEachIndexed { idx, topicItem ->
                                        val barColor = when (idx % 4) {
                                            0 -> palette.accentSecondary
                                            1 -> PurpleInfo
                                            2 -> HighTrustGreen
                                            else -> WarningYellow
                                        }
                                        TopicActivityRow(
                                            label = "${topicItem.topic} (${topicItem.count})",
                                            percentage = topicItem.percentage.coerceIn(0, 100),
                                            barColor = barColor,
                                            textPrimary = palette.textPrimary,
                                            textSecondary = palette.textSecondary,
                                            trackColor = palette.surfaceBtn
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. NOTABLE CHECKED CLAIMS Section
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "•• ",
                            color = palette.accentSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "RECENT TOPIC CLAIMS",
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                if (trendingClaims.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Verified and flagged claims you scan will appear here grouped by topic.",
                                color = palette.textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(trendingClaims, key = { it.id }) { claim ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onClaimClick(claim) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(14.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(claim.iconBgColor)
                                    ) {
                                        Text(text = claim.iconEmoji, fontSize = 20.sp)
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = claim.title,
                                            color = palette.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = claim.categoryAndSearches,
                                            color = palette.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = claim.statusColor.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, claim.statusColor.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = claim.statusText,
                                            color = claim.statusColor,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "›",
                                        color = palette.textSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // 5. Fixed 5-Tab Bottom Navigation Bar
            TruthLensBottomNavBar(
                selectedTabIndex = -1,
                onTabSelected = onTabSelected
            )
        }
    }
}

@Composable
fun TopicActivityRow(
    label: String,
    percentage: Int,
    barColor: Color,
    textPrimary: Color = Color.White,
    textSecondary: Color = Color(0xFF94A3B8),
    trackColor: Color = Color(0x331E293B)
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$percentage%",
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { percentage / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = trackColor
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TopicInsightsScreenPreview() {
    TopicInsightsScreen()
}
