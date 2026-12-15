package com.example.myapplication.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.myapplication.data.network.model.RecentScanDto
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.data.network.repository.TrendScoreStore
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    currentTheme: String = "Dark Cyan",
    onBackClick: () -> Unit = {},
    onItemClick: (RecentScanDto) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onStartCheckingClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val analysisRepo = remember { AnalysisRepository() }
    val currentUserId = remember(sessionManager.currentUserId) { sessionManager.currentUserId }

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var expandedCardId by remember { mutableStateOf<String?>(null) }
    var showClearAllConfirmDialog by remember { mutableStateOf(false) }
    var isClearingHistory by remember { mutableStateOf(false) }

    val userScans = remember { mutableStateListOf<RecentScanDto>() }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    fun loadScans() {
        if (!isPreview && currentUserId > 0) {
            isLoading = true
            loadError = null
            coroutineScope.launch {
                val result = analysisRepo.getRecentScans(currentUserId, limit = 80)
                isLoading = false
                result.onSuccess { scans ->
                    userScans.clear()
                    userScans.addAll(scans)
                }.onFailure { err ->
                    loadError = err.message ?: "Failed to load verification history."
                }
            }
        }
    }

    LaunchedEffect(currentUserId) {
        loadScans()
    }

    val filteredList = userScans.filter { scan ->
        val matchesSearch = scan.title.contains(searchQuery, ignoreCase = true) ||
                scan.scanType.contains(searchQuery, ignoreCase = true) ||
                scan.verdict.contains(searchQuery, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "All" -> true
            "News" -> scan.scanType.equals("news", ignoreCase = true)
            "Image" -> scan.scanType.equals("image", ignoreCase = true)
            "URL" -> scan.scanType.equals("url", ignoreCase = true)
            "Verified" -> !scan.verdict.contains("Unverified", ignoreCase = true) &&
                !scan.verdict.contains("Further", ignoreCase = true) &&
                (scan.verdict.contains("True", ignoreCase = true) || scan.verdict.contains("Verified", ignoreCase = true))
            "False" -> scan.verdict.contains("False", ignoreCase = true) || scan.verdict.contains("Fake", ignoreCase = true)
            else -> true
        }
        matchesSearch && matchesFilter && !scan.scanType.equals("ai_chat", ignoreCase = true)
    }

    val filterOptions = listOf("All", "News", "Image", "URL", "Verified", "False")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = bgColors
                )
            )
    ) {
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowColor = if (isDark) Color(0x2000E5FF) else Color(0x140E7490)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                        drawBackArrowIcon(color = textPrimary, strokeWidth = 3.5f)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "Scan History",
                                    color = textPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Previous 14 days of verification records.",
                                    color = textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Unique Clear All Action Button (Symmetrical 42dp Glass Button)
                        if (userScans.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceBtn,
                                border = BorderStroke(1.dp, LowTrustRed.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable { showClearAllConfirmDialog = true }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Text(
                                        text = "🗑️",
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 1a. 14-Day Retention Policy Note Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(text = "🔒 ", fontSize = 14.sp)
                            Column {
                                Text(
                                    text = "14-DAY RETENTION POLICY ACTIVE",
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "News, Image, URL, and AI Assistant history is kept for 14 days and auto-purged once older. Saved Articles stay until you remove them.",
                                    color = textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // 2. Search Bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "Search scan records or keywords...",
                                color = textSecondary,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Box(modifier = Modifier.size(20.dp)) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawSearchIcon(color = palette.accent, strokeWidth = 3f)
                                }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = cardBorder,
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 3. Category Filter Chips Row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filterOptions) { filter ->
                            val isSelected = selectedFilter == filter
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) palette.accentSecondary else cardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) palette.accentSecondary else cardBorder
                                ),
                                modifier = Modifier.clickable { selectedFilter = filter }
                            ) {
                                Text(
                                    text = filter,
                                    color = if (isSelected) palette.onAccent else textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // 4. History List Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = palette.accentSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "VERIFICATION RECORDS (${filteredList.size})",
                                color = textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }
                    }
                }

                // 5. History List, Loading, Error, or Empty State
                if (isLoading && userScans.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "Loading Verification History...",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (loadError != null && userScans.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, Color(0x4DF87171)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(text = "⚠️", fontSize = 28.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = loadError ?: "Could not load history",
                                    color = LowTrustRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Tap to Retry",
                                    color = palette.accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { loadScans() }
                                )
                            }
                        }
                    }
                } else if (filteredList.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(text = "⏱️", fontSize = 32.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No History Records",
                                    color = textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Perform a news, image, URL scan, or AI Assistant check to build your 14-day history.",
                                    color = textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredList, key = { it.id }) { scanDto ->
                        val isExpanded = expandedCardId == scanDto.id.toString()
                        HistoryRecordCard(
                            scan = scanDto,
                            isExpanded = isExpanded,
                            isDark = isDark,
                            onCardClick = { onItemClick(scanDto) },
                            onDeleteClick = {
                                if (currentUserId > 0) {
                                    coroutineScope.launch {
                                        val delResult = analysisRepo.deleteScan(currentUserId, scanDto.id)
                                        delResult.onSuccess {
                                            userScans.removeAll { s -> s.id == scanDto.id }
                                            Toast.makeText(context, "Scan record deleted.", Toast.LENGTH_SHORT).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Delete failed: ${err.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            onToggleExpand = {
                                expandedCardId = if (isExpanded) null else scanDto.id.toString()
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // 6. Fixed 5-Item Bottom Navigation Bar (Home -> Scan -> AI Assistant -> Profile -> History)
            TruthLensBottomNavBar(
                selectedTabIndex = 4,
                onTabSelected = onTabSelected
            )
        }
    }

    // Confirmation Alert Dialog before clearing all history
    if (showClearAllConfirmDialog) {
        AlertDialog(
            onDismissRequest = { if (!isClearingHistory) showClearAllConfirmDialog = false },
            title = {
                Text(
                    text = "Clear All Scan History?",
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "This permanently deletes all News, Image, and URL records in your 14-day scan history. Your account profile, settings, Saved Articles, and AI Assistant conversations will NOT be deleted.",
                    color = textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    enabled = !isClearingHistory,
                    onClick = {
                        if (currentUserId > 0) {
                            isClearingHistory = true
                            coroutineScope.launch {
                                val result = analysisRepo.clearHistory(currentUserId)
                                isClearingHistory = false
                                showClearAllConfirmDialog = false
                                result.onSuccess {
                                    userScans.clear()
                                    expandedCardId = null
                                    searchQuery = ""
                                    selectedFilter = "All"
                                    TrendScoreStore.invalidateCache()
                                    Toast.makeText(context, "All scan history cleared.", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            showClearAllConfirmDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed)
                ) {
                    Text(
                        text = if (isClearingHistory) "Clearing..." else "Clear All",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                Button(
                    enabled = !isClearingHistory,
                    onClick = { showClearAllConfirmDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn)
                ) {
                    Text(text = "Cancel", color = textPrimary, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
fun HistoryRecordCard(
    scan: RecentScanDto,
    isExpanded: Boolean,
    isDark: Boolean = true,
    onCardClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val palette = LocalAppPalette.current
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary

    val score = scan.trustScore ?: 0
    val isInsuff = scan.isInsufficientEvidence || scan.trustScore == null
    val (color, emoji) = when {
        isInsuff -> WarningYellow to "🔍"
        score >= 75 -> HighTrustGreen to "📄"
        score >= 50 -> WarningYellow to "📄"
        else -> LowTrustRed to "🚨"
    }

    val typeLabel = scan.scanType.replaceFirstChar { it.uppercase() }
    val typeAndDate = "$typeLabel • ${if (scan.createdAt.length >= 10) scan.createdAt.take(16) else scan.createdAt}"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, if (isExpanded) CyanAccent else cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Image Thumbnail or Icon + Title/Date Column + Trash Delete Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCardClick() }
                ) {
                    if (scan.scanType.equals("image", ignoreCase = true) && !scan.imageUrl.isNullOrBlank()) {
                        val fullImgUrl = if (scan.imageUrl.startsWith("http")) scan.imageUrl
                            else com.example.myapplication.data.network.client.NetworkConfig.currentBaseUrl + scan.imageUrl.trimStart('/')
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E293B))
                        ) {
                            AsyncImage(
                                model = fullImgUrl,
                                contentDescription = "Scanned Image Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(color.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = if (scan.scanType.equals("image", ignoreCase = true)) "🖼️" else if (scan.scanType.equals("url", ignoreCase = true)) "🔗" else emoji,
                                fontSize = 20.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = scan.title,
                            color = textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = true
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = typeAndDate,
                            color = textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = Color(0x1FF87171),
                    border = BorderStroke(1.dp, Color(0x4DF87171)),
                    modifier = Modifier
                        .size(34.dp)
                        .clickable { onDeleteClick() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "🗑️", fontSize = 12.sp)
                    }
                }
            }

            // Row 2: Status Badge + Trust Score Tag (Guaranteed Full Width Layout)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCardClick() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = scan.verdict.uppercase(),
                        color = color,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1F1E293B),
                    border = BorderStroke(1.dp, Color(0x3300E5FF))
                ) {
                    Text(
                        text = if (isInsuff) "Trust Score: N/A" else "Trust Score: ${scan.trustScore}%",
                        color = CyanAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Row 3: Action Row: "View Quick Summary"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👁️ ", fontSize = 12.sp)
                    Text(
                        text = if (isExpanded) "Hide Quick Summary" else "View Quick Summary",
                        color = CyanAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (isExpanded) "▲" else "▼",
                    color = CyanAccent,
                    fontSize = 10.sp
                )
            }

            // Expandable Drawer Panel
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = Color(0x1AFFFFFF))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x1F1E293B),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Verdict: ${scan.verdict}",
                                color = color,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Source Credibility: " + (scan.sourceCredibility ?: "Standard Wire Source"),
                                color = textSecondary,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { onCardClick() },
                                colors = ButtonDefaults.buttonColors(containerColor = TealBright),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Open Full Analysis & Evidence Report ➔",
                                    color = DarkNavyStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HistoryScreenPreview() {
    HistoryScreen()
}
