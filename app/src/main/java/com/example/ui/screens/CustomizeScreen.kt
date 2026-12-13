package com.example.ui.screens

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.LibraryMusic
import com.example.audio.PlaybackUiState
import com.example.data.preferences.UserPreferences
import com.example.model.LibraryFilterTab
import com.example.model.LiveWallpaperPreset
import com.example.ui.components.FrostedCard
import com.example.ui.components.TrackAlbumArt
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.DarkModePreference
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.wallpaper.PulseWaveWallpaperService
import com.example.widget.PulseWaveArtWidgetProvider
import com.example.widget.PulseWaveCompactWidgetProvider
import com.example.widget.PulseWaveTransparentWidgetProvider

@Composable
fun CustomizeScreen(
    preferences: UserPreferences,
    playbackState: PlaybackUiState,
    onToggleTransparentUi: (Boolean) -> Unit,
    onToggleAutoOpenPlayer: (Boolean) -> Unit,
    onToggleLibraryTab: (LibraryFilterTab) -> Unit,
    onSelectLiveWallpaper: (LiveWallpaperPreset) -> Unit,
    onPickCustomWallpaperMedia: () -> Unit,
    onScrimChange: (Float) -> Unit,
    onCardOpacityChange: (Float) -> Unit,
    onMotionSpeedChange: (Float) -> Unit,
    onSelectDarkMode: (DarkModePreference) -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleAlbumArtAccent: (Boolean) -> Unit,
    onCustomHueChange: (Boolean, Float) -> Unit,
    onWidgetDarkModeChange: (Boolean) -> Unit,
    onWidgetTransparentChange: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text("Studio Customization", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Live wallpapers, full UI transparency, themes & widgets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Full Transparency UI & Player Behavior Card
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Opacity, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Transparent Interface Mode", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Complete UI Transparency", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Turn all screens and main music player completely transparent over your live wallpaper",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.transparentUiEnabled,
                                onCheckedChange = onToggleTransparentUi,
                                modifier = Modifier.testTag("transparent_ui_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Open Player on Play", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Automatically open the main music player interface when playback starts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.autoOpenPlayerOnPlay,
                                onCheckedChange = onToggleAutoOpenPlayer,
                                modifier = Modifier.testTag("auto_open_player_switch")
                            )
                        }
                    }
                }
            }

            // Library Sections Visibility Card
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Library Sections", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Turn Songs, Albums, Artists, Folders, Favorites, or Playlists on or off",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LibraryFilterTab.entries.forEach { tab ->
                            val enabled = tab in preferences.enabledLibraryTabs
                            val canToggleOff = !enabled || preferences.enabledLibraryTabs.size > 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tab.label, style = MaterialTheme.typography.bodyLarge)
                                Switch(
                                    checked = enabled,
                                    enabled = canToggleOff,
                                    onCheckedChange = { onToggleLibraryTab(tab) },
                                    modifier = Modifier.testTag("customize_library_tab_${tab.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Live Wallpaper Studio
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Live Wallpaper Backdrop", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "12 music-reactive wallpapers + custom photo/video",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = preferences.liveWallpaperPreset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiveWallpaperPreset.entries.filter { !it.isCustom }.forEach { preset ->
                                val selected = preferences.liveWallpaperPreset == preset
                                val previewBrush = when (preset) {
                                    LiveWallpaperPreset.AURORA_MESH -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))
                                    LiveWallpaperPreset.COSMIC_NEBULA -> Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF06B6D4)))
                                    LiveWallpaperPreset.LIQUID_PRISM -> Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF22D3EE)))
                                    LiveWallpaperPreset.NEON_HORIZON -> Brush.linearGradient(listOf(Color(0xFFFF006E), Color(0xFF7209B7)))
                                    LiveWallpaperPreset.CONSTELLATION -> Brush.linearGradient(listOf(Color(0xFF0F172A), MaterialTheme.colorScheme.primary))
                                    LiveWallpaperPreset.MINIMAL_OBSIDIAN -> Brush.linearGradient(listOf(Color(0xFF090D16), Color(0xFF1E293B)))
                                    LiveWallpaperPreset.SONIC_RIPPLE -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary))
                                    LiveWallpaperPreset.PLASMA_SILK -> Brush.linearGradient(listOf(Color(0xFFA855F7), Color(0xFF00E5FF)))
                                    LiveWallpaperPreset.SOLAR_FLARE -> Brush.linearGradient(listOf(Color(0xFFFFB703), Color(0xFFFB5607)))
                                    LiveWallpaperPreset.CYBER_MATRIX -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF06B6D4)))
                                    LiveWallpaperPreset.OCEAN_TIDE -> Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF2DD4BF)))
                                    LiveWallpaperPreset.GALAXY_VORTEX -> Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFFE040FB)))
                                    else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))
                                }
                                Surface(
                                    modifier = Modifier
                                        .width(148.dp)
                                        .clickable { onSelectLiveWallpaper(preset) }
                                        .testTag("wallpaper_preset_${preset.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(previewBrush)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickCustomWallpaperMedia,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pick_custom_wallpaper_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("My Photo / Video")
                            }
                            OutlinedButton(
                                onClick = {
                                    val launched = runCatching {
                                        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                                            putExtra(
                                                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                                                ComponentName(context, PulseWaveWallpaperService::class.java)
                                            )
                                        }
                                        context.startActivity(intent)
                                        true
                                    }.getOrElse {
                                        runCatching {
                                            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                                            true
                                        }.getOrDefault(false)
                                    }
                                    if (!launched) {
                                        onShowMessage("System Live Wallpaper picker is unavailable on this device.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("set_phone_live_wallpaper_button")
                            ) {
                                Text("Set Phone Wallpaper")
                            }
                        }

                        if (preferences.customWallpaperPath.isNotBlank()) {
                            val activeCustom = preferences.liveWallpaperPreset.isCustom
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (preferences.customWallpaperIsVideo) {
                                        "Custom video background saved"
                                    } else {
                                        "Custom photo background saved"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (!activeCustom) {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onSelectLiveWallpaper(
                                                if (preferences.customWallpaperIsVideo) LiveWallpaperPreset.CUSTOM_VIDEO
                                                else LiveWallpaperPreset.CUSTOM_IMAGE
                                            )
                                        },
                                        label = { Text("Re-apply Custom") }
                                    )
                                }
                            }
                        }

                        if (!preferences.transparentUiEnabled) {
                            LabeledSliderRow(
                                label = "Background Dimness",
                                valueText = "${(preferences.wallpaperScrimAlpha * 100).toInt()}%",
                                value = preferences.wallpaperScrimAlpha,
                                range = 0.0f..0.85f,
                                onValueChange = onScrimChange
                            )
                            LabeledSliderRow(
                                label = "Card Frosted Opacity",
                                valueText = "${(preferences.cardOpacity * 100).toInt()}%",
                                value = preferences.cardOpacity,
                                range = 0.25f..0.95f,
                                onValueChange = onCardOpacityChange
                            )
                        }
                        LabeledSliderRow(
                            label = "Motion Speed",
                            valueText = "${String.format("%.1f", preferences.wallpaperMotionSpeed)}x",
                            value = preferences.wallpaperMotionSpeed,
                            range = 0.3f..2.2f,
                            onValueChange = onMotionSpeedChange
                        )
                    }
                }
            }

            // Dark Mode & Theme Palette
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Appearance & Themes", style = MaterialTheme.typography.titleMedium)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DarkModePreference.entries.forEach { mode ->
                                val icon = when (mode) {
                                    DarkModePreference.DARK -> Icons.Rounded.DarkMode
                                    DarkModePreference.LIGHT -> Icons.Rounded.LightMode
                                    DarkModePreference.SYSTEM -> Icons.Rounded.SettingsBrightness
                                }
                                FilterChip(
                                    selected = preferences.darkMode == mode,
                                    onClick = { onSelectDarkMode(mode) },
                                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dark_mode_${mode.id}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppThemePreset.entries.forEach { preset ->
                                val selected = !preferences.useDynamicColor &&
                                    !preferences.useCustomHue &&
                                    preferences.themePreset == preset
                                Surface(
                                    modifier = Modifier
                                        .width(124.dp)
                                        .clickable { onSelectThemePreset(preset) }
                                        .testTag("theme_preset_${preset.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.primaryDark)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.secondaryDark)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.tertiaryDark)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(preset.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Match Android wallpaper system palette",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = preferences.useDynamicColor,
                                    onCheckedChange = onToggleDynamicColor
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Album Art Adaptive Accent", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Shift accent color dynamically per song cover",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.useAlbumArtAccent,
                                onCheckedChange = onToggleAlbumArtAccent
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Custom Accent Color", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Pick any custom hue across the spectrum",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.useCustomHue,
                                onCheckedChange = { enabled ->
                                    onCustomHueChange(enabled, preferences.customHueDegrees)
                                },
                                modifier = Modifier.testTag("custom_hue_switch")
                            )
                        }

                        if (preferences.useCustomHue) {
                            val hueBrush = Brush.horizontalGradient(
                                (0..360 step 60).map { Color.hsl(it.toFloat(), 0.9f, 0.55f) }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(hueBrush)
                            )
                            Slider(
                                value = preferences.customHueDegrees,
                                onValueChange = { hue -> onCustomHueChange(true, hue) },
                                valueRange = 0f..360f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Home Screen Widgets
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Home Screen Widgets", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Completely Transparent Widget", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "No box or card behind floating buttons",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.widgetTransparent,
                                onCheckedChange = onWidgetTransparentChange,
                                modifier = Modifier.testTag("widget_transparent_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("White Icons & Dark Glass Mode", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = preferences.widgetDarkMode,
                                onCheckedChange = onWidgetDarkModeChange
                            )
                        }

                        val wFg = if (preferences.widgetDarkMode) Color.White else Color(0xFF0F172A)
                        if (preferences.widgetTransparent) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            if (preferences.widgetDarkMode) {
                                                listOf(Color(0xFF0B111E), Color(0xFF1A2538))
                                            } else {
                                                listOf(Color(0xFFDDE7F3), Color(0xFFF3F6FC))
                                            }
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Spacer(modifier = Modifier.width(20.dp))
                                        Text(
                                            text = playbackState.currentTrack?.title ?: "PulseWave Offline",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = wFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Hexagon,
                                            contentDescription = null,
                                            tint = wFg.copy(alpha = 0.78f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = wFg, modifier = Modifier.size(20.dp))
                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = wFg, modifier = Modifier.size(22.dp))
                                        Icon(
                                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = wFg,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = wFg, modifier = Modifier.size(22.dp))
                                        Icon(Icons.Rounded.Repeat, contentDescription = null, tint = wFg.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        } else {
                            val wBg = if (preferences.widgetDarkMode) Color(0xFF101624) else Color(0xFFF3F6FC)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                                shape = RoundedCornerShape(20.dp),
                                color = wBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TrackAlbumArt(
                                        artUri = playbackState.currentTrack?.artUri,
                                        contentDescription = null,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playbackState.currentTrack?.title ?: "PulseWave Offline",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = wFg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = playbackState.currentTrack?.artist ?: "Ready to play",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = wFg.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = wFg)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = wFg)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                pinWidget(context, PulseWaveTransparentWidgetProvider::class.java, onShowMessage)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pin_transparent_widget_button")
                        ) {
                            Text("Add Transparent Floating Widget")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pinWidget(context, PulseWaveCompactWidgetProvider::class.java, onShowMessage)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_compact_widget_button")
                            ) {
                                Text("Add 4×1 Widget")
                            }
                            OutlinedButton(
                                onClick = {
                                    pinWidget(context, PulseWaveArtWidgetProvider::class.java, onShowMessage)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pin_art_widget_button")
                            ) {
                                Text("Add 4×2 Widget")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

private fun pinWidget(
    context: android.content.Context,
    providerClass: Class<*>,
    onShowMessage: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = AppWidgetManager.getInstance(context)
        if (manager.isRequestPinAppWidgetSupported) {
            val component = ComponentName(context, providerClass)
            manager.requestPinAppWidget(component, null, null)
            return
        }
    }
    onShowMessage("Long-press your home screen and select Widgets → PulseWave to add.")
}
