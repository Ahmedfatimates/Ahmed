package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.CountDownTimer
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.RepeatModeOption
import com.example.model.Track
import com.example.service.PlaybackService
import com.example.widget.WidgetUpdateHelper
import com.google.common.util.concurrent.ListenableFuture

class PlaybackManager(private val context: Context) {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var sleepTimer: CountDownTimer? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            runCatching {
                val ctrl = future.get()
                controller = ctrl
                syncStoreFromController(ctrl)
                pendingAction?.invoke(ctrl)
                pendingAction = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun syncStoreFromController(ctrl: MediaController) {
        if (ctrl.mediaItemCount == 0) return
        val currentItem = ctrl.currentMediaItem
        val meta = currentItem?.mediaMetadata
        val repeatMapped = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        val existingQueue = PlaybackStateStore.state.value.queue
        val idx = ctrl.currentMediaItemIndex
        val matchedTrack = existingQueue.getOrNull(idx) ?: currentItem?.let { item ->
            val mediaId = item.mediaId
            if (mediaId == PlaybackService.CALIBRATION_MEDIA_ID) {
                PlaybackService.calibrationPlaceholderTrack()
            } else {
                Track(
                    id = mediaId.hashCode().toLong(),
                    title = meta?.title?.toString().orEmpty().ifBlank { "Playing Track" },
                    artist = meta?.artist?.toString().orEmpty().ifBlank { "Unknown Artist" },
                    album = meta?.albumTitle?.toString().orEmpty().ifBlank { "Unknown Album" },
                    albumId = -1L,
                    durationMs = ctrl.duration.coerceAtLeast(0L),
                    uri = mediaId,
                    artUri = meta?.artworkUri?.toString(),
                    folderName = "Local"
                )
            }
        }
        PlaybackStateStore.update {
            it.copy(
                currentTrack = matchedTrack ?: it.currentTrack,
                currentIndex = if (matchedTrack != null && existingQueue.isNotEmpty()) idx else it.currentIndex,
                isPlaying = ctrl.isPlaying,
                positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                durationMs = ctrl.duration.coerceAtLeast(matchedTrack?.durationMs ?: 0L),
                shuffleEnabled = ctrl.shuffleModeEnabled,
                repeatMode = repeatMapped,
                playbackSpeed = ctrl.playbackParameters.speed,
                playbackPitch = ctrl.playbackParameters.pitch,
                isCalibrationToneActive = currentItem?.mediaId == PlaybackService.CALIBRATION_MEDIA_ID
            )
        }
    }

    private fun ensureServiceStarted() {
        runCatching {
            ContextCompat.startForegroundService(
                context,
                Intent(context, PlaybackService::class.java)
            )
        }
    }

    fun disconnect() {
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        controllerFuture = null
        controller = null
    }

