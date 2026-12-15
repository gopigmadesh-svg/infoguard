package com.example.myapplication

import androidx.biometric.BiometricManager
import com.example.myapplication.data.BiometricAvailability
import com.example.myapplication.data.BiometricPromptManager
import com.example.myapplication.ui.NavTabIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAndNavUnitTest {

    @Test
    fun allowedAuthenticators_supportsStrongAndWeakBiometrics() {
        val expected = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        assertEquals(expected, BiometricPromptManager.ALLOWED_AUTHENTICATORS)
    }

    @Test
    fun computeAutoLockTimeoutMillis_mapsAllSettingsCorrectly() {
        assertEquals(0L, BiometricPromptManager.computeAutoLockTimeoutMillis("Immediately"))
        assertEquals(60_000L, BiometricPromptManager.computeAutoLockTimeoutMillis("1 min"))
        assertEquals(300_000L, BiometricPromptManager.computeAutoLockTimeoutMillis("5 mins"))
        assertEquals(900_000L, BiometricPromptManager.computeAutoLockTimeoutMillis("15 mins"))
        assertEquals(1_800_000L, BiometricPromptManager.computeAutoLockTimeoutMillis("30 mins"))
        assertEquals(-1L, BiometricPromptManager.computeAutoLockTimeoutMillis("Off"))
    }

    @Test
    fun shouldAutoLockOnForeground_enforcesTimeoutAuthAndPromptGuards() {
        val t0 = 1_000_000L
        assertTrue(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = true,
                isLoggedIn = true,
                timeoutStr = "Immediately",
                backgroundTimestamp = t0,
                nowMillis = t0 + 10L,
                isPromptActiveNow = false,
                isAuthFlowScreen = false
            )
        )
        assertFalse(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = true,
                isLoggedIn = true,
                timeoutStr = "1 min",
                backgroundTimestamp = t0,
                nowMillis = t0 + 30_000L,
                isPromptActiveNow = false,
                isAuthFlowScreen = false
            )
        )
        assertTrue(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = true,
                isLoggedIn = true,
                timeoutStr = "1 min",
                backgroundTimestamp = t0,
                nowMillis = t0 + 60_000L,
                isPromptActiveNow = false,
                isAuthFlowScreen = false
            )
        )
        assertFalse(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = true,
                isLoggedIn = true,
                timeoutStr = "Immediately",
                backgroundTimestamp = t0,
                nowMillis = t0 + 5_000L,
                isPromptActiveNow = true,
                isAuthFlowScreen = false
            )
        )
        assertFalse(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = false,
                isLoggedIn = true,
                timeoutStr = "Immediately",
                backgroundTimestamp = t0,
                nowMillis = t0 + 5_000L,
                isPromptActiveNow = false,
                isAuthFlowScreen = false
            )
        )
        assertFalse(
            BiometricPromptManager.shouldAutoLockOnForeground(
                biometricEnabled = true,
                isLoggedIn = true,
                timeoutStr = "Immediately",
                backgroundTimestamp = t0,
                nowMillis = t0 + 5_000L,
                isPromptActiveNow = false,
                isAuthFlowScreen = true
            )
        )
    }

    @Test
    fun biometricAvailability_coversAllHardwareAndEnrollmentStates() {
        val states = BiometricAvailability.entries.map { it.name }.toSet()
        assertTrue(states.contains("READY"))
        assertTrue(states.contains("NONE_ENROLLED"))
        assertTrue(states.contains("NO_HARDWARE"))
        assertTrue(states.contains("HARDWARE_UNAVAILABLE"))
        assertTrue(states.contains("SECURITY_UPDATE_REQUIRED"))
        assertTrue(states.contains("UNSUPPORTED"))
    }

    @Test
    fun navTabIcons_includeAllUniqueNavigationDestinations() {
        val icons = NavTabIcon.entries.map { it.name }.toSet()
        assertEquals(7, icons.size)
        assertTrue(icons.containsAll(listOf("HOME", "SCAN", "TREND_SCORE", "PROFILE", "AI_ASSISTANT", "HISTORY", "TIPS")))
    }
}
