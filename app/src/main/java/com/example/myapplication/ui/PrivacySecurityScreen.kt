package com.example.myapplication.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.myapplication.data.BiometricAvailability
import com.example.myapplication.data.BiometricPromptManager
import com.example.myapplication.data.findFragmentActivity
import com.example.myapplication.data.network.repository.AnalysisRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.data.network.repository.SettingsRepository
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.AppTheme
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PrivacySecurityScreen(
    currentTheme: String = "Dark Cyan",
    onBackClick: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val settingsRepo = remember { SettingsRepository() }
    val analysisRepo = remember { AnalysisRepository() }

    val currentUserId = remember(sessionManager.currentUserId) {
        sessionManager.currentUserId
    }

    var biometricEnabled by remember { mutableStateOf(sessionManager.biometricLockEnabled) }
    var loginAlertsEnabled by remember { mutableStateOf(sessionManager.loginAlertsEnabled) }
    var autoLockTimeout by remember { mutableStateOf(sessionManager.autoLockTimeout) }

    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showBiometricEnrollDialog by remember { mutableStateOf(false) }
    var isExportingData by remember { mutableStateOf(false) }

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary
    val surfaceBtn = palette.surfaceBtn

    val loginAlertsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "Notification permission denied. Login alerts will still record in Notifications screen.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val autoLockOptions = listOf("Off", "Immediately", "1 min", "5 mins", "15 mins", "30 mins")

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
                    center = Offset(size.width * 0.5f, size.height * 0.20f),
                    radius = size.width * 0.75f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.20f),
                radius = size.width * 0.75f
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
                            color = surfaceBtn,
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
                                    drawBackArrowIcon(color = textPrimary, strokeWidth = 3.5f)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Privacy & Security",
                                color = textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Control your data and account protection.",
                                color = textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Security Shield Icon Button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = surfaceBtn,
                        border = BorderStroke(1.dp, Color(0x3300E5FF)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawShieldPath(color = TealBright, isStroke = true, strokeWidth = 3f)
                            }
                        }
                    }
                }
            }

            // 2. Security Status Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, Color(0x3300E5FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0x3310B981),
                                border = BorderStroke(1.dp, Color(0x6610B981)),
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Canvas(modifier = Modifier.size(24.dp)) {
                                        drawShieldPath(color = HighTrustGreen, isStroke = true, strokeWidth = 3.5f)
                                        drawCheckmarkPath(color = HighTrustGreen, strokeWidth = 3.5f)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0x2600E5FF),
                                    border = BorderStroke(1.dp, Color(0x4D00E5FF))
                                ) {
                                    Text(
                                        text = "SECURITY STATUS",
                                        color = CyanAccent,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Account Protection Active",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "Token Verification • Encrypted Storage",
                                    color = textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = HighTrustGreen.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, HighTrustGreen.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "SECURE",
                                color = HighTrustGreen,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 3. PROTECTION Group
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
                            text = "PROTECTION",
                            color = textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Biometric Lock
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🔒 ", fontSize = 16.sp)
                                    Text(
                                        text = "Biometric Lock",
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Switch(
                                    checked = biometricEnabled,
                                    onCheckedChange = { enable ->
                                        val activity = context.findFragmentActivity()
                                        if (activity == null) {
                                            Toast.makeText(
                                                context,
                                                "Biometric verification is unavailable in this screen context.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@Switch
                                        }
                                        val promptMgr = BiometricPromptManager(activity)
                                        val availability = promptMgr.checkAvailability()
                                        if (enable) {
                                            when (availability) {
                                                BiometricAvailability.READY -> {
                                                    promptMgr.showBiometricPrompt(
                                                        title = "Enable Biometric Lock",
                                                        subtitle = "Authenticate with fingerprint or face to protect TruthLens",
                                                        onSuccess = {
                                                            biometricEnabled = true
                                                            sessionManager.biometricLockEnabled = true
                                                            Toast.makeText(
                                                                context,
                                                                "Biometric Lock enabled (Auto-lock: $autoLockTimeout).",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        onCancelled = {
                                                            biometricEnabled = false
                                                            sessionManager.biometricLockEnabled = false
                                                            Toast.makeText(context, "Biometric setup cancelled.", Toast.LENGTH_SHORT).show()
                                                        },
                                                        onError = { err ->
                                                            biometricEnabled = false
                                                            sessionManager.biometricLockEnabled = false
                                                            Toast.makeText(context, "Biometric verification error: $err", Toast.LENGTH_SHORT).show()
                                                        },
                                                        onFailed = {
                                                            Toast.makeText(context, "Fingerprint or face not recognized. Try again.", Toast.LENGTH_SHORT).show()
                                                        },
                                                        onUnavailable = { status, msg ->
                                                            biometricEnabled = false
                                                            sessionManager.biometricLockEnabled = false
                                                            if (status == BiometricAvailability.NONE_ENROLLED) {
                                                                showBiometricEnrollDialog = true
                                                            } else {
                                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                                            }
                                                        }
                                                    )
                                                }
                                                BiometricAvailability.NONE_ENROLLED -> {
                                                    biometricEnabled = false
                                                    sessionManager.biometricLockEnabled = false
                                                    showBiometricEnrollDialog = true
                                                }
                                                else -> {
                                                    biometricEnabled = false
                                                    sessionManager.biometricLockEnabled = false
                                                    Toast.makeText(context, promptMgr.availabilityMessage(availability), Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        } else {
                                            if (availability == BiometricAvailability.READY) {
                                                promptMgr.showBiometricPrompt(
                                                    title = "Disable Biometric Lock",
                                                    subtitle = "Verify your fingerprint or face to turn off Biometric Lock",
                                                    onSuccess = {
                                                        biometricEnabled = false
                                                        sessionManager.biometricLockEnabled = false
                                                        Toast.makeText(context, "Biometric Lock disabled.", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onCancelled = {
                                                        biometricEnabled = true
                                                        Toast.makeText(context, "Cancelled. Biometric Lock remains active.", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onError = { err ->
                                                        biometricEnabled = true
                                                        Toast.makeText(context, "Verification required to disable: $err", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onFailed = {
                                                        Toast.makeText(context, "Fingerprint or face not recognized.", Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            } else {
                                                biometricEnabled = false
                                                sessionManager.biometricLockEnabled = false
                                                Toast.makeText(context, "Biometric Lock disabled.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = DarkNavyStart,
                                        checkedTrackColor = TealBright,
                                        uncheckedThumbColor = Color(0xFF64748B),
                                        uncheckedTrackColor = Color(0xFF1E293B)
                                    )
                                )
                            }

                            HorizontalDivider(color = Color(0x1AFFFFFF))

                            // Login Alerts
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "📱 ", fontSize = 16.sp)
                                    Column {
                                        Text(
                                            text = "Login Alerts",
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Alert when a new sign-in session starts",
                                            color = textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = loginAlertsEnabled,
                                    onCheckedChange = { enabled ->
                                        loginAlertsEnabled = enabled
                                        sessionManager.loginAlertsEnabled = enabled
                                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !TruthLensNotificationHelper.hasRuntimeNotificationPermission(context)
                                        ) {
                                            loginAlertsPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        Toast.makeText(
                                            context,
                                            if (enabled) "Login Alerts enabled" else "Login Alerts disabled",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.onAccent,
                                        checkedTrackColor = palette.accentSecondary,
                                        uncheckedThumbColor = Color(0xFF64748B),
                                        uncheckedTrackColor = palette.inputBg
                                    )
                                )
                            }

                            HorizontalDivider(color = palette.divider)

                            // Auto-lock session
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAutoLockDialog = true },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "⏱️ ", fontSize = 16.sp)
                                    Column {
                                        Text(
                                            text = "Auto-lock session",
                                            color = textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Enforced on inactivity & background return",
                                            color = textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Text(
                                    text = "$autoLockTimeout ›",
                                    color = palette.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. YOUR DATA Group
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
                            text = "YOUR DATA",
                            color = textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Download My Data
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isExportingData) return@clickable
                                        isExportingData = true
                                        Toast.makeText(context, "Preparing JSON data export...", Toast.LENGTH_SHORT).show()
                                        coroutineScope.launch {
                                            val result = analysisRepo.exportUserData(currentUserId)
                                            isExportingData = false
                                            result.onSuccess { jsonPayload ->
                                                try {
                                                    val exportFile = File(context.cacheDir, "TruthLens_UserData_User_${currentUserId}.json")
                                                    exportFile.writeText(jsonPayload)

                                                    val contentUri: Uri = FileProvider.getUriForFile(
                                                        context,
                                                        "${context.packageName}.fileprovider",
                                                        exportFile
                                                    )

                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/json"
                                                        putExtra(Intent.EXTRA_STREAM, contentUri)
                                                        putExtra(Intent.EXTRA_SUBJECT, "TruthLens User Data Export")
                                                        putExtra(Intent.EXTRA_TEXT, "Here is your exported TruthLens user profile, settings, and scan history data.")
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }

                                                    context.startActivity(Intent.createChooser(shareIntent, "Save or Share Your TruthLens Data"))
                                                } catch (e: Exception) {
                                                    Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_LONG).show()
                                                }
                                            }.onFailure { err ->
                                                Toast.makeText(context, "Failed to export user data: ${err.message}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "📥 ", fontSize = 16.sp)
                                    Text(
                                        text = if (isExportingData) "Exporting Data..." else "Download My Data",
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "›",
                                    color = textSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            HorizontalDivider(color = Color(0x1AFFFFFF))

                            // Clear Search History
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showClearHistoryDialog = true },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🗑️ ", fontSize = 16.sp)
                                    Text(
                                        text = "Clear Search History",
                                        color = textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "›",
                                    color = textSecondary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            HorizontalDivider(color = Color(0x1AFFFFFF))

                            // Delete Account
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDeleteAccountClick() },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🚨 ", fontSize = 16.sp)
                                    Text(
                                        text = "Delete Account",
                                        color = LowTrustRed,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "›",
                                    color = LowTrustRed,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4b. DATA RETENTION POLICY Section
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
                            text = "DATA RETENTION POLICY",
                            color = textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "How Long TruthLens Keeps Data",
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "14-DAY CYCLE",
                                        color = palette.accent,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            RetentionPolicyRow(
                                badge = "14 DAYS",
                                badgeColor = palette.accent,
                                title = "Scan & AI Assistant History",
                                description = "News, Image, URL scans and AI chat queries in your scans history are kept for 14 days and auto-purged once older.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )

                            HorizontalDivider(color = palette.divider)

                            RetentionPolicyRow(
                                badge = "MANUAL",
                                badgeColor = palette.accentSecondary,
                                title = "Saved Articles & Bookmarks",
                                description = "Bookmarked reviews stay saved in your account until you remove them or delete your account.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )

                            HorizontalDivider(color = palette.divider)

                            RetentionPolicyRow(
                                badge = "ACCOUNT",
                                badgeColor = PurpleInfo,
                                title = "Profile, Preferences & Security",
                                description = "Profile fields and local encrypted lock settings stay active until modified, exported, or permanently deleted.",
                                textPrimary = textPrimary,
                                textSecondary = textSecondary
                            )
                        }
                    }
                }
            }

            // 5. Privacy Disclaimer Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(modifier = Modifier.size(20.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLockIcon(color = TealBright, strokeWidth = 3f)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "TruthLens does not sell personal data or use account for advertising.",
                            color = textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    // Auto-Lock Timeout Dialog
    if (showAutoLockDialog) {
        Dialog(onDismissRequest = { showAutoLockDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, CyanAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "⏱️ Select Auto-Lock Timeout",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    autoLockOptions.forEach { option ->
                        val isSelected = option == autoLockTimeout
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Color(0x3300E5FF) else surfaceBtn,
                            border = BorderStroke(1.dp, if (isSelected) TealBright else cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    autoLockTimeout = option
                                    sessionManager.autoLockTimeout = option
                                    showAutoLockDialog = false
                                    Toast.makeText(context, "Auto-lock set to $option", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSelected) {
                                    Text(text = "✓", color = TealBright, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { showAutoLockDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = TealBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", color = DarkNavyStart, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Biometric Enrollment Guidance Dialog
    if (showBiometricEnrollDialog) {
        AlertDialog(
            onDismissRequest = { showBiometricEnrollDialog = false },
            title = {
                Text(
                    text = "No Biometrics Enrolled",
                    color = textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Your device supports biometric security, but no fingerprint or face unlock is enrolled yet. Add biometrics in Android Settings to enable TruthLens Biometric Lock.",
                    color = textSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBiometricEnrollDialog = false
                        context.findFragmentActivity()?.let { act ->
                            BiometricPromptManager(act).openBiometricEnrollSettings()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealBright)
                ) {
                    Text("Open Settings", color = DarkNavyStart, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBiometricEnrollDialog = false }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }

    // Clear History Dialog
    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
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
                    text = "This permanently deletes all News, Image, and URL scan records stored for your account. Your profile, settings, Saved Articles, and AI Assistant conversations will not be removed.",
                    color = textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryDialog = false
                        coroutineScope.launch {
                            val result = analysisRepo.clearHistory(currentUserId)
                            result.onSuccess {
                                Toast.makeText(context, "All scan history cleared.", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, "Error: ${err.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LowTrustRed)
                ) {
                    Text(text = "Clear All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showClearHistoryDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = surfaceBtn)
                ) {
                    Text(text = "Cancel", color = textPrimary)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun RetentionPolicyRow(
    badge: String,
    badgeColor: Color,
    title: String,
    description: String,
    textPrimary: Color,
    textSecondary: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = badgeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
        ) {
            Text(
                text = badge,
                color = badgeColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                color = textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PrivacySecurityScreenPreview() {
    PrivacySecurityScreen()
}
