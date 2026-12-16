package com.example.myapplication.data.network.client

import android.content.Context
import android.os.Build
import java.net.URI

/**
 * Global Network Configuration for TruthLens.
 *
 * Supports automatic switching between:
 * - Physical Android device via USB (`adb reverse tcp:80 tcp:80`): "http://127.0.0.1/Truthlense_backened/"
 * - Physical Android device over Wi-Fi LAN: "http://172.23.49.188/Truthlense_backened/"
 * - Official Android Emulator: "http://10.0.2.2/Truthlense_backened/"
 * - Runtime custom server override persisted in SharedPreferences.
 */
object NetworkConfig {

    private const val PREFS_NAME = "truthlens_ai_config"
    private const val KEY_CUSTOM_BASE_URL = "custom_backend_base_url"

    const val DEFAULT_USB_BASE_URL = "http://127.0.0.1/Truthlense_backened/"
    const val DEFAULT_EMULATOR_BASE_URL = "http://10.0.2.2/Truthlense_backened/"
    const val DEFAULT_LAN_BASE_URL = "http://172.23.49.188/Truthlense_backened/"
    const val DEV_TUNNELS_BASE_URL = "https://d14nzqz3-80.inc1.devtunnels.ms/Truthlense_backened/"

    const val NGROK_BASE_URL = "https://snap-otter-trickster.ngrok-free.dev/Truthlense_backened/"
    const val LOCALHOST_BASE_URL = "http://127.0.0.1/Truthlense_backened/"

    val isEmulator: Boolean by lazy {
        val fingerprint = Build.FINGERPRINT.orEmpty()
        val model = Build.MODEL.orEmpty()
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val product = Build.PRODUCT.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()

        fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        model.contains("google_sdk") ||
        model.contains("Emulator") ||
        model.contains("Android SDK built for x86") ||
        model.contains("sdk_gphone", ignoreCase = true) ||
        hardware.contains("ranchu", ignoreCase = true) ||
        hardware.contains("goldfish", ignoreCase = true) ||
        manufacturer.contains("Genymotion") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        product.contains("sdk", ignoreCase = true)
    }

    @Volatile
    var currentBaseUrl: String = if (isEmulator) DEFAULT_EMULATOR_BASE_URL else DEFAULT_USB_BASE_URL

    @Volatile
    var savedCustomBaseUrl: String? = null

    @Volatile
    var currentAuthToken: String? = null

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 60L
    const val WRITE_TIMEOUT_SECONDS = 60L

    fun normalizeBaseUrl(url: String): String {
        val trimmed = url.trim()
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    fun isValidBackendUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun isValidWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            (scheme == "http" || scheme == "https") && !host.isNullOrBlank() && host.contains(".")
        } catch (_: Exception) {
            false
        }
    }

    fun setCustomBaseUrl(url: String): Boolean {
        if (!isValidBackendUrl(url)) return false
        currentBaseUrl = normalizeBaseUrl(url)
        return true
    }

    fun loadSavedBaseUrl(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_CUSTOM_BASE_URL, null)?.trim()
        if (saved.isNullOrBlank() || !isValidBackendUrl(saved)) {
            savedCustomBaseUrl = null
            return null
        }
        val normalized = normalizeBaseUrl(saved)
        savedCustomBaseUrl = normalized
        currentBaseUrl = normalized
        return normalized
    }

    fun saveCustomBaseUrl(context: Context, url: String): Boolean {
        if (!isValidBackendUrl(url)) return false
        val normalized = normalizeBaseUrl(url)
        savedCustomBaseUrl = normalized
        currentBaseUrl = normalized
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_BASE_URL, normalized)
            .apply()
        return true
    }

    fun getCandidateBaseUrls(excluding: String? = null): List<String> {
        val ordered = linkedSetOf<String>()
        val excludedNorm = excluding?.takeIf { it.isNotBlank() }?.let { normalizeBaseUrl(it) }

        fun addIfValid(url: String?) {
            if (url.isNullOrBlank()) return
            val norm = normalizeBaseUrl(url)
            if (norm != excludedNorm) {
                ordered.add(norm)
            }
        }

        addIfValid(currentBaseUrl)
        addIfValid(savedCustomBaseUrl)
        if (isEmulator) {
            addIfValid(DEFAULT_EMULATOR_BASE_URL)
            addIfValid(DEFAULT_LAN_BASE_URL)
            addIfValid(DEFAULT_USB_BASE_URL)
        } else {
            addIfValid(DEFAULT_USB_BASE_URL)
            addIfValid(DEFAULT_LAN_BASE_URL)
            addIfValid(NGROK_BASE_URL)
        }
        return ordered.toList()
    }

    fun getHostLabel(url: String): String {
        return try {
            val uri = URI(normalizeBaseUrl(url))
            val host = uri.host ?: return url
            if (uri.port != -1 && uri.port != 80 && uri.port != 443) "$host:${uri.port}" else host
        } catch (_: Exception) {
            url
        }
    }

    fun buildConnectionErrorMessage(triedUrls: List<String>, lastError: Throwable? = null): String {
        val targets = triedUrls.distinct().map { getHostLabel(it) }.ifEmpty { listOf(getHostLabel(currentBaseUrl)) }
        val targetsText = targets.joinToString(", ")
        return if (isEmulator) {
            "Cannot reach TruthLens backend (tried $targetsText).\n" +
                "• Ensure XAMPP Apache is running on port 80 on your PC."
        } else {
            "Cannot connect to TruthLens backend (tried $targetsText).\n" +
                "• Ensure XAMPP Apache is running on port 80 on your PC.\n" +
                "• For Wi-Fi LAN (${getHostLabel(DEFAULT_LAN_BASE_URL)}): keep phone & PC on the same Wi-Fi network.\n" +
                "• For USB (127.0.0.1): keep USB debugging connected & run ensure_adb_reverse.bat."
        }
    }
}
