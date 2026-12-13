package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.audio.PlaybackUiState
import com.example.model.AudioEffectsState
import com.example.model.EqBandInfo
import com.example.model.PlaylistUi
import com.example.model.RepeatModeOption
import com.example.model.ReverbPreset
import com.example.model.Track
import com.example.ui.screens.EqResponseCurveCanvas
import com.example.ui.screens.EqVerticalFader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulseWaveStyle
import kotlin.math.ln
import kotlin.math.roundToInt

@Composable
fun FrostedCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalPulseWaveStyle.current
    val surfaceColor = if (style.transparentUiEnabled) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = style.cardOpacity)
    }
    val borderColor = if (style.transparentUiEnabled) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
    }

    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = surfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (style.transparentUiEnabled) 0.dp else 2.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun TrackAlbumArt(
    artUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (artUri.isNullOrBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_default_album_art),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Image(
                        painter = painterResource(id = R.drawable.img_default_album_art),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val style = LocalPulseWaveStyle.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val barColor = if (style.transparentUiEnabled) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = (style.cardOpacity + 0.14f).coerceAtMost(0.95f))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(20.dp),
        color = barColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (style.transparentUiEnabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        ),
        tonalElevation = if (style.transparentUiEnabled) 0.dp else 6.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackAlbumArt(
                    artUri = track.artUri,
                    contentDescription = stringResource(R.string.cd_album_art),
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.cd_next_track),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = if (style.transparentUiEnabled) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    effectsState: AudioEffectsState,
    isFavorite: Boolean,
    transparentUiEnabled: Boolean,
    onToggleTransparentUi: () -> Unit,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekBackward10s: () -> Unit,
    onSeekForward10s: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetPlaybackPitch: (Float) -> Unit,
    onResetSpeedAndPitch: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onResetEqFlat: () -> Unit,
    onVolumeBoostChange: (Boolean, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onSelectReverbPreset: (ReverbPreset) -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onOpenAddToPlaylist: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack
    var showQueueSheet by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showPitchSpeedSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showVolumeBoostSheet by remember { mutableStateOf(false) }

    var isSeeking by remember { mutableStateOf(false) }
    var sliderDragPos by remember { mutableFloatStateOf(0f) }

    val style = LocalPulseWaveStyle.current
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val displayPosMs = if (isSeeking) sliderDragPos.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)

    val textShadow = if (transparentUiEnabled) {
        Shadow(
            color = if (style.isDark) Color.Black.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.75f),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    } else {
        Shadow(
            color = if (style.isDark) Color.Black.copy(alpha = 0.45f) else Color.Transparent,
            offset = Offset(0f, 1f),
            blurRadius = 4f
        )
    }

    val backdropModifier = if (transparentUiEnabled) {
        Modifier.background(Color.Transparent)
    } else {
        val bg = MaterialTheme.colorScheme.background
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    bg.copy(alpha = 0.56f),
                    bg.copy(alpha = 0.24f),
                    bg.copy(alpha = 0.68f)
                )
            )
        )
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backdropModifier)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with Transparency Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("now_playing_collapse_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_minimize),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (playbackState.isCalibrationToneActive) "CALIBRATION ENGINE" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelMedium.copy(shadow = textShadow),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (track != null) {
                        Text(
                            text = track.album,
                            style = MaterialTheme.typography.bodySmall.copy(shadow = textShadow),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleTransparentUi,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_transparency_button")
                    ) {
                        Icon(
                            imageVector = if (transparentUiEnabled) Icons.Rounded.LayersClear else Icons.Rounded.Opacity,
                            contentDescription = stringResource(R.string.cd_toggle_transparency),
                            tint = if (transparentUiEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (track != null && !playbackState.isCalibrationToneActive) {
                        IconButton(
                            onClick = { onOpenAddToPlaylist(track) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = "Add to playlist",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { showQueueSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("now_playing_queue_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = stringResource(R.string.cd_queue),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Running Translucent CD / Vinyl Disk over the live wallpaper
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                val diskSize = minOf(maxWidth * 0.68f, maxHeight * 0.88f).coerceAtLeast(96.dp)
                SpinningTransparentDisk(
                    artUri = track?.artUri,
                    isPlaying = playbackState.isPlaying,
                    playbackSpeed = playbackState.playbackSpeed,
                    transparentUiEnabled = transparentUiEnabled,
                    modifier = Modifier
                        .size(diskSize)
                        .testTag("now_playing_spinning_disk")
                )
            }

            // Bottom Controls Block
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: stringResource(R.string.no_track_playing),
                            style = MaterialTheme.typography.headlineSmall.copy(shadow = textShadow),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = track?.artist ?: stringResource(R.string.tap_to_browse),
                            style = MaterialTheme.typography.bodyLarge.copy(shadow = textShadow),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (track != null && !playbackState.isCalibrationToneActive) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("now_playing_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_favorite),
                                tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrubber
                Slider(
                    value = displayPosMs.toFloat(),
                    onValueChange = {
                        isSeeking = true
                        sliderDragPos = it
                    },
                    onValueChangeFinished = {
                        onSeekTo(sliderDragPos.toLong())
                        isSeeking = false
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("now_playing_seek_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(displayPosMs),
                        style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDuration(durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Main Transport Controls: Shuffle, Prev, -10s, Play/Pause, +10s, Next, Loop
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_shuffle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle),
                            tint = if (playbackState.shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    IconButton(
                        onClick = onSkipPrevious,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.cd_previous_track),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(29.dp)
                        )
                    }

                    IconButton(
                        onClick = onSeekBackward10s,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_back10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = stringResource(R.string.cd_replay_10),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    if (transparentUiEnabled) {
                        OutlinedIconButton(
                            onClick = onTogglePlayPause,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            colors = IconButtonDefaults.outlinedIconButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .size(62.dp)
                                .testTag("now_playing_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    } else {
                        FilledIconButton(
                            onClick = onTogglePlayPause,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .size(62.dp)
                                .testTag("now_playing_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSeekForward10s,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_fwd10_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = stringResource(R.string.cd_forward_10),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.cd_next_track),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(29.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("now_playing_repeat_button")
                    ) {
                        val repeatIcon = when (playbackState.repeatMode) {
                            RepeatModeOption.ONE -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        }
                        Icon(
                            imageVector = repeatIcon,
                            contentDescription = stringResource(R.string.cd_repeat),
                            tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Mini-icon toolbar: Equalizer, Volume Booster, Pitch & Speed, Sleep Timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val eqOrReverbActive = effectsState.eqEnabled || effectsState.reverbPreset != ReverbPreset.OFF
                    IconButton(
                        onClick = { showEqSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_eq_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = stringResource(R.string.cd_equalizer),
                            tint = if (eqOrReverbActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val boosterActive = (effectsState.volumeBoostEnabled && effectsState.volumeBoostMb > 0) ||
                        effectsState.bassBoostStrength > 0 || effectsState.virtualizerStrength > 0
                    IconButton(
                        onClick = { showVolumeBoostSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_volume_boost_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_volume_booster),
                            tint = when {
                                effectsState.volumeBoostEnabled && effectsState.volumeBoostMb > 1000 -> MaterialTheme.colorScheme.tertiary
                                boosterActive -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    // Mini icon-only button to open bottom pop-up sheet for Pitch & Speed bars
                    val pitchSpeedModified = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) > 0.01f ||
                        kotlin.math.abs(playbackState.playbackPitch - 1.0f) > 0.01f
                    IconButton(
                        onClick = { showPitchSpeedSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_pitch_speed_popup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.cd_pitch_speed),
                            tint = if (pitchSpeedModified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showTimerDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sleep_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = stringResource(R.string.cd_sleep_timer),
                            tint = if (playbackState.sleepTimerRemainingMs != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    }

    // Bottom Pop-Up Sheet with Pitch & Speed Bars
    if (showPitchSpeedSheet) {
        val semitones = (12.0 * ln(playbackState.playbackPitch.toDouble().coerceAtLeast(0.25)) / ln(2.0))
        ModalBottomSheet(
            onDismissRequest = { showPitchSpeedSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Pitch & Speed", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Real-time audio tempo and key tuning",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onResetSpeedAndPitch,
                        modifier = Modifier.testTag("reset_pitch_speed_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }
                }

                // Speed Bar
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${String.format("%.2f", playbackState.playbackSpeed)}x",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = playbackState.playbackSpeed,
                        onValueChange = onSetPlaybackSpeed,
                        valueRange = 0.50f..2.00f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("popup_speed_slider")
                    )
                }

                // Pitch Bar
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Audio Pitch", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${String.format("%.2f", playbackState.playbackPitch)}x (${String.format("%+.1f", semitones)} st)",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = playbackState.playbackPitch,
                        onValueChange = onSetPlaybackPitch,
                        valueRange = 0.50f..2.00f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("popup_pitch_slider")
                    )
                }
            }
        }
    }

    // Bottom Pop-Up Sheet for 10-Band Equalizer & Sound Reverb
    if (showEqSheet) {
        val displayBands = if (effectsState.bands.size == 10) {
            effectsState.bands
        } else {
            listOf(
                EqBandInfo(0, 31, 0, -1500, 1500),
                EqBandInfo(1, 62, 0, -1500, 1500),
                EqBandInfo(2, 125, 0, -1500, 1500),
                EqBandInfo(3, 250, 0, -1500, 1500),
                EqBandInfo(4, 500, 0, -1500, 1500),
                EqBandInfo(5, 1000, 0, -1500, 1500),
                EqBandInfo(6, 2000, 0, -1500, 1500),
                EqBandInfo(7, 4000, 0, -1500, 1500),
                EqBandInfo(8, 8000, 0, -1500, 1500),
                EqBandInfo(9, 16000, 0, -1500, 1500)
            )
        }
        ModalBottomSheet(
            onDismissRequest = { showEqSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & Reverb", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${displayBands.size}-Band Curve • Reverb: ${effectsState.reverbPreset.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onResetEqFlat,
                            modifier = Modifier.testTag("popup_eq_reset_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Flat")
                        }
                        Switch(
                            checked = effectsState.eqEnabled,
                            onCheckedChange = onToggleEq,
                            modifier = Modifier.testTag("popup_eq_switch")
                        )
                    }
                }

                EqResponseCurveCanvas(
                    bands = displayBands,
                    enabled = effectsState.eqEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    if (maxWidth >= 500.dp) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            displayBands.forEach { band ->
                                EqVerticalFader(
                                    band = band,
                                    enabled = effectsState.eqEnabled,
                                    onValueChange = { level -> onBandLevelChange(band.index, level) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            displayBands.forEach { band ->
                                EqVerticalFader(
                                    band = band,
                                    enabled = effectsState.eqEnabled,
                                    onValueChange = { level -> onBandLevelChange(band.index, level) },
                                    modifier = Modifier
                                        .width(48.dp)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }

                Text("Sound Reverb", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReverbPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = effectsState.reverbPreset == preset,
                            onClick = { onSelectReverbPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.testTag("popup_reverb_${preset.id}")
                        )
                    }
                }
            }
        }
    }

    // Bottom Pop-Up Sheet for Real-Time Volume Booster, Sub-Bass & Spatial Depth
    if (showVolumeBoostSheet) {
        val boostDb = effectsState.volumeBoostMb / 100f
        ModalBottomSheet(
            onDismissRequest = { showVolumeBoostSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Volume Booster", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (effectsState.volumeBoostEnabled) {
                                "+${String.format("%.1f", boostDb)} dB Loudness Gain"
                            } else {
                                "Bypassed (0.0 dB)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Switch(
                        checked = effectsState.volumeBoostEnabled,
                        onCheckedChange = { enabled ->
                            val targetMb = if (enabled && effectsState.volumeBoostMb == 0) 600 else effectsState.volumeBoostMb
                            onVolumeBoostChange(enabled, targetMb)
                        },
                        modifier = Modifier.testTag("popup_volume_boost_switch")
                    )
                }

                Slider(
                    value = effectsState.volumeBoostMb.toFloat(),
                    onValueChange = { mb ->
                        val rounded = mb.roundToInt()
                        onVolumeBoostChange(rounded > 0, rounded)
                    },
                    valueRange = 0f..effectsState.maxVolumeBoostMb.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = if (effectsState.volumeBoostMb > 1000) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("popup_volume_boost_slider")
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "Off", 300 to "+3dB", 600 to "+6dB", 1000 to "+10dB", 1500 to "+15dB").forEach { (mb, label) ->
                        FilterChip(
                            selected = (mb == 0 && !effectsState.volumeBoostEnabled) ||
                                (effectsState.volumeBoostEnabled && effectsState.volumeBoostMb == mb),
                            onClick = { onVolumeBoostChange(mb > 0, mb) },
                            label = { Text(label) }
                        )
                    }
                }

                if (effectsState.volumeBoostEnabled && effectsState.volumeBoostMb > 1000) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "High gain active (> +10 dB). Protect hearing & speakers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sub-Bass Boost", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${effectsState.bassBoostStrength / 10}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = effectsState.bassBoostStrength.toFloat(),
                        onValueChange = { onBassBoostChange(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = effectsState.bassBoostSupported || effectsState.sessionId == 0,
                        modifier = Modifier.testTag("popup_bass_boost_slider")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("3D Stage Virtualizer", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${effectsState.virtualizerStrength / 10}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = effectsState.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.roundToInt()) },
                        valueRange = 0f..1000f,
                        enabled = effectsState.virtualizerSupported || effectsState.sessionId == 0,
                        modifier = Modifier.testTag("popup_virtualizer_slider")
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("Up Next (${playbackState.queue.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                if (playbackState.queue.isEmpty()) {
                    Text(
                        text = "Play tracks from your library to build the queue.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(340.dp)) {
                        itemsIndexed(playbackState.queue) { index, item ->
                            val active = index == playbackState.currentIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primaryContainer
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        onSkipToQueueIndex(index)
                                        showQueueSheet = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatDuration(item.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimerDialog) {
        val options = listOf(null to "Off", 10 to "10 min", 20 to "20 min", 30 to "30 min", 45 to "45 min", 60 to "60 min")
        AlertDialog(
            onDismissRequest = { showTimerDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        TextButton(
                            onClick = {
                                onSetSleepTimer(mins)
                                showTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTimerDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    playlists: List<PlaylistUi>,
    onDismiss: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                playlists.forEach { pl ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAddToPlaylist(pl.id)
                                onDismiss()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall)
                            Text("${pl.trackCount} tracks", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (newName.isNotBlank()) {
                        onCreateAndAdd(newName)
                        onDismiss()
                    }
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Create & Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SpinningTransparentDisk(
    artUri: String?,
    isPlaying: Boolean,
    playbackSpeed: Float,
    transparentUiEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    var diskAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, playbackSpeed) {
        if (!isPlaying) return@LaunchedEffect
        var lastTimeNanos = 0L
        val degreesPerSec = 42f * playbackSpeed.coerceIn(0.5f, 2.0f)
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastTimeNanos != 0L) {
                    val deltaSec = (frameTimeNanos - lastTimeNanos) / 1_000_000_000f
                    diskAngle = (diskAngle + degreesPerSec * deltaSec) % 360f
                }
                lastTimeNanos = frameTimeNanos
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val artAlpha = if (transparentUiEnabled) 0.28f else 0.44f
    val glassAlpha = if (transparentUiEnabled) 0.14f else 0.24f

    Box(
        modifier = modifier.graphicsLayer {
            rotationZ = diskAngle
            compositingStrategy = CompositingStrategy.Offscreen
        },
        contentAlignment = Alignment.Center
    ) {
        // Translucent spinning artwork layer so live wallpaper shines right through the disk
        TrackAlbumArt(
            artUri = artUri,
            contentDescription = stringResource(R.string.cd_album_art),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .alpha(artAlpha)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Translucent glass & iridescent CD sheen
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        primary.copy(alpha = glassAlpha + 0.12f),
                        Color.Transparent,
                        secondary.copy(alpha = glassAlpha + 0.10f),
                        Color.Transparent,
                        primary.copy(alpha = glassAlpha + 0.12f)
                    ),
                    center = center
                ),
                radius = radius,
                center = center
            )

            // Concentric translucent vinyl / optical disk grooves
            val grooveRadii = listOf(0.88f, 0.76f, 0.64f, 0.52f, 0.38f)
            grooveRadii.forEachIndexed { idx, frac ->
                drawCircle(
                    color = onSurface.copy(alpha = if (idx % 2 == 0) 0.18f else 0.10f),
                    radius = radius * frac,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Outer glowing translucent rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.65f),
                        secondary.copy(alpha = 0.45f),
                        primary.copy(alpha = 0.65f)
                    )
                ),
                radius = radius - 1.5.dp.toPx(),
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Inner frosted spindle collar
            drawCircle(
                color = onSurface.copy(alpha = 0.28f),
                radius = radius * 0.22f,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = primary.copy(alpha = 0.22f),
                radius = radius * 0.17f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // True transparent center spindle cutout
            drawCircle(
                color = Color.Transparent,
                radius = radius * 0.115f,
                center = center,
                blendMode = BlendMode.Clear
            )
        }
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format("%d:%02d", minutes, seconds)
}
