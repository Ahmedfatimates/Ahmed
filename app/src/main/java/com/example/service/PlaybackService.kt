package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.AuxEffectInfo
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.core.content.ContextCompat
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.audio.AudioEffectsController
import com.example.audio.PlaybackStateStore
import com.example.model.RepeatModeOption
import com.example.model.ReverbPreset
import com.example.model.Track
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val progressRunnable = object : Runnable {
        override fun run() {
            if (::player.isInitialized) {
                val playing = player.isPlaying
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.coerceAtLeast(0L)
                PlaybackStateStore.update {
                    it.copy(
                        isPlaying = playing,
                        positionMs = pos,
                        durationMs = if (dur > 0L) dur else it.currentTrack?.durationMs ?: 0L
                    )
                }
                mainHandler.postDelayed(this, if (playing) 150L else 300L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            AudioEffectsController.attachToAudioSession(player.audioSessionId)
        }

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                    AudioEffectsController.attachToAudioSession(audioSessionId)
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                PlaybackStateStore.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    runCatching {
                        ContextCompat.startForegroundService(
                            this@PlaybackService,
                            Intent(this@PlaybackService, PlaybackService::class.java)
                        )
                    }
                }
                WidgetUpdateHelper.syncFromPlaybackState(this@PlaybackService)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncCurrentIndexFromPlayer()
                WidgetUpdateHelper.syncFromPlaybackState(this@PlaybackService)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                PlaybackStateStore.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                val mapped = when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                    Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                    else -> RepeatModeOption.OFF
                }
                PlaybackStateStore.update { it.copy(repeatMode = mapped) }
                WidgetUpdateHelper.syncFromPlaybackState(this@PlaybackService)
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                PlaybackStateStore.update {
                    it.copy(
                        playbackSpeed = playbackParameters.speed,
                        playbackPitch = playbackParameters.pitch
                    )
                }
            }
        })

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setMediaNotificationProvider(DefaultMediaNotificationProvider.Builder(this).build())

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        mainHandler.post(progressRunnable)

        serviceScope.launch {
            AudioEffectsController.state
                .distinctUntilChangedBy { it.reverbAuxEffectId to it.reverbPreset }
                .collect { fx ->
                    if (::player.isInitialized && fx.reverbAuxEffectId > 0) {
                        val sendLevel = if (fx.reverbPreset != ReverbPreset.OFF) 1.0f else 0f
                        runCatching {
                            player.setAuxEffectInfo(AuxEffectInfo(fx.reverbAuxEffectId, sendLevel))
                        }
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE_PLAY_PAUSE -> {
                if (::player.isInitialized && player.mediaItemCount > 0) {
                    if (player.isPlaying) player.pause() else player.play()
                }
            }
            ACTION_NEXT -> {
                if (::player.isInitialized && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                }
            }
            ACTION_PREVIOUS -> {
                if (::player.isInitialized) {
                    if (player.currentPosition > 3000L || !player.hasPreviousMediaItem()) {
                        player.seekTo(0L)
                    } else {
                        player.seekToPreviousMediaItem()
                    }
                }
            }
            ACTION_CYCLE_REPEAT -> {
                if (::player.isInitialized) {
                    val nextMode = when (player.repeatMode) {
                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                        else -> Player.REPEAT_MODE_OFF
                    }
                    player.repeatMode = nextMode
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun syncCurrentIndexFromPlayer() {
        if (!::player.isInitialized) return
        val idx = player.currentMediaItemIndex
        val currentQueue = PlaybackStateStore.state.value.queue
        val track = currentQueue.getOrNull(idx)
        val isCalib = player.currentMediaItem?.mediaId == CALIBRATION_MEDIA_ID
        PlaybackStateStore.update {
            it.copy(
                currentIndex = if (track != null) idx else -1,
                currentTrack = track ?: if (isCalib) calibrationPlaceholderTrack() else it.currentTrack,
                isCalibrationToneActive = isCalib,
                durationMs = player.duration.coerceAtLeast(track?.durationMs ?: 0L)
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        if (p == null || p.mediaItemCount == 0 || (!p.isPlaying && !p.playWhenReady)) {
            stopSelf()
        } else {
            // Keep foreground playback alive even when the user closes or swipes away the app
            runCatching {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, PlaybackService::class.java)
                )
            }
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(progressRunnable)
        serviceScope.cancel()
        AudioEffectsController.releaseEffects()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.pulsewave.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.pulsewave.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.example.pulsewave.ACTION_PREVIOUS"
        const val ACTION_CYCLE_REPEAT = "com.example.pulsewave.ACTION_CYCLE_REPEAT"
        const val CALIBRATION_MEDIA_ID = "pulsewave_calibration_tone"

        fun calibrationPlaceholderTrack() = Track(
            id = -999L,
            title = "120 BPM Calibration Synth",
            artist = "PulseWave Audio Engine",
            album = "EQ Reference",
            albumId = -1L,
            durationMs = 16_000L,
            uri = "",
            artUri = null,
            folderName = "Engine"
        )
    }
}
