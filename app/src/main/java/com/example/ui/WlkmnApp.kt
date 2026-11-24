package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.CassetteDeckScreen
import com.example.ui.components.CustomizerScreen
import com.example.ui.components.HandwrittenSongListScreen
import com.example.ui.components.LandscapeFullCassetteScreen
import com.example.ui.components.MiniCassetteBar
import com.example.ui.components.WlkmnLaunchSplash
import com.example.ui.theme.LocalWlkmnFonts
import com.example.ui.theme.LocalWlkmnPalette
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WlkmnTheme

enum class WlkmnDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    SONG_LIST(
        route = "song_list",
        labelRes = R.string.nav_song_list,
        icon = Icons.AutoMirrored.Filled.QueueMusic,
        testTag = "nav_song_list"
    ),
    CASSETTE_DECK(
        route = "cassette_deck",
        labelRes = R.string.nav_cassette_deck,
        icon = Icons.Default.Album,
        testTag = "nav_cassette_deck"
    ),
    CUSTOMIZER(
        route = "customizer",
        labelRes = R.string.nav_customizer,
        icon = Icons.Default.Tune,
        testTag = "nav_customizer"
    )
}

@Composable
fun WlkmnApp(
    viewModel: WlkmnViewModel = viewModel(),
    showLaunchSplash: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WlkmnTheme(
        colorSchemePreset = uiState.settings.colorScheme,
        fontStylePreset = uiState.settings.fontStyle
    ) {
        WlkmnAppContent(
            uiState = uiState,
            viewModel = viewModel,
            initialShowSplash = showLaunchSplash
        )
    }
}

