package com.example

import com.example.audio.PlaybackStateStore
import com.example.audio.PlaybackUiState
import com.example.model.LiveWallpaperPreset
import com.example.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun formatDuration_formatsMinutesAndSeconds() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:09", formatDuration(9_000L))
        assertEquals("3:45", formatDuration(225_000L))
    }

    @Test
    fun liveWallpaperPreset_fromId_fallsBackToAuroraMesh() {
        assertEquals(LiveWallpaperPreset.COSMIC_NEBULA, LiveWallpaperPreset.fromId("cosmic_nebula"))
        assertEquals(LiveWallpaperPreset.SONIC_RIPPLE, LiveWallpaperPreset.fromId("sonic_ripple"))
        assertEquals(LiveWallpaperPreset.GALAXY_VORTEX, LiveWallpaperPreset.fromId("galaxy_vortex"))
        assertEquals(12, LiveWallpaperPreset.entries.count { !it.isCustom })
        assertEquals(LiveWallpaperPreset.AURORA_MESH, LiveWallpaperPreset.fromId("unknown_preset"))
    }

    @Test
    fun playbackStateStore_updatesSpeedAndPitch() {
        PlaybackStateStore.update { PlaybackUiState() }
        PlaybackStateStore.update { it.copy(playbackSpeed = 1.25f, playbackPitch = 0.85f) }
        val state = PlaybackStateStore.state.value
        assertEquals(1.25f, state.playbackSpeed, 0.001f)
        assertEquals(0.85f, state.playbackPitch, 0.001f)
        PlaybackStateStore.update { PlaybackUiState() }
    }

    @Test
    fun audioEffectsController_exposesTenBandsAndMapsToHardware() {
        assertEquals(10, com.example.audio.AudioEffectsController.state.value.bands.size)
        val tenBands = listOf(800, 600, 300, 0, 0, 0, 0, 200, 400, 600)
        val lowHw = com.example.audio.AudioEffectsController.interpolateToHardwareBand(60, tenBands, -1500, 1500)
        val midHw = com.example.audio.AudioEffectsController.interpolateToHardwareBand(1000, tenBands, -1500, 1500)
        assertEquals(true, lowHw > midHw)
    }

    @Test
    fun reverbPreset_fromId_mapsAllHallAndPlateModes() {
        assertEquals(com.example.model.ReverbPreset.OFF, com.example.model.ReverbPreset.fromId("off"))
        assertEquals(com.example.model.ReverbPreset.SMALL_HALL, com.example.model.ReverbPreset.fromId("small_hall"))
        assertEquals(com.example.model.ReverbPreset.MEDIUM_HALL, com.example.model.ReverbPreset.fromId("medium_hall"))
        assertEquals(com.example.model.ReverbPreset.LARGE_HALL, com.example.model.ReverbPreset.fromId("large_hall"))
        assertEquals(com.example.model.ReverbPreset.PLATE, com.example.model.ReverbPreset.fromId("plate"))
        assertEquals(com.example.model.ReverbPreset.OFF, com.example.model.ReverbPreset.fromId("unknown"))

        com.example.audio.AudioEffectsController.setReverbPreset(com.example.model.ReverbPreset.PLATE)
        assertEquals(com.example.model.ReverbPreset.PLATE, com.example.audio.AudioEffectsController.state.value.reverbPreset)
        com.example.audio.AudioEffectsController.setReverbPreset(com.example.model.ReverbPreset.OFF)
    }

    @Test
    fun libraryFilterTab_fromId_resolvesAndReturnsNullForUnknown() {
        assertEquals(6, com.example.model.LibraryFilterTab.entries.size)
        assertEquals(com.example.model.LibraryFilterTab.FOLDERS, com.example.model.LibraryFilterTab.fromId("folders"))
        assertEquals(com.example.model.LibraryFilterTab.PLAYLISTS, com.example.model.LibraryFilterTab.fromId("playlists"))
        assertEquals(null, com.example.model.LibraryFilterTab.fromId("unknown"))
    }

    @Test
    fun userPreferences_defaultsWidgetToTransparentAndIncludesThreeWidgetLayouts() {
        val prefs = com.example.data.preferences.UserPreferences()
        assertEquals(true, prefs.widgetTransparent)
        assertEquals(3, com.example.widget.WidgetLayoutType.entries.size)
    }
}

