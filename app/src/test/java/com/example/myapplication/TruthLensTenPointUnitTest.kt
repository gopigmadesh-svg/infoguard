package com.example.myapplication

import com.example.myapplication.data.network.repository.TrendScoreStore
import com.example.myapplication.notifications.TruthLensNotificationHelper
import com.example.myapplication.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TruthLensTenPointUnitTest {

    @Test
    fun appTheme_normalizationPreservesExplicitChoicesAndMapsLegacyDefaults() {
        assertEquals("Dark Cyan", AppTheme.normalizeThemeName("dark"))
        assertEquals("Dark Cyan", AppTheme.normalizeThemeName("Dark Cyan"))
        assertEquals("Midnight Navy", AppTheme.normalizeThemeName("Midnight Navy"))
        assertEquals("Light Mode", AppTheme.normalizeThemeName("light"))
        assertEquals("Light Mode", AppTheme.normalizeThemeName("Light Mode"))
        assertEquals("System Default", AppTheme.normalizeThemeName("System Default"))
    }

    @Test
    fun appTheme_paletteForReflectsExplicitSelectionAndSystemFallback() {
        val lightPalette = AppTheme.paletteFor("Light Mode", systemIsDark = true)
        assertFalse(lightPalette.isDark)

        val darkCyanPalette = AppTheme.paletteFor("Dark Cyan", systemIsDark = false)
        assertTrue(darkCyanPalette.isDark)

        val midnightPalette = AppTheme.paletteFor("Midnight Navy", systemIsDark = false)
        assertTrue(midnightPalette.isDark)
        assertNotEquals(darkCyanPalette.bgColors, midnightPalette.bgColors)

        assertFalse(AppTheme.paletteFor("System Default", systemIsDark = false).isDark)
        assertTrue(AppTheme.paletteFor("System Default", systemIsDark = true).isDark)
    }

    @Test
    fun notificationHelper_quietHoursAndSignatureDeduplicationWork() {
        assertTrue(TruthLensNotificationHelper.isWithinQuietHours(23, quietHoursEnabled = true))
        assertTrue(TruthLensNotificationHelper.isWithinQuietHours(5, quietHoursEnabled = true))
        assertFalse(TruthLensNotificationHelper.isWithinQuietHours(14, quietHoursEnabled = true))
        assertFalse(TruthLensNotificationHelper.isWithinQuietHours(23, quietHoursEnabled = false))

        val sigA = TruthLensNotificationHelper.buildLoginSignature("User@Example.com", "abcdef1234567890")
        val sigB = TruthLensNotificationHelper.buildLoginSignature(" user@example.com ", "abcdef1234567890")
        val sigC = TruthLensNotificationHelper.buildLoginSignature("user@example.com", "differenttoken999")
        assertEquals(sigA, sigB)
        assertNotEquals(sigA, sigC)
    }

    @Test
    fun notificationHelper_formatRelativeTimeFormatsAccurately() {
        val now = 1_000_000_000L
        assertEquals("Just now", TruthLensNotificationHelper.formatRelativeTime(now - 20_000L, now))
        assertEquals("5 min ago", TruthLensNotificationHelper.formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("1 hour ago", TruthLensNotificationHelper.formatRelativeTime(now - 3600_000L, now))
        assertEquals("Yesterday", TruthLensNotificationHelper.formatRelativeTime(now - 30 * 3600_000L, now))
    }

    @Test
    fun trendScoreStore_shouldFetchGuardsUnauthenticatedAndEnforcesInvalidation() {
        TrendScoreStore.clearAll()
        assertFalse(TrendScoreStore.shouldFetch(userId = 0, forceRefresh = true))
        assertTrue(TrendScoreStore.shouldFetch(userId = 42, forceRefresh = false))
    }
}
