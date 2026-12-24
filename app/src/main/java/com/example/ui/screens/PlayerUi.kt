package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerUiState
import com.example.data.model.PlaybackRepeatMode
import com.example.data.model.TrackCategory
import com.example.ui.components.AlbumArtwork
import com.example.ui.components.AnimatedVisualizerBars
import com.example.ui.components.GlowPlayPauseButton
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimer
import com.example.ui.theme.RoseFavorite

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    showVisualizer: Boolean,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playerState.currentTrack ?: return
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onOpenFullPlayer,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player_bar")
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtwork(
                    coverUri = track.coverUri,
                    contentDescription = "Cover ${track.title}",
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showVisualizer && playerState.isPlaying) {
                            AnimatedVisualizerBars(
                                isPlaying = true,
                                barCount = 4,
                                modifier = Modifier
                                    .size(width = 18.dp, height = 12.dp)
                                    .padding(end = 6.dp)
                            )
                        }
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (playerState.isBuffering) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.testTag("mini_player_play_pause")
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "Jeda" else "Putar",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("mini_player_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FullscreenPlayerOverlay(
    playerState: PlayerUiState,
    showVisualizer: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSkipToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onEditLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val track = playerState.currentTrack
    var playerMode by remember { mutableIntStateOf(0) } // 0 = Cover, 1 = Lirik, 2 = Antrean
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragValue by remember { mutableFloatStateOf(0f) }

    val duration = playerState.durationMs.coerceAtLeast(1L)
    val displayPosition = if (isDraggingSlider) {
        (sliderDragValue * duration).toLong()
    } else {
        playerState.positionMs.coerceIn(0L, duration)
    }
    val sliderValue = if (isDraggingSlider) {
        sliderDragValue
    } else {
        (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    // Smooth continuous rotation while playing
    val infiniteRotation = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infiniteRotation.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing)
        ),
        label = "spin_angle"
    )
    var pausedAngle by remember { mutableFloatStateOf(0f) }
    val currentRotation = if (playerState.isPlaying) {
        pausedAngle = spinAngle
        spinAngle
    } else {
        pausedAngle
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E3325),
            Color(0xFF081C15),
            Color(0xFF05120D)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (track == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada lagu yang dipilih", color = Color(0xFFF4F7F5))
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("full_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Tutup pemutar layar penuh",
                        tint = Color(0xFFF4F7F5),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SEDANG DIPUTAR",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE8C85A)
                    )
                    Text(
                        text = TrackCategory.fromKey(track.category).displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9AB2A7)
                    )
                }
                IconButton(onClick = onOpenEqualizer) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = "Buka equalizer",
                        tint = Color(0xFFE8C85A)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Mode Chips: Cover / Lirik / Antrean
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = playerMode == 0,
                    onClick = { playerMode = 0 },
                    label = { Text("Pemutar") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF285846),
                        selectedLabelColor = Color(0xFFF4F7F5),
                        labelColor = Color(0xFF9AB2A7)
                    )
                )
                FilterChip(
                    selected = playerMode == 1,
                    onClick = { playerMode = 1 },
                    label = { Text("Lirik") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF285846),
                        selectedLabelColor = Color(0xFFF4F7F5),
                        labelColor = Color(0xFF9AB2A7)
                    )
                )
                FilterChip(
                    selected = playerMode == 2,
                    onClick = { playerMode = 2 },
                    label = { Text("Antrean (${playerState.queue.size})") },
                    leadingIcon = {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF285846),
                        selectedLabelColor = Color(0xFFF4F7F5),
                        labelColor = Color(0xFF9AB2A7)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Main center viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(targetState = playerMode, label = "player_center_mode") { mode ->
                    when (mode) {
                        0 -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Glowing rotating circular vinyl cover
                                Box(
                                    modifier = Modifier
                                        .size(264.dp)
                                        .drawBehind {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0x55D4AF37),
                                                        Color(0x3310B981),
                                                        Color.Transparent
                                                    ),
                                                    radius = size.minDimension * 0.56f
                                                )
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(226.dp)
                                            .rotate(currentRotation)
                                            .clip(CircleShape)
                                            .border(
                                                width = 3.dp,
                                                brush = Brush.linearGradient(
                                                    listOf(Color(0xFFE8C85A), Color(0xFF10B981), Color(0xFFD4AF37))
                                                ),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AlbumArtwork(
                                            coverUri = track.coverUri,
                                            contentDescription = "Cover album ${track.title}",
                                            modifier = Modifier.fillMaxSize(),
                                            shape = CircleShape
                                        )
                                        // Subtle vinyl center pin
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF081C15))
                                                .border(2.dp, Color(0xFFD4AF37), CircleShape)
                                        )
                                    }
                                }

                                if (showVisualizer) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    AnimatedVisualizerBars(
                                        isPlaying = playerState.isPlaying,
                                        barCount = 16,
                                        barColor = Color(0xFFE8C85A),
                                        secondaryColor = Color(0xFF10B981),
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(34.dp)
                                    )
                                }
                            }
                        }

                        1 -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFF0F2A20).copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color(0xFF285846)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                if (!track.lyrics.isNullOrBlank()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color(0xFFE8C85A),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = track.lyrics,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.35f
                                            ),
                                            color = Color(0xFFF4F7F5),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lyrics,
                                            contentDescription = null,
                                            tint = Color(0xFFD4AF37),
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "Lirik belum tersedia",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = Color(0xFFF4F7F5)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Tambahkan lirik atau teks sholawat secara manual agar dapat dibaca saat memutar.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF9AB2A7),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Surface(
                                            onClick = onEditLyrics,
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFFD4AF37),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 20.dp)
                                            ) {
                                                Text(
                                                    text = "Tulis Lirik",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color(0xFF1F1802)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = Color(0xFF0F2A20).copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, Color(0xFF285846)),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp)
                            ) {
                                if (playerState.queue.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Antrean lagu masih kosong",
                                            color = Color(0xFF9AB2A7)
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(playerState.queue) { index, qTrack ->
                                            val active = index == playerState.currentQueueIndex
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (active) Color(0xFF1B4535) else Color(0xFF143528),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSkipToQueueIndex(index) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AlbumArtwork(
                                                        coverUri = qTrack.coverUri,
                                                        contentDescription = qTrack.title,
                                                        modifier = Modifier.size(40.dp),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = qTrack.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = if (active) Color(0xFFE8C85A) else Color(0xFFF4F7F5),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = qTrack.artist,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF9AB2A7),
                                                            maxLines = 1
                                                        )
                                                    }
                                                    IconButton(onClick = { onRemoveFromQueue(index) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Hapus dari antrean",
                                                            tint = Color(0xFF9AB2A7),
                                                            modifier = Modifier.size(18.dp)
                                                        )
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

            Spacer(modifier = Modifier.height(10.dp))

            // Track Info + Favorite
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFF4F7F5),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9AB2A7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("full_player_favorite_button")
                ) {
                    Icon(
                        imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (track.isFavorite) "Hapus dari favorit" else "Favoritkan",
                        tint = if (track.isFavorite) RoseFavorite else Color(0xFF9AB2A7),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Seekbar + Duration
            Slider(
                value = sliderValue,
                onValueChange = {
                    isDraggingSlider = true
                    sliderDragValue = it
                },
                onValueChangeFinished = {
                    onSeekTo((sliderDragValue * duration).toLong())
                    isDraggingSlider = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFE8C85A),
                    activeTrackColor = Color(0xFFD4AF37),
                    inactiveTrackColor = Color(0xFF285846)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(displayPosition),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9AB2A7)
                )
                Text(
                    text = formatDuration(duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF9AB2A7)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Primary Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Acak",
                        tint = if (playerState.shuffleEnabled) Color(0xFFE8C85A) else Color(0xFF9AB2A7),
                        modifier = Modifier.size(24.dp)
                    )
                }
                IconButton(onClick = onSkipPrevious) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Lagu sebelumnya",
                        tint = Color(0xFFF4F7F5),
                        modifier = Modifier.size(34.dp)
                    )
                }
                GlowPlayPauseButton(
                    isPlaying = playerState.isPlaying,
                    onClick = onTogglePlayPause,
                    buttonSize = 68.dp,
                    iconSize = 36.dp,
                    testTag = "full_player_play_pause"
                )
                IconButton(onClick = onSkipNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Lagu berikutnya",
                        tint = Color(0xFFF4F7F5),
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playerState.repeatMode == PlaybackRepeatMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = "Mode ulang ${playerState.repeatMode.label}",
                        tint = if (playerState.repeatMode == PlaybackRepeatMode.OFF) {
                            Color(0xFF9AB2A7)
                        } else {
                            Color(0xFFE8C85A)
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Volume Slider + Sleep Timer Shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Volume",
                    tint = Color(0xFF9AB2A7),
                    modifier = Modifier.size(20.dp)
                )
                Slider(
                    value = playerState.volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF34D399),
                        activeTrackColor = Color(0xFF10B981),
                        inactiveTrackColor = Color(0xFF1D4435)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                Surface(
                    onClick = onOpenSleepTimer,
                    shape = RoundedCornerShape(12.dp),
                    color = if (playerState.sleepTimerRemainingSec > 0) Color(0xFF3D3418) else Color(0xFF143528),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Timer tidur",
                            tint = Color(0xFFE8C85A),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (playerState.sleepTimerRemainingSec > 0) {
                                formatTimer(playerState.sleepTimerRemainingSec)
                            } else {
                                "Timer"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE8C85A)
                        )
                    }
                }
            }
        }
    }
}
