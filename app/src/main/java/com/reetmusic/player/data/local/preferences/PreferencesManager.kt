package com.reetmusic.player.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reetmusic.player.data.model.AppPreferences
import com.reetmusic.player.data.model.AppThemeAccent
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.RepeatModeOption
import com.reetmusic.player.data.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reetDataStore: DataStore<Preferences> by preferencesDataStore(name = "reet_music_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_ACCENT = stringPreferencesKey("theme_accent")
        val IS_LIGHT_THEME = booleanPreferencesKey("is_light_theme")
        val DYNAMIC_ALBUM_BG = booleanPreferencesKey("dynamic_album_bg")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val SLEEP_TIMER_END_MS = longPreferencesKey("sleep_timer_end_ms")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val LAST_PLAYED_SONG_ID = longPreferencesKey("last_played_song_id")
        val LAST_PLAYED_POS_MS = longPreferencesKey("last_played_pos_ms")
        val LAST_QUEUE_IDS = stringPreferencesKey("last_queue_ids")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BAND_LEVELS = stringPreferencesKey("eq_band_levels")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
    }

    val preferencesFlow: Flow<AppPreferences> = context.reetDataStore.data.map { prefs ->
        AppPreferences(
            themeAccent = enumOrDefault(prefs[Keys.THEME_ACCENT], AppThemeAccent.ICE_BLUE),
            isLightTheme = prefs[Keys.IS_LIGHT_THEME] ?: false,
            dynamicAlbumBackground = prefs[Keys.DYNAMIC_ALBUM_BG] ?: true,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SECONDS] ?: 0).coerceIn(0, 12),
            sleepTimerEndEpochMs = prefs[Keys.SLEEP_TIMER_END_MS] ?: 0L,
            sortOption = enumOrDefault(prefs[Keys.SORT_OPTION], SortOption.TITLE_ASC),
            lastPlayedSongId = prefs[Keys.LAST_PLAYED_SONG_ID] ?: -1L,
            lastPlayedPositionMs = prefs[Keys.LAST_PLAYED_POS_MS] ?: 0L,
            lastQueueSongIds = parseLongList(prefs[Keys.LAST_QUEUE_IDS]),
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = enumOrDefault(prefs[Keys.REPEAT_MODE], RepeatModeOption.OFF),
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = enumOrDefault(prefs[Keys.EQ_PRESET], EqualizerPreset.NORMAL),
            eqBandLevels = parseIntList(prefs[Keys.EQ_BAND_LEVELS], listOf(0, 0, 0, 0, 0)),
            bassBoostStrength = (prefs[Keys.BASS_BOOST_STRENGTH] ?: 0).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0).coerceIn(0, 1000)
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setThemeAccent(accent: AppThemeAccent) {
        context.reetDataStore.edit { it[Keys.THEME_ACCENT] = accent.name }
    }

    suspend fun setLightTheme(isLight: Boolean) {
        context.reetDataStore.edit { it[Keys.IS_LIGHT_THEME] = isLight }
    }

    suspend fun setDynamicAlbumBackground(enabled: Boolean) {
        context.reetDataStore.edit { it[Keys.DYNAMIC_ALBUM_BG] = enabled }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.reetDataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.reetDataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    }

    suspend fun setSleepTimerEndEpochMs(endMs: Long) {
        context.reetDataStore.edit { it[Keys.SLEEP_TIMER_END_MS] = endMs }
    }

    suspend fun setSortOption(sortOption: SortOption) {
        context.reetDataStore.edit { it[Keys.SORT_OPTION] = sortOption.name }
    }

    suspend fun savePlaybackState(songId: Long, positionMs: Long, queueIds: List<Long>? = null) {
        context.reetDataStore.edit { prefs ->
            prefs[Keys.LAST_PLAYED_SONG_ID] = songId
            prefs[Keys.LAST_PLAYED_POS_MS] = positionMs.coerceAtLeast(0L)
            if (queueIds != null) {
                prefs[Keys.LAST_QUEUE_IDS] = queueIds.joinToString(",")
            }
        }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.reetDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        context.reetDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun saveEqualizerState(
        enabled: Boolean,
        preset: EqualizerPreset,
        bandLevels: List<Int>,
        bassBoostStrength: Int,
        virtualizerStrength: Int
    ) {
        context.reetDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = enabled
            prefs[Keys.EQ_PRESET] = preset.name
            prefs[Keys.EQ_BAND_LEVELS] = bandLevels.joinToString(",")
            prefs[Keys.BASS_BOOST_STRENGTH] = bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER_STRENGTH] = virtualizerStrength.coerceIn(0, 1000)
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    private fun parseLongList(raw: String?): List<Long> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    private fun parseIntList(raw: String?, fallback: List<Int>): List<Int> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull() }
        return if (parsed.isEmpty()) fallback else parsed
    }
}
