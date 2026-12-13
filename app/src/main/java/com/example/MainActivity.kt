package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import com.example.ui.theme.DarkModePreference
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.Track
import com.example.ui.MainViewModel
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.LiveWallpaperBackdrop
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.theme.LocalPulseWaveStyle
import com.example.ui.theme.PulseWaveTheme
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.launch

private enum class PulseWaveRoute(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LIBRARY("library", R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    EQUALIZER("equalizer", R.string.nav_equalizer, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
    CUSTOMIZE("customize", R.string.nav_customize, Icons.Rounded.Palette, Icons.Outlined.Palette)
}

class MainActivity : ComponentActivity() {
    private var pendingRouteRequest by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingRouteRequest = intent?.getStringExtra(WidgetUpdateHelper.EXTRA_OPEN_ROUTE)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            PulseWaveRootApp(
                widthSizeClass = windowSizeClass.widthSizeClass,
                requestedRoute = pendingRouteRequest,
                onConsumeRequestedRoute = { pendingRouteRequest = null }
            )
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val route = intent.getStringExtra(WidgetUpdateHelper.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingRouteRequest = route
        }
    }
}

@Composable
private fun PulseWaveRootApp(
    widthSizeClass: WindowWidthSizeClass,
    requestedRoute: String? = null,
    onConsumeRequestedRoute: () -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val effectsState by viewModel.effectsState.collectAsStateWithLifecycle()
    val allTracks by viewModel.allTracks.collectAsStateWithLifecycle()
    val filteredTracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteUris by viewModel.favoriteUris.collectAsStateWithLifecycle()
    val customEqPresets by viewModel.customEqPresets.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLibraryTab by viewModel.selectedLibraryTab.collectAsStateWithLifecycle()
    val albumArtAccent by viewModel.albumArtAccent.collectAsStateWithLifecycle()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onPermissionChanged(granted)
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Audio access denied. You can still pick individual files with Import.")
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioFile(uri)
            scope.launch { snackbarHostState.showSnackbar("Audio file imported offline") }
        }
    }

    val customWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomWallpaper(uri)
            scope.launch { snackbarHostState.showSnackbar("Custom live wallpaper applied across all screens") }
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionChanged(granted)
        if (!granted) {
            audioPermissionLauncher.launch(audioPermission)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    var showNowPlaying by rememberSaveable { mutableStateOf(false) }
    var trackForPlaylistDialog by remember { mutableStateOf<Track?>(null) }

    BackHandler(enabled = showNowPlaying) {
        showNowPlaying = false
    }

    PulseWaveTheme(
        darkModePreference = preferences.darkMode,
        themePreset = preferences.themePreset,
        useDynamicColor = preferences.useDynamicColor,
        useAlbumArtAccent = preferences.useAlbumArtAccent,
        albumArtColor = albumArtAccent,
        useCustomHue = preferences.useCustomHue,
        customHueDegrees = preferences.customHueDegrees,
        cardOpacity = preferences.cardOpacity,
        scrimAlpha = preferences.wallpaperScrimAlpha,
        transparentUiEnabled = preferences.transparentUiEnabled
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: PulseWaveRoute.LIBRARY.route
        val style = LocalPulseWaveStyle.current
        val useRail = widthSizeClass != WindowWidthSizeClass.Compact
        val activity = context as? ComponentActivity
        val isDarkEffective = style.isDark

        LaunchedEffect(requestedRoute) {
            if (requestedRoute == WidgetUpdateHelper.ROUTE_CUSTOMIZE) {
                showNowPlaying = false
                navController.navigate(PulseWaveRoute.CUSTOMIZE.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
                onConsumeRequestedRoute()
            }
        }

        SideEffect {
            activity?.enableEdgeToEdge(
                statusBarStyle = if (isDarkEffective) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                },
                navigationBarStyle = if (isDarkEffective) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LiveWallpaperBackdrop(
                preset = preferences.liveWallpaperPreset,
                customWallpaperPath = preferences.customWallpaperPath,
                motionSpeed = preferences.wallpaperMotionSpeed,
                scrimAlpha = preferences.wallpaperScrimAlpha,
                isPlaying = playbackState.isPlaying,
                playbackSpeed = playbackState.playbackSpeed
            )

            AnimatedVisibility(
                visible = !showNowPlaying,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            val navContainerColor = if (style.transparentUiEnabled) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surface.copy(
                                    alpha = (style.cardOpacity + 0.16f).coerceAtMost(0.96f)
                                )
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (playbackState.currentTrack != null) {
                                    MiniPlayerBar(
                                        playbackState = playbackState,
                                        onExpand = { showNowPlaying = true },
                                        onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                                        onSkipNext = { viewModel.playbackManager.skipNext() }
                                    )
                                }
                                NavigationBar(
                                    containerColor = navContainerColor,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ) {
                                    PulseWaveRoute.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        val label = stringResource(dest.labelRes)
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(dest.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            val railColor = if (style.transparentUiEnabled) {
                                Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surface.copy(
                                    alpha = (style.cardOpacity + 0.14f).coerceAtMost(0.95f)
                                )
                            }
                            NavigationRail(
                                containerColor = railColor,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                PulseWaveRoute.entries.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val label = stringResource(dest.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("rail_${dest.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            NavHost(
                                navController = navController,
                                startDestination = PulseWaveRoute.LIBRARY.route,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(PulseWaveRoute.LIBRARY.route) {
                                    LibraryScreen(
                                        tracks = filteredTracks,
                                        allTracks = allTracks,
                                        albums = albums,
                                        artists = artists,
                                        folders = folders,
                                        playlists = playlists,
                                        favoriteUris = favoriteUris,
                                        currentTrackUri = playbackState.currentTrack?.uri,
                                        searchQuery = searchQuery,
                                        selectedTab = selectedLibraryTab,
                                        enabledTabs = preferences.enabledLibraryTabs,
                                        sortOrder = preferences.librarySortOrder,
                                        hasAudioPermission = hasAudioPermission,
                                        isScanning = isScanning,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onSelectTab = viewModel::selectLibraryTab,
                                        onToggleTabEnabled = viewModel::toggleLibraryTabEnabled,
                                        onChangeSortOrder = viewModel::setSortOrder,
                                        onRequestAudioPermission = { audioPermissionLauncher.launch(audioPermission) },
                                        onRescanLibrary = viewModel::rescanLibrary,
                                        onImportAudioFile = { importAudioLauncher.launch(arrayOf("audio/*")) },
                                        onPlayTracks = { list, idx ->
                                            viewModel.playTrackList(list, idx)
                                            if (preferences.autoOpenPlayerOnPlay) {
                                                showNowPlaying = true
                                            }
                                        },
                                        onShuffleAll = {
                                            viewModel.shuffleAll()
                                            if (preferences.autoOpenPlayerOnPlay && allTracks.isNotEmpty()) {
                                                showNowPlaying = true
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onAddToPlaylist = { track -> trackForPlaylistDialog = track },
                                        onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                                        onDeletePlaylist = viewModel::deletePlaylist
                                    )
                                }

                                composable(PulseWaveRoute.EQUALIZER.route) {
                                    EqualizerScreen(
                                        effectsState = effectsState,
                                        customPresets = customEqPresets,
                                        isPlaying = playbackState.isPlaying,
                                        onToggleEq = viewModel::setEqEnabled,
                                        onBandLevelChange = viewModel::setEqBandLevel,
                                        onSelectBuiltInPreset = viewModel::applyBuiltInEqPreset,
                                        onSelectCustomPreset = viewModel::applyCustomEqPreset,
                                        onSaveCustomPreset = { name ->
                                            viewModel.saveCustomEqPreset(name)
                                            scope.launch { snackbarHostState.showSnackbar("Saved EQ preset \"$name\"") }
                                        },
                                        onDeleteCustomPreset = viewModel::deleteCustomEqPreset,
                                        onResetFlat = viewModel::resetEqFlat,
                                        onVolumeBoostChange = viewModel::setVolumeBoost,
                                        onBassBoostChange = viewModel::setBassBoost,
                                        onVirtualizerChange = viewModel::setVirtualizer,
                                        onSelectReverbPreset = viewModel::setReverbPreset,
                                        onStartCalibrationTone = {
                                            viewModel.playbackManager.playCalibrationTone()
                                            if (preferences.autoOpenPlayerOnPlay) {
                                                showNowPlaying = true
                                            }
                                        }
                                    )
                                }

                                composable(PulseWaveRoute.CUSTOMIZE.route) {
                                    CustomizeScreen(
                                        preferences = preferences,
                                        playbackState = playbackState,
                                        onToggleTransparentUi = viewModel::setTransparentUiEnabled,
                                        onToggleAutoOpenPlayer = viewModel::setAutoOpenPlayerOnPlay,
                                        onToggleLibraryTab = viewModel::toggleLibraryTabEnabled,
                                        onSelectLiveWallpaper = viewModel::setLiveWallpaperPreset,
                                        onPickCustomWallpaperMedia = {
                                            customWallpaperLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        },
                                        onScrimChange = viewModel::setWallpaperScrim,
                                        onCardOpacityChange = viewModel::setCardOpacity,
                                        onMotionSpeedChange = viewModel::setWallpaperMotionSpeed,
                                        onSelectDarkMode = viewModel::setDarkMode,
                                        onSelectThemePreset = viewModel::setThemePreset,
                                        onToggleDynamicColor = viewModel::setUseDynamicColor,
                                        onToggleAlbumArtAccent = viewModel::setUseAlbumArtAccent,
                                        onCustomHueChange = viewModel::setCustomHue,
                                        onWidgetDarkModeChange = viewModel::setWidgetDarkMode,
                                        onWidgetTransparentChange = viewModel::setWidgetTransparent,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }
                            }

                            if (useRail && playbackState.currentTrack != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 24.dp, vertical = 8.dp)
                                ) {
                                    MiniPlayerBar(
                                        playbackState = playbackState,
                                        onExpand = { showNowPlaying = true },
                                        onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                                        onSkipNext = { viewModel.playbackManager.skipNext() }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Main Music Player Interface with full transparency support
            AnimatedVisibility(
                visible = showNowPlaying,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                val currentTrack = playbackState.currentTrack
                NowPlayingScreen(
                    playbackState = playbackState,
                    effectsState = effectsState,
                    isFavorite = currentTrack != null && favoriteUris.contains(currentTrack.uri),
                    transparentUiEnabled = preferences.transparentUiEnabled,
                    onToggleTransparentUi = {
                        viewModel.setTransparentUiEnabled(!preferences.transparentUiEnabled)
                    },
                    onCollapse = { showNowPlaying = false },
                    onTogglePlayPause = { viewModel.playbackManager.togglePlayPause() },
                    onSkipNext = { viewModel.playbackManager.skipNext() },
                    onSkipPrevious = { viewModel.playbackManager.skipPrevious() },
                    onSeekBackward10s = { viewModel.playbackManager.seekBackward10s() },
                    onSeekForward10s = { viewModel.playbackManager.seekForward10s() },
                    onSeekTo = { viewModel.playbackManager.seekTo(it) },
                    onToggleShuffle = { viewModel.playbackManager.toggleShuffle() },
                    onCycleRepeat = { viewModel.playbackManager.cycleRepeatMode() },
                    onToggleFavorite = { currentTrack?.let(viewModel::toggleFavorite) },
                    onSetPlaybackSpeed = { viewModel.playbackManager.setPlaybackSpeed(it) },
                    onSetPlaybackPitch = { viewModel.playbackManager.setPlaybackPitch(it) },
                    onResetSpeedAndPitch = { viewModel.playbackManager.resetSpeedAndPitch() },
                    onToggleEq = viewModel::setEqEnabled,
                    onBandLevelChange = viewModel::setEqBandLevel,
                    onResetEqFlat = viewModel::resetEqFlat,
                    onVolumeBoostChange = viewModel::setVolumeBoost,
                    onBassBoostChange = viewModel::setBassBoost,
                    onVirtualizerChange = viewModel::setVirtualizer,
                    onSelectReverbPreset = viewModel::setReverbPreset,
                    onSetSleepTimer = { viewModel.playbackManager.setSleepTimerMinutes(it) },
                    onSkipToQueueIndex = { viewModel.playbackManager.skipToQueueIndex(it) },
                    onOpenAddToPlaylist = { track -> trackForPlaylistDialog = track }
                )
            }

            trackForPlaylistDialog?.let { targetTrack ->
                AddToPlaylistDialog(
                    track = targetTrack,
                    playlists = playlists,
                    onDismiss = { trackForPlaylistDialog = null },
                    onAddToPlaylist = { playlistId ->
                        viewModel.addTrackToPlaylist(playlistId, targetTrack.uri)
                    },
                    onCreateAndAdd = { name ->
                        viewModel.createPlaylist(name, targetTrack.uri)
                    }
                )
            }
        }
    }
}
