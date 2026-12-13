package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LibraryFilterTab
import com.example.model.LibrarySortOrder
import com.example.model.LiveWallpaperPreset
import com.example.model.ReverbPreset
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.DarkModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pulsewave_prefs")

data class UserPreferences(
    val darkMode: DarkModePreference = DarkModePreference.DARK,
    val themePreset: AppThemePreset = AppThemePreset.MIDNIGHT_PULSE,
    val useDynamicColor: Boolean = false,
    val useAlbumArtAccent: Boolean = false,
    val useCustomHue: Boolean = false,
    val customHueDegrees: Float = 190f,
    val liveWallpaperPreset: LiveWallpaperPreset = LiveWallpaperPreset.AURORA_MESH,
    val customWallpaperPath: String = "",
    val customWallpaperIsVideo: Boolean = false,
    val wallpaperScrimAlpha: Float = 0.45f,
    val cardOpacity: Float = 0.72f,
    val wallpaperMotionSpeed: Float = 1.0f,
    val transparentUiEnabled: Boolean = false,
    val autoOpenPlayerOnPlay: Boolean = true,
    val eqEnabled: Boolean = true,
    val eqBandLevels: List<Int> = emptyList(),
    val eqPresetName: String = "Flat",
    val volumeBoostEnabled: Boolean = false,
    val volumeBoostMb: Int = 0,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val reverbPreset: ReverbPreset = ReverbPreset.OFF,
    val librarySortOrder: LibrarySortOrder = LibrarySortOrder.TITLE_ASC,
    val enabledLibraryTabs: Set<LibraryFilterTab> = LibraryFilterTab.entries.toSet(),
    val widgetDarkMode: Boolean = true,
    val widgetTransparent: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val USE_ALBUM_ART_ACCENT = booleanPreferencesKey("use_album_art_accent")
        val USE_CUSTOM_HUE = booleanPreferencesKey("use_custom_hue")
        val CUSTOM_HUE = floatPreferencesKey("custom_hue")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_WALLPAPER_IS_VIDEO = booleanPreferencesKey("custom_wallpaper_is_video")
        val WALLPAPER_SCRIM = floatPreferencesKey("wallpaper_scrim")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val WALLPAPER_SPEED = floatPreferencesKey("wallpaper_speed")
        val TRANSPARENT_UI_ENABLED = booleanPreferencesKey("transparent_ui_enabled")
        val AUTO_OPEN_PLAYER_ON_PLAY = booleanPreferencesKey("auto_open_player_on_play")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val VOLUME_BOOST_ENABLED = booleanPreferencesKey("volume_boost_enabled")
        val VOLUME_BOOST_MB = intPreferencesKey("volume_boost_mb")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
        val REVERB_PRESET = stringPreferencesKey("reverb_preset")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val ENABLED_LIBRARY_TABS = stringPreferencesKey("enabled_library_tabs")
        val WIDGET_DARK_MODE = booleanPreferencesKey("widget_dark_mode")
        val WIDGET_TRANSPARENT = booleanPreferencesKey("widget_transparent")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val bandsCsv = prefs[Keys.EQ_BANDS_CSV].orEmpty()
        val parsedBands = if (bandsCsv.isBlank()) {
            emptyList()
        } else {
            bandsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        }
        val tabsCsv = prefs[Keys.ENABLED_LIBRARY_TABS]
        val parsedTabs = if (tabsCsv.isNullOrBlank()) {
            LibraryFilterTab.entries.toSet()
        } else {
            tabsCsv.split(",")
                .mapNotNull { LibraryFilterTab.fromId(it.trim()) }
                .toSet()
                .ifEmpty { LibraryFilterTab.entries.toSet() }
        }
        UserPreferences(
            darkMode = DarkModePreference.fromId(prefs[Keys.DARK_MODE] ?: "dark"),
            themePreset = AppThemePreset.fromId(prefs[Keys.THEME_PRESET] ?: "midnight_pulse"),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            useAlbumArtAccent = prefs[Keys.USE_ALBUM_ART_ACCENT] ?: false,
            useCustomHue = prefs[Keys.USE_CUSTOM_HUE] ?: false,
            customHueDegrees = prefs[Keys.CUSTOM_HUE] ?: 190f,
            liveWallpaperPreset = LiveWallpaperPreset.fromId(prefs[Keys.WALLPAPER_PRESET] ?: "aurora_mesh"),
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            customWallpaperIsVideo = prefs[Keys.CUSTOM_WALLPAPER_IS_VIDEO] ?: false,
            wallpaperScrimAlpha = prefs[Keys.WALLPAPER_SCRIM] ?: 0.45f,
            cardOpacity = prefs[Keys.CARD_OPACITY] ?: 0.72f,
            wallpaperMotionSpeed = prefs[Keys.WALLPAPER_SPEED] ?: 1.0f,
            transparentUiEnabled = prefs[Keys.TRANSPARENT_UI_ENABLED] ?: false,
            autoOpenPlayerOnPlay = prefs[Keys.AUTO_OPEN_PLAYER_ON_PLAY] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: true,
            eqBandLevels = parsedBands,
            eqPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "Flat",
            volumeBoostEnabled = prefs[Keys.VOLUME_BOOST_ENABLED] ?: false,
            volumeBoostMb = prefs[Keys.VOLUME_BOOST_MB] ?: 0,
            bassBoostStrength = prefs[Keys.BASS_BOOST_STRENGTH] ?: 0,
            virtualizerStrength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0,
            reverbPreset = ReverbPreset.fromId(prefs[Keys.REVERB_PRESET] ?: "off"),
            librarySortOrder = LibrarySortOrder.fromId(prefs[Keys.SORT_ORDER] ?: "title_asc"),
            enabledLibraryTabs = parsedTabs,
            widgetDarkMode = prefs[Keys.WIDGET_DARK_MODE] ?: true,
            widgetTransparent = prefs[Keys.WIDGET_TRANSPARENT] ?: true
        )
    }

    suspend fun setDarkMode(mode: DarkModePreference) = update { it[Keys.DARK_MODE] = mode.id }
    suspend fun setThemePreset(preset: AppThemePreset) = update {
        it[Keys.THEME_PRESET] = preset.id
        it[Keys.USE_DYNAMIC_COLOR] = false
        it[Keys.USE_CUSTOM_HUE] = false
    }

    suspend fun setUseDynamicColor(enabled: Boolean) = update {
        it[Keys.USE_DYNAMIC_COLOR] = enabled
        if (enabled) it[Keys.USE_CUSTOM_HUE] = false
    }

    suspend fun setUseAlbumArtAccent(enabled: Boolean) = update {
        it[Keys.USE_ALBUM_ART_ACCENT] = enabled
    }

    suspend fun setCustomHue(enabled: Boolean, hue: Float) = update {
        it[Keys.USE_CUSTOM_HUE] = enabled
        it[Keys.CUSTOM_HUE] = hue
        if (enabled) it[Keys.USE_DYNAMIC_COLOR] = false
    }

    suspend fun setLiveWallpaperPreset(preset: LiveWallpaperPreset) = update {
        it[Keys.WALLPAPER_PRESET] = preset.id
    }

    suspend fun setCustomWallpaper(path: String, isVideo: Boolean) = update {
        it[Keys.CUSTOM_WALLPAPER_PATH] = path
        it[Keys.CUSTOM_WALLPAPER_IS_VIDEO] = isVideo
        it[Keys.WALLPAPER_PRESET] = if (isVideo) {
            LiveWallpaperPreset.CUSTOM_VIDEO.id
        } else {
            LiveWallpaperPreset.CUSTOM_IMAGE.id
        }
    }

    suspend fun setWallpaperScrim(alpha: Float) = update { it[Keys.WALLPAPER_SCRIM] = alpha }
    suspend fun setCardOpacity(opacity: Float) = update { it[Keys.CARD_OPACITY] = opacity }
    suspend fun setWallpaperMotionSpeed(speed: Float) = update { it[Keys.WALLPAPER_SPEED] = speed }
    suspend fun setTransparentUiEnabled(enabled: Boolean) = update { it[Keys.TRANSPARENT_UI_ENABLED] = enabled }
    suspend fun setAutoOpenPlayerOnPlay(enabled: Boolean) = update { it[Keys.AUTO_OPEN_PLAYER_ON_PLAY] = enabled }

    suspend fun saveEqualizerState(enabled: Boolean, bands: List<Int>, presetName: String) = update {
        it[Keys.EQ_ENABLED] = enabled
        it[Keys.EQ_BANDS_CSV] = bands.joinToString(",")
        it[Keys.EQ_PRESET_NAME] = presetName
    }

    suspend fun saveVolumeBoost(enabled: Boolean, boostMb: Int) = update {
        it[Keys.VOLUME_BOOST_ENABLED] = enabled
        it[Keys.VOLUME_BOOST_MB] = boostMb
    }

    suspend fun saveBassAndVirtualizer(bassStrength: Int, virtualizerStrength: Int) = update {
        it[Keys.BASS_BOOST_STRENGTH] = bassStrength
        it[Keys.VIRTUALIZER_STRENGTH] = virtualizerStrength
    }

    suspend fun setReverbPreset(preset: ReverbPreset) = update {
        it[Keys.REVERB_PRESET] = preset.id
    }

    suspend fun setSortOrder(order: LibrarySortOrder) = update { it[Keys.SORT_ORDER] = order.id }

    suspend fun setEnabledLibraryTabs(tabs: Set<LibraryFilterTab>) = update {
        val safeTabs = tabs.ifEmpty { setOf(LibraryFilterTab.SONGS) }
        it[Keys.ENABLED_LIBRARY_TABS] = safeTabs.joinToString(",") { tab -> tab.id }
    }

    suspend fun setWidgetDarkMode(dark: Boolean) = update { it[Keys.WIDGET_DARK_MODE] = dark }
    suspend fun setWidgetTransparent(transparent: Boolean) = update { it[Keys.WIDGET_TRANSPARENT] = transparent }

    private suspend fun update(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit { block(it) }
    }
}
