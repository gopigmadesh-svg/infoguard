package com.example.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class AppPalette(
    val themeName: String,
    val themeCode: String,
    val isDark: Boolean,
    val bgColors: List<Color>,
    val cardBg: Color,
    val elevatedCardBg: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val surfaceBtn: Color,
    val divider: Color,
    val inputBg: Color,
    val navBarBg: Color,
    val navBarBorder: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val previewDotColor: Color
)

// Theme 1: Midnight Cyber (Dark Mode)
private val MidnightCyberPalette = AppPalette(
    themeName = "Midnight Cyber",
    themeCode = "MIDNIGHT_CYBER",
    isDark = true,
    bgColors = listOf(Color(0xFF0B1220), Color(0xFF070D1A)),
    cardBg = Color(0xFF131C2E),
    elevatedCardBg = Color(0xFF1A263E),
    cardBorder = Color(0x3338BDF8),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    surfaceBtn = Color(0x331E293B),
    divider = Color(0x1F94A3B8),
    inputBg = Color(0xFF16223B),
    navBarBg = Color(0xFF0F172A),
    navBarBorder = Color(0x3300E5FF),
    accent = Color(0xFF00E5FF),
    accentSecondary = Color(0xFF38BDF8),
    onAccent = Color(0xFF0B1220),
    previewDotColor = Color(0xFF00E5FF)
)

// Theme 2: Daylight Crisp (Light Mode)
private val DaylightCrispPalette = AppPalette(
    themeName = "Daylight Crisp",
    themeCode = "DAYLIGHT_CRISP",
    isDark = false,
    bgColors = listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9)),
    cardBg = Color(0xFFFFFFFF),
    elevatedCardBg = Color(0xFFF8FAFC),
    cardBorder = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    surfaceBtn = Color(0xFFE2E8F0),
    divider = Color(0xFFE2E8F0),
    inputBg = Color(0xFFFFFFFF),
    navBarBg = Color(0xFFFFFFFF),
    navBarBorder = Color(0x330284C7),
    accent = Color(0xFF0284C7),
    accentSecondary = Color(0xFF0369A1),
    onAccent = Color.White,
    previewDotColor = Color(0xFF0284C7)
)

// Theme 3: Emerald Shield (Dark Teal Mode)
private val EmeraldShieldPalette = AppPalette(
    themeName = "Emerald Shield",
    themeCode = "EMERALD_SHIELD",
    isDark = true,
    bgColors = listOf(Color(0xFF071614), Color(0xFF04100E)),
    cardBg = Color(0xFF0F2622),
    elevatedCardBg = Color(0xFF163832),
    cardBorder = Color(0x332DD4BF),
    textPrimary = Color(0xFFECFDF5),
    textSecondary = Color(0xFF6EE7B7),
    surfaceBtn = Color(0x33104037),
    divider = Color(0x1F2DD4BF),
    inputBg = Color(0xFF122E29),
    navBarBg = Color(0xFF0B1E1B),
    navBarBorder = Color(0x382DD4BF),
    accent = Color(0xFF2DD4BF),
    accentSecondary = Color(0xFF34D399),
    onAccent = Color(0xFF071614),
    previewDotColor = Color(0xFF2DD4BF)
)

val LocalAppPalette = staticCompositionLocalOf { MidnightCyberPalette }

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00E5FF),
    secondary = Color(0xFF38BDF8),
    tertiary = Color(0xFF2DD4BF),
    background = Color(0xFF0B1220),
    surface = Color(0xFF131C2E),
    onPrimary = Color(0xFF0B1220),
    onSecondary = Color(0xFF0B1220),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    secondary = Color(0xFF0369A1),
    tertiary = Color(0xFF0F766E),
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A)
)

object AppTheme {
    fun normalizeThemeName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when (cleaned.uppercase()) {
            "DAYLIGHT_CRISP", "DAYLIGHT CRISP", "DAYLIGHT", "LIGHT MODE", "LIGHT" -> "Daylight Crisp"
            "EMERALD_SHIELD", "EMERALD SHIELD", "EMERALD", "TEAL" -> "Emerald Shield"
            "MIDNIGHT_CYBER", "MIDNIGHT CYBER", "MIDNIGHT", "MIDNIGHT NAVY", "DARK CYAN", "DARK" -> "Midnight Cyber"
            else -> when (cleaned) {
                "Daylight Crisp" -> "Daylight Crisp"
                "Emerald Shield" -> "Emerald Shield"
                "Midnight Cyber" -> "Midnight Cyber"
                else -> "Midnight Cyber"
            }
        }
    }

    fun themeCodeFor(themeName: String): String {
        return when (normalizeThemeName(themeName)) {
            "Daylight Crisp" -> "DAYLIGHT_CRISP"
            "Emerald Shield" -> "EMERALD_SHIELD"
            else -> "MIDNIGHT_CYBER"
        }
    }

    fun paletteFor(themeName: String, systemIsDark: Boolean = true): AppPalette {
        return when (normalizeThemeName(themeName)) {
            "Daylight Crisp" -> DaylightCrispPalette
            "Emerald Shield" -> EmeraldShieldPalette
            else -> MidnightCyberPalette
        }
    }

    @Composable
    fun isDark(themeName: String): Boolean {
        return when (normalizeThemeName(themeName)) {
            "Daylight Crisp" -> false
            "Emerald Shield", "Midnight Cyber" -> true
            else -> true
        }
    }

    fun getBgColors(isDark: Boolean): List<Color> =
        if (isDark) MidnightCyberPalette.bgColors else DaylightCrispPalette.bgColors

    fun getCardBg(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.cardBg else DaylightCrispPalette.cardBg

    fun getCardBorder(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.cardBorder else DaylightCrispPalette.cardBorder

    fun getTextPrimary(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.textPrimary else DaylightCrispPalette.textPrimary

    fun getTextSecondary(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.textSecondary else DaylightCrispPalette.textSecondary

    fun getSurfaceBtn(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.surfaceBtn else DaylightCrispPalette.surfaceBtn

    fun getDivider(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.divider else DaylightCrispPalette.divider

    fun getInputBg(isDark: Boolean): Color =
        if (isDark) MidnightCyberPalette.inputBg else DaylightCrispPalette.inputBg
}

@Composable
fun MyApplicationTheme(
    appTheme: String = "Midnight Cyber",
    darkTheme: Boolean = AppTheme.isDark(appTheme),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = AppTheme.paletteFor(appTheme, systemDark)
    val effectiveDark = palette.isDark

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        effectiveDark -> DarkColorScheme.copy(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.bgColors.first(),
            surface = palette.cardBg,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
