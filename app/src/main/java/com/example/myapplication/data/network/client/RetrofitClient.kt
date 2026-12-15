package com.example.myapplication.data.network.client

import com.example.myapplication.BuildConfig
import com.example.myapplication.data.network.api.TruthLensApiService
import com.example.myapplication.data.network.model.ApiResponse
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Singleton providing configured OkHttpClient, Gson, and Retrofit API Service instance.
 */
object RetrofitClient {

    val gson: Gson by lazy {
        GsonBuilder()
            .setLenient()
            .create()
    }

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            redactHeader("X-Auth-Token")
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
    }

    private val headerInterceptor = Interceptor { chain ->
        val original = chain.request()
        val requestBuilder = original.newBuilder()
            .header("Accept", "application/json")
            .header("X-Tunnel-Skip-Anti-Abuse", "true")
            .header("ngrok-skip-browser-warning", "true")

        if (original.body != null && original.header("Content-Type") == null) {
            requestBuilder.header("Content-Type", "application/json")
        }

        val token = NetworkConfig.currentAuthToken
        if (!token.isNullOrEmpty()) {
            requestBuilder.header("Authorization", "Bearer $token")
            requestBuilder.header("X-Auth-Token", token)
        }

        chain.proceed(requestBuilder.method(original.method, original.body).build())
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(NetworkConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(NetworkConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(NetworkConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(headerInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    val probeOkHttpClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .connectTimeout(1500, TimeUnit.MILLISECONDS)
            .readTimeout(2000, TimeUnit.MILLISECONDS)
            .writeTimeout(2000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    @Volatile
    private var cachedService: TruthLensApiService? = null

    val apiService: TruthLensApiService
        get() {
            return cachedService ?: synchronized(this) {
                cachedService ?: createService(NetworkConfig.currentBaseUrl).also { cachedService = it }
            }
        }

    fun updateBaseUrl(newBaseUrl: String) {
        NetworkConfig.setCustomBaseUrl(newBaseUrl)
        synchronized(this) {
            cachedService = createService(NetworkConfig.currentBaseUrl)
        }
    }

    internal fun <T> buildErrorResponse(bodyString: String?, fallbackMessage: String): ApiResponse<T> {
        var message = fallbackMessage
        var errorCode: String? = null
        if (!bodyString.isNullOrBlank()) {
            try {
                val jsonObj = gson.fromJson(bodyString, com.google.gson.JsonObject::class.java)
                jsonObj?.get("message")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }?.let {
                    message = it
                }
                errorCode = jsonObj?.get("error_code")?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }
            } catch (_: Exception) {
            }
        }
        return ApiResponse(success = false, message = message, data = null, errorCode = errorCode)
    }

    /**
     * Executes a Retrofit API call with automatic local backend failover (USB / Wi-Fi LAN / Emulator)
     * strictly on network connection failures, without duplicating calls on HTTP or validation errors.
     */
    suspend fun <T> executeApiCall(
        call: suspend (TruthLensApiService) -> ApiResponse<T>
    ): ApiResponse<T> = withContext(Dispatchers.IO) {
        val initialBase = NetworkConfig.normalizeBaseUrl(NetworkConfig.currentBaseUrl)
        try {
            return@withContext call(apiService)
        } catch (httpEx: HttpException) {
            val errorBody = try { httpEx.response()?.errorBody()?.string() } catch (_: Exception) { null }
            return@withContext buildErrorResponse(errorBody, "Server error (HTTP ${httpEx.code()})")
        } catch (_: MalformedJsonException) {
            return@withContext ApiResponse(
                success = false,
                message = "Server returned a malformed response. Please try again.",
                data = null
            )
        } catch (_: JsonParseException) {
            return@withContext ApiResponse(
                success = false,
                message = "Could not parse server response. Please try again.",
                data = null
            )
        } catch (ioEx: IOException) {
            val resolvedBase = DirectApiClient.ensureReachableAfterFailure(initialBase, ioEx)
            if (resolvedBase == null) {
                return@withContext ApiResponse(
                    success = false,
                    message = DirectApiClient.lastConnectionErrorMessage
                        ?: NetworkConfig.buildConnectionErrorMessage(listOf(initialBase), ioEx),
                    data = null
                )
            }
            if (resolvedBase == initialBase) {
                return@withContext ApiResponse(
                    success = false,
                    message = "Request timed out while waiting for server at ${NetworkConfig.getHostLabel(initialBase)}. Please try again.",
                    data = null
                )
            }
            try {
                return@withContext call(apiService)
            } catch (retryHttpEx: HttpException) {
                val errorBody = try { retryHttpEx.response()?.errorBody()?.string() } catch (_: Exception) { null }
                return@withContext buildErrorResponse(errorBody, "Server error (HTTP ${retryHttpEx.code()})")
            } catch (_: MalformedJsonException) {
                return@withContext ApiResponse(
                    success = false,
                    message = "Server returned a malformed response. Please try again.",
                    data = null
                )
            } catch (_: JsonParseException) {
                return@withContext ApiResponse(
                    success = false,
                    message = "Could not parse server response. Please try again.",
                    data = null
                )
            } catch (retryIoEx: IOException) {
                return@withContext ApiResponse(
                    success = false,
                    message = NetworkConfig.buildConnectionErrorMessage(listOf(initialBase, resolvedBase), retryIoEx),
                    data = null
                )
            } catch (retryEx: Exception) {
                return@withContext ApiResponse(
                    success = false,
                    message = retryEx.localizedMessage ?: "Unexpected response error",
                    data = null
                )
            }
        } catch (ex: Exception) {
            return@withContext ApiResponse(
                success = false,
                message = ex.localizedMessage ?: "Unexpected network error",
                data = null
            )
        }
    }

    private fun createService(baseUrl: String): TruthLensApiService {
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        return retrofit.create(TruthLensApiService::class.java)
    }
}

