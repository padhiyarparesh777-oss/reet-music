package com.reetmusic.player.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.EqualizerState
import com.reetmusic.player.data.model.RepeatModeOption
import com.reetmusic.player.data.model.Song
import com.reetmusic.player.data.repository.MusicRepository
import com.reetmusic.player.service.AudioEffectsManager
import com.reetmusic.player.service.ReetPlaybackService
import com.reetmusic.player.service.VisualizerBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val queue: List<Song> = emptyList(),
    val currentQueueIndex: Int = -1,
    val volumeFraction: Float = 0.7f,
    val currentSampleRateHz: Int = 44100,
    val currentBitrateKbps: Int = 0
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
    val audioEffectsManager: AudioEffectsManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var hasRestoredQueue = false

    private val _playbackState = MutableStateFlow(
        PlaybackUiState(volumeFraction = readSystemVolumeFraction())
    )
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()
    val visualizerLevels: StateFlow<List<Float>> = VisualizerBridge.levels
    val equalizerState: StateFlow<EqualizerState> = audioEffectsManager.state

    fun connect() {
        if (mediaController != null) return
        scope.launch {
            runCatching {
                val token = SessionToken(context, ComponentName(context, ReetPlaybackService::class.java))
                val controller = MediaController.Builder(context, token).buildAsync().await()
                mediaController = controller
                setupPlayerListener(controller)
                syncFromPlayer(controller)
                restoreLastSessionIfEmpty(controller)
                startProgressLoop()
            }
        }
    }

    private fun setupPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncFromPlayer(controller)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromPlayer(controller)
                enrichActiveSongInfo()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                syncFromPlayer(controller)
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _playbackState.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
                scope.launch { repository.preferences.setShuffleEnabled(shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                val mapped = when (repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
                    Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
                    else -> RepeatModeOption.OFF
                }
                _playbackState.update { it.copy(repeatMode = mapped) }
                scope.launch { repository.preferences.setRepeatMode(mapped) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromPlayer(controller)
            }
        })
    }

    fun tryRestoreLastSessionOnLibraryReady() {
        val controller = mediaController ?: return
        scope.launch {
            restoreLastSessionIfEmpty(controller)
        }
    }

    private suspend fun restoreLastSessionIfEmpty(controller: MediaController) {
        if (hasRestoredQueue || controller.mediaItemCount > 0) return
        val songsMap = repository.songsById.value
        if (songsMap.isEmpty()) return

        val prefs = repository.preferences.getSnapshot()
        if (prefs.lastPlayedSongId <= 0L) return

        val queueSongs = prefs.lastQueueSongIds.mapNotNull { songsMap[it] }
            .ifEmpty { listOfNotNull(songsMap[prefs.lastPlayedSongId]) }
        if (queueSongs.isEmpty()) return

        hasRestoredQueue = true
        val startIndex = queueSongs.indexOfFirst { it.id == prefs.lastPlayedSongId }.coerceAtLeast(0)

        controller.shuffleModeEnabled = prefs.shuffleEnabled
        controller.repeatMode = when (prefs.repeatMode) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        controller.setMediaItems(queueSongs.map { it.toMediaItem() }, startIndex, prefs.lastPlayedPositionMs)
        controller.prepare()
        controller.playWhenReady = false
        syncFromPlayer(controller)
        enrichActiveSongInfo()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0 }
                        ?: _playbackState.value.currentSong?.durationMs
                        ?: 0L
                    _playbackState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            volumeFraction = readSystemVolumeFraction()
                        )
                    }
                }
                delay(250)
            }
        }
    }

    private fun syncFromPlayer(controller: MediaController) {
        val songsMap = repository.songsById.value
        val queue = (0 until controller.mediaItemCount).mapNotNull { idx ->
            val id = controller.getMediaItemAt(idx).mediaId.toLongOrNull()
            id?.let { songsMap[it] }
        }
        val currentIdx = controller.currentMediaItemIndex
        val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val currentSong = currentId?.let { songsMap[it] } ?: queue.getOrNull(currentIdx)
        val duration = controller.duration.takeIf { it > 0 } ?: currentSong?.durationMs ?: 0L

        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }

        _playbackState.update {
            it.copy(
                currentSong = currentSong,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeat,
                queue = queue,
                currentQueueIndex = currentIdx,
                currentBitrateKbps = currentSong?.bitrateKbps ?: 0
            )
        }
    }

    private fun enrichActiveSongInfo() {
        val song = _playbackState.value.currentSong ?: return
        scope.launch {
            val (bitrate, sampleRate) = repository.enrichTechnicalInfo(song)
            _playbackState.update { state ->
                if (state.currentSong?.id == song.id) {
                    state.copy(
                        currentBitrateKbps = bitrate.takeIf { it > 0 } ?: song.bitrateKbps,
                        currentSampleRateHz = sampleRate
                    )
                } else state
            }
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        val controller = mediaController ?: run {
            connect()
            return
        }
        hasRestoredQueue = true
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        controller.shuffleModeEnabled = shuffle
        controller.setMediaItems(songs.map { it.toMediaItem() }, safeIndex, 0L)
        controller.prepare()
        controller.play()
        syncFromPlayer(controller)
        scope.launch {
            repository.preferences.setShuffleEnabled(shuffle)
            repository.preferences.savePlaybackState(
                songId = songs[safeIndex].id,
                positionMs = 0L,
                queueIds = songs.map { it.id }
            )
        }
    }

    fun playNextInQueue(song: Song) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
        controller.addMediaItem(insertIndex, song.toMediaItem())
        syncFromPlayer(controller)
    }

    fun addToQueue(song: Song) {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) {
            playSongs(listOf(song), 0)
            return
        }
        controller.addMediaItem(song.toMediaItem())
        syncFromPlayer(controller)
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.removeMediaItem(index)
            syncFromPlayer(controller)
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.mediaItemCount == 0) {
                val all = repository.allSongs.value
                if (all.isNotEmpty()) playSongs(all, 0)
                return
            }
            controller.play()
        }
    }

    fun next() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
            controller.play()
        }
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = (clamped * maxVol).toInt().coerceIn(0, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _playbackState.update { it.copy(volumeFraction = clamped) }
    }

    private fun readSystemVolumeFraction(): Float {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val currVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (currVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
    }

    // Equalizer Controls
    fun setEqEnabled(enabled: Boolean) {
        audioEffectsManager.setEnabled(enabled)
        persistEqualizer()
    }

    fun applyEqPreset(preset: EqualizerPreset) {
        audioEffectsManager.applyPreset(preset)
        persistEqualizer()
    }

    fun setEqBandLevel(bandIndex: Int, levelMillibels: Int) {
        audioEffectsManager.setBandLevel(bandIndex, levelMillibels)
        persistEqualizer()
    }

    fun setBassBoost(strength: Int) {
        audioEffectsManager.setBassBoost(strength)
        persistEqualizer()
    }

    fun setVirtualizer(strength: Int) {
        audioEffectsManager.setVirtualizer(strength)
        persistEqualizer()
    }

    private fun persistEqualizer() {
        val eq = audioEffectsManager.state.value
        scope.launch {
            repository.preferences.saveEqualizerState(
                enabled = eq.enabled,
                preset = eq.preset,
                bandLevels = eq.bands.map { it.levelMillibels },
                bassBoostStrength = eq.bassBoostStrength,
                virtualizerStrength = eq.virtualizerStrength
            )
        }
    }

    private fun Song.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putLong("songId", id)
            putLong("durationMs", durationMs)
            putString("formatLabel", formatLabel)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .setExtras(extras)
            .build()

        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }
}
