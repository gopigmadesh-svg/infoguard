package com.example.myapplication.data.network.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import com.example.myapplication.data.network.client.DirectApiClient
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.data.network.model.AnalysisResultDto
import com.example.myapplication.data.network.model.AnalyzeClaimRequest
import com.example.myapplication.data.network.model.AnalyzeImageRequest
import com.example.myapplication.data.network.model.AnalyzeUrlRequest
import com.example.myapplication.data.network.model.ApiResponse
import com.example.myapplication.data.network.model.RecentScanDto
import com.example.myapplication.data.network.model.TrendInsightsDto
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Repository for claim analysis, image forensics, and verification scan history.
 */
class AnalysisRepository {

    suspend fun analyzeClaim(
        userId: Int?,
        content: String,
        scanType: String = "news"
    ): Result<AnalysisResultDto> = withContext(Dispatchers.IO) {
        try {
            val request = AnalyzeClaimRequest(userId = userId, content = content, scanType = scanType)
            val response = RetrofitClient.executeApiCall { it.analyzeClaim(request) }

            if (response.success && response.data != null) {
                TrendScoreStore.invalidateCache()
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun analyzeUrl(
        userId: Int?,
        url: String
    ): Result<AnalysisResultDto> = withContext(Dispatchers.IO) {
        try {
            val request = AnalyzeUrlRequest(userId = userId, url = url, scanType = "url")
            val response = RetrofitClient.executeApiCall { it.analyzeUrl(request) }

            if (response.success && response.data != null) {
                TrendScoreStore.invalidateCache()
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun analyzeImage(
        userId: Int?,
        imageBase64: String,
        mimeType: String = "image/jpeg",
        claim: String? = null,
        ocrText: String? = null
    ): Result<AnalysisResultDto> = withContext(Dispatchers.IO) {
        try {
            val request = AnalyzeImageRequest(
                userId = userId,
                image = imageBase64,
                mimeType = mimeType,
                claim = claim,
                ocrText = ocrText
            )
            val response = RetrofitClient.executeApiCall { it.analyzeImage(request) }

            if (response.success && response.data != null) {
                TrendScoreStore.invalidateCache()
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun analyzeImageUri(
        context: Context,
        userId: Int?,
        imageUri: Uri,
        claim: String? = null,
        ocrText: String? = null
    ): Result<AnalysisResultDto> = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            var mimeType = contentResolver.getType(imageUri) ?: "image/jpeg"
            // Preserve original bytes (and EXIF metadata) up to 3 MB; memory-safe inSampleSize downscale above 3 MB
            val fileSize = try {
                contentResolver.query(imageUri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (idx != -1 && c.moveToFirst()) c.getLong(idx) else -1L
                } ?: -1L
            } catch (_: Exception) { -1L }

            val imageBytes = if (fileSize > 1200L * 1024L) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
                var sampleSize = 1
                val maxDim = 1600
                while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val bmp = contentResolver.openInputStream(imageUri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                if (bmp != null) {
                    var scaled: Bitmap? = null
                    try {
                        val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
                        scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                bmp,
                                maxOf(1, (bmp.width * scale).toInt()),
                                maxOf(1, (bmp.height * scale).toInt()),
                                true
                            )
                        } else bmp
                        val baos = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 84, baos)
                        mimeType = "image/jpeg"
                        baos.toByteArray()
                    } finally {
                        if (scaled != null && scaled !== bmp && !scaled.isRecycled) scaled.recycle()
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                } else {
                    contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
                        ?: return@withContext Result.failure(Exception("Unable to read selected image data"))
                }
            } else {
                val maxReadBytes = 12 * 1024 * 1024
                val rawBytes = contentResolver.openInputStream(imageUri)?.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read == -1) break
                        total += read
                        if (total > maxReadBytes) {
                            return@withContext Result.failure(Exception("Selected image exceeds maximum upload size (10 MB)."))
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                } ?: return@withContext Result.failure(Exception("Unable to read selected image data"))
                if (rawBytes.size > 1200 * 1024) {
                    val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    if (bmp != null) {
                        var scaled: Bitmap? = null
                        try {
                            val maxDim = 1600f
                            val scale = minOf(1f, maxDim / maxOf(bmp.width, bmp.height).toFloat())
                            scaled = if (scale < 1f) {
                                Bitmap.createScaledBitmap(
                                    bmp,
                                    maxOf(1, (bmp.width * scale).toInt()),
                                    maxOf(1, (bmp.height * scale).toInt()),
                                    true
                                )
                            } else bmp
                            val baos = ByteArrayOutputStream()
                            scaled.compress(Bitmap.CompressFormat.JPEG, 84, baos)
                            mimeType = "image/jpeg"
                            baos.toByteArray()
                        } finally {
                            if (scaled != null && scaled !== bmp && !scaled.isRecycled) scaled.recycle()
                            if (!bmp.isRecycled) bmp.recycle()
                        }
                    } else rawBytes
                } else rawBytes
            }

            val base64String = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            analyzeImage(
                userId = userId,
                imageBase64 = base64String,
                mimeType = mimeType,
                claim = claim,
                ocrText = ocrText
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRecentScans(
        userId: Int,
        limit: Int = 10,
        token: String? = null,
        scanType: String? = null,
        includeAi: Boolean = false
    ): Result<List<RecentScanDto>> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.executeApiCall {
                it.getRecentScans(
                    userId = userId,
                    limit = limit,
                    scanType = scanType,
                    includeAi = if (includeAi) 1 else null
                )
            }

            if (response.success) {
                Result.success(response.data ?: emptyList())
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTrendInsights(
        userId: Int
    ): Result<TrendInsightsDto> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.executeApiCall { it.getTrendInsights(userId) }
            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearHistory(
        userId: Int,
        token: String? = null,
        scanType: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resolvedToken = token ?: NetworkConfig.currentAuthToken
            val body = mutableMapOf<String, Any>("user_id" to userId)
            if (!resolvedToken.isNullOrEmpty()) {
                body["token"] = resolvedToken
            }
            if (!scanType.isNullOrBlank()) {
                body["scan_type"] = scanType
            }
            val response = RetrofitClient.executeApiCall { it.clearHistory(body) }

            if (response.success) {
                TrendScoreStore.invalidateCache()
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteScan(
        userId: Int,
        scanId: Int,
        token: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resolvedToken = token ?: NetworkConfig.currentAuthToken
            val body = mutableMapOf<String, Any>(
                "user_id" to userId,
                "scan_id" to scanId
            )
            if (!resolvedToken.isNullOrEmpty()) {
                body["token"] = resolvedToken
            }
            val response = DirectApiClient.postJson<Unit>("analysis/delete_scan.php", body)

            if (response.success) {
                TrendScoreStore.invalidateCache()
                Result.success(Unit)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportUserData(
        userId: Int,
        token: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val params = mapOf(
                "user_id" to userId.toString()
            )
            val response = DirectApiClient.getJson<JsonObject>(
                "analysis/export_user_data.php",
                params
            )

            if (response.success && response.data != null) {
                val jsonString = RetrofitClient.gson.toJson(response.data)
                Result.success(jsonString)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class TrendScoreFetchResult(
    val insights: TrendInsightsDto?,
    val fromCache: Boolean = false,
    val isStaleOnError: Boolean = false,
    val errorMessage: String? = null,
    val updatedTimestampMs: Long = 0L
)

object TrendScoreStore {
    private val fetchMutex = Mutex()
    private var cachedInsights: TrendInsightsDto? = null
    private var cachedUserId: Int = -1
    private var lastFetchedAtMs: Long = 0L
    private var dirty: Boolean = false

    const val DEFAULT_TTL_MS: Long = 30_000L

    fun shouldFetch(
        userId: Int,
        forceRefresh: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        ttlMs: Long = DEFAULT_TTL_MS
    ): Boolean {
        if (userId <= 0) return false
        if (forceRefresh || dirty || cachedInsights == null || cachedUserId != userId) return true
        return (nowMs - lastFetchedAtMs) >= ttlMs
    }

    fun getCachedSnapshot(userId: Int): TrendInsightsDto? {
        return if (userId > 0 && cachedUserId == userId) cachedInsights else null
    }

    fun getLastFetchedMillis(userId: Int): Long {
        return if (userId > 0 && cachedUserId == userId) lastFetchedAtMs else 0L
    }

    fun invalidateCache() {
        dirty = true
    }

    fun clearAll() {
        cachedInsights = null
        cachedUserId = -1
        lastFetchedAtMs = 0L
        dirty = false
    }

    suspend fun fetchInsights(
        repo: AnalysisRepository,
        userId: Int,
        forceRefresh: Boolean = false
    ): TrendScoreFetchResult {
        if (userId <= 0) {
            return TrendScoreFetchResult(insights = null, errorMessage = "Log in to view personal TrendScore insights.")
        }

        val nowBeforeLock = System.currentTimeMillis()
        if (!shouldFetch(userId, forceRefresh, nowBeforeLock)) {
            return TrendScoreFetchResult(
                insights = cachedInsights,
                fromCache = true,
                isStaleOnError = false,
                updatedTimestampMs = lastFetchedAtMs
            )
        }

        return fetchMutex.withLock {
            val nowInLock = System.currentTimeMillis()
            if (!shouldFetch(userId, forceRefresh, nowInLock)) {
                return@withLock TrendScoreFetchResult(
                    insights = cachedInsights,
                    fromCache = true,
                    isStaleOnError = false,
                    updatedTimestampMs = lastFetchedAtMs
                )
            }

            val result = repo.getTrendInsights(userId)
            if (result.isSuccess) {
                val fresh = result.getOrNull()
                cachedInsights = fresh
                cachedUserId = userId
                lastFetchedAtMs = System.currentTimeMillis()
                dirty = false
                TrendScoreFetchResult(
                    insights = fresh,
                    fromCache = false,
                    isStaleOnError = false,
                    updatedTimestampMs = lastFetchedAtMs
                )
            } else {
                val err = result.exceptionOrNull()?.message ?: "Unable to refresh TrendScore right now."
                val fallback = if (cachedUserId == userId) cachedInsights else null
                TrendScoreFetchResult(
                    insights = fallback,
                    fromCache = fallback != null,
                    isStaleOnError = fallback != null,
                    errorMessage = err,
                    updatedTimestampMs = if (fallback != null) lastFetchedAtMs else 0L
                )
            }
        }
    }
}