@Composable
private fun WlkmnAppContent(
    uiState: WlkmnUiState,
    viewModel: WlkmnViewModel,
    initialShowSplash: Boolean
) {
    val palette = LocalWlkmnPalette.current
    val fonts = LocalWlkmnFonts.current
    var currentDestination by rememberSaveable { mutableStateOf(WlkmnDestination.SONG_LIST) }
    var splashVisible by rememberSaveable { mutableStateOf(initialShowSplash) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Back navigation returns from Deck or Customizer to Song List
    BackHandler(enabled = !splashVisible && currentDestination != WlkmnDestination.SONG_LIST) {
        currentDestination = WlkmnDestination.SONG_LIST
    }

    val openAudioFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
        }
    }

    val openAudioFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.importAudioFolder(treeUri)
        }
    }

    val activeMessage = uiState.playback.errorMessage ?: uiState.statusBanner
    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            snackbarHostState.showSnackbar(activeMessage)
            viewModel.dismissBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgDeep)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgDeep)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isExpanded = maxWidth >= 840.dp && !isLandscape

            if (isLandscape) {
                LandscapeFullCassetteScreen(
                    uiState = uiState,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onFastForwardStart = viewModel::startFastForward,
                    onRewindStart = viewModel::startRewind,
                    onScrubEnd = viewModel::stopScrubbing
                )
            } else if (isExpanded) {
                // Adaptive Expanded Layout (Tablets / Foldables)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    NavigationRail(
                        containerColor = palette.deepBlack,
                        contentColor = PureWhite
                    ) {
                        val railItems = listOf(WlkmnDestination.SONG_LIST, WlkmnDestination.CUSTOMIZER)
                        railItems.forEach { dest ->
                            val selected = currentDestination == dest ||
                                (currentDestination == WlkmnDestination.CASSETTE_DECK && dest == WlkmnDestination.SONG_LIST)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        fontFamily = fonts.display,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = palette.accent,
                                    unselectedIconColor = palette.silverMetallic,
                                    unselectedTextColor = palette.silverMetallic
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                    ) {
                        CassetteDeckScreen(
                            uiState = uiState,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onStop = viewModel::stopPlayback,
                            onSeekTo = viewModel::seekTo,
                            onSkipNext = viewModel::skipNext,
                            onSkipPrevious = viewModel::skipPrevious,
                            onFastForwardStart = viewModel::startFastForward,
                            onRewindStart = viewModel::startRewind,
                            onScrubEnd = viewModel::stopScrubbing,
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeatMode,
                            onOpenCustomizer = { currentDestination = WlkmnDestination.CUSTOMIZER },
                            onOpenSongList = { currentDestination = WlkmnDestination.SONG_LIST }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    ) {
                        if (currentDestination == WlkmnDestination.CUSTOMIZER) {
                            CustomizerScreen(
                                uiState = uiState,
                                onSelectPreset = viewModel::selectTapeFilterPreset,
                                onEqBandChange = viewModel::updateEqBand,
                                onWarmthChange = viewModel::updateTapeWarmth,
                                onHissChange = viewModel::updateTapeHiss,
                                onSpeedChange = viewModel::updateTapeSpeed,
                                onShellStyleChange = viewModel::updateShellStyle,
                                onColorSchemeChange = viewModel::updateColorScheme,
                                onFontStyleChange = viewModel::updateFontStyle,
                                onLabelStyleChange = viewModel::updateLabelStyle,
                                onReelStyleChange = viewModel::updateReelStyle,
                                onCustomLabelTextChange = viewModel::updateCustomLabelText,
                                onCustomLabelNoteChange = viewModel::updateCustomLabelNote
                            )
                        } else {
                            HandwrittenSongListScreen(
                                uiState = uiState,
                                onAddFilesClick = { openAudioFilesLauncher.launch(arrayOf("audio/*")) },
                                onAddFolderClick = { openAudioFolderLauncher.launch(null) },
                                onSelectTrack = { track -> viewModel.playTrack(track) },
                                onPlayAlbum = { album -> viewModel.playAlbum(album) },
                                onRemoveTrack = viewModel::removeTrack,
                                onClearDemoTracks = viewModel::clearDemoTracks,
                                onViewModeChange = viewModel::setViewMode,
                                onSearchQueryChange = viewModel::setSearchQuery
                            )
                        }
                    }
                }
            } else {
                // Compact / Medium Layout
                Scaffold(
                    containerColor = palette.bgDeep,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        Column(modifier = Modifier.background(palette.deepBlack)) {
                            val currentTrack = uiState.playback.currentTrack
                            if (currentTrack != null && currentDestination != WlkmnDestination.CASSETTE_DECK) {
                                MiniCassetteBar(
                                    track = currentTrack,
                                    isPlaying = uiState.playback.isPlaying,
                                    scrubMode = uiState.playback.scrubMode,
                                    reelStyle = uiState.settings.reelStyle,
                                    tapePreset = uiState.settings.preset,
                                    onOpenDeck = { currentDestination = WlkmnDestination.CASSETTE_DECK },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onSkipPrevious = viewModel::skipPrevious,
                                    onSkipNext = viewModel::skipNext,
                                    onRewindStart = viewModel::startRewind,
                                    onFastForwardStart = viewModel::startFastForward,
                                    onScrubEnd = viewModel::stopScrubbing
                                )
                            }

                            NavigationBar(
                                containerColor = palette.deepBlack,
                                contentColor = PureWhite
                            ) {
                                WlkmnDestination.entries.forEach { dest ->
                                    val selected = currentDestination == dest
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentDestination = dest },
                                        icon = {
                                            Icon(
                                                imageVector = dest.icon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                fontFamily = fonts.display,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 11.sp
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PureWhite,
                                            selectedTextColor = PureWhite,
                                            indicatorColor = palette.accent,
                                            unselectedIconColor = palette.silverMetallic,
                                            unselectedTextColor = palette.silverMetallic
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(innerPadding)
                    ) {
                        when (currentDestination) {
                            WlkmnDestination.SONG_LIST -> {
                                HandwrittenSongListScreen(
                                    uiState = uiState,
                                    onAddFilesClick = { openAudioFilesLauncher.launch(arrayOf("audio/*")) },
                                    onAddFolderClick = { openAudioFolderLauncher.launch(null) },
                                    onSelectTrack = { track ->
                                        viewModel.playTrack(track)
                                        currentDestination = WlkmnDestination.CASSETTE_DECK
                                    },
                                    onPlayAlbum = { album ->
                                        viewModel.playAlbum(album)
                                        currentDestination = WlkmnDestination.CASSETTE_DECK
                                    },
                                    onRemoveTrack = viewModel::removeTrack,
                                    onClearDemoTracks = viewModel::clearDemoTracks,
                                    onViewModeChange = viewModel::setViewMode,
                                    onSearchQueryChange = viewModel::setSearchQuery
                                )
                            }

                            WlkmnDestination.CASSETTE_DECK -> {
                                CassetteDeckScreen(
                                    uiState = uiState,
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onStop = viewModel::stopPlayback,
                                    onSeekTo = viewModel::seekTo,
                                    onSkipNext = viewModel::skipNext,
                                    onSkipPrevious = viewModel::skipPrevious,
                                    onFastForwardStart = viewModel::startFastForward,
                                    onRewindStart = viewModel::startRewind,
                                    onScrubEnd = viewModel::stopScrubbing,
                                    onToggleShuffle = viewModel::toggleShuffle,
                                    onCycleRepeat = viewModel::cycleRepeatMode,
                                    onOpenCustomizer = { currentDestination = WlkmnDestination.CUSTOMIZER },
                                    onOpenSongList = { currentDestination = WlkmnDestination.SONG_LIST }
                                )
                            }

                            WlkmnDestination.CUSTOMIZER -> {
                                CustomizerScreen(
                                    uiState = uiState,
                                    onSelectPreset = viewModel::selectTapeFilterPreset,
                                    onEqBandChange = viewModel::updateEqBand,
                                    onWarmthChange = viewModel::updateTapeWarmth,
                                    onHissChange = viewModel::updateTapeHiss,
                                    onSpeedChange = viewModel::updateTapeSpeed,
                                    onShellStyleChange = viewModel::updateShellStyle,
                                    onColorSchemeChange = viewModel::updateColorScheme,
                                    onFontStyleChange = viewModel::updateFontStyle,
                                    onLabelStyleChange = viewModel::updateLabelStyle,
                                    onReelStyleChange = viewModel::updateReelStyle,
                                    onCustomLabelTextChange = viewModel::updateCustomLabelText,
                                    onCustomLabelNoteChange = viewModel::updateCustomLabelNote
                                )
                            }
                        }
                    }
                }
            }
        }

        // Brief spinning-tape launch loading overlay
        AnimatedVisibility(
            visible = splashVisible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WlkmnLaunchSplash(
                settings = uiState.settings,
                onFinished = { splashVisible = false }
            )
        }
    }
}
