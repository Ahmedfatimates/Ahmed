package com.example.model

enum class LiveWallpaperPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val isCustom: Boolean = false
) {
    AURORA_MESH("aurora_mesh", "Aurora Flow", "Fluid drifting ambient gradient"),
    COSMIC_NEBULA("cosmic_nebula", "Cosmic Nebula", "Bioluminescent cosmic waves"),
    LIQUID_PRISM("liquid_prism", "Liquid Prism", "Refracted glass light beams"),
    NEON_HORIZON("neon_horizon", "Neon Horizon", "Synthwave perspective grid"),
    CONSTELLATION("constellation", "Constellation", "Drifting ambient star network"),
    MINIMAL_OBSIDIAN("minimal_obsidian", "Deep Obsidian", "Subtle tonal breathing"),
    SONIC_RIPPLE("sonic_ripple", "Sonic Ripples", "Echoing rings pulsing to music"),
    PLASMA_SILK("plasma_silk", "Plasma Silk", "Flowing iridescent silk ribbons"),
    SOLAR_FLARE("solar_flare", "Solar Corona", "Orbital embers & golden flares"),
    CYBER_MATRIX("cyber_matrix", "Cyber Rain", "Luminous falling neon streams"),
    OCEAN_TIDE("ocean_tide", "Bioluminescent Tide", "Glowing wave crests & sea foam"),
    GALAXY_VORTEX("galaxy_vortex", "Spiral Galaxy", "Swirling cosmic arms & stardust"),
    CUSTOM_IMAGE("custom_image", "My Photo", "Custom photo live backdrop", true),
    CUSTOM_VIDEO("custom_video", "My Video", "Looping custom video backdrop", true);

    companion object {
        fun fromId(id: String): LiveWallpaperPreset =
            entries.find { it.id == id } ?: AURORA_MESH
    }
}

enum class RepeatModeOption(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class LibrarySortOrder(val id: String, val label: String) {
    TITLE_ASC("title_asc", "Title (A–Z)"),
    ARTIST_ASC("artist_asc", "Artist (A–Z)"),
    DURATION_DESC("duration_desc", "Longest First"),
    RECENTLY_ADDED("recently_added", "Recently Added");

    companion object {
        fun fromId(id: String): LibrarySortOrder =
            entries.find { it.id == id } ?: TITLE_ASC
    }
}

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: String,
    val artUri: String?,
    val folderName: String,
    val isImported: Boolean = false,
    val dateAdded: Long = 0L
)

data class AlbumGroup(
    val id: Long,
    val name: String,
    val artist: String,
    val artUri: String?,
    val trackCount: Int
)

data class ArtistGroup(
    val name: String,
    val trackCount: Int,
    val albumCount: Int
)

data class FolderGroup(
    val name: String,
    val trackCount: Int
)

data class EqBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int
)

enum class LibraryFilterTab(val id: String, val label: String) {
    SONGS("songs", "Songs"),
    ALBUMS("albums", "Albums"),
    ARTISTS("artists", "Artists"),
    FOLDERS("folders", "Folders"),
    FAVORITES("favorites", "Favorites"),
    PLAYLISTS("playlists", "Playlists");

    companion object {
        fun fromId(id: String): LibraryFilterTab? = entries.find { it.id == id }
    }
}

enum class ReverbPreset(val id: String, val label: String, val androidPreset: Short) {
    OFF("off", "Off", 0),
    SMALL_HALL("small_hall", "Small Hall", 1),
    MEDIUM_HALL("medium_hall", "Medium Hall", 4),
    LARGE_HALL("large_hall", "Large Hall", 5),
    PLATE("plate", "Plate", 6);

    companion object {
        fun fromId(id: String): ReverbPreset = entries.find { it.id == id } ?: OFF
    }
}

data class AudioEffectsState(
    val sessionId: Int = 0,
    val eqSupported: Boolean = false,
    val eqEnabled: Boolean = true,
    val bands: List<EqBandInfo> = emptyList(),
    val builtInPresets: List<String> = emptyList(),
    val activePresetName: String = "Flat",
    val volumeBoostEnabled: Boolean = false,
    val volumeBoostMb: Int = 0,
    val maxVolumeBoostMb: Int = 1500,
    val bassBoostSupported: Boolean = false,
    val bassBoostStrength: Int = 0,
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0,
    val reverbSupported: Boolean = false,
    val reverbPreset: ReverbPreset = ReverbPreset.OFF,
    val reverbAuxEffectId: Int = 0
)

data class PlaylistUi(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val trackUris: List<String>
)
