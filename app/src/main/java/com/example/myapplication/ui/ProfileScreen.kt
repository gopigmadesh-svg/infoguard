package com.example.myapplication.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.myapplication.data.OcrProcessor
import com.example.myapplication.data.network.ProfilePictureUploader
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.repository.ProfileRepository
import com.example.myapplication.data.network.repository.SessionManager
import com.example.myapplication.ui.theme.AppTheme
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Resolves relative avatar paths against the active backend server URL.
 */
fun resolveAvatarUrl(path: String?): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("http://") || path.startsWith("https://") ||
        path.startsWith("content://") || path.startsWith("file://")) {
        return path
    }
    val cleanBase = NetworkConfig.currentBaseUrl.trimEnd('/')
    val cleanPath = path.trimStart('/')
    val hostRoot = cleanBase.substringBefore("/Truthlense_backened")
    return "$hostRoot/$cleanPath"
}

private fun createProfileTempImageUri(context: Context): Uri {
    return try {
        val tempFile = File.createTempFile("camera_avatar_", ".jpg", context.cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    } catch (_: Exception) {
        Uri.EMPTY
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentTheme: String = "Midnight Cyber",
    onThemeChange: (String) -> Unit = {},
    onNavigateToPersonalInfo: () -> Unit = {},
    onNavigateToSavedArticles: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToPrivacySecurity: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToHelpSupport: () -> Unit = {},
    onLogOutClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current

    val coroutineScope = rememberCoroutineScope()
    val sessionManager = remember { SessionManager(context) }
    val profileRepo = remember { ProfileRepository() }

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary

    val currentUserId = remember(sessionManager.currentUserId) {
        sessionManager.currentUserId
    }

    var userName by remember(sessionManager.currentUserName) {
        mutableStateOf(sessionManager.currentUserName.ifEmpty { "TruthLens User" })
    }
    var userEmail by remember(sessionManager.currentUserEmail) {
        mutableStateOf(sessionManager.currentUserEmail.ifEmpty { "" })
    }
    var userBio by remember(sessionManager.currentUserBio) {
        mutableStateOf(sessionManager.currentUserBio)
    }
    var accountType by remember { mutableStateOf("Standard Account • Active") }
    var checksCount by remember { mutableStateOf(0) }
    var savedCount by remember { mutableStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var isUploadingImage by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAvatarActionDialog by remember { mutableStateOf(false) }
    var showAvatarPreviewModal by remember { mutableStateOf(false) }

    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val allInterests = listOf("SCIENCE", "TECHNOLOGY", "HEALTH", "CURRENT AFFAIRS")
    var selectedInterests by remember { mutableStateOf(setOf("SCIENCE", "TECHNOLOGY", "HEALTH")) }
    var selectedLanguage by remember { mutableStateOf("English (US)") }
    var showLanguageDialog by remember { mutableStateOf(false) }

    // Persistent Profile Image Uri State
    val initialAvatarUri = remember {
        val saved = sessionManager.currentUserAvatar.ifEmpty {
            ProfilePictureUploader.getSavedProfilePicture(context)
        }
        if (!saved.isNullOrBlank()) {
            val resolved = resolveAvatarUrl(saved)
            Uri.parse(resolved ?: saved)
        } else {
            val localFile = File(context.filesDir, "truthlens_profile_avatar.jpg")
            if (localFile.exists()) Uri.fromFile(localFile) else null
        }
    }
    var profileImageUri by remember { mutableStateOf<Uri?>(initialAvatarUri) }

    // Load actual user profile from backend
    LaunchedEffect(currentUserId) {
        if (!isPreview && currentUserId > 0) {
            isLoading = true
            val result = profileRepo.getProfile(currentUserId)
            isLoading = false
            result.onSuccess { profile ->
                if (profile.name.isNotBlank()) userName = profile.name
                if (profile.email.isNotBlank()) userEmail = profile.email
                userBio = profile.bio.orEmpty()
                accountType = profile.accountType
                checksCount = profile.checksCount
                savedCount = profile.savedCount
                if (profile.interests.isNotEmpty()) {
                    selectedInterests = profile.interests.toSet()
                }
                if (profile.language.isNotBlank()) {
                    selectedLanguage = profile.language
                }
                val remoteAvatar = profile.avatarUrl ?: profile.profilePicture
                if (!remoteAvatar.isNullOrBlank()) {
                    val resolved = resolveAvatarUrl(remoteAvatar)
                    profileImageUri = Uri.parse(resolved ?: remoteAvatar)
                    ProfilePictureUploader.saveSavedProfilePicture(context, resolved ?: remoteAvatar)
                }
                sessionManager.saveUserProfile(profile)
            }
        }
    }

    fun processAndUploadImage(sourceUri: Uri) {
        val validation = OcrProcessor.validateImageUri(context, sourceUri)
        if (validation.isValid) {
            isUploadingImage = true
            Toast.makeText(context, "Updating profile picture...", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                try {
                    val destFile = withContext(Dispatchers.IO) {
                        val target = File(context.filesDir, "truthlens_profile_avatar.jpg")
                        context.contentResolver.openInputStream(sourceUri)?.use { input ->
                            target.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        target
                    }
                    profileImageUri = Uri.fromFile(destFile)

                    ProfilePictureUploader.uploadProfilePicture(
                        context,
                        sourceUri,
                        currentUserId,
                        userEmail,
                        object : ProfilePictureUploader.UploadCallback {
                            override fun onProgress(progressPercent: Int) {}
                            override fun onSuccess(serverUrl: String) {
                                val resolvedUrl = resolveAvatarUrl(serverUrl) ?: serverUrl
                                profileImageUri = Uri.parse(resolvedUrl)
                                sessionManager.updateProfile(null, null, resolvedUrl)
                                isUploadingImage = false
                                Toast.makeText(context, "Profile picture updated successfully!", Toast.LENGTH_SHORT).show()
                            }
                            override fun onError(errorMessage: String) {
                                isUploadingImage = false
                                Toast.makeText(context, "Saved locally (${errorMessage})", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                } catch (e: Exception) {
                    isUploadingImage = false
                    Toast.makeText(context, "Could not process selected image: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(context, validation.errorMessage, Toast.LENGTH_LONG).show()
        }
    }

    // Gallery Photo Picker Launcher
    val galleryLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { sourceUri: Uri? ->
            if (sourceUri != null) {
                processAndUploadImage(sourceUri)
            }
        }
    } else null

    // Camera Launcher
    val cameraLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture()
        ) { success ->
            if (success && tempCameraUri != null && tempCameraUri != Uri.EMPTY) {
                processAndUploadImage(tempCameraUri!!)
            }
        }
    } else null

    val cameraPermissionLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                val cameraUri = createProfileTempImageUri(context)
                if (cameraUri != Uri.EMPTY) {
                    tempCameraUri = cameraUri
                    cameraLauncher?.launch(cameraUri)
                }
            } else {
                Toast.makeText(context, "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show()
            }
        }
    } else null

    fun launchCamera() {
        if (isPreview) return
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            val cameraUri = createProfileTempImageUri(context)
            if (cameraUri != Uri.EMPTY) {
                tempCameraUri = cameraUri
                cameraLauncher?.launch(cameraUri)
            }
        } else {
            cameraPermissionLauncher?.launch(Manifest.permission.CAMERA)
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
            val glowColor = if (isDark) Color(0x207C3AED) else Color(0x147C3AED)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.15f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.15f),
                radius = size.width * 0.65f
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppTheme.getSurfaceBtn(isDark),
                            border = BorderStroke(1.5.dp, TealGlow),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawShieldPath(color = TealBright, isStroke = true, strokeWidth = 3f)
                                    drawCheckmarkPath(color = Color.White, strokeWidth = 3f)
                                }
                            }
                        }

                        // Top-right settings button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x261E293B),
                            border = BorderStroke(1.dp, Color(0x3300E5FF)),
                            modifier = Modifier
                                .size(42.dp)
                                .clickable { onNavigateToSettings() }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Text(text = "⚙️", fontSize = 16.sp)
                            }
                        }
                    }
                }

                // 2. User Info Hero Card Section
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            // Circular Profile Picture Avatar
                            Surface(
                                shape = CircleShape,
                                color = Color.Unspecified,
                                border = BorderStroke(2.dp, CyanAccent),
                                shadowElevation = 12.dp,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clickable { showAvatarActionDialog = true }
                            ) {
                                if (isUploadingImage) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF0F172A))
                                    ) {
                                        CircularProgressIndicator(
                                            color = TealBright,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                } else if (profileImageUri != null) {
                                    AsyncImage(
                                        model = profileImageUri,
                                        contentDescription = "Profile Picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                brush = Brush.linearGradient(
                                                    colors = listOf(PurpleCardStart, PurpleCardEnd)
                                                )
                                            )
                                    ) {
                                        Text(
                                            text = if (userName.trim().isNotEmpty()) {
                                                userName.trim().split(" ")
                                                    .filter { it.isNotEmpty() }
                                                    .let { if (it.size >= 2) "${it[0].take(1)}${it[1].take(1)}".uppercase() else it[0].take(2).uppercase() }
                                            } else "TL",
                                            color = Color.White,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }

                            // Small Camera / Edit Badge Icon
                            Surface(
                                shape = CircleShape,
                                color = TealBright,
                                border = BorderStroke(1.5.dp, Color.White),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { showAvatarActionDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(text = "📷", fontSize = 13.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = userName,
                            color = textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clickable { showEditProfileDialog = true }
                        )

                        if (userEmail.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = userEmail,
                                color = textSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { showEditProfileDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Account Type Badge
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x2600E5FF),
                            border = BorderStroke(1.dp, Color(0x4D00E5FF))
                        ) {
                            Text(
                                text = "🏷️ $accountType",
                                color = CyanAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        // User Bio
                        Spacer(modifier = Modifier.height(8.dp))
                        if (userBio.isNotBlank()) {
                            Text(
                                text = userBio,
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp,
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .clickable { showEditProfileDialog = true }
                            )
                        } else {
                            Text(
                                text = "+ Add a bio description...",
                                color = CyanAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable { showEditProfileDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Edit Profile Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { showEditProfileDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(text = "✏️", fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Edit Profile",
                                    color = textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 3. User Metrics Stats Row (3 Interactive Cards)
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ProfileStatCard(
                            number = checksCount.toString(),
                            label = "Checks",
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateToHistory() }
                        )
                        ProfileStatCard(
                            number = savedCount.toString(),
                            label = "Saved",
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateToSavedArticles() }
                        )
                        ProfileStatCard(
                            number = "${selectedInterests.size}",
                            label = "Topics",
                            modifier = Modifier
                                .weight(1f)
                                .clickable { }
                        )
                    }
                }

                // 4. Interactive Interests Section
                item {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = TealBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "INTERESTS (TAP TO SELECT)",
                                color = textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            allInterests.forEach { interest ->
                                val isSelected = selectedInterests.contains(interest)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) palette.accent.copy(alpha = 0.16f) else cardBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) palette.accentSecondary else cardBorder
                                    ),
                                    modifier = Modifier.clickable {
                                        val updated = selectedInterests.toMutableSet()
                                        if (isSelected) {
                                            updated.remove(interest)
                                        } else {
                                            updated.add(interest)
                                        }
                                        selectedInterests = updated
                                        if (!isPreview) {
                                            coroutineScope.launch {
                                                profileRepo.updateProfile(
                                                    userId = currentUserId,
                                                    interests = updated.toList()
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        if (isSelected) {
                                            Text(text = "✓ ", color = TealBright, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = interest,
                                            color = if (isSelected) CyanAccent else Color(0xFF64748B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Account Options Menu Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "•• ",
                                color = TealBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ACCOUNT",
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
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                AccountOptionRow(iconEmoji = "👤", title = "Personal Information & Preferences", onClick = onNavigateToPersonalInfo)
                                HorizontalDivider(color = palette.divider)
                                AccountOptionRow(iconEmoji = "🔖", title = "Saved Articles", onClick = onNavigateToSavedArticles)
                                HorizontalDivider(color = palette.divider)
                                AccountOptionRow(iconEmoji = "⏱️", title = "Search History", onClick = onNavigateToHistory)
                                HorizontalDivider(color = palette.divider)
                                AccountOptionRow(iconEmoji = "🔒", title = "Privacy & Security", onClick = onNavigateToPrivacySecurity)
                                HorizontalDivider(color = palette.divider)
                                AccountOptionRow(iconEmoji = "🎧", title = "Help & Support", onClick = onNavigateToHelpSupport)
                            }
                        }
                    }
                }

                // 6. Log Out Button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x1AF87171),
                        border = BorderStroke(1.dp, Color(0x4DF87171)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onLogOutClick() }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(text = "🚪 ", fontSize = 14.sp)
                            Text(
                                text = "Log Out",
                                color = CoralWarningRed,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }

            // 7. Fixed Bottom Navigation Bar (Profile Tab Active - Index 3)
            TruthLensBottomNavBar(
                selectedTabIndex = 3,
                onTabSelected = onTabSelected
            )
        }
    }

    // Profile Picture Action Dialog (5 Stacked Full-Width Buttons)
    if (showAvatarActionDialog) {
        ProfilePictureActionDialog(
            onDismiss = { showAvatarActionDialog = false },
            onViewPicture = {
                showAvatarActionDialog = false
                showAvatarPreviewModal = true
            },
            onTakePhoto = {
                showAvatarActionDialog = false
                launchCamera()
            },
            onChooseFromGallery = {
                showAvatarActionDialog = false
                galleryLauncher?.launch("image/*")
            },
            onRemovePhoto = {
                showAvatarActionDialog = false
                try {
                    val localFile = File(context.filesDir, "truthlens_profile_avatar.jpg")
                    if (localFile.exists()) localFile.delete()
                } catch (_: Exception) {}
                profileImageUri = null
                sessionManager.updateProfile(null, null, "")
                ProfilePictureUploader.saveSavedProfilePicture(context, "")
                Toast.makeText(context, "Profile photo removed.", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // View Profile Picture Modal
    if (showAvatarPreviewModal) {
        ViewProfilePictureModal(
            profileImageUri = profileImageUri,
            userName = userName,
            onDismiss = { showAvatarPreviewModal = false }
        )
    }

    // Edit Profile Modal Dialog
    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = userName,
            initialBio = userBio,
            onDismiss = { showEditProfileDialog = false },
            onSave = { newName, newBio ->
                userName = newName
                userBio = newBio
                showEditProfileDialog = false
                if (!isPreview) {
                    coroutineScope.launch {
                        val result = profileRepo.updateProfile(
                            userId = currentUserId,
                            name = newName,
                            bio = newBio
                        )
                        result.onSuccess { updated ->
                            sessionManager.saveUserProfile(updated)
                            Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            sessionManager.updateProfile(name = newName, bio = newBio)
                            Toast.makeText(context, "Saved locally (${err.localizedMessage ?: "Offline"})", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
    }

    // Language Selection Modal Dialog
    if (showLanguageDialog) {
        LanguageSelectionDialog(
            currentLanguage = selectedLanguage,
            onLanguageSelected = { lang ->
                selectedLanguage = lang
                sessionManager.preferredLanguage = lang
                showLanguageDialog = false
                if (!isPreview && currentUserId > 0) {
                    coroutineScope.launch {
                        profileRepo.updateProfile(
                            userId = currentUserId,
                            language = lang
                        )
                    }
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

@Composable
fun ProfilePictureActionDialog(
    onDismiss: () -> Unit,
    onViewPicture: () -> Unit,
    onTakePhoto: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.dp, Color(0x3300E5FF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Icon: Circular soft-teal badge with camera icon
                Surface(
                    shape = CircleShape,
                    color = Color(0x2600E5FF),
                    border = BorderStroke(1.dp, Color(0x4D00E5FF)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "📷", fontSize = 22.sp)
                    }
                }

                // Title & Subtitle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Profile Picture",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose an action for your profile picture.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 1. View Profile Picture
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF4E9A9E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onViewPicture() }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(text = "👁️  ", fontSize = 15.sp)
                        Text(
                            text = "View Profile Picture",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 2. Take Photo (Camera)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFDCF0F2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onTakePhoto() }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(text = "📷  ", fontSize = 15.sp)
                        Text(
                            text = "Take Photo",
                            color = Color(0xFF0F766E),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 3. Choose from Gallery
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFDCF0F2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onChooseFromGallery() }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(text = "🖼️  ", fontSize = 15.sp)
                        Text(
                            text = "Choose from Gallery",
                            color = Color(0xFF0F766E),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 4. Remove Photo
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFCE8E8),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onRemovePhoto() }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(text = "🗑️  ", fontSize = 15.sp)
                        Text(
                            text = "Remove Photo",
                            color = Color(0xFFDC2626),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 5. Cancel
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF5F7F7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clickable { onDismiss() }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFF475569),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ViewProfilePictureModal(
    profileImageUri: Uri?,
    userName: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.dp, Color(0x3300E5FF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile Picture Preview",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0x261E293B),
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { onDismiss() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "✕", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Unspecified,
                    border = BorderStroke(2.dp, CyanAccent),
                    shadowElevation = 16.dp,
                    modifier = Modifier.size(200.dp)
                ) {
                    if (profileImageUri != null) {
                        AsyncImage(
                            model = profileImageUri,
                            contentDescription = "Profile Picture Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(PurpleCardStart, PurpleCardEnd)
                                    )
                                )
                        ) {
                            Text(
                                text = if (userName.trim().isNotEmpty()) {
                                    userName.trim().split(" ")
                                        .filter { it.isNotEmpty() }
                                        .let { if (it.size >= 2) "${it[0].take(1)}${it[1].take(1)}".uppercase() else it[0].take(2).uppercase() }
                                } else "TL",
                                color = Color.White,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = TealBright),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Preview", color = DarkNavyStart, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun EditProfileDialog(
    initialName: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val dialogContext = LocalContext.current
    var editName by remember { mutableStateOf(initialName) }
    var editBio by remember { mutableStateOf(initialBio) }

    val palette = LocalAppPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
            border = BorderStroke(1.dp, palette.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "✏️ Edit Profile",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = "Update your public display name and bio.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )

                // Name field
                Column {
                    Text(
                        text = "FULL NAME",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.inputBg,
                            unfocusedContainerColor = palette.inputBg,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Bio field
                Column {
                    Text(
                        text = "BIO / ABOUT",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = editBio,
                        onValueChange = { editBio = it },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.cardBorder,
                            focusedContainerColor = palette.inputBg,
                            unfocusedContainerColor = palette.inputBg,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            if (editName.isNotBlank()) {
                                onSave(editName.trim(), editBio.trim())
                            } else {
                                Toast.makeText(dialogContext, "Display name cannot be empty", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentSecondary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Changes", color = palette.onAccent, fontWeight = FontWeight.Bold)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDismiss() }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text("Cancel", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStatCard(
    number: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.cardBg,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
        modifier = modifier.height(68.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = number,
                color = palette.accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = palette.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun AccountOptionRow(
    iconEmoji: String,
    title: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = iconEmoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Text(text = "›", color = palette.textSecondary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LanguageSelectionDialog(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val languages = listOf("English (US)", "English (UK)", "Español", "Français", "Deutsch", "Hindi", "Tamil")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.cardBg),
            border = BorderStroke(1.dp, palette.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🌐 Select Language",
                    color = palette.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                languages.forEach { lang ->
                    val isSelected = lang == currentLanguage
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) palette.accent.copy(alpha = 0.16f) else palette.surfaceBtn,
                        border = BorderStroke(1.dp, if (isSelected) palette.accent else palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLanguageSelected(lang) }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = lang,
                                color = if (isSelected) palette.accent else palette.textPrimary,
                                fontSize = 13.sp,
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
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceBtn),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = palette.textPrimary)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileScreenPreview() {
    ProfileScreen()
}
