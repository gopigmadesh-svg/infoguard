package com.example.myapplication.ui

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.network.repository.ArticleRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

val PurpleInfo = Color(0xFFA78BFA)

data class SavedArticleItem(
    val id: Int = 0,
    val title: String,
    val categoryAndSavedTime: String,
    val statusText: String,
    val statusColor: Color,
    val iconEmoji: String,
    val url: String = ""
)

@Composable
fun SavedArticlesScreen(
    onBackClick: () -> Unit = {},
    onArticleClick: (SavedArticleItem) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val palette = LocalAppPalette.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val articleRepo = remember { ArticleRepository() }
    val currentUserId = remember(sessionManager.currentUserId) { sessionManager.currentUserId }

    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember { mutableStateOf("Newest First") }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val savedArticles = remember { mutableStateListOf<SavedArticleItem>() }

    fun loadSaved() {
        if (isPreview || currentUserId <= 0) return
        isLoading = true
        loadError = null
        coroutineScope.launch {
            val res = articleRepo.getSavedArticles(currentUserId)
            isLoading = false
            res.onSuccess { dtos ->
                savedArticles.clear()
                dtos.forEach { dto ->
                    val score = dto.trustScore
                    val isUnverifiedNa = score == 0 && dto.title.contains("(Unverified / N/A)", ignoreCase = true)
                    val (statusText, statusColor, iconEmoji) = when {
                        isUnverifiedNa -> Triple("N/A (UNVERIFIED)", WarningYellow, "🔍")
                        score >= 75 -> Triple("VERIFIED ($score%)", HighTrustGreen, "📄")
                        score <= 35 -> Triple("FALSE ($score%)", LowTrustRed, "🚨")
                        else -> Triple("CAUTION ($score%)", WarningYellow, "⚠️")
                    }
                    val srcLabel = dto.source?.ifBlank { null } ?: "TruthLens Fact-Check"
                    val timeLabel = dto.savedAt?.ifBlank { null } ?: "Saved"
                    savedArticles.add(
                        SavedArticleItem(
                            id = dto.id,
                            title = dto.title,
                            categoryAndSavedTime = "$srcLabel • $timeLabel",
                            statusText = statusText,
                            statusColor = statusColor,
                            iconEmoji = iconEmoji,
                            url = dto.url.orEmpty()
                        )
                    )
                }
            }.onFailure { err ->
                loadError = err.message ?: "Unable to load saved articles."
            }
        }
    }

    LaunchedEffect(currentUserId) {
        loadSaved()
    }

    val orderedList = if (sortOrder == "Oldest First") savedArticles.reversed() else savedArticles.toList()
    val filteredList = orderedList.filter { item ->
        item.title.contains(searchQuery, ignoreCase = true) ||
                item.categoryAndSavedTime.contains(searchQuery, ignoreCase = true)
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
                    center = Offset(size.width * 0.15f, size.height * 0.15f),
                    radius = size.width * 0.6f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.15f),
                radius = size.width * 0.6f
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "Saved Articles",
                            color = palette.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your bookmarked fact-check history.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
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
                            text = "Search saved articles...",
                            color = palette.textSecondary,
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
                        unfocusedBorderColor = palette.cardBorder,
                        focusedContainerColor = palette.cardBg,
                        unfocusedContainerColor = palette.cardBg,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3. Manage & Sort Header Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "■ ",
                            color = palette.accentSecondary,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "MANAGE SAVED (${filteredList.size})",
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Text(
                        text = "$sortOrder ▾",
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            sortOrder = if (sortOrder == "Newest First") "Oldest First" else "Newest First"
                        }
                    )
                }
            }

            // 4. Saved Articles List / Loading / Error / Honest Empty State
            if (isLoading && savedArticles.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp).fillMaxWidth()
                        ) {
                            Text(
                                text = "Loading Saved Articles...",
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (loadError != null && savedArticles.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, Color(0x4DF87171)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp).fillMaxWidth()
                        ) {
                            Text(
                                text = loadError ?: "Failed to load saved articles",
                                color = LowTrustRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap to Retry",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { loadSaved() }
                            )
                        }
                    }
                }
            } else if (filteredList.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp).fillMaxWidth()
                        ) {
                            Text(text = "🔖", fontSize = 28.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (currentUserId <= 0) "Sign In to View Saved Articles" else "No Saved Articles Yet",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Bookmark a fact-check report to access it here anytime.",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredList, key = { "${it.id}_${it.title}" }) { item ->
                    SavedArticleCard(
                        item = item,
                        onClick = { onArticleClick(item) },
                        onRemoveClick = {
                            if (currentUserId > 0 && item.id > 0) {
                                coroutineScope.launch {
                                    articleRepo.removeArticle(currentUserId, item.id)
                                        .onSuccess {
                                            savedArticles.removeAll { it.id == item.id }
                                            Toast.makeText(context, "Removed from saved articles", Toast.LENGTH_SHORT).show()
                                        }
                                        .onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Remove failed", Toast.LENGTH_SHORT).show()
                                        }
                                }
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun SavedArticleCard(
    item: SavedArticleItem,
    onClick: () -> Unit,
    onRemoveClick: () -> Unit = {}
) {
    val palette = LocalAppPalette.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = palette.cardBg),
        border = BorderStroke(1.dp, palette.cardBorder),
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
                        .background(item.statusColor.copy(alpha = 0.15f))
                ) {
                    Text(text = item.iconEmoji, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = item.title,
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.categoryAndSavedTime,
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = item.statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, item.statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = item.statusText,
                        color = item.statusColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "🗑️",
                    fontSize = 13.sp,
                    modifier = Modifier
                        .clickable { onRemoveClick() }
                        .padding(4.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SavedArticlesScreenPreview() {
    SavedArticlesScreen()
}