    private fun withController(block: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            block(current)
        } else {
            pendingAction = block
            connect()
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map { it.toMediaItem() }
        PlaybackStateStore.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                currentTrack = tracks[safeIndex],
                isCalibrationToneActive = false
            )
        }
        ensureServiceStarted()
        withController { ctrl ->
            ctrl.setMediaItems(mediaItems, safeIndex, 0L)
            ctrl.prepare()
            ctrl.play()
        }
        WidgetUpdateHelper.syncFromPlaybackState(context)
    }

    fun playCalibrationTone() {
        val wavUri = CalibrationToneGenerator.ensureCalibrationWavUri(context)
        val calibTrack = PlaybackService.calibrationPlaceholderTrack().copy(uri = wavUri.toString())
        val item = MediaItem.Builder()
            .setMediaId(PlaybackService.CALIBRATION_MEDIA_ID)
            .setUri(wavUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(calibTrack.title)
                    .setArtist(calibTrack.artist)
                    .setAlbumTitle(calibTrack.album)
                    .build()
            )
            .build()
        PlaybackStateStore.update {
            it.copy(
                queue = emptyList(),
                currentIndex = -1,
                currentTrack = calibTrack,
                isCalibrationToneActive = true
            )
        }
        ensureServiceStarted()
        withController { ctrl ->
            ctrl.setMediaItem(item)
            ctrl.repeatMode = Player.REPEAT_MODE_ONE
            ctrl.prepare()
            ctrl.play()
        }
        WidgetUpdateHelper.syncFromPlaybackState(context)
    }

    fun togglePlayPause() {
        withController { ctrl ->
            if (ctrl.isPlaying) {
                ctrl.pause()
            } else {
                ensureServiceStarted()
                ctrl.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        withController { ctrl ->
            val clamped = positionMs.coerceAtLeast(0L)
            ctrl.seekTo(clamped)
            PlaybackStateStore.update { it.copy(positionMs = clamped) }
        }
    }

    fun seekForward10s() {
        withController { ctrl ->
            val dur = ctrl.duration.takeIf { it > 0L } ?: PlaybackStateStore.state.value.durationMs
            val target = (ctrl.currentPosition + 10_000L).let {
                if (dur > 0L) it.coerceAtMost(dur) else it
            }
            ctrl.seekTo(target)
            PlaybackStateStore.update { it.copy(positionMs = target) }
        }
    }

    fun seekBackward10s() {
        withController { ctrl ->
            val target = (ctrl.currentPosition - 10_000L).coerceAtLeast(0L)
            ctrl.seekTo(target)
            PlaybackStateStore.update { it.copy(positionMs = target) }
        }
    }

    fun skipNext() {
        withController { ctrl ->
            if (ctrl.hasNextMediaItem()) {
                ctrl.seekToNextMediaItem()
            } else if (ctrl.mediaItemCount > 0) {
                ctrl.seekTo(0, 0L)
            }
        }
    }

    fun skipPrevious() {
        withController { ctrl ->
            if (ctrl.currentPosition > 3000L) {
                ctrl.seekTo(0L)
            } else if (ctrl.hasPreviousMediaItem()) {
                ctrl.seekToPreviousMediaItem()
            } else {
                ctrl.seekTo(0L)
            }
        }
    }

    fun toggleShuffle() {
        withController { ctrl ->
            val next = !ctrl.shuffleModeEnabled
            ctrl.shuffleModeEnabled = next
            PlaybackStateStore.update { it.copy(shuffleEnabled = next) }
        }
    }

    fun cycleRepeatMode() {
        withController { ctrl ->
            val nextMode = when (ctrl.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            ctrl.repeatMode = nextMode
            val mapped = when (nextMode) {
                Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                else -> RepeatModeOption.OFF
            }
            PlaybackStateStore.update { it.copy(repeatMode = mapped) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
        val currentPitch = PlaybackStateStore.state.value.playbackPitch.coerceIn(0.5f, 2.0f)
        withController { ctrl ->
            ctrl.playbackParameters = PlaybackParameters(clampedSpeed, currentPitch)
            PlaybackStateStore.update { it.copy(playbackSpeed = clampedSpeed) }
        }
    }

    fun setPlaybackPitch(pitch: Float) {
        val clampedPitch = pitch.coerceIn(0.5f, 2.0f)
        val currentSpeed = PlaybackStateStore.state.value.playbackSpeed.coerceIn(0.5f, 2.0f)
        withController { ctrl ->
            ctrl.playbackParameters = PlaybackParameters(currentSpeed, clampedPitch)
            PlaybackStateStore.update { it.copy(playbackPitch = clampedPitch) }
        }
    }

    fun resetSpeedAndPitch() {
        withController { ctrl ->
            ctrl.playbackParameters = PlaybackParameters(1.0f, 1.0f)
            PlaybackStateStore.update { it.copy(playbackSpeed = 1.0f, playbackPitch = 1.0f) }
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimer?.cancel()
        sleepTimer = null
        if (minutes == null || minutes <= 0) {
            PlaybackStateStore.update { it.copy(sleepTimerRemainingMs = null) }
            return
        }
        val totalMs = minutes * 60_000L
        PlaybackStateStore.update { it.copy(sleepTimerRemainingMs = totalMs) }
        sleepTimer = object : CountDownTimer(totalMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                PlaybackStateStore.update { it.copy(sleepTimerRemainingMs = millisUntilFinished) }
            }

            override fun onFinish() {
                PlaybackStateStore.update { it.copy(sleepTimerRemainingMs = null) }
                withController { ctrl -> ctrl.pause() }
            }
        }.start()
    }

    fun skipToQueueIndex(index: Int) {
        withController { ctrl ->
            if (index in 0 until ctrl.mediaItemCount) {
                ctrl.seekTo(index, 0L)
                ctrl.play()
            }
        }
    }

    private fun Track.toMediaItem(): MediaItem {
        val metaBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        if (!artUri.isNullOrBlank()) {
            runCatching { metaBuilder.setArtworkUri(Uri.parse(artUri)) }
        }
        return MediaItem.Builder()
            .setMediaId(uri)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metaBuilder.build())
            .build()
    }
}
