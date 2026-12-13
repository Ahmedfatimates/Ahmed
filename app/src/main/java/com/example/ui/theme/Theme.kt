package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class DarkModePreference(val id: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromId(id: String): DarkModePreference =
            entries.find { it.id == id } ?: DARK
    }
}

data class PulseWaveStyleConfig(
    val cardOpacity: Float = 0.72f,
    val scrimAlpha: Float = 0.45f,
    val transparentUiEnabled: Boolean = false,
    val isDark: Boolean = true,
    val accentPrimary: Color = Color(0xFF00E5FF),
    val accentSecondary: Color = Color(0xFFA855F7)
)

val LocalPulseWaveStyle = staticCompositionLocalOf { PulseWaveStyleConfig() }

val PulseWaveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PulseWaveTheme(
    darkModePreference: DarkModePreference = DarkModePreference.DARK,
    themePreset: AppThemePreset = AppThemePreset.MIDNIGHT_PULSE,
    useDynamicColor: Boolean = false,
    useAlbumArtAccent: Boolean = false,
    albumArtColor: Color? = null,
    useCustomHue: Boolean = false,
    customHueDegrees: Float = 190f,
    cardOpacity: Float = 0.72f,
    scrimAlpha: Float = 0.45f,
    transparentUiEnabled: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePreference) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.DARK -> true
        DarkModePreference.LIGHT -> false
    }

    val context = LocalContext.current
    val baseScheme: ColorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> buildPresetColorScheme(themePreset, isDark)
    }

    val customAccentColor: Color? = when {
        useAlbumArtAccent && albumArtColor != null -> albumArtColor
        useCustomHue -> Color.hsl(
            hue = customHueDegrees.coerceIn(0f, 360f),
            saturation = if (isDark) 0.88f else 0.78f,
            lightness = if (isDark) 0.58f else 0.40f
        )
        else -> null
    }

    val finalScheme = if (customAccentColor != null) {
        val secondaryCustom = Color.hsl(
            hue = ((customHueDegrees + 48f) % 360f),
            saturation = if (isDark) 0.82f else 0.72f,
            lightness = if (isDark) 0.62f else 0.42f
        )
        val onPrimary = if (customAccentColor.luminance() > 0.45f) Color(0xFF06080F) else Color.White
        baseScheme.copy(
            primary = customAccentColor,
            onPrimary = onPrimary,
            primaryContainer = customAccentColor.copy(alpha = if (isDark) 0.24f else 0.16f),
            onPrimaryContainer = if (isDark) customAccentColor else Color(0xFF0A0D14),
            secondary = if (useAlbumArtAccent && albumArtColor != null) baseScheme.secondary else secondaryCustom
        )
    } else {
        baseScheme
    }

    val effectiveCardOpacity = if (transparentUiEnabled) 0f else cardOpacity.coerceIn(0.25f, 0.96f)
    val effectiveScrimAlpha = if (transparentUiEnabled) 0f else scrimAlpha.coerceIn(0.05f, 0.88f)

    val styleConfig = PulseWaveStyleConfig(
        cardOpacity = effectiveCardOpacity,
        scrimAlpha = effectiveScrimAlpha,
        transparentUiEnabled = transparentUiEnabled,
        isDark = isDark,
        accentPrimary = finalScheme.primary,
        accentSecondary = finalScheme.secondary
    )

    CompositionLocalProvider(LocalPulseWaveStyle provides styleConfig) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = PulseWaveTypography,
            shapes = PulseWaveShapes,
            content = content
        )
    }
}

private fun buildPresetColorScheme(preset: AppThemePreset, isDark: Boolean): ColorScheme {
    return if (isDark) {
        val onPrimary = if (preset.primaryDark.luminance() > 0.5f) Color(0xFF070A12) else Color.White
        darkColorScheme(
            primary = preset.primaryDark,
            onPrimary = onPrimary,
            primaryContainer = preset.primaryDark.copy(alpha = 0.22f),
            onPrimaryContainer = preset.primaryDark,
            secondary = preset.secondaryDark,
            onSecondary = Color.White,
            secondaryContainer = preset.secondaryDark.copy(alpha = 0.22f),
            onSecondaryContainer = preset.secondaryDark,
            tertiary = preset.tertiaryDark,
            onTertiary = Color.White,
            background = DarkBackgroundBase,
            onBackground = Color(0xFFE6EDF7),
            surface = DarkSurfaceBase,
            onSurface = Color(0xFFE6EDF7),
            surfaceVariant = DarkSurfaceVariantBase,
            onSurfaceVariant = Color(0xFFA2B3CC),
            surfaceContainerLowest = Color(0xFF060810),
            surfaceContainerLow = Color(0xFF0C101B),
            surfaceContainer = Color(0xFF121827),
            surfaceContainerHigh = Color(0xFF182033),
            surfaceContainerHighest = Color(0xFF202A42),
            outline = DarkOutlineBase,
            outlineVariant = DarkOutlineBase.copy(alpha = 0.55f),
            error = Color(0xFFFF5C77),
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = preset.primaryLight,
            onPrimary = Color.White,
            primaryContainer = preset.primaryLight.copy(alpha = 0.14f),
            onPrimaryContainer = preset.primaryLight,
            secondary = preset.secondaryLight,
            onSecondary = Color.White,
            secondaryContainer = preset.secondaryLight.copy(alpha = 0.14f),
            onSecondaryContainer = preset.secondaryLight,
            tertiary = preset.tertiaryLight,
            onTertiary = Color.White,
            background = LightBackgroundBase,
            onBackground = Color(0xFF0F172A),
            surface = LightSurfaceBase,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = LightSurfaceVariantBase,
            onSurfaceVariant = Color(0xFF475569),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8FAFC),
            surfaceContainer = Color(0xFFF1F5F9),
            surfaceContainerHigh = Color(0xFFEAEFF7),
            surfaceContainerHighest = Color(0xFFE2E8F0),
            outline = LightOutlineBase,
            outlineVariant = LightOutlineBase.copy(alpha = 0.6f),
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }
}

