package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemePreset(
    val id: String,
    val displayName: String,
    val primaryDark: Color,
    val secondaryDark: Color,
    val tertiaryDark: Color,
    val primaryLight: Color,
    val secondaryLight: Color,
    val tertiaryLight: Color
) {
    MIDNIGHT_PULSE(
        id = "midnight_pulse",
        displayName = "Midnight Pulse",
        primaryDark = Color(0xFF00E5FF),
        secondaryDark = Color(0xFFA855F7),
        tertiaryDark = Color(0xFFFF3D8B),
        primaryLight = Color(0xFF007B8F),
        secondaryLight = Color(0xFF7B2CBF),
        tertiaryLight = Color(0xFFD81B60)
    ),
    CRIMSON_VINYL(
        id = "crimson_vinyl",
        displayName = "Crimson Vinyl",
        primaryDark = Color(0xFFFF4D6D),
        secondaryDark = Color(0xFFFFB703),
        tertiaryDark = Color(0xFFC77DFF),
        primaryLight = Color(0xFFC9184A),
        secondaryLight = Color(0xFFD97706),
        tertiaryLight = Color(0xFF7B2CBF)
    ),
    EMERALD_SYNTH(
        id = "emerald_synth",
        displayName = "Emerald Synth",
        primaryDark = Color(0xFF10B981),
        secondaryDark = Color(0xFF06B6D4),
        tertiaryDark = Color(0xFFA3E635),
        primaryLight = Color(0xFF047857),
        secondaryLight = Color(0xFF0E7490),
        tertiaryLight = Color(0xFF4D7C0F)
    ),
    SOLAR_AMBER(
        id = "solar_amber",
        displayName = "Solar Amber",
        primaryDark = Color(0xFFFFB703),
        secondaryDark = Color(0xFFFB5607),
        tertiaryDark = Color(0xFFFF006E),
        primaryLight = Color(0xFFB45309),
        secondaryLight = Color(0xFFC2410C),
        tertiaryLight = Color(0xFFBE185D)
    ),
    ULTRAVIOLET(
        id = "ultraviolet",
        displayName = "Ultraviolet",
        primaryDark = Color(0xFF9D4EDD),
        secondaryDark = Color(0xFFE040FB),
        tertiaryDark = Color(0xFF00E5FF),
        primaryLight = Color(0xFF6D28D9),
        secondaryLight = Color(0xFFA21CAF),
        tertiaryLight = Color(0xFF0284C7)
    ),
    MONOCHROME_PRO(
        id = "monochrome_pro",
        displayName = "Studio Mono",
        primaryDark = Color(0xFFE2E8F0),
        secondaryDark = Color(0xFF94A3B8),
        tertiaryDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFF1E293B),
        secondaryLight = Color(0xFF475569),
        tertiaryLight = Color(0xFF0284C7)
    );

    companion object {
        fun fromId(id: String): AppThemePreset =
            entries.find { it.id == id } ?: MIDNIGHT_PULSE
    }
}

val DarkBackgroundBase = Color(0xFF070A12)
val DarkSurfaceBase = Color(0xFF0E1320)
val DarkSurfaceVariantBase = Color(0xFF171E30)
val DarkOutlineBase = Color(0xFF2B3550)

val LightBackgroundBase = Color(0xFFF4F6FB)
val LightSurfaceBase = Color(0xFFFFFFFF)
val LightSurfaceVariantBase = Color(0xFFE8ECF5)
val LightOutlineBase = Color(0xFFC9D2E3)
