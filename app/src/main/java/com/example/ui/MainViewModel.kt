package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.palette.graphics.Palette
import com.example.PulseWaveApp
import com.example.audio.AudioEffectsController
import com.example.audio.PlaybackManager
import com.example.audio.PlaybackStateStore
import com.example.audio.PlaybackUiState
import com.example.data.local.EqualizerPresetEntity
import com.example.data.preferences.UserPreferences
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.AudioEffectsState
import com.example.model.FolderGroup
import com.example.model.LibraryFilterTab
import com.example.model.LibrarySortOrder
import com.example.model.LiveWallpaperPreset
import com.example.model.PlaylistUi
import com.example.model.ReverbPreset
import com.example.model.Track
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.DarkModePreference
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PulseWaveApp
    private val prefsRepo = app.preferencesRepository
    private val musicRepo = app.musicRepository
    val playbackManager = PlaybackManager(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val playbackState: StateFlow<PlaybackUiState> = PlaybackStateStore.state

    val effectsState: StateFlow<AudioEffectsState> = AudioEffectsController.state

    val favoriteUris: StateFlow<Set<String>> = musicRepo.favoriteUris
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val playlists: StateFlow<List<PlaylistUi>> = musicRepo.playlists
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customEqPresets: StateFlow<List<EqualizerPresetEntity>> = musicRepo.customEqPresets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _mediaStoreTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedLibraryTab = MutableStateFlow(LibraryFilterTab.SONGS)
    val selectedLibraryTab: StateFlow<LibraryFilterTab> = _selectedLibraryTab.asStateFlow()

    private val _albumArtAccent = MutableStateFlow<Color?>(null)
    val albumArtAccent: StateFlow<Color?> = _albumArtAccent.asStateFlow()

    val allTracks: StateFlow<List<Track>> = combine(
        _mediaStoreTracks,
        musicRepo.importedTracks,
        preferences
    ) { scanned, imported, prefs ->
        val importedMapped = imported.map {
            Track(
                id = it.uri.hashCode().toLong(),
                title = it.title,
                artist = it.artist,
                album = it.album,
                albumId = -1L,
                durationMs = it.durationMs,
                uri = it.uri,
                artUri = null,
                folderName = it.folderName,
                isImported = true,
                dateAdded = it.dateAdded / 1000L
            )
        }
        val combined = (scanned + importedMapped).distinctBy { it.uri }
        when (prefs.librarySortOrder) {
            LibrarySortOrder.TITLE_ASC -> combined.sortedBy { it.title.lowercase() }
            LibrarySortOrder.ARTIST_ASC -> combined.sortedBy { it.artist.lowercase() }
            LibrarySortOrder.DURATION_DESC -> combined.sortedByDescending { it.durationMs }
            LibrarySortOrder.RECENTLY_ADDED -> combined.sortedByDescending { it.dateAdded }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val filteredTracks: StateFlow<List<Track>> = combine(
        allTracks,
        _searchQuery
    ) { tracks, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<AlbumGroup>> = combine(allTracks, _searchQuery) { tracks, query ->
        val q = query.trim().lowercase()
        tracks.groupBy { it.album }
            .map { (albumName, list) ->
                val first = list.first()
                AlbumGroup(
                    id = first.albumId,
                    name = albumName,
                    artist = first.artist,
                    artUri = list.firstOrNull { it.artUri != null }?.artUri,
                    trackCount = list.size
                )
            }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<ArtistGroup>> = combine(allTracks, _searchQuery) { tracks, query ->
        val q = query.trim().lowercase()
        tracks.groupBy { it.artist }
            .map { (artistName, list) ->
                ArtistGroup(
                    name = artistName,
                    trackCount = list.size,
                    albumCount = list.map { it.album }.distinct().size
                )
            }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderGroup>> = combine(allTracks, _searchQuery) { tracks, query ->
        val q = query.trim().lowercase()
        tracks.groupBy { it.folderName }
            .map { (folder, list) -> FolderGroup(folder, list.size) }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        playbackManager.connect()
        viewModelScope.launch {
            val saved = prefsRepo.preferences.first()
            AudioEffectsController.restorePersistedSettings(
                eqEnabled = saved.eqEnabled,
                bandLevelsMb = saved.eqBandLevels,
                presetName = saved.eqPresetName,
                boostEnabled = saved.volumeBoostEnabled,
                boostMb = saved.volumeBoostMb,
                bassStrength = saved.bassBoostStrength,
                virtualizerStrength = saved.virtualizerStrength,
                reverbPreset = saved.reverbPreset
            )
            if (_selectedLibraryTab.value !in saved.enabledLibraryTabs) {
                _selectedLibraryTab.value = saved.enabledLibraryTabs.firstOrNull() ?: LibraryFilterTab.SONGS
            }
        }
        viewModelScope.launch {
            playbackState.collect { st ->
                extractAlbumAccent(st.currentTrack?.artUri)
            }
        }
    }

    override fun onCleared() {
        playbackManager.disconnect()
        super.onCleared()
    }

    fun onPermissionChanged(granted: Boolean) {
        _hasAudioPermission.value = granted
        if (granted) {
            rescanLibrary()
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            _isScanning.value = true
            val scanned = musicRepo.scanDeviceAudio()
            _mediaStoreTracks.value = scanned
            _isScanning.value = false
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val track = musicRepo.importAudioUri(uri)
            if (track != null && playbackState.value.currentTrack == null) {
                playbackManager.playTracks(listOf(track), 0)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectLibraryTab(tab: LibraryFilterTab) {
        _selectedLibraryTab.value = tab
    }

    fun toggleLibraryTabEnabled(tab: LibraryFilterTab) {
        val current = preferences.value.enabledLibraryTabs.toMutableSet()
        if (current.contains(tab)) {
            if (current.size <= 1) return
            current.remove(tab)
            if (_selectedLibraryTab.value == tab) {
                _selectedLibraryTab.value = LibraryFilterTab.entries.firstOrNull { it in current } ?: LibraryFilterTab.SONGS
            }
        } else {
            current.add(tab)
        }
        viewModelScope.launch { prefsRepo.setEnabledLibraryTabs(current) }
    }

    fun setSortOrder(order: LibrarySortOrder) {
        viewModelScope.launch { prefsRepo.setSortOrder(order) }
    }

    fun playTrackList(tracks: List<Track>, index: Int) {
        playbackManager.playTracks(tracks, index)
    }

    fun shuffleAll() {
        val list = allTracks.value
        if (list.isNotEmpty()) {
            val shuffled = list.shuffled()
            playbackManager.playTracks(shuffled, 0)
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            val isFav = favoriteUris.value.contains(track.uri)
            musicRepo.toggleFavorite(track.uri, isFav)
            WidgetUpdateHelper.syncFromPlaybackState(app)
        }
    }

    fun createPlaylist(name: String, initialTrackUri: String? = null) {
        viewModelScope.launch {
            val id = musicRepo.createPlaylist(name)
            if (initialTrackUri != null) {
                musicRepo.addTrackToPlaylist(id, initialTrackUri)
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { musicRepo.deletePlaylist(playlistId) }
    }

    fun addTrackToPlaylist(playlistId: Long, trackUri: String) {
        viewModelScope.launch { musicRepo.addTrackToPlaylist(playlistId, trackUri) }
    }

    // Equalizer & Volume Booster
    fun setEqEnabled(enabled: Boolean) {
        AudioEffectsController.setEqEnabled(enabled)
        persistCurrentEffects()
    }

    fun setEqBandLevel(bandIndex: Int, levelMb: Int) {
        AudioEffectsController.setBandLevel(bandIndex, levelMb)
        persistCurrentEffects()
    }

    fun applyBuiltInEqPreset(index: Int) {
        AudioEffectsController.applyBuiltInPreset(index)
        persistCurrentEffects()
    }

    fun applyCustomEqPreset(preset: EqualizerPresetEntity) {
        val levels = preset.bandLevelsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }
        AudioEffectsController.applyCustomLevels(preset.name, levels)
        persistCurrentEffects()
    }

    fun resetEqFlat() {
        val count = effectsState.value.bands.size.coerceAtLeast(10)
        AudioEffectsController.applyCustomLevels("Flat", List(count) { 0 })
        persistCurrentEffects()
    }

    fun saveCustomEqPreset(name: String) {
        val levels = effectsState.value.bands.map { it.levelMb }
        if (levels.isNotEmpty()) {
            viewModelScope.launch {
                musicRepo.saveCustomEqPreset(name, levels)
            }
        }
    }

    fun deleteCustomEqPreset(id: Long) {
        viewModelScope.launch { musicRepo.deleteCustomEqPreset(id) }
    }

    fun setVolumeBoost(enabled: Boolean, boostMb: Int) {
        AudioEffectsController.applyVolumeBoost(enabled, boostMb)
        viewModelScope.launch {
            prefsRepo.saveVolumeBoost(enabled, boostMb)
        }
    }

    fun setBassBoost(strength: Int) {
        AudioEffectsController.setBassBoost(strength)
        viewModelScope.launch {
            prefsRepo.saveBassAndVirtualizer(strength, effectsState.value.virtualizerStrength)
        }
    }

    fun setVirtualizer(strength: Int) {
        AudioEffectsController.setVirtualizer(strength)
        viewModelScope.launch {
            prefsRepo.saveBassAndVirtualizer(effectsState.value.bassBoostStrength, strength)
        }
    }

    fun setReverbPreset(preset: ReverbPreset) {
        AudioEffectsController.setReverbPreset(preset)
        viewModelScope.launch {
            prefsRepo.setReverbPreset(preset)
        }
    }

    private fun persistCurrentEffects() {
        val st = effectsState.value
        viewModelScope.launch {
            prefsRepo.saveEqualizerState(
                enabled = st.eqEnabled,
                bands = st.bands.map { it.levelMb },
                presetName = st.activePresetName
            )
        }
    }

    // Appearance, Live Wallpaper, Transparency & Themes
    fun setDarkMode(mode: DarkModePreference) {
        viewModelScope.launch { prefsRepo.setDarkMode(mode) }
    }

    fun setThemePreset(preset: AppThemePreset) {
        viewModelScope.launch {
            prefsRepo.setThemePreset(preset)
            WidgetUpdateHelper.syncFromPlaybackState(app)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUseDynamicColor(enabled) }
    }

    fun setUseAlbumArtAccent(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUseAlbumArtAccent(enabled) }
    }

    fun setCustomHue(enabled: Boolean, hue: Float) {
        viewModelScope.launch { prefsRepo.setCustomHue(enabled, hue) }
    }

    fun setLiveWallpaperPreset(preset: LiveWallpaperPreset) {
        viewModelScope.launch { prefsRepo.setLiveWallpaperPreset(preset) }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val result = musicRepo.copyCustomWallpaperToInternalStorage(uri)
            if (result != null) {
                prefsRepo.setCustomWallpaper(result.first, result.second)
            }
        }
    }

    fun setWallpaperScrim(alpha: Float) {
        viewModelScope.launch { prefsRepo.setWallpaperScrim(alpha) }
    }

    fun setCardOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepo.setCardOpacity(opacity) }
    }

    fun setWallpaperMotionSpeed(speed: Float) {
        viewModelScope.launch { prefsRepo.setWallpaperMotionSpeed(speed) }
    }

    fun setTransparentUiEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setTransparentUiEnabled(enabled) }
    }

    fun setAutoOpenPlayerOnPlay(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoOpenPlayerOnPlay(enabled) }
    }

    fun setWidgetDarkMode(dark: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWidgetDarkMode(dark)
            WidgetUpdateHelper.syncFromPlaybackState(app)
        }
    }

    fun setWidgetTransparent(transparent: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWidgetTransparent(transparent)
            WidgetUpdateHelper.syncFromPlaybackState(app)
        }
    }

    private fun extractAlbumAccent(artUri: String?) {
        if (artUri.isNullOrBlank()) {
            _albumArtAccent.value = null
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val colorInt = runCatching {
                val uri = Uri.parse(artUri)
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    val bmp: Bitmap? = BitmapFactory.decodeStream(stream, null, opts)
                    if (bmp != null) {
                        val palette = Palette.from(bmp).generate()
                        bmp.recycle()
                        palette.getVibrantColor(
                            palette.getLightVibrantColor(
                                palette.getDominantColor(0)
                            )
                        )
                    } else 0
                } ?: 0
            }.getOrDefault(0)

            withContext(Dispatchers.Main) {
                _albumArtAccent.value = if (colorInt != 0) Color(colorInt) else null
            }
        }
    }
}
