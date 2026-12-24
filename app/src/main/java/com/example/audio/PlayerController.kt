package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.db.TrackEntity
import com.example.data.model.PlaybackRepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class EqualizerBandUi(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minLevelMb: Short,
    val maxLevelMb: Short
)

data class EqualizerUiState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val bands: List<EqualizerBandUi> = emptyList(),
    val presets: List<String> = emptyList(),
    val currentPresetIndex: Int = -1
)

data class PlayerUiState(
    val isConnected: Boolean = false,
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val currentQueueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: PlaybackRepeatMode = PlaybackRepeatMode.ALL,
    val volume: Float = 0.9f,
    val playbackError: String? = null,
    val sleepTimerRemainingSec: Int = 0,
    val sleepTimerSelectedMinutes: Int = 0,
    val equalizer: EqualizerUiState = EqualizerUiState()
)

class PlayerController(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaController: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var equalizer: Equalizer? = null
    private var activeAudioSessionId: Int = 0
    private var preFadeVolume: Float = 0.9f

    var onTrackStarted: ((TrackEntity) -> Unit)? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying, isBuffering = false) }
            if (isPlaying) {
                startPositionTicker()
                fetchAudioSessionAndAttachEqualizer()
            } else {
                stopPositionTicker()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val controller = mediaController
                    val dur = controller?.duration?.takeIf { it > 0L } ?: _state.value.currentTrack?.durationMs ?: 0L
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            durationMs = dur,
                            playbackError = null
                        )
                    }
                    fetchAudioSessionAndAttachEqualizer()
                }
                Player.STATE_ENDED -> _state.update { it.copy(isPlaying = false, isBuffering = false) }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mediaId = mediaItem?.mediaId?.toLongOrNull() ?: return
            val queue = _state.value.queue
            val index = queue.indexOfFirst { it.id == mediaId }
            val matchedTrack = if (index >= 0) queue[index] else null
            if (matchedTrack != null) {
                _state.update {
                    it.copy(
                        currentTrack = matchedTrack,
                        currentQueueIndex = index,
                        durationMs = matchedTrack.durationMs,
                        positionMs = 0L,
                        playbackError = null
                    )
                }
                if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                    onTrackStarted?.invoke(matchedTrack)
                }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> PlaybackRepeatMode.ONE
                Player.REPEAT_MODE_ALL -> PlaybackRepeatMode.ALL
                else -> PlaybackRepeatMode.OFF
            }
            _state.update { it.copy(repeatMode = mapped) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = "File audio tidak dapat diputar atau izin akses telah berubah."
                )
            }
        }
    }

    fun connect() {
        if (mediaController != null) return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, SholawatPlaybackService::class.java)
        )
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                try {
                    val controller = controllerFuture.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    controller.volume = _state.value.volume
                    applyRepeatModeToController(_state.value.repeatMode)
                    controller.shuffleModeEnabled = _state.value.shuffleEnabled
                    _state.update {
                        it.copy(
                            isConnected = true,
                            isPlaying = controller.isPlaying,
                            positionMs = controller.currentPosition.coerceAtLeast(0L)
                        )
                    }
                    if (controller.isPlaying) {
                        startPositionTicker()
                    }
                    fetchAudioSessionAndAttachEqualizer()
                } catch (_: Exception) {
                    _state.update {
                        it.copy(
                            isConnected = false,
                            playbackError = "Layanan audio belum siap. Coba lagi sebentar."
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playQueue(tracks: List<TrackEntity>, startTrack: TrackEntity) {
        val playableQueue = tracks.filter { it.hasLocalAudio }
        if (playableQueue.isEmpty() || !startTrack.hasLocalAudio) return

        val startIndex = playableQueue.indexOfFirst { it.id == startTrack.id }.coerceAtLeast(0)
        val controller = mediaController
        if (controller == null) {
            connect()
            _state.update {
                it.copy(
                    queue = playableQueue,
                    currentTrack = startTrack,
                    currentQueueIndex = startIndex,
                    durationMs = startTrack.durationMs,
                    playbackError = "Menghubungkan ke pemutar audio..."
                )
            }
            return
        }

        val mediaItems = playableQueue.map { it.toMediaItem() }
        _state.update {
            it.copy(
                queue = playableQueue,
                currentTrack = startTrack,
                currentQueueIndex = startIndex,
                durationMs = startTrack.durationMs,
                positionMs = 0L,
                playbackError = null
            )
        }
        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.prepare()
        controller.play()
        onTrackStarted?.invoke(startTrack)
    }

    fun addTrackToQueue(track: TrackEntity) {
        if (!track.hasLocalAudio) return
        val currentQueue = _state.value.queue
        if (currentQueue.any { it.id == track.id }) return
        val newQueue = currentQueue + track
        _state.update { it.copy(queue = newQueue) }
        mediaController?.addMediaItem(track.toMediaItem())
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _state.value.queue.toMutableList()
        if (index !in currentQueue.indices) return
        val controller = mediaController
        currentQueue.removeAt(index)
        controller?.removeMediaItem(index)
        val newIndex = if (currentQueue.isEmpty()) -1 else controller?.currentMediaItemIndex ?: 0
        val newTrack = currentQueue.getOrNull(newIndex)
        _state.update {
            it.copy(
                queue = currentQueue,
                currentQueueIndex = newIndex,
                currentTrack = newTrack
            )
        }
    }

    fun skipToQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        mediaController?.let { controller ->
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun syncTrackMetadata(updated: TrackEntity) {
        val queue = _state.value.queue.map { if (it.id == updated.id) updated else it }
        val current = _state.value.currentTrack
        _state.update {
            it.copy(
                queue = queue,
                currentTrack = if (current?.id == updated.id) updated else current
            )
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val safe = positionMs.coerceAtLeast(0L)
        mediaController?.seekTo(safe)
        _state.update { it.copy(positionMs = safe) }
    }

    fun skipNext() {
        mediaController?.let {
            if (it.hasNextMediaItem()) {
                it.seekToNextMediaItem()
                it.play()
            } else if (it.mediaItemCount > 0) {
                it.seekToDefaultPosition(0)
                it.play()
            }
        }
    }

    fun skipPrevious() {
        mediaController?.let {
            if (it.currentPosition > 3000L) {
                it.seekTo(0L)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPreviousMediaItem()
                it.play()
            } else if (it.mediaItemCount > 0) {
                it.seekToDefaultPosition(it.mediaItemCount - 1)
                it.play()
            }
        }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        mediaController?.shuffleModeEnabled = enabled
        _state.update { it.copy(shuffleEnabled = enabled) }
    }

    fun setRepeatMode(mode: PlaybackRepeatMode) {
        applyRepeatModeToController(mode)
        _state.update { it.copy(repeatMode = mode) }
    }

    private fun applyRepeatModeToController(mode: PlaybackRepeatMode) {
        val mapped = when (mode) {
            PlaybackRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            PlaybackRepeatMode.ALL -> Player.REPEAT_MODE_ALL
            PlaybackRepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        mediaController?.repeatMode = mapped
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        preFadeVolume = clamped
        mediaController?.volume = clamped
        _state.update { it.copy(volume = clamped) }
    }

    fun clearError() {
        _state.update { it.copy(playbackError = null) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            mediaController?.volume = preFadeVolume
            _state.update { it.copy(sleepTimerRemainingSec = 0, sleepTimerSelectedMinutes = 0) }
            return
        }
        preFadeVolume = _state.value.volume
        val totalSeconds = minutes * 60
        _state.update {
            it.copy(sleepTimerRemainingSec = totalSeconds, sleepTimerSelectedMinutes = minutes)
        }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining--
                if (remaining in 1..5) {
                    mediaController?.volume = preFadeVolume * (remaining / 5f)
                }
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (isActive && remaining == 0) {
                mediaController?.pause()
                mediaController?.volume = preFadeVolume
                _state.update {
                    it.copy(sleepTimerRemainingSec = 0, sleepTimerSelectedMinutes = 0)
                }
            }
        }
    }

    fun fetchAudioSessionAndAttachEqualizer() {
        val controller = mediaController ?: return
        val future = controller.sendCustomCommand(
            SessionCommand(SholawatPlaybackService.ACTION_GET_AUDIO_SESSION_ID, Bundle.EMPTY),
            Bundle.EMPTY
        )
        future.addListener(
            {
                try {
                    val result = future.get()
                    val sessionId = result.extras.getInt(SholawatPlaybackService.EXTRA_AUDIO_SESSION_ID, 0)
                    if (sessionId > 0 && sessionId != activeAudioSessionId) {
                        attachEqualizer(sessionId)
                    }
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun attachEqualizer(sessionId: Int) {
        releaseEqualizer()
        try {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            activeAudioSessionId = sessionId
            publishEqualizerState(eq)
        } catch (_: Exception) {
            _state.update { it.copy(equalizer = EqualizerUiState(isSupported = false)) }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        try {
            eq.enabled = enabled
            publishEqualizerState(eq)
        } catch (_: Exception) {
        }
    }

    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val clamped = levelMb.toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort()
            eq.setBandLevel(bandIndex, clamped)
            publishEqualizerState(eq)
        } catch (_: Exception) {
        }
    }

    fun useEqualizerPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        try {
            if (presetIndex in 0 until eq.numberOfPresets) {
                eq.usePreset(presetIndex.toShort())
                publishEqualizerState(eq)
            }
        } catch (_: Exception) {
        }
    }

    private fun publishEqualizerState(eq: Equalizer) {
        val range = eq.bandLevelRange
        val bands = (0 until eq.numberOfBands).map { i ->
            val idx = i.toShort()
            EqualizerBandUi(
                index = idx,
                centerFreqHz = eq.getCenterFreq(idx) / 1000,
                levelMb = eq.getBandLevel(idx),
                minLevelMb = range[0],
                maxLevelMb = range[1]
            )
        }
        val presets = (0 until eq.numberOfPresets).map { i ->
            eq.getPresetName(i.toShort())
        }
        _state.update {
            it.copy(
                equalizer = EqualizerUiState(
                    isSupported = true,
                    isEnabled = eq.enabled,
                    bands = bands,
                    presets = presets,
                    currentPresetIndex = eq.currentPreset.toInt()
                )
            )
        }
    }

    private fun releaseEqualizer() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        activeAudioSessionId = 0
    }

    private fun startPositionTicker() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(350L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    fun release() {
        stopPositionTicker()
        sleepTimerJob?.cancel()
        releaseEqualizer()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }

    private fun TrackEntity.toMediaItem(): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
        if (!coverUri.isNullOrBlank() && coverUri.startsWith("/")) {
            val file = java.io.File(coverUri)
            if (file.exists()) {
                metadataBuilder.setArtworkUri(Uri.fromFile(file))
            }
        }
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(audioUri))
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
