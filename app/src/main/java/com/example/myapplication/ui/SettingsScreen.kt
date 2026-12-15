package com.example.myapplication.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.data.network.repository.SettingsRepository
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.AppTheme
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    currentTheme: String = "Dark Cyan",
    onThemeChange: (String) -> Unit = {},
    onTextScaleChange: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToPersonalInfo: () -> Unit = {},
    onNavigateToChangePassword: () -> Unit = {},
    onNavigateToPreferences: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    onNavigateToPrivacySettings: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onLogOutClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val settingsRepo = remember { SettingsRepository() }
    val analysisRepo = remember { AnalysisRepository() }

    var pushNotifications by remember { mutableStateOf(sessionManager.pushNotificationsEnabled) }
    var factCheckReminders by remember { mutableStateOf(sessionManager.factCheckRemindersEnabled) }
    var weeklySummary by remember { mutableStateOf(sessionManager.weeklySummaryEnabled) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission denied. Enable notifications in Android Settings to receive system alerts.",
                Toast.LENGTH_LONG
            ).show()
        } else {
            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
        }
    }

    var selectedTheme by remember(currentTheme) {
        mutableStateOf(
            if (currentTheme.isNotBlank()) AppTheme.normalizeThemeName(currentTheme)
            else sessionManager.appTheme
        )
    }
    var selectedTextScale by remember { mutableStateOf(sessionManager.textScale) }

    LaunchedEffect(sessionManager.currentUserId) {
        val uid = sessionManager.currentUserId
        if (!isPreview && uid > 0) {
            settingsRepo.getSettings(uid).onSuccess { dto ->
                // Never clobber an explicit local preference if backend still holds a generic default
                if (!sessionManager.hasExplicitThemeSelection && dto.theme.isNotBlank()) {
                    val mappedTheme = AppTheme.normalizeThemeName(dto.theme)
                    selectedTheme = mappedTheme
                    sessionManager.appTheme = mappedTheme
                    onThemeChange(mappedTheme)
                }
                pushNotifications = dto.notificationsEnabled
                sessionManager.pushNotificationsEnabled = dto.notificationsEnabled
                TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
            }
        }
    }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTextScaleDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val screenBgColors = palette.bgColors
    val cardContainerColor = palette.cardBg
    val cardBorderColor = palette.cardBorder
    val textPrimaryColor = palette.textPrimary
    val textSecondaryColor = palette.textSecondary
    val dividerColor = palette.divider
    val surfaceButtonColor = palette.surfaceBtn

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = screenBgColors
                )
            )
    ) {
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowColor = if (isDark) Color(0x2000E5FF) else Color(0x140E7490)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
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
                        color = surfaceButtonColor,
                        border = BorderStroke(1.dp, Color(0x3300E5FF)),
                        modifier = Modifier
                            .size(42.dp)
                            .clickable { onBackClick() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawBackArrowIcon(color = textPrimaryColor, strokeWidth = 3.5f)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = "Settings",
                            color = textPrimaryColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Manage your info-check experience.",
                            color = textSecondaryColor,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 2. ACCOUNT Section
            item {
                SettingsSectionGroup(
                    title = "ACCOUNT",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsRow(
                        iconEmoji = "👤",
                        title = "View Profile",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToProfile
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsRow(
                        iconEmoji = "✏️",
                        title = "Personal Information & Setup",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToPersonalInfo
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsRow(
                        iconEmoji = "🔑",
                        title = "Change Password",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToChangePassword
                    )
                }
            }

            // 3. PREFERENCES Section
            item {
                SettingsSectionGroup(
                    title = "PREFERENCES",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsRow(
                        iconEmoji = "⚙️",
                        title = "Fact-Check Preferences",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToPreferences
                    )
                }
            }

            // 4. FACT-CHECKING Section
            item {
                SettingsSectionGroup(
                    title = "FACT-CHECKING",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsSwitchRow(
                        iconEmoji = "🔔",
                        title = "Push Notifications",
                        checked = pushNotifications,
                        textColor = textPrimaryColor,
                        onCheckedChange = { enabled ->
                            pushNotifications = enabled
                            sessionManager.pushNotificationsEnabled = enabled
                            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            val userId = sessionManager.currentUserId
                            if (userId > 0) {
                                coroutineScope.launch {
                                    settingsRepo.updateSettings(userId, notificationsEnabled = enabled)
                                }
                            }
                            Toast.makeText(
                                context,
                                if (enabled) "Push notifications enabled" else "Push notifications disabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onClickRow = onNavigateToNotifications
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsSwitchRow(
                        iconEmoji = "⏱️",
                        title = "Fact-Check Reminders",
                        checked = factCheckReminders,
                        textColor = textPrimaryColor,
                        onCheckedChange = { enabled ->
                            factCheckReminders = enabled
                            sessionManager.factCheckRemindersEnabled = enabled
                            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            Toast.makeText(
                                context,
                                if (enabled) "Fact-check reminders enabled" else "Fact-check reminders disabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onClickRow = onNavigateToReminders
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsSwitchRow(
                        iconEmoji = "📊",
                        title = "Weekly Summary",
                        checked = weeklySummary,
                        textColor = textPrimaryColor,
                        onCheckedChange = { enabled ->
                            weeklySummary = enabled
                            sessionManager.weeklySummaryEnabled = enabled
                            TruthLensNotificationHelper.syncReminderSchedules(context, sessionManager)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            Toast.makeText(
                                context,
                                if (enabled) "Weekly summary notifications enabled" else "Weekly summary disabled",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }

            // 5. APPEARANCE Section
            item {
                SettingsSectionGroup(
                    title = "APPEARANCE",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🌙 ", fontSize = 16.sp)
                                Text(
                                    text = "Appearance Theme",
                                    color = textPrimaryColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = selectedTheme,
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val activeNormalized = AppTheme.normalizeThemeName(selectedTheme)
                        val themeList = listOf(
                            Triple("Midnight Cyber", "MIDNIGHT_CYBER", Color(0xFF00E5FF)),
                            Triple("Daylight Crisp", "DAYLIGHT_CRISP", Color(0xFF0284C7)),
                            Triple("Emerald Shield", "EMERALD_SHIELD", Color(0xFF2DD4BF))
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            themeList.forEach { (name, code, dotColor) ->
                                val isSelected = activeNormalized == name
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) palette.accent.copy(alpha = 0.18f) else surfaceButtonColor,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.accent else dividerColor
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedTheme = name
                                            sessionManager.appTheme = code
                                            onThemeChange(name)
                                            val userId = sessionManager.currentUserId
                                            if (userId > 0) {
                                                coroutineScope.launch {
                                                    settingsRepo.updateSettings(userId, theme = name)
                                                }
                                            }
                                            Toast.makeText(context, "Theme set to $name", Toast.LENGTH_SHORT).show()
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            if (isSelected) {
                                                Text(
                                                    text = "✓",
                                                    color = palette.accent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = name,
                                            color = if (isSelected) palette.accent else textPrimaryColor,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = dividerColor)

                    SettingsRow(
                        iconEmoji = "🔤",
                        title = "Text Scale",
                        trailingText = selectedTextScale,
                        textColor = textPrimaryColor,
                        onClick = { showTextScaleDialog = true }
                    )
                }
            }

            // 6. PRIVACY Section
            item {
                SettingsSectionGroup(
                    title = "PRIVACY",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsRow(
                        iconEmoji = "🗑️",
                        title = "Data Management",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToPrivacySettings
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsRow(
                        iconEmoji = "⏱️",
                        title = "Clear Search History",
                        textColor = textPrimaryColor,
                        onClick = { showClearHistoryDialog = true }
                    )
                    HorizontalDivider(color = dividerColor)
                    SettingsRow(
                        iconEmoji = "🛡️",
                        title = "Privacy Settings",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToPrivacySettings
                    )
                }
            }

            // 7. ABOUT Section
            item {
                SettingsSectionGroup(
                    title = "ABOUT",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsRow(
                        iconEmoji = "ℹ️",
                        title = "About TruthLens",
                        textColor = textPrimaryColor,
                        onClick = onNavigateToAbout
                    )
                }
            }

            // 8. ACCOUNT ACTIONS / LOGOUT Section
            item {
                SettingsSectionGroup(
                    title = "ACCOUNT ACTIONS",
                    containerColor = cardContainerColor,
                    borderColor = cardBorderColor,
                    titleColor = textPrimaryColor
                ) {
                    SettingsRow(
                        iconEmoji = "🚪",
                        title = "Log Out",
                        textColor = Color(0xFFF87171),
                        onClick = { showLogoutDialog = true }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    // Dialog 1: Theme / Appearance Dialog
    if (showThemeDialog) {
        SettingsSelectionDialog(
            title = "🌙 Select Appearance Theme",
            options = listOf("Dark Cyan", "Midnight Navy", "Light Mode", "System Default"),
            currentSelection = selectedTheme,
            onOptionSelected = {
                selectedTheme = it
                sessionManager.appTheme = it
                onThemeChange(it)
                showThemeDialog = false
                val userId = sessionManager.currentUserId
                if (userId > 0) {
                    coroutineScope.launch {
                        settingsRepo.updateSettings(userId, theme = it)
                    }
                }
                Toast.makeText(context, "Theme set to $it", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    // Dialog 3: Text Scale Dialog
    if (showTextScaleDialog) {
        SettingsSelectionDialog(
            title = "🔤 Select Text Scale",
            options = listOf("Default (100%)", "Medium (115%)", "Large (130%)"),
            currentSelection = selectedTextScale,
            onOptionSelected = {
                selectedTextScale = it
                sessionManager.textScale = it
                onTextScaleChange(it)
                showTextScaleDialog = false
                Toast.makeText(context, "Text scale set to $it", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showTextScaleDialog = false }
        )
    }

    // Dialog 4: Clear History Confirmation Dialog
    if (showClearHistoryDialog) {
        Dialog(onDismissRequest = { showClearHistoryDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardContainerColor),
                border = BorderStroke(1.dp, CyanAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "⏱️ Clear Search History?",
                        color = textPrimaryColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = "This will clear your recent fact-check searches stored on this device. Bookmarked articles will remain saved.",
                        color = textSecondaryColor,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                showClearHistoryDialog = false
                                val userId = sessionManager.currentUserId
                                if (userId > 0) {
                                    coroutineScope.launch {
                                        val clearRes = analysisRepo.clearHistory(userId)
                                        if (clearRes.isSuccess) {
                                            Toast.makeText(context, "Search history cleared successfully.", Toast.LENGTH_SHORT).show()
                                        } else {
                                            val err = clearRes.exceptionOrNull()?.message ?: "Failed to clear search history."
                                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, "Please log in to clear your cloud search history.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Clear History", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surfaceButtonColor,
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showClearHistoryDialog = false }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text("Cancel", color = textPrimaryColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog 5: Logout Confirmation Dialog
    if (showLogoutDialog) {
        Dialog(onDismissRequest = { showLogoutDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardContainerColor),
                border = BorderStroke(1.dp, Color(0x4DF87171)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "🚪 Confirm Log Out",
                        color = textPrimaryColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Text(
                        text = "Are you sure you want to log out of TruthLens? Your saved articles and fact-checks will remain securely stored.",
                        color = textSecondaryColor,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                showLogoutDialog = false
                                onLogOutClick()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Log Out", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = surfaceButtonColor,
                            border = BorderStroke(1.dp, dividerColor),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showLogoutDialog = false }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            ) {
                                Text("Cancel", color = textPrimaryColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsSelectionDialog(
    title: String,
    options: List<String>,
    currentSelection: String,
    onOptionSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
            border = BorderStroke(1.dp, palette.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                options.forEach { option ->
                    val isSelected = option == currentSelection
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) palette.accent.copy(alpha = 0.16f) else palette.surfaceBtn,
                        border = BorderStroke(1.dp, if (isSelected) palette.accentSecondary else palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOptionSelected(option) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option,
                                color = palette.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )

                            if (isSelected) {
                                Text(text = "✓", color = palette.accentSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = palette.onAccent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SettingsSectionGroup(
    title: String,
    containerColor: Color = Color(0xFF0F172A),
    borderColor: Color = Color(0x1AFFFFFF),
    titleColor: Color = Color.White,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "•• ",
                color = TealBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                color = titleColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SettingsRow(
    iconEmoji: String,
    title: String,
    trailingText: String? = null,
    textColor: Color = Color.White,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = iconEmoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = "›",
                color = Color(0xFF64748B),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SettingsSwitchRow(
    iconEmoji: String,
    title: String,
    checked: Boolean,
    textColor: Color = Color.White,
    onCheckedChange: (Boolean) -> Unit,
    onClickRow: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickRow() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = iconEmoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = DarkNavyStart,
                    checkedTrackColor = TealBright,
                    uncheckedThumbColor = Color(0xFF94A3B8),
                    uncheckedTrackColor = Color(0xFF1E293B)
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "›",
                color = Color(0xFF64748B),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    SettingsScreen()
}
