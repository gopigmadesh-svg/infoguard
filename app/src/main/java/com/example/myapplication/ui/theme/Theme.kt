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
    val onAccent: Color
)

private val DarkCyanPalette = AppPalette(
    themeName = "Dark Cyan",
    isDark = true,
    bgColors = listOf(DarkNavyStart, DarkNavyEnd),
    cardBg = Color(0xFF0F172A),
    elevatedCardBg = Color(0xFF16223A),
    cardBorder = Color(0x24FFFFFF),
    textPrimary = Color.White,
    textSecondary = Color(0xFF94A3B8),
    surfaceBtn = Color(0x261E293B),
    divider = Color(0x1AFFFFFF),
    inputBg = Color(0xFF1E293B),
    navBarBg = Color(0xFF0F172A),
    navBarBorder = Color(0x3300E5FF),
    accent = CyanAccent,
    accentSecondary = TealBright,
    onAccent = DarkNavyStart
)

private val MidnightNavyPalette = AppPalette(
    themeName = "Midnight Navy",
    isDark = true,
    bgColors = listOf(Color(0xFF0A1024), Color(0xFF040814)),
    cardBg = Color(0xFF111B33),
    elevatedCardBg = Color(0xFF192748),
    cardBorder = Color(0x2B38BDF8),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    surfaceBtn = Color(0x331E293B),
    divider = Color(0x1F94A3B8),
    inputBg = Color(0xFF182442),
    navBarBg = Color(0xFF101930),
    navBarBorder = Color(0x3838BDF8),
    accent = Color(0xFF38BDF8),
    accentSecondary = TealBright,
    onAccent = Color(0xFF040814)
)

private val LightModePalette = AppPalette(
    themeName = "Light Mode",
    isDark = false,
    bgColors = listOf(Color(0xFFF4F8FB), Color(0xFFE5EFF6)),
    cardBg = Color(0xFFFFFFFF),
    elevatedCardBg = Color(0xFFF8FAFC),
    cardBorder = Color(0xFFCBD5E1),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    surfaceBtn = Color(0xFFE2E8F0),
    divider = Color(0xFFE2E8F0),
    inputBg = Color(0xFFFFFFFF),
    navBarBg = Color(0xFFFFFFFF),
    navBarBorder = Color(0x330E7490),
    accent = Color(0xFF0E7490),
    accentSecondary = Color(0xFF0F766E),
    onAccent = Color.White
)

val LocalAppPalette = staticCompositionLocalOf { DarkCyanPalette }

private val DarkColorScheme = darkColorScheme(
    primary = TealBright,
    secondary = CyanAccent,
    tertiary = PurpleInfo,
    background = DarkNavyStart,
    surface = Color(0xFF0F172A),
    onPrimary = DarkNavyStart,
    onSecondary = DarkNavyStart,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    secondary = Color(0xFF0E7490),
    tertiary = PurpleInfo,
    background = Color(0xFFF4F8FB),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A)
)

object AppTheme {
    fun normalizeThemeName(raw: String?): String {
        val cleaned = raw?.trim().orEmpty()
        return when (cleaned.lowercase()) {
            "light", "light mode" -> "Light Mode"
            "midnight", "midnight navy" -> "Midnight Navy"
            "dark", "dark cyan", "dark mode" -> "Dark Cyan"
            "system", "system default" -> "System Default"
            else -> if (cleaned in listOf("Dark Cyan", "Midnight Navy", "Light Mode", "System Default")) cleaned else "Dark Cyan"
        }
    }

    fun paletteFor(themeName: String, systemIsDark: Boolean): AppPalette {
        return when (normalizeThemeName(themeName)) {
            "Light Mode" -> LightModePalette
            "Midnight Navy" -> MidnightNavyPalette
            "System Default" -> if (systemIsDark) DarkCyanPalette else LightModePalette
            else -> DarkCyanPalette
        }
    }

    @Composable
    fun isDark(themeName: String): Boolean {
        val systemDark = isSystemInDarkTheme()
        return when (normalizeThemeName(themeName)) {
            "Light Mode" -> false
            "Dark Cyan", "Midnight Navy" -> true
            else -> systemDark
        }
    }

    fun getBgColors(isDark: Boolean): List<Color> =
        if (isDark) DarkCyanPalette.bgColors else LightModePalette.bgColors

    fun getCardBg(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.cardBg else LightModePalette.cardBg

    fun getCardBorder(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.cardBorder else LightModePalette.cardBorder

    fun getTextPrimary(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.textPrimary else LightModePalette.textPrimary

    fun getTextSecondary(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.textSecondary else LightModePalette.textSecondary

    fun getSurfaceBtn(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.surfaceBtn else LightModePalette.surfaceBtn

    fun getDivider(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.divider else LightModePalette.divider

    fun getInputBg(isDark: Boolean): Color =
        if (isDark) DarkCyanPalette.inputBg else LightModePalette.inputBg
}

@Composable
fun MyApplicationTheme(
    appTheme: String = "Dark Cyan",
    darkTheme: Boolean = AppTheme.isDark(appTheme),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = AppTheme.paletteFor(appTheme, systemDark)
    val effectiveDark = if (appTheme.isBlank()) darkTheme else palette.isDark

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        effectiveDark -> DarkColorScheme.copy(
            primary = palette.accentSecondary,
            secondary = palette.accent,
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
