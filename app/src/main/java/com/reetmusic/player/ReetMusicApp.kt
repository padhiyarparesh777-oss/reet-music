package com.reetmusic.player

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.reetmusic.player.data.local.db.ReetDatabase
import com.reetmusic.player.data.local.preferences.PreferencesManager
import com.reetmusic.player.data.repository.MusicRepository
import com.reetmusic.player.data.scanner.MediaStoreScanner
import com.reetmusic.player.data.scanner.SongArtworkFetcher
import com.reetmusic.player.data.scanner.SongArtworkKeyer
import com.reetmusic.player.playback.PlaybackController
import com.reetmusic.player.service.AudioEffectsManager

class AppContainer(application: Application) {
    val database: ReetDatabase = ReetDatabase.getInstance(application)
    val preferencesManager: PreferencesManager = PreferencesManager(application)
    val scanner: MediaStoreScanner = MediaStoreScanner(application)
    val audioEffectsManager: AudioEffectsManager = AudioEffectsManager()

    val repository: MusicRepository = MusicRepository(
        scanner = scanner,
        favoriteDao = database.favoriteDao(),
        playlistDao = database.playlistDao(),
        historyDao = database.playbackHistoryDao(),
        excludedFolderDao = database.excludedFolderDao(),
        preferences = preferencesManager
    )

    val playbackController: PlaybackController = PlaybackController(
        context = application,
        repository = repository,
        audioEffectsManager = audioEffectsManager
    )
}

class ReetMusicApp : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(SongArtworkKeyer())
                add(SongArtworkFetcher.Factory(this@ReetMusicApp))
            }
            .crossfade(true)
            .build()
    }
}
