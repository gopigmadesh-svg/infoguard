package com.example.myapplication.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.myapplication.data.network.model.RecentScanDto
import com.example.myapplication.data.network.model.UserDto
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.ProfileRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.ui.theme.AppTheme
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

val HighTrustGreen = Color(0xFF10B981)
val LowTrustRed = Color(0xFFEF4444)
val WarningYellow = Color(0xFFF59E0B)

@Composable
fun HomeScreen(
    currentTheme: String = "Dark Cyan",
    onBackToSplash: () -> Unit = {},
    onAskAiClick: () -> Unit = {},
    onScanNewsClick: () -> Unit = {},
    onScanImageClick: () -> Unit = {},
    onCheckUrlClick: () -> Unit = {},
    onScanHistoryClick: () -> Unit = {},
    onOpenTrendScoreClick: () -> Unit = {},
    onQuickFactCheckClick: (String) -> Unit = {},
    onRecentScanClick: (RecentScanDto) -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var quickClaimIndex by remember { mutableIntStateOf(0) }

    val quickFactCheckClaims = remember {
        listOf(
            "Drinking hot lemon water completely cures viral infections and replaces medical treatment." to "Health Claim",
            "NASA's James Webb Space Telescope captured deep-field infrared images of early galaxies." to "Science Claim",
            "Leaving a phone charging overnight permanently ruins lithium-ion batteries in one week." to "Tech Myth",
            "Global childhood vaccination programs have prevented tens of millions of measles deaths." to "Public Health"
        )
    }

    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val sessionManager = remember { SessionManager(context) }
    val profileRepo = remember { ProfileRepository() }
    val analysisRepo = remember { AnalysisRepository() }

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary
    val surfaceBtn = palette.surfaceBtn
    val accentColor = palette.accent

    var showDailyFactDialog by remember { mutableStateOf(false) }
    var dailyFactIndex by remember { mutableIntStateOf(0) }
    val dailyFactsList = remember {
        listOf(
            "Over 60% of news links shared on social media are re-posted without the sender ever opening or reading the full article body text.",
            "Deepfake image detection often reveals subtle light inconsistencies in eye reflections, earlobe asymmetry, and unnatural teeth alignment.",
            "Spoofed domain URLs frequently use lookalike Cyrillic or Unicode characters (e.g. replacing 'o' with '0') to impersonate trusted news organizations.",
            "Primary research studies from peer-reviewed databases like PubMed and NIH provide the highest evidence rating when verifying health claims."
        )
    }

    val currentUserId = remember(sessionManager.currentUserId) { sessionManager.currentUserId }
    var displayName by remember(sessionManager.currentUserName, sessionManager.currentUserEmail) {
        mutableStateOf(
            sessionManager.currentUserName.ifEmpty {
                sessionManager.currentUserEmail.substringBefore("@").ifEmpty { "Madesh.G" }
            }
        )
    }

    var userScans by remember(currentUserId) { mutableStateOf<List<RecentScanDto>>(emptyList()) }

    LaunchedEffect(currentUserId) {
        if (!isPreview && currentUserId > 0) {
            coroutineScope {
                val profileDeferred = async { profileRepo.getProfile(currentUserId) }
                val scansDeferred = async { analysisRepo.getRecentScans(currentUserId, limit = 50) }

                profileDeferred.await().onSuccess { profile ->
                    if (profile.name.isNotBlank()) {
                        displayName = profile.name
                    }
                    sessionManager.saveUserProfile(profile)
                }

                scansDeferred.await().onSuccess { scans ->
                    userScans = scans
                }
            }
        }
    }

    val hasHistory = userScans.isNotEmpty()
    val calculatedScore = if (hasHistory) {
        val scores = userScans.mapNotNull { it.trustScore }
        if (scores.isNotEmpty()) scores.average().roundToInt() else null
    } else null

    val (statusLabel, statusColor, explanationText) = when {
        !hasHistory -> Triple(
            "NO CHECKS YET",
            TealBright,
            "Perform your first claim check to start tracking your personal trust score."
        )
        calculatedScore != null && calculatedScore >= 75 -> Triple(
            "RELIABLE",
            HighTrustGreen,
            "Your recent checks show strong credibility patterns."
        )
        calculatedScore != null && calculatedScore >= 50 -> Triple(
            "QUESTIONABLE",
            WarningYellow,
            "Your recent checks show mixed credibility. Exercise caution."
        )
        calculatedScore == null -> Triple(
            "NEEDS VERIFICATION",
            WarningYellow,
            "Your recent checks lacked sufficient external evidence for a numeric score."
        )
        else -> Triple(
            "UNVERIFIED",
            LowTrustRed,
            "Your recent checks indicate potential misinformation. Cross-verify sources."
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = bgColors
                )
            )
    ) {
        // Ambient background radial glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowColor = if (isDark) Color(0x2000E5FF) else Color(0x140E7490)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.20f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.20f),
                radius = size.width * 0.65f
            )
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { Spacer(modifier = Modifier.height(36.dp)) }

                // 1. Top Header Greeting
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "WELCOME BACK",
                                color = TealBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Hello, ${if (displayName == "User" || displayName.isBlank()) "Madesh.G" else displayName} 👋",
                                    color = textPrimary,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0x2600E5FF),
                                    border = BorderStroke(1.dp, Color(0x4D00E5FF)),
                                    modifier = Modifier.clickable { showDailyFactDialog = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(text = "💡 ", fontSize = 10.sp)
                                        Text(
                                            text = "Daily Fact",
                                            color = CyanAccent,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hasHistory) "Personal trust score active." else "Start fact-checking claims today.",
                                color = textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // 2. Trust Score Banner Card
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, if (isDark) Color(0x4D00E5FF) else Color(0x3300E5FF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth(0.70f)) {
                                Text(
                                    text = "YOUR TRUST SCORE",
                                    color = TealBright,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = when {
                                            !hasHistory -> "--"
                                            calculatedScore != null -> "$calculatedScore"
                                            else -> "N/A"
                                        },
                                        color = textPrimary,
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    if (!hasHistory || calculatedScore != null) {
                                        Text(
                                            text = "/100",
                                            color = textSecondary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = statusColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = statusLabel,
                                        color = statusColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = explanationText,
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable { onOpenTrendScoreClick() }
                                ) {
                                    Text(
                                        text = "📊 TrendScore & Topic Insights ›",
                                        color = accentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(72.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawAnalyticsShieldIcon(color = accentColor, strokeWidth = 4f)
                                }
                            }
                        }
                    }
                }

                // 3. Quick Actions Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "•• ",
                            color = TealBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "QUICK ACTIONS",
                            color = textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Scan News",
                            subtitle = "Check text for misleading claims",
                            iconEmoji = "📄",
                            iconBgColor = Color(0x2600E5FF),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onScanNewsClick() }
                        )
                        QuickActionCard(
                            title = "Scan Image",
                            subtitle = "Inspect an image or visual claim",
                            iconEmoji = "🖼️",
                            iconBgColor = Color(0x267C3AED),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onScanImageClick() }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Check URL",
                            subtitle = "Paste a website or article link",
                            iconEmoji = "🔗",
                            iconBgColor = Color(0x26F59E0B),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onCheckUrlClick() }
                        )
                        QuickActionCard(
                            title = "Scan History",
                            subtitle = "View your previous checks",
                            iconEmoji = "⏱️",
                            iconBgColor = Color(0x2610B981),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onScanHistoryClick() }
                        )
                    }
                }

                // 3b. Quick Fact Check Interactive Card
                item {
                    val currentPair = quickFactCheckClaims[quickClaimIndex % quickFactCheckClaims.size]
                    val quickClaim = currentPair.first
                    val quickTag = currentPair.second
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.accentSecondary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, palette.accentSecondary.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "⚡ QUICK FACT CHECK • ${quickTag.uppercase()}",
                                        color = palette.accentSecondary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = surfaceBtn,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.clickable {
                                        quickClaimIndex = (quickClaimIndex + 1) % quickFactCheckClaims.size
                                    }
                                ) {
                                    Text(
                                        text = "↻ Next",
                                        color = textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = "“$quickClaim”",
                                color = textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.accentSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onQuickFactCheckClick(quickClaim) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Send to Scan & Verify ➔",
                                        color = palette.onAccent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Recent Scans Section Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = TealBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "RECENT SCANS",
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }

                        Text(
                            text = "See History",
                            color = CyanAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onScanHistoryClick() }
                        )
                    }
                }

                // Recent Scans List
                if (userScans.isNotEmpty()) {
                    items(userScans.take(5), key = { it.id }) { scan ->
                        RecentScanCard(
                            scan = scan,
                            onClick = { onRecentScanClick(scan) }
                        )
                    }
                } else {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0x201E293B)),
                            border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No recent checks yet. Perform a news scan to build your history.",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }

            // 5. Fixed Bottom Navigation Bar
            TruthLensBottomNavBar(
                selectedTabIndex = 0,
                onTabSelected = { idx ->
                    selectedTab = idx
                    onTabSelected(idx)
                }
            )
        }
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    iconEmoji: String,
    iconBgColor: Color,
    modifier: Modifier = Modifier,
    isDark: Boolean = true
) {
    val cardBg = AppTheme.getCardBg(isDark)
    val cardBorder = AppTheme.getCardBorder(isDark)
    val textPrimary = AppTheme.getTextPrimary(isDark)
    val textSecondary = AppTheme.getTextSecondary(isDark)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBgColor)
            ) {
                Text(text = iconEmoji, fontSize = 20.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                color = textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                color = textSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RecentScanCard(
    scan: RecentScanDto,
    onClick: () -> Unit = {},
    isDark: Boolean = true
) {
    val cardBg = AppTheme.getCardBg(isDark)
    val cardBorder = AppTheme.getCardBorder(isDark)
    val textPrimary = AppTheme.getTextPrimary(isDark)
    val textSecondary = AppTheme.getTextSecondary(isDark)

    val score = scan.trustScore ?: 0
    val isInsuff = scan.isInsufficientEvidence || scan.trustScore == null
    val (color, emoji) = when {
        isInsuff -> WarningYellow to "🔍"
        score >= 75 -> HighTrustGreen to "📄"
        score >= 50 -> WarningYellow to "📄"
        else -> LowTrustRed to "🚨"
    }
    val typeAndDate = "${scan.scanType.replaceFirstChar { it.uppercase() }} • ${if (scan.createdAt.length >= 10) scan.createdAt.take(10) else scan.createdAt}"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
                        .background(color.copy(alpha = 0.15f))
                ) {
                    Text(text = emoji, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = scan.title,
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = typeAndDate,
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Status Badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = color.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
            ) {
                Text(
                    text = scan.verdict.uppercase(),
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun TruthLensBottomNavBar(
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    fourthTabAsTips: Boolean = false
) {
    val palette = LocalAppPalette.current
    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = palette.navBarBg,
        border = BorderStroke(1.dp, palette.navBarBorder),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = NavTabIcon.HOME,
                label = "Home",
                isSelected = selectedTabIndex == 0,
                onClick = { onTabSelected(0) }
            )
            BottomNavItem(
                icon = NavTabIcon.SCAN,
                label = "Scan",
                isSelected = selectedTabIndex == 1,
                onClick = { onTabSelected(1) }
            )
            BottomNavItem(
                icon = NavTabIcon.AI_ASSISTANT,
                label = "AI Assistant",
                isSelected = selectedTabIndex == 2,
                onClick = { onTabSelected(2) }
            )
            BottomNavItem(
                icon = NavTabIcon.HISTORY,
                label = "History",
                isSelected = selectedTabIndex == 3,
                onClick = { onTabSelected(3) }
            )
            BottomNavItem(
                icon = NavTabIcon.PROFILE,
                label = "Profile",
                isSelected = selectedTabIndex == 4,
                onClick = { onTabSelected(4) }
            )
        }
    }
}

@Composable
fun RowScope.BottomNavItem(
    icon: NavTabIcon,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.86f
            isSelected -> 1.14f
            else -> 1.0f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "NavIconScale"
    )
    val iconOffsetY by animateDpAsState(
        targetValue = if (isSelected) (-2).dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NavIconLift"
    )
    val pillBgColor by animateColorAsState(
        targetValue = if (isSelected) palette.accent.copy(alpha = 0.18f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "NavPillBg"
    )
    val pillBorderColor by animateColorAsState(
        targetValue = if (isSelected) palette.accent.copy(alpha = 0.65f) else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "NavPillBorder"
    )
    val iconTintColor by animateColorAsState(
        targetValue = if (isSelected) palette.accent else palette.textSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "NavIconTint"
    )
    val labelTextColor by animateColorAsState(
        targetValue = if (isSelected) palette.accent else palette.textSecondary,
        animationSpec = tween(durationMillis = 220),
        label = "NavLabelText"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 34.dp, color = palette.accent),
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(46.dp)
                .height(32.dp)
                .offset(y = iconOffsetY)
                .clip(RoundedCornerShape(16.dp))
                .background(pillBgColor)
                .border(
                    width = if (isSelected) 1.2.dp else 0.dp,
                    color = pillBorderColor,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Canvas(
                modifier = Modifier
                    .size(21.dp)
                    .scale(iconScale)
            ) {
                drawNavTabIcon(
                    icon = icon,
                    color = iconTintColor,
                    isSelected = isSelected
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = label,
            color = labelTextColor,
            fontSize = 9.5.sp,
            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Box(
            modifier = Modifier
                .width(if (isSelected) 16.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isSelected) palette.accent else Color.Transparent)
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenDashboardPreview() {
    HomeScreen()
}
