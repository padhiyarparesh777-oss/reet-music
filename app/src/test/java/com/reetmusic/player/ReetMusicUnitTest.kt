package com.reetmusic.player

import com.reetmusic.player.data.model.AppThemeAccent
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.EqualizerState
import com.reetmusic.player.ui.components.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReetMusicUnitTest {

    @Test
    fun formatDuration_formatsMinutesAndHoursCorrectly() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:09", formatDuration(9_000L))
        assertEquals("3:45", formatDuration(225_000L))
        assertEquals("1:02:05", formatDuration(3_725_000L))
    }

    @Test
    fun equalizerPresets_matchDefaultFiveBands() {
        val defaultCount = EqualizerState.defaultBands().size
        assertEquals(5, defaultCount)
        EqualizerPreset.entries.forEach { preset ->
            assertEquals(defaultCount, preset.bandOffsetsMillibels.size)
        }
    }

    @Test
    fun themeAccents_haveDistinctNonZeroColors() {
        val hexes = AppThemeAccent.entries.map { it.primaryHex }.toSet()
        assertEquals(AppThemeAccent.entries.size, hexes.size)
        assertTrue(AppThemeAccent.ICE_BLUE.primaryHex == 0xFF6CE5FF)
    }
}
