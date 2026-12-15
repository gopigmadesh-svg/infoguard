package com.example.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.myapplication.ui.theme.LocalAppPalette

data class MisinformationTip(
    val id: String,
    val iconEmoji: String,
    val title: String,
    val description: String,
    val categoryTag: String,
    val tagColor: Color,
    val checklist: List<String> = emptyList()
)

data class SpotTheFakeChallenge(
    val id: String,
    val claimTitle: String,
    val isFake: Boolean,
    val explanation: String,
    val clueText: String
)

@Composable
fun TipsScreen(
    currentTheme: String = "Dark Cyan",
    onBackClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary

    var selectedCategory by remember { mutableStateOf("All") }
    var activeChallengeIndex by remember { mutableStateOf(0) }
    var selectedUserChoice by remember { mutableStateOf<Boolean?>(null) }

    val categories = listOf("All", "Fake News", "Media & Images", "AI & Edits", "Spot the Fake 🎮")

    val challenges = remember {
        listOf(
            SpotTheFakeChallenge(
                id = "c1",
                claimTitle = "Challenge 1: \"Breaking: Federal Reserve cuts interest rates by 50 bps in Sept 2024\"",
                isFake = false,
                explanation = "CORRECT! This statement is Factually TRUE. On September 18, 2024, the Federal Reserve officially lowered the federal funds target rate by 1/2 percentage point (50 bps).",
                clueText = "Clue: Cross-examine official federalreserve.gov press releases."
            ),
            SpotTheFakeChallenge(
                id = "c2",
                claimTitle = "Challenge 2: \"Drinking chlorine dioxide cures all viral respiratory infections instantly\"",
                isFake = true,
                explanation = "CORRECT! This claim is FALSE & DANGEROUS. Ingestion of industrial bleaches causes severe organ failure. Medical guidance from WHO & CDC confirms antibiotics/bleaches do not cure viruses.",
                clueText = "Clue: Check medical consensus from WHO, FDA & CDC registries."
            ),
            SpotTheFakeChallenge(
                id = "c3",
                claimTitle = "Challenge 3: \"The Great Wall of China is visible from the Moon with naked eye\"",
                isFake = true,
                explanation = "CORRECT! This claim is FALSE. Astronauts and NASA optics confirm the Great Wall is not visible from lunar orbit with the naked eye due to narrow width.",
                clueText = "Clue: Check NASA planetary orbital optics records."
            )
        )
    }

    val tipsList = listOf(
        MisinformationTip(
            id = "1",
            iconEmoji = "🔍",
            title = "Domain & Impostor Spoofing Checks",
            description = "Look closely at the URL. Impostor sites often spoof legitimate news domains with slight spelling variations (e.g., .co instead of .com).",
            categoryTag = "Fake News",
            tagColor = CyanAccent,
            checklist = listOf(
                "Check domain extension (.gov, .edu vs .co, .biz)",
                "Inspect SSL lock icon security footprint",
                "Verify if the publisher has a physical editorial contact"
            )
        ),
        MisinformationTip(
            id = "2",
            iconEmoji = "🖼️",
            title = "Reverse Image & Context Forensics",
            description = "Photos are frequently re-shared out of context from older events. Performing a reverse image search exposes original publication dates.",
            categoryTag = "Media & Images",
            tagColor = PurpleInfo,
            checklist = listOf(
                "Check metadata, shadows, and reflection geometry",
                "Cross-check original publishing date vs current event claims",
                "Inspect background signage and language scripts"
            )
        ),
        MisinformationTip(
            id = "3",
            iconEmoji = "🤖",
            title = "Detecting AI Synthetic Media",
            description = "AI-generated images often display optical anomalies in hands, background text geometry, ear symmetry, and unnatural lighting reflections.",
            categoryTag = "AI & Edits",
            tagColor = WarningYellow,
            checklist = listOf(
                "Inspect finger counts, skin texture, and teeth contours",
                "Check background text legibility for garbled AI characters",
                "Look for mismatched lighting directions and reflections"
            )
        ),
        MisinformationTip(
            id = "4",
            iconEmoji = "📰",
            title = "Deconstruct Misleading Headlines",
            description = "Clickbait headlines exaggerate facts to evoke strong emotional reactions. Read the full text to ensure body content actually supports the headline.",
            categoryTag = "Fake News",
            tagColor = TealBright,
            checklist = listOf(
                "Compare headline assertion against body paragraphs",
                "Identify extreme quantifiers ('always', 'never', 'miracle')",
                "Check if quotes cite verifiable primary figures"
            )
        )
    )

    val filteredTips = tipsList.filter { tip ->
        when (selectedCategory) {
            "All" -> true
            "Spot the Fake 🎮" -> false
            else -> tip.categoryTag.equals(selectedCategory, ignoreCase = true)
        }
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
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowColor = if (isDark) Color(0x2000E5FF) else Color(0x140E7490)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.15f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.15f),
                radius = size.width * 0.75f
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
                                        drawBackArrowIcon(color = textPrimary, strokeWidth = 3.5f)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Text(
                                    text = "TruthLens Verification Hub",
                                    color = textPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Interactive guidelines & verification challenges.",
                                    color = textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Top Lightbulb Icon
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Text(text = "💡", fontSize = 18.sp)
                            }
                        }
                    }
                }

                // 2. Category Chips Row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categories) { category ->
                            val isSelected = selectedCategory == category
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) TealBright else cardBg,
                                border = BorderStroke(1.dp, if (isSelected) TealBright else cardBorder),
                                modifier = Modifier.clickable { selectedCategory = category }
                            ) {
                                Text(
                                    text = category,
                                    color = if (isSelected) DarkNavyStart else textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // 3. Interactive "Spot the Fake" Challenge Card
                if (selectedCategory == "All" || selectedCategory == "Spot the Fake 🎮") {
                    item {
                        val currentChallenge = challenges[activeChallengeIndex % challenges.size]
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, Color(0x4D00E5FF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0x2600E5FF),
                                        border = BorderStroke(1.dp, Color(0x4D00E5FF))
                                    ) {
                                        Text(
                                            text = "DAILY VERIFICATION CHALLENGE 🎮",
                                            color = CyanAccent,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Text(
                                        text = "Item ${activeChallengeIndex + 1}/${challenges.size}",
                                        color = textSecondary,
                                        fontSize = 10.sp
                                    )
                                }

                                Text(
                                    text = currentChallenge.claimTitle,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 18.sp
                                )

                                Text(
                                    text = currentChallenge.clueText,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )

                                // Choice Buttons Row
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { selectedUserChoice = false },
                                        colors = ButtonDefaults.buttonColors(containerColor = HighTrustGreen.copy(alpha = 0.2f)),
                                        border = BorderStroke(1.dp, HighTrustGreen),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = "✓ REAL / TRUE", color = HighTrustGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = { selectedUserChoice = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed.copy(alpha = 0.2f)),
                                        border = BorderStroke(1.dp, LowTrustRed),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = "✕ FAKE / FALSE", color = LowTrustRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Interactive Answer Reveal Box
                                AnimatedVisibility(
                                    visible = selectedUserChoice != null,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    val isUserRight = (selectedUserChoice == currentChallenge.isFake)
                                    val badgeColor = if (isUserRight) HighTrustGreen else LowTrustRed

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = badgeColor.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = if (isUserRight) "🎉 EXCELLENT OBSERVATION!" else "⚠️ INCORRECT ASSESSMENT",
                                                color = badgeColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = currentChallenge.explanation,
                                                color = textPrimary,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            )

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0x3300E5FF),
                                                modifier = Modifier.clickable {
                                                    selectedUserChoice = null
                                                    activeChallengeIndex = (activeChallengeIndex + 1) % challenges.size
                                                }
                                            ) {
                                                Text(
                                                    text = "Next Challenge ➔",
                                                    color = CyanAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Practical Guidelines List
                if (selectedCategory != "Spot the Fake 🎮") {
                    items(filteredTips) { tip ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            border = BorderStroke(1.dp, cardBorder),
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tip.tagColor.copy(alpha = 0.15f))
                                        ) {
                                            Text(text = tip.iconEmoji, fontSize = 18.sp)
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Text(
                                            text = tip.title,
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = tip.tagColor.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, tip.tagColor.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = tip.categoryTag,
                                            color = tip.tagColor,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = tip.description,
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )

                                if (tip.checklist.isNotEmpty()) {
                                    HorizontalDivider(color = palette.divider)
                                    Text(
                                        text = "VERIFICATION CHECKLIST:",
                                        color = tip.tagColor,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                    tip.checklist.forEach { item ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(text = "✓ ", color = tip.tagColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text(text = item, color = textPrimary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }

            // 5. Fixed 5-Item Bottom Navigation Bar (Home -> Scan -> AI Assistant -> History -> Profile)
            TruthLensBottomNavBar(
                selectedTabIndex = -1,
                onTabSelected = onTabSelected
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TipsScreenPreview() {
    TipsScreen()
}
