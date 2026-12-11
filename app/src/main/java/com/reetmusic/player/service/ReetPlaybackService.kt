package com.reetmusic.player.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.reetmusic.player.MainActivity
import com.reetmusic.player.R
import com.reetmusic.player.ReetMusicApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
class ReetPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val visualizerProcessor = ReetVisualizerAudioProcessor()
    private var monitorJob: Job? = null

    private val container get() = (application as ReetMusicApp).container

    override fun onCreate() {
        super.onCreate()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.notification_channel_name)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_reet_notification)
            }
        setMediaNotificationProvider(notificationProvider)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(visualizerProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                serviceScope.launch {
                    val prefs = container.preferencesManager.getSnapshot()
                    container.audioEffectsManager.attachToSession(audioSessionId, prefs)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val songId = mediaItem?.mediaId?.toLongOrNull() ?: return
                serviceScope.launch {
                    container.repository.recordPlay(songId)
                    saveCurrentPlaybackState()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    VisualizerBridge.reset()
                    serviceScope.launch { saveCurrentPlaybackState() }
                }
            }
        })

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .build()

        serviceScope.launch {
            val prefs = container.preferencesManager.getSnapshot()
            container.audioEffectsManager.attachToSession(player.audioSessionId, prefs)
            player.pauseAtEndOfMediaItems = !prefs.gaplessPlayback
        }

        startPlaybackMonitor()
    }

    private fun startPlaybackMonitor() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            var tick = 0
            while (isActive) {
                val prefs = container.preferencesManager.getSnapshot()
                player.pauseAtEndOfMediaItems = !prefs.gaplessPlayback

                // Crossfade envelope near track end
                val crossfadeSec = prefs.crossfadeSeconds
                if (crossfadeSec > 0 && player.isPlaying && player.duration > 0 && player.hasNextMediaItem()) {
                    val crossfadeMs = crossfadeSec * 1000L
                    val remaining = player.duration - player.currentPosition
                    val elapsed = player.currentPosition
                    val volume = when {
                        remaining in 0..crossfadeMs -> (remaining.toFloat() / crossfadeMs.toFloat()).coerceIn(0.08f, 1.0f)
                        elapsed in 0..crossfadeMs -> (elapsed.toFloat() / crossfadeMs.toFloat()).coerceIn(0.15f, 1.0f)
                        else -> 1.0f
                    }
                    player.volume = volume
                } else if (player.volume != 1.0f) {
                    player.volume = 1.0f
                }

                // Sleep timer enforcement
                val sleepEnd = prefs.sleepTimerEndEpochMs
                if (sleepEnd > 0L && System.currentTimeMillis() >= sleepEnd) {
                    if (player.isPlaying) {
                        for (step in 5 downTo 1) {
                            player.volume = step / 5f
                            delay(200)
                        }
                        player.pause()
                    }
                    player.volume = 1.0f
                    container.preferencesManager.setSleepTimerEndEpochMs(0L)
                }

                // Periodically persist playback position (every ~3s while playing)
                tick++
                if (tick % 6 == 0 && player.isPlaying) {
                    saveCurrentPlaybackState()
                }
                delay(500)
            }
        }
    }

    private suspend fun saveCurrentPlaybackState() {
        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val queueIds = (0 until player.mediaItemCount).mapNotNull { idx ->
            player.getMediaItemAt(idx).mediaId.toLongOrNull()
        }
        container.preferencesManager.savePlaybackState(
            songId = currentId,
            positionMs = player.currentPosition,
            queueIds = queueIds
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        runCatching {
            val currentId = player.currentMediaItem?.mediaId?.toLongOrNull()
            if (currentId != null) {
                val pos = player.currentPosition
                val queueIds = (0 until player.mediaItemCount).mapNotNull { idx ->
                    player.getMediaItemAt(idx).mediaId.toLongOrNull()
                }
                kotlinx.coroutines.runBlocking {
                    container.preferencesManager.savePlaybackState(currentId, pos, queueIds)
                }
            }
        }
        serviceScope.cancel()
        container.audioEffectsManager.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
