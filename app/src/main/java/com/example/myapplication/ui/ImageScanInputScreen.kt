package com.example.myapplication.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.myapplication.data.OcrProcessor
import com.example.myapplication.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

@Composable
fun ImageScanInputScreen(
    currentTheme: String = "Dark Cyan",
    onBackClick: () -> Unit = {},
    onScanImageSubmit: (Uri, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isPreview = LocalInspectionMode.current

    val palette = LocalAppPalette.current
    val isDark = palette.isDark
    val bgColors = palette.bgColors
    val cardBg = palette.cardBg
    val cardBorder = palette.cardBorder
    val textPrimary = palette.textPrimary
    val textSecondary = palette.textSecondary
    val inputBg = palette.inputBg

    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isProcessingOcr by remember { mutableStateOf(false) }
    var ocrEvaluation by remember { mutableStateOf(OcrProcessor.OcrEvaluation("", null, false)) }
    var claimOrCaptionText by remember { mutableStateOf("") }
    var showClaimRequiredPrompt by remember { mutableStateOf(false) }

    fun processSelectedImage(uri: Uri) {
        if (isProcessingOcr) return
        selectedImageUri = uri
        ocrEvaluation = OcrProcessor.OcrEvaluation("", null, false)
        claimOrCaptionText = ""
        showClaimRequiredPrompt = false
        isProcessingOcr = true

        coroutineScope.launch {
            val validation = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                OcrProcessor.validateImageUri(context, uri)
            }
            if (!validation.isValid) {
                selectedImageUri = null
                isProcessingOcr = false
                Toast.makeText(context, validation.errorMessage, Toast.LENGTH_LONG).show()
                return@launch
            }
            val extractedText = OcrProcessor.extractTextFromImage(context, uri)
            val evaluated = OcrProcessor.evaluateExtractedText(extractedText)
            ocrEvaluation = evaluated
            if (evaluated.isMeaningfulClaim && !evaluated.validClaimText.isNullOrBlank()) {
                claimOrCaptionText = evaluated.validClaimText
            }
            isProcessingOcr = false
        }
    }

    val galleryLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri: Uri? ->
            uri?.let { processSelectedImage(it) }
        }
    } else null

    val cameraLauncher = if (!isPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.TakePicture()
        ) { success: Boolean ->
            if (success && tempCameraUri != null) {
                processSelectedImage(tempCameraUri!!)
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
                Toast.makeText(context, "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show()
            }
        }
    } else null

    fun launchCamera() {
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
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.15f),
                radius = size.width * 0.65f
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { Spacer(modifier = Modifier.height(36.dp)) }

                // Top Header Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceBtn,
                            border = BorderStroke(1.dp, Color(0x337C3AED)),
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
                                text = "Scan Image",
                                color = textPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Upload or capture visual media for forensic verification.",
                                color = textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Image Upload Card
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, Color(0x337C3AED)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x267C3AED))
                                ) {
                                    Text(text = "🖼️", fontSize = 16.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "VISUAL MEDIA FORENSICS",
                                        color = PurpleInfo,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "Select or Capture Photo",
                                        color = textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (selectedImageUri != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Selected Image Preview",
                                            color = textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0x2600E5FF),
                                                border = BorderStroke(1.dp, Color(0x4D00E5FF)),
                                                modifier = Modifier.clickable { galleryLauncher?.launch("image/*") }
                                            ) {
                                                Text(
                                                    text = "Change",
                                                    color = CyanAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0x26F87171),
                                                border = BorderStroke(1.dp, Color(0x4DF87171)),
                                                modifier = Modifier.clickable {
                                                    selectedImageUri = null
                                                    ocrEvaluation = OcrProcessor.OcrEvaluation("", null, false)
                                                    claimOrCaptionText = ""
                                                    showClaimRequiredPrompt = false
                                                }
                                            ) {
                                                Text(
                                                    text = "Remove 🗑️",
                                                    color = LowTrustRed,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.elevatedCardBg)
                                    ) {
                                        AsyncImage(
                                            model = selectedImageUri,
                                            contentDescription = "Selected Image Preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    if (isProcessingOcr) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(
                                                color = TealBright,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Analyzing optical text overlays...",
                                                color = textSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    } else {
                                        val isClaimValid = OcrProcessor.isValidClaimText(claimOrCaptionText)
                                        val needsClaimHighlight = showClaimRequiredPrompt && !isClaimValid
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.elevatedCardBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (needsClaimHighlight) Color(0xFFF59E0B) else cardBorder
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "CLAIM OR EXTRACTED TEXT (OCR)",
                                                    color = if (needsClaimHighlight) Color(0xFFFBBF24) else palette.accentSecondary,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.5.sp
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                OutlinedTextField(
                                                    value = claimOrCaptionText,
                                                    onValueChange = {
                                                        claimOrCaptionText = it
                                                        if (OcrProcessor.isValidClaimText(it)) {
                                                            showClaimRequiredPrompt = false
                                                        }
                                                    },
                                                    placeholder = {
                                                        Text(
                                                            text = "Enter a claim related to this image to verify...",
                                                            color = textSecondary,
                                                            fontSize = 11.sp
                                                        )
                                                    },
                                                    textStyle = androidx.compose.ui.text.TextStyle(
                                                        color = textPrimary,
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp
                                                    ),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = palette.accentSecondary,
                                                        unfocusedBorderColor = if (needsClaimHighlight) Color(0xFFF59E0B) else cardBorder,
                                                        focusedContainerColor = inputBg,
                                                        unfocusedContainerColor = inputBg,
                                                        cursorColor = palette.accentSecondary
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    minLines = 2,
                                                    maxLines = 4,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                val isQuestionPrompt = OcrProcessor.isIdentificationQuestionOrPrompt(claimOrCaptionText)
                                                val helperText = when {
                                                    isQuestionPrompt ->
                                                        "Face or photo identification questions (e.g. \"Who is this person?\") cannot be answered from image pixels alone. Enter a factual statement naming the subject (for example: \"MS Dhoni won the 2011 Cricket World Cup\")."
                                                    isClaimValid && ocrEvaluation.isMeaningfulClaim ->
                                                        "Readable claim extracted via OCR — ready to verify."
                                                    isClaimValid ->
                                                        "Entered claim ready — tap Analyze Image to verify."
                                                    needsClaimHighlight ->
                                                        "Please enter a factual claim (at least 4 words) related to this image above, or upload an image with readable text."
                                                    ocrEvaluation.rejectedReason != null ->
                                                        "No verifiable claim was detected (incomplete or non-claim text ignored). Enter a related factual statement above to verify this photo."
                                                    else ->
                                                        "No verifiable claim detected in this photograph. Enter a related factual statement above to verify it."
                                                }
                                                Text(
                                                    text = helperText,
                                                    color = when {
                                                        isQuestionPrompt || needsClaimHighlight -> Color(0xFFFBBF24)
                                                        isClaimValid -> Color(0xFF34D399)
                                                        else -> Color(0xFF94A3B8)
                                                    },
                                                    fontSize = 10.sp,
                                                    lineHeight = 14.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                                        drawRoundRect(
                                            color = Color(0x337C3AED),
                                            size = size,
                                            cornerRadius = CornerRadius(18.dp.toPx()),
                                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = pathEffect)
                                        )
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = "JPG, JPEG, PNG, or WebP up to 10MB supported",
                                            color = Color(0xFF64748B),
                                            fontSize = 11.sp
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = { galleryLauncher?.launch("image/*") },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x2600E5FF)),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, CyanAccent)
                                            ) {
                                                Text(
                                                    text = "🖼️ From Gallery",
                                                    color = CyanAccent,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Button(
                                                onClick = { launchCamera() },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0x267C3AED)),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, PurpleInfo)
                                            ) {
                                                Text(
                                                    text = "📷 Take Photo",
                                                    color = textPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    when {
                                        isProcessingOcr -> {
                                            Toast.makeText(context, "Still extracting text from the image...", Toast.LENGTH_SHORT).show()
                                        }
                                        selectedImageUri == null -> {
                                            Toast.makeText(context, "Please upload an image or take a photo first.", Toast.LENGTH_SHORT).show()
                                        }
                                        !OcrProcessor.isValidClaimText(claimOrCaptionText) -> {
                                            showClaimRequiredPrompt = true
                                            val toastMsg = if (OcrProcessor.isIdentificationQuestionOrPrompt(claimOrCaptionText)) {
                                                "Enter a factual statement naming the person/subject instead of asking 'Who is this?'."
                                            } else {
                                                "No verifiable claim detected. Enter a claim above or upload an image with readable text."
                                            }
                                            Toast.makeText(
                                                context,
                                                toastMsg,
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                        else -> {
                                            showClaimRequiredPrompt = false
                                            onScanImageSubmit(selectedImageUri!!, claimOrCaptionText.trim())
                                        }
                                    }
                                },
                                enabled = !isProcessingOcr,
                                colors = ButtonDefaults.buttonColors(containerColor = PurpleInfo),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = if (isProcessingOcr) "⏳ " else "🪄 ", fontSize = 16.sp)
                                    Text(
                                        text = if (isProcessingOcr) "Extracting Text..." else "Analyze Image",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ImageScanInputScreenPreview() {
    ImageScanInputScreen()
}

internal fun createTempImageUri(context: Context): Uri {
    return try {
        val tempFile = File.createTempFile("camera_photo_", ".jpg", context.cacheDir).apply {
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
