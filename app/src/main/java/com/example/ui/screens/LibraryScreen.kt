package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AlbumGroup
import com.example.model.ArtistGroup
import com.example.model.FolderGroup
import com.example.model.LibraryFilterTab
import com.example.model.LibrarySortOrder
import com.example.model.PlaylistUi
import com.example.model.Track
import com.example.ui.components.FrostedCard
import com.example.ui.components.TrackAlbumArt
import com.example.ui.components.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulseWaveStyle

private sealed interface DrillDownSelection {
    data class Album(val name: String) : DrillDownSelection
    data class Artist(val name: String) : DrillDownSelection
    data class Folder(val name: String) : DrillDownSelection
    data class Playlist(val playlistId: Long, val name: String) : DrillDownSelection
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    tracks: List<Track>,
    allTracks: List<Track>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    folders: List<FolderGroup>,
    playlists: List<PlaylistUi>,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    searchQuery: String,
    selectedTab: LibraryFilterTab,
    enabledTabs: Set<LibraryFilterTab>,
    sortOrder: LibrarySortOrder,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectTab: (LibraryFilterTab) -> Unit,
    onToggleTabEnabled: (LibraryFilterTab) -> Unit,
    onChangeSortOrder: (LibrarySortOrder) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onRescanLibrary: () -> Unit,
    onImportAudioFile: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onShuffleAll: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var drillDown by remember { mutableStateOf<DrillDownSelection?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCustomizeTabsDialog by remember { mutableStateOf(false) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = drillDown != null) {
        drillDown = null
    }

    val style = LocalPulseWaveStyle.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (drillDown != null) {
                        IconButton(
                            onClick = { drillDown = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Column {
                        Text(
                            text = when (val d = drillDown) {
                                is DrillDownSelection.Album -> d.name
                                is DrillDownSelection.Artist -> d.name
                                is DrillDownSelection.Folder -> d.name
                                is DrillDownSelection.Playlist -> d.name
                                null -> "PulseWave"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${allTracks.size} offline tracks • Ad-free",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showCustomizeTabsDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("customize_library_sections_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = stringResource(R.string.cd_customize_library)
                        )
                    }
                    IconButton(
                        onClick = onImportAudioFile,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("import_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = stringResource(R.string.cd_import_audio)
                        )
                    }
                    IconButton(
                        onClick = onRescanLibrary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("rescan_library_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_rescan_library)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showSortMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sort_library_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort library"
                            )
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            LibrarySortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = order.label,
                                            fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                            color = if (order == sortOrder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onChangeSortOrder(order)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isScanning) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (drillDown == null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search songs, artists, albums...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = if (style.transparentUiEnabled) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = style.cardOpacity),
                        unfocusedContainerColor = if (style.transparentUiEnabled) Color.Transparent else MaterialTheme.colorScheme.surface.copy(alpha = style.cardOpacity * 0.85f),
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                val visibleTabs = LibraryFilterTab.entries.filter { it in enabledTabs }
                    .ifEmpty { listOf(LibraryFilterTab.SONGS) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleTabs.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (!hasAudioPermission && drillDown == null) {
                FrostedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Scan Offline Music Library",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Grant audio permission to discover local MP3, FLAC, WAV, and AAC files on your device—or import individual files directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestAudioPermission,
                                modifier = Modifier.testTag("grant_audio_permission_button")
                            ) {
                                Text("Allow Audio Access")
                            }
                            OutlinedButton(onClick = onImportAudioFile) {
                                Text("Pick File")
                            }
                        }
                    }
                }
            }

            val currentDrill = drillDown
            if (currentDrill != null) {
                val subTracks = remember(currentDrill, allTracks, playlists) {
                    when (currentDrill) {
                        is DrillDownSelection.Album -> allTracks.filter { it.album == currentDrill.name }
                        is DrillDownSelection.Artist -> allTracks.filter { it.artist == currentDrill.name }
                        is DrillDownSelection.Folder -> allTracks.filter { it.folderName == currentDrill.name }
                        is DrillDownSelection.Playlist -> {
                            val pl = playlists.find { it.id == currentDrill.playlistId }
                            val uriSet = pl?.trackUris?.toSet().orEmpty()
                            allTracks.filter { uriSet.contains(it.uri) }
                        }
                    }
                }
                TrackListContent(
                    tracks = subTracks,
                    favoriteUris = favoriteUris,
                    currentTrackUri = currentTrackUri,
                    onPlayIndex = { idx -> onPlayTracks(subTracks, idx) },
                    onShuffleList = {
                        if (subTracks.isNotEmpty()) onPlayTracks(subTracks.shuffled(), 0)
                    },
                    onToggleFavorite = onToggleFavorite,
                    onAddToPlaylist = onAddToPlaylist,
                    onImportAudioFile = onImportAudioFile
                )
            } else {
                when (selectedTab) {
                    LibraryFilterTab.SONGS -> {
                        TrackListContent(
                            tracks = tracks,
                            favoriteUris = favoriteUris,
                            currentTrackUri = currentTrackUri,
                            onPlayIndex = { idx -> onPlayTracks(tracks, idx) },
                            onShuffleList = onShuffleAll,
                            onToggleFavorite = onToggleFavorite,
                            onAddToPlaylist = onAddToPlaylist,
                            onImportAudioFile = onImportAudioFile
                        )
                    }

                    LibraryFilterTab.FAVORITES -> {
                        val favList = tracks.filter { favoriteUris.contains(it.uri) }
                        TrackListContent(
                            tracks = favList,
                            favoriteUris = favoriteUris,
                            currentTrackUri = currentTrackUri,
                            emptyTitle = "No Favorites Yet",
                            emptySubtitle = "Tap the heart icon on any track to keep it here.",
                            onPlayIndex = { idx -> onPlayTracks(favList, idx) },
                            onShuffleList = {
                                if (favList.isNotEmpty()) onPlayTracks(favList.shuffled(), 0)
                            },
                            onToggleFavorite = onToggleFavorite,
                            onAddToPlaylist = onAddToPlaylist,
                            onImportAudioFile = onImportAudioFile
                        )
                    }

                    LibraryFilterTab.ALBUMS -> {
                        GroupListContent(
                            emptyText = "No offline albums found.",
                            itemsCount = albums.size
                        ) {
                            items(albums, key = { "${it.name}_${it.artist}" }) { album ->
                                FrostedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { drillDown = DrillDownSelection.Album(album.name) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TrackAlbumArt(
                                            artUri = album.artUri,
                                            contentDescription = album.name,
                                            modifier = Modifier.size(52.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(album.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${album.artist} • ${album.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilterTab.ARTISTS -> {
                        GroupListContent(
                            emptyText = "No artists found.",
                            itemsCount = artists.size
                        ) {
                            items(artists, key = { it.name }) { artist ->
                                FrostedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { drillDown = DrillDownSelection.Artist(artist.name) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${artist.albumCount} albums • ${artist.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilterTab.FOLDERS -> {
                        GroupListContent(
                            emptyText = "No audio folders found.",
                            itemsCount = folders.size
                        ) {
                            items(folders, key = { it.name }) { folder ->
                                FrostedCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { drillDown = DrillDownSelection.Folder(folder.name) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${folder.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LibraryFilterTab.PLAYLISTS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Button(
                                    onClick = { showNewPlaylistDialog = true },
                                    modifier = Modifier.testTag("create_playlist_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("New Playlist")
                                }
                            }
                            GroupListContent(
                                emptyText = "Create offline playlists to organize your favorite mixes.",
                                itemsCount = playlists.size
                            ) {
                                items(playlists, key = { it.id }) { pl ->
                                    FrostedCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { drillDown = DrillDownSelection.Playlist(pl.id, pl.name) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                                Text("${pl.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(
                                                onClick = { onDeletePlaylist(pl.id) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeTabsDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeTabsDialog = false },
            title = { Text("Customize Library Sections") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Show or hide sections in your library bar (at least one stays active).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LibraryFilterTab.entries.forEach { tab ->
                        val checked = tab in enabledTabs
                        val canUncheck = !checked || enabledTabs.size > 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canUncheck) { onToggleTabEnabled(tab) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tab.label, style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = checked,
                                enabled = canUncheck,
                                onCheckedChange = { onToggleTabEnabled(tab) },
                                modifier = Modifier.testTag("library_section_switch_${tab.id}")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeTabsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showNewPlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            title = { Text("Create Offline Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreatePlaylist(name)
                            showNewPlaylistDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TrackListContent(
    tracks: List<Track>,
    favoriteUris: Set<String>,
    currentTrackUri: String?,
    emptyTitle: String = "No Offline Audio Found",
    emptySubtitle: String = "Add MP3/FLAC/WAV files to your device or tap Import to pick a local audio file.",
    onPlayIndex: (Int) -> Unit,
    onShuffleList: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onImportAudioFile: () -> Unit
) {
    if (tracks.isEmpty()) {
        FrostedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(emptyTitle, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onImportAudioFile) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Audio File")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${tracks.size} Tracks",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onShuffleList,
                    modifier = Modifier.testTag("shuffle_all_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle All")
                }
            }
        }

        itemsIndexed(tracks, key = { idx, t -> "${t.uri}_$idx" }) { index, track ->
            val isCurrent = track.uri == currentTrackUri
            val isFav = favoriteUris.contains(track.uri)
            var menuOpen by remember { mutableStateOf(false) }

            FrostedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("track_item_$index"),
                onClick = { onPlayIndex(index) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackAlbumArt(
                        artUri = track.artUri,
                        contentDescription = track.title,
                        modifier = Modifier.size(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} • ${track.album}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCurrent) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Currently playing",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .padding(end = 4.dp)
                        )
                    }
                    Text(
                        text = formatDuration(track.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { onToggleFavorite(track) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Track options")
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add to Playlist") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onAddToPlaylist(track)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupListContent(
    emptyText: String,
    itemsCount: Int,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    if (itemsCount == 0) {
        FrostedCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}
