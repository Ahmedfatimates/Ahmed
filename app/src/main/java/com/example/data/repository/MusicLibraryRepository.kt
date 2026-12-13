package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.local.EqualizerPresetEntity
import com.example.data.local.FavoriteTrackEntity
import com.example.data.local.ImportedTrackEntity
import com.example.data.local.MusicDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.model.PlaylistUi
import com.example.model.Track
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

class MusicLibraryRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    val favoriteUris: Flow<Set<String>> = dao.observeFavoriteUris().combine(
        kotlinx.coroutines.flow.flowOf(Unit)
    ) { list, _ -> list.toSet() }

    val playlists: Flow<List<PlaylistUi>> = combine(
        dao.observePlaylists(),
        dao.observePlaylistTracks()
    ) { playlistEntities, crossRefs ->
        val grouped = crossRefs.groupBy { it.playlistId }
        playlistEntities.map { p ->
            val uris = grouped[p.id].orEmpty().map { it.trackUri }
            PlaylistUi(
                id = p.id,
                name = p.name,
                trackCount = uris.size,
                trackUris = uris
            )
        }
    }

    val importedTracks: Flow<List<ImportedTrackEntity>> = dao.observeImportedTracks()
    val customEqPresets: Flow<List<EqualizerPresetEntity>> = dao.observeCustomEqPresets()

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 3000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        runCatching {
            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)

                val albumArtBase = Uri.parse("content://media/external/audio/albumart")

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                    val artist = cursor.getString(artistCol)?.takeIf {
                        it.isNotBlank() && it != "<unknown>"
                    } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdCol)
                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val rawPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val folder = rawPath?.let { File(it).parentFile?.name } ?: "Music"
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBase, albumId).toString()
                    } else null

                    tracks.add(
                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            uri = contentUri.toString(),
                            artUri = artUri,
                            folderName = folder,
                            isImported = false,
                            dateAdded = dateAdded
                        )
                    )
                }
            }
        }
        tracks
    }

    suspend fun importAudioUri(uri: Uri): Track? = withContext(Dispatchers.IO) {
        runCatching {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var fileName = "Imported Track"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && nameIdx >= 0) {
                    fileName = c.getString(nameIdx)?.substringBeforeLast('.') ?: fileName
                }
            }

            val retriever = MediaMetadataRetriever()
            var title = fileName
            var artist = "Unknown Artist"
            var album = "Imported Audio"
            var durationMs = 0L

            try {
                retriever.setDataSource(context, uri)
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: fileName
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() } ?: "Imported Audio"
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } finally {
                runCatching { retriever.release() }
            }

            val entity = ImportedTrackEntity(
                uri = uri.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                folderName = "Imported"
            )
            dao.insertImportedTrack(entity)

            Track(
                id = uri.toString().hashCode().toLong(),
                title = title,
                artist = artist,
                album = album,
                albumId = -1L,
                durationMs = durationMs,
                uri = uri.toString(),
                artUri = null,
                folderName = "Imported",
                isImported = true,
                dateAdded = entity.dateAdded / 1000L
            )
        }.getOrNull()
    }

    suspend fun copyCustomWallpaperToInternalStorage(uri: Uri): Pair<String, Boolean>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val isVideo = mime.startsWith("video/")
                val ext = if (isVideo) "mp4" else "jpg"
                // Clean previous custom wallpaper files
                context.filesDir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("custom_live_wallpaper")) {
                        file.delete()
                    }
                }
                val destFile = File(context.filesDir, "custom_live_wallpaper_${System.currentTimeMillis()}.$ext")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath to isVideo
            }.getOrNull()
        }

    suspend fun toggleFavorite(uri: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(uri)
        } else {
            dao.addFavorite(FavoriteTrackEntity(uri = uri))
        }
    }

    suspend fun createPlaylist(name: String): Long {
        val clean = name.trim().ifEmpty { "My Playlist" }
        return dao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deleteAllTracksFromPlaylist(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackUri: String) {
        dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId = playlistId, trackUri = trackUri))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String) {
        dao.removeTrackFromPlaylist(playlistId, trackUri)
    }

    suspend fun saveCustomEqPreset(name: String, bandLevelsMb: List<Int>) {
        val clean = name.trim().ifEmpty { "Custom EQ" }
        dao.insertCustomEqPreset(
            EqualizerPresetEntity(
                name = clean,
                bandLevelsCsv = bandLevelsMb.joinToString(",")
            )
        )
    }

    suspend fun deleteCustomEqPreset(id: Long) {
        dao.deleteCustomEqPreset(id)
    }
}
