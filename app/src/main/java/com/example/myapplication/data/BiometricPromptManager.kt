package com.example.myapplication.data

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle

enum class BiometricAvailability {
    READY,
    NONE_ENROLLED,
    NO_HARDWARE,
    HARDWARE_UNAVAILABLE,
    SECURITY_UPDATE_REQUIRED,
    UNSUPPORTED
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

class BiometricPromptManager(private val activity: FragmentActivity) {

    companion object {
        @Volatile
        var isPromptActive: Boolean = false
            private set

        const val ALLOWED_AUTHENTICATORS: Int =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        fun computeAutoLockTimeoutMillis(timeoutStr: String): Long = when (timeoutStr) {
            "Immediately" -> 0L
            "1 min" -> 60_000L
            "5 mins" -> 300_000L
            "15 mins" -> 900_000L
            "30 mins" -> 1_800_000L
            else -> -1L
        }

        fun shouldAutoLockOnForeground(
            biometricEnabled: Boolean,
            isLoggedIn: Boolean,
            timeoutStr: String,
            backgroundTimestamp: Long,
            nowMillis: Long,
            isPromptActiveNow: Boolean,
            isAuthFlowScreen: Boolean
        ): Boolean {
            if (!isLoggedIn || isPromptActiveNow || isAuthFlowScreen || timeoutStr == "Off") {
                return false
            }
            val timeoutMillis = computeAutoLockTimeoutMillis(timeoutStr)
            return timeoutMillis >= 0L && backgroundTimestamp > 0L && (nowMillis - backgroundTimestamp) >= timeoutMillis
        }
    }

    fun canAuthenticate(): Int {
        val manager = BiometricManager.from(activity)
        return manager.canAuthenticate(ALLOWED_AUTHENTICATORS)
    }

    fun checkAvailability(): BiometricAvailability {
        return when (canAuthenticate()) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricAvailability.SECURITY_UPDATE_REQUIRED
            else -> BiometricAvailability.UNSUPPORTED
        }
    }

    fun availabilityMessage(status: BiometricAvailability): String = when (status) {
        BiometricAvailability.READY -> "Biometric authentication is ready."
        BiometricAvailability.NONE_ENROLLED -> "No fingerprint or face biometric is enrolled in device Settings."
        BiometricAvailability.NO_HARDWARE -> "This device does not have biometric hardware."
        BiometricAvailability.HARDWARE_UNAVAILABLE -> "Biometric sensor is currently unavailable. Try again shortly."
        BiometricAvailability.SECURITY_UPDATE_REQUIRED -> "A device security update is required before using biometrics."
        BiometricAvailability.UNSUPPORTED -> "Biometric authentication is unsupported on this device."
    }

    fun openBiometricEnrollSettings(): Boolean {
        return try {
            val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                    putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, ALLOWED_AUTHENTICATORS)
                }
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
            activity.startActivity(enrollIntent)
            true
        } catch (_: Exception) {
            try {
                activity.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun showBiometricPrompt(
        title: String = "TruthLens Biometric Lock",
        subtitle: String = "Verify your fingerprint or face to unlock TruthLens",
        negativeButtonText: String = "Cancel",
        onSuccess: () -> Unit,
        onCancelled: () -> Unit = {},
        onError: (String) -> Unit,
        onFailed: () -> Unit,
        onUnavailable: (BiometricAvailability, String) -> Unit = { _, msg -> onError(msg) }
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onError("Activity is unavailable for biometric authentication.")
            return
        }

        val availability = checkAvailability()
        if (availability != BiometricAvailability.READY) {
            onUnavailable(availability, availabilityMessage(availability))
            return
        }

        if (isPromptActive) {
            return
        }

        val launchPrompt = {
            if (!activity.isFinishing && !activity.isDestroyed && !activity.supportFragmentManager.isStateSaved) {
                val executor = ContextCompat.getMainExecutor(activity)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            super.onAuthenticationSucceeded(result)
                            isPromptActive = false
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            super.onAuthenticationError(errorCode, errString)
                            isPromptActive = false
                            val isUserCancel = errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                                errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                                errorCode == BiometricPrompt.ERROR_CANCELED
                            if (isUserCancel) {
                                onCancelled()
                            } else {
                                onError(errString.toString().ifBlank { "Biometric authentication error ($errorCode)." })
                            }
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            onFailed()
                        }
                    }
                )

                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setNegativeButtonText(negativeButtonText)
                    .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
                    .build()

                try {
                    isPromptActive = true
                    prompt.authenticate(promptInfo)
                } catch (e: Exception) {
                    isPromptActive = false
                    onError(e.message ?: "Unable to launch biometric prompt.")
                }
            }
        }

        if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            activity.window.decorView.post { launchPrompt() }
        } else {
            activity.window.decorView.postDelayed({ launchPrompt() }, 150L)
        }
    }
}
