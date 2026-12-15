package com.example.myapplication.data

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.coroutines.resume

object OcrProcessor {

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null
    )

    data class OcrEvaluation(
        val rawText: String,
        val validClaimText: String?,
        val isMeaningfulClaim: Boolean,
        val rejectedReason: String? = null
    )

    private val tokenRegex = Regex("[\\p{L}\\p{N}]+(?:['’\\-][\\p{L}\\p{N}]+)*")
    private val visionQuestionRegex = Regex(
        "\\b(who\\s+(is|was)\\s+(this|that|he|she|the\\s+person|the\\s+man|the\\s+woman)|what\\s+is\\s+(this|in\\s+this\\s+(image|photo|picture))|identify\\s+(him|her|them|this|the\\s+person|this\\s+image)|tell\\s+me\\s+who\\s+this|provide\\s+verified\\s+facts\\s+about\\s+(his|her|this))\\b",
        RegexOption.IGNORE_CASE
    )

    fun isIdentificationQuestionOrPrompt(text: String): Boolean {
        val normalized = text.replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) return false
        return visionQuestionRegex.containsMatchIn(normalized)
    }

    fun evaluateExtractedText(rawText: String): OcrEvaluation {
        val normalized = rawText.replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) {
            return OcrEvaluation(
                rawText = "",
                validClaimText = null,
                isMeaningfulClaim = false,
                rejectedReason = null
            )
        }

        if (isIdentificationQuestionOrPrompt(normalized)) {
            return OcrEvaluation(
                rawText = normalized,
                validClaimText = null,
                isMeaningfulClaim = false,
                rejectedReason = "identification_question"
            )
        }

        val tokens = tokenRegex.findAll(normalized).map { it.value }.toList()
        val letterCount = normalized.count { it.isLetter() }
        val substantiveWords = tokens.count { token ->
            val lettersInToken = token.count { it.isLetter() }
            if (lettersInToken < 2) {
                false
            } else {
                val hasVowel = token.any { ch ->
                    val lower = ch.lowercaseChar()
                    lower == 'a' || lower == 'e' || lower == 'i' || lower == 'o' || lower == 'u' || lower == 'y'
                }
                val hasNonAsciiLetter = token.any { it.isLetter() && it.code > 127 }
                hasVowel || hasNonAsciiLetter
            }
        }

        val looksComplete = tokens.size >= 4 &&
            substantiveWords >= 3 &&
            letterCount >= 15 &&
            substantiveWords * 2 >= tokens.size

        return if (looksComplete) {
            OcrEvaluation(
                rawText = normalized,
                validClaimText = normalized,
                isMeaningfulClaim = true,
                rejectedReason = null
            )
        } else {
            OcrEvaluation(
                rawText = normalized,
                validClaimText = null,
                isMeaningfulClaim = false,
                rejectedReason = "incomplete_or_unreadable"
            )
        }
    }

    fun isValidClaimText(text: String): Boolean = evaluateExtractedText(text).isMeaningfulClaim

    fun validateImageUri(context: Context, uri: Uri): ValidationResult {
        val contentResolver = context.contentResolver
        val type = contentResolver.getType(uri)?.lowercase()

        // Validate MIME type (backend accepts JPG, JPEG, PNG, WEBP)
        val allowedMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
        if (type != null && type !in allowedMimes) {
            return ValidationResult(false, "Invalid file type. Please select a JPG, JPEG, PNG, or WEBP image.")
        }

        // Validate File Size (max 10MB = 10 * 1024 * 1024 bytes) via OpenableColumns.SIZE
        val maxSizeBytes = 10 * 1024 * 1024L
        try {
            var size = -1L
            contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (idx != -1 && cursor.moveToFirst() && !cursor.isNull(idx)) {
                    size = cursor.getLong(idx)
                }
            }
            if (size <= 0L) {
                contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    size = afd.length
                }
            }
            if (size > maxSizeBytes) {
                return ValidationResult(false, "Image file size exceeds the 10MB limit. Please choose a smaller image.")
            }
        } catch (_: Exception) {
            // Proceed if size query throws
        }

        return ValidationResult(true)
    }

    suspend fun extractTextFromImage(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { continuation ->
            try {
                val image = InputImage.fromFilePath(context, uri)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

                continuation.invokeOnCancellation {
                    try {
                        recognizer.close()
                    } catch (_: Exception) {
                    }
                }

                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val text = visionText.text.trim()
                        if (continuation.isActive) {
                            continuation.resume(text)
                        }
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) {
                            continuation.resume("")
                        }
                    }
                    .addOnCompleteListener {
                        try {
                            recognizer.close()
                        } catch (_: Exception) {
                        }
                    }
            } catch (_: Exception) {
                if (continuation.isActive) {
                    continuation.resume("")
                }
            }
        }
    }
}
