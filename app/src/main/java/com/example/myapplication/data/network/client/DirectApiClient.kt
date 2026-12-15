package com.example.myapplication.data.network.client

import com.example.myapplication.data.network.model.ApiResponse
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.lang.reflect.Type

/**
 * Direct OkHttp client executing type-safe calls with Gson parsing.
 * Provides resilient, standalone execution matching all backend endpoints.
 */
object DirectApiClient {

    @PublishedApi
    internal val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    suspend fun <T> postJsonWithType(
        endpoint: String,
        bodyObject: Any?,
        responseType: Type
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        val url = resolveUrl(endpoint)
        val jsonPayload = if (bodyObject != null) RetrofitClient.gson.toJson(bodyObject) else "{}"
        val requestBody = jsonPayload.toRequestBody(JSON_MEDIA_TYPE)

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        executeRequestWithType<T>(request, responseType)
    }

    suspend inline fun <reified T> postJson(
        endpoint: String,
        bodyObject: Any?
    ): ApiResponse<T> {
        val type = object : TypeToken<ApiResponse<T>>() {}.type
        return postJsonWithType(endpoint, bodyObject, type)
    }

    suspend fun <T> getJsonWithType(
        endpoint: String,
        queryParams: Map<String, String>,
        responseType: Type
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        val baseUrl = resolveUrl(endpoint)
        val parsed = baseUrl.toHttpUrlOrNull()
            ?: return@withContext ApiResponse(
                success = false,
                message = "Invalid server URL configuration: $baseUrl",
                data = null
            )
        val finalUrl = if (queryParams.isNotEmpty()) {
            val builder = parsed.newBuilder()
            queryParams.forEach { (key, value) ->
                builder.addQueryParameter(key, value)
            }
            builder.build().toString()
        } else {
            parsed.toString()
        }

        val request = Request.Builder()
            .url(finalUrl)
            .get()
            .build()

        executeRequestWithType<T>(request, responseType)
    }

    suspend inline fun <reified T> getJson(
        endpoint: String,
        queryParams: Map<String, String> = emptyMap()
    ): ApiResponse<T> {
        val type = object : TypeToken<ApiResponse<T>>() {}.type
        return getJsonWithType(endpoint, queryParams, type)
    }

    fun resolveUrl(endpoint: String): String {
        val base = NetworkConfig.currentBaseUrl
        val cleanEndpoint = if (endpoint.startsWith("/")) endpoint.substring(1) else endpoint
        return "$base$cleanEndpoint"
    }

    @Volatile
    var lastConnectionErrorMessage: String? = null
        private set

    private val probeLock = Any()

    fun isBaseUrlReachable(baseUrl: String): Boolean {
        val normalized = NetworkConfig.normalizeBaseUrl(baseUrl)
        val healthReq = Request.Builder()
            .url("${normalized}health.php")
            .get()
            .build()
        try {
            RetrofitClient.probeOkHttpClient.newCall(healthReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    if (body.contains("\"success\"", ignoreCase = true)) {
                        return true
                    }
                }
                if (resp.code == 404) {
                    val legacyReq = Request.Builder()
                        .url("${normalized}setup_database.php")
                        .get()
                        .build()
                    RetrofitClient.probeOkHttpClient.newCall(legacyReq).execute().use { legacyResp ->
                        val legacyBody = legacyResp.body?.string().orEmpty()
                        return legacyResp.isSuccessful &&
                            legacyBody.contains("\"success\"", ignoreCase = true)
                    }
                }
            }
        } catch (_: Exception) {
            return false
        }
        return false
    }

    fun ensureReachableAfterFailure(failedBaseUrl: String, ioEx: IOException? = null): String? {
        val failedNorm = NetworkConfig.normalizeBaseUrl(failedBaseUrl)
        synchronized(probeLock) {
            val activeNorm = NetworkConfig.normalizeBaseUrl(NetworkConfig.currentBaseUrl)
            if (activeNorm != failedNorm && isBaseUrlReachable(activeNorm)) {
                lastConnectionErrorMessage = null
                return activeNorm
            }

            if (isBaseUrlReachable(failedNorm)) {
                lastConnectionErrorMessage = null
                return failedNorm
            }

            val candidates = NetworkConfig.getCandidateBaseUrls(excluding = failedNorm)
            for (candidate in candidates) {
                if (isBaseUrlReachable(candidate)) {
                    RetrofitClient.updateBaseUrl(candidate)
                    lastConnectionErrorMessage = null
                    return candidate
                }
            }

            lastConnectionErrorMessage = NetworkConfig.buildConnectionErrorMessage(
                listOf(failedNorm) + candidates,
                ioEx
            )
            return null
        }
    }

    fun <T> executeRequestWithType(request: Request, responseType: Type): ApiResponse<T> {
        val initialBase = NetworkConfig.normalizeBaseUrl(NetworkConfig.currentBaseUrl)
        return try {
            executeSingleOkHttpRequest(request, responseType)
        } catch (ioEx: IOException) {
            val resolvedBase = ensureReachableAfterFailure(initialBase, ioEx)
            if (resolvedBase == null) {
                ApiResponse(
                    success = false,
                    message = lastConnectionErrorMessage
                        ?: NetworkConfig.buildConnectionErrorMessage(listOf(initialBase), ioEx),
                    data = null
                )
            } else if (resolvedBase == initialBase) {
                ApiResponse(
                    success = false,
                    message = "Request timed out while waiting for server at ${NetworkConfig.getHostLabel(initialBase)}. Please try again.",
                    data = null
                )
            } else {
                val originalUrl = request.url.toString()
                val updatedUrl = if (originalUrl.startsWith(initialBase)) {
                    resolvedBase + originalUrl.removePrefix(initialBase)
                } else {
                    originalUrl
                }
                val retriedRequest = request.newBuilder().url(updatedUrl).build()
                try {
                    executeSingleOkHttpRequest(retriedRequest, responseType)
                } catch (retryEx: IOException) {
                    ApiResponse(
                        success = false,
                        message = NetworkConfig.buildConnectionErrorMessage(listOf(initialBase, resolvedBase), retryEx),
                        data = null
                    )
                }
            }
        }
    }

    private fun <T> executeSingleOkHttpRequest(request: Request, responseType: Type): ApiResponse<T> {
        RetrofitClient.okHttpClient.newCall(request).execute().use { response ->
            val bodyString = response.body?.string().orEmpty()
            if (bodyString.isBlank()) {
                return ApiResponse(
                    success = response.isSuccessful,
                    message = "Empty response from server (HTTP ${response.code})",
                    data = null
                )
            }

            return try {
                RetrofitClient.gson.fromJson<ApiResponse<T>>(bodyString, responseType)
                    ?: RetrofitClient.buildErrorResponse(bodyString, "Server error (HTTP ${response.code})")
            } catch (_: Exception) {
                RetrofitClient.buildErrorResponse(
                    bodyString,
                    "Unexpected response from server (HTTP ${response.code})"
                )
            }
        }
    }

    inline fun <reified T> executeRequest(request: Request): ApiResponse<T> {
        val type = object : TypeToken<ApiResponse<T>>() {}.type
        return executeRequestWithType(request, type)
    }
}
