package com.example.myapplication.ui

import android.Manifest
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.myapplication.ui.theme.LocalAppPalette

@Composable
fun CameraScanScreen(
    onBackClick: () -> Unit = {},
    onCaptureClick: () -> Unit = {},
    onGalleryClick: () -> Unit = {},
    onImageSelected: (Uri) -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalAppPalette.current
    val isPreview = LocalInspectionMode.current
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            uri?.let { onImageSelected(it) }
        }
    } else null

    val cameraLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture()
        ) { success: Boolean ->
            if (success && tempCameraUri != null) {
                onImageSelected(tempCameraUri!!)
            }
        }
    } else null

    val cameraPermissionLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted: Boolean ->
            if (isGranted) {
                val cameraUri = createTempImageUri(context)
                if (cameraUri != Uri.EMPTY) {
                    tempCameraUri = cameraUri
                    cameraLauncher?.launch(cameraUri)
                }
            } else {
                Toast.makeText(context, "Camera permission is required to capture photo.", Toast.LENGTH_SHORT).show()
            }
        }
    } else null

    fun triggerCamera() {
        if (isPreview) return
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            val cameraUri = createTempImageUri(context)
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
                    colors = palette.bgColors
                )
            )
    ) {
        // Ambient background glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2000E5FF), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.35f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.35f),
                radius = size.width * 0.7f
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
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
                                text = "Scan with Camera",
                                color = palette.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Frame a headline, document, or visual claim.",
                                color = palette.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Camera Flip / Flash Button
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceBtn,
                        border = BorderStroke(1.dp, palette.cardBorder),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(text = "📷", fontSize = 16.sp)
                        }
                    }
                }
            }

            // 2. Camera Viewfinder Frame Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = BorderStroke(1.5.dp, palette.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    ) {
                        // Camera Reticle Corner Lines Canvas
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val reticleLen = 32.dp.toPx()
                            val strokeW = 3.dp.toPx()

                            // Top-Left Corner ┌
                            drawLine(CyanAccent, Offset(0f, 0f), Offset(reticleLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
                            drawLine(CyanAccent, Offset(0f, 0f), Offset(0f, reticleLen), strokeWidth = strokeW, cap = StrokeCap.Round)

                            // Top-Right Corner ┐
                            drawLine(CyanAccent, Offset(w, 0f), Offset(w - reticleLen, 0f), strokeWidth = strokeW, cap = StrokeCap.Round)
                            drawLine(CyanAccent, Offset(w, 0f), Offset(w, reticleLen), strokeWidth = strokeW, cap = StrokeCap.Round)

                            // Bottom-Left Corner └
                            drawLine(CyanAccent, Offset(0f, h), Offset(reticleLen, h), strokeWidth = strokeW, cap = StrokeCap.Round)
                            drawLine(CyanAccent, Offset(0f, h), Offset(0f, h - reticleLen), strokeWidth = strokeW, cap = StrokeCap.Round)

                            // Bottom-Right Corner ┘
                            drawLine(CyanAccent, Offset(w, h), Offset(w - reticleLen, h), strokeWidth = strokeW, cap = StrokeCap.Round)
                            drawLine(CyanAccent, Offset(w, h), Offset(w, h - reticleLen), strokeWidth = strokeW, cap = StrokeCap.Round)
                        }

                        // Document Target Sheet in Frame
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFE2E8F0),
                            shadowElevation = 16.dp,
                            modifier = Modifier
                                .size(width = 200.dp, height = 250.dp)
                                .align(Alignment.Center)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x261E293B))
                                ) {
                                    Text(text = "📄", fontSize = 22.sp)
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "Ready to inspect visual media",
                                    color = DarkNavyStart,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "Tap Shutter or Gallery to scan",
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Bottom Viewfinder Detection Tag
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xEA0F172A),
                            border = BorderStroke(1.dp, Color(0x3300E5FF)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(TealBright, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Visual forensics ready",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 3. Camera Controls & Shutter Button Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Gallery Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            galleryLauncher?.launch("image/*")
                            onGalleryClick()
                        }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = "🖼️", fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Gallery",
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Shutter Capture Button
                    Surface(
                        shape = CircleShape,
                        color = TealBright,
                        border = BorderStroke(4.dp, Color(0x6600E5FF)),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .clickable {
                                triggerCamera()
                                onCaptureClick()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(DarkNavyStart)
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(TealBright)
                            )
                        }
                    }

                    // Flashlight Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = "🔦", fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Flash",
                            color = palette.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // 4. Security & Privacy Note Footer
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.cardBg),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Box(modifier = Modifier.size(20.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawLockIcon(color = palette.accent, strokeWidth = 3f)
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Images are processed securely and are not published.",
                            color = palette.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CameraScanScreenPreview() {
    CameraScanScreen()
}
