package com.reetmusic.player.service

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.reetmusic.player.data.model.AppPreferences
import com.reetmusic.player.data.model.EqualizerBandInfo
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioEffectsManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int, prefs: AppPreferences) {
        if (audioSessionId == 0) return
        if (currentSessionId == audioSessionId && equalizer != null) {
            applyFromPreferences(prefs)
            return
        }

        release()
        currentSessionId = audioSessionId

        var hardwareOk = false
        val bands = mutableListOf<EqualizerBandInfo>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            hardwareOk = true

            val numBands = eq.numberOfBands.toInt().coerceIn(1, 10)
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500

            for (i in 0 until numBands) {
                val centerHz = (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20)
                val targetLevel = prefs.eqBandLevels.getOrNull(i)?.coerceIn(minMb, maxMb) ?: 0
                eq.setBandLevel(i.toShort(), targetLevel.toShort())
                bands.add(
                    EqualizerBandInfo(
                        index = i,
                        centerFreqHz = centerHz,
                        levelMillibels = targetLevel,
                        minMillibels = minMb,
                        maxMillibels = maxMb
                    )
                )
            }
            eq.enabled = prefs.eqEnabled
        }

        runCatching {
            val bb = BassBoost(0, audioSessionId)
            bassBoost = bb
            if (bb.strengthSupported) {
                bb.setStrength(prefs.bassBoostStrength.coerceIn(0, 1000).toShort())
            }
            bb.enabled = prefs.eqEnabled && prefs.bassBoostStrength > 0
        }

        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            virtualizer = virt
            if (virt.strengthSupported) {
                virt.setStrength(prefs.virtualizerStrength.coerceIn(0, 1000).toShort())
            }
            virt.enabled = prefs.eqEnabled && prefs.virtualizerStrength > 0
        }

        val resolvedBands = if (bands.isNotEmpty()) {
            bands
        } else {
            EqualizerState.defaultBands().mapIndexed { index, info ->
                info.copy(levelMillibels = prefs.eqBandLevels.getOrNull(index) ?: 0)
            }
        }

        _state.value = EqualizerState(
            enabled = prefs.eqEnabled,
            preset = prefs.eqPreset,
            bands = resolvedBands,
            bassBoostStrength = prefs.bassBoostStrength,
            virtualizerStrength = prefs.virtualizerStrength,
            isHardwareSupported = hardwareOk
        )
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoostStrength > 0 }
        runCatching { virtualizer?.enabled = enabled && _state.value.virtualizerStrength > 0 }
        _state.value = _state.value.copy(enabled = enabled)
    }

    fun applyPreset(preset: EqualizerPreset) {
        val currentBands = _state.value.bands
        val updatedBands = currentBands.mapIndexed { index, band ->
            val target = if (preset == EqualizerPreset.CUSTOM) {
                band.levelMillibels
            } else {
                preset.bandOffsetsMillibels.getOrElse(index) { 0 }
                    .coerceIn(band.minMillibels, band.maxMillibels)
            }
            runCatching { equalizer?.setBandLevel(index.toShort(), target.toShort()) }
            band.copy(levelMillibels = target)
        }
        _state.value = _state.value.copy(preset = preset, bands = updatedBands)
    }

    fun setBandLevel(bandIndex: Int, levelMillibels: Int) {
        val updatedBands = _state.value.bands.map { band ->
            if (band.index == bandIndex) {
                val clamped = levelMillibels.coerceIn(band.minMillibels, band.maxMillibels)
                runCatching { equalizer?.setBandLevel(bandIndex.toShort(), clamped.toShort()) }
                band.copy(levelMillibels = clamped)
            } else {
                band
            }
        }
        _state.value = _state.value.copy(preset = EqualizerPreset.CUSTOM, bands = updatedBands)
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.let { bb ->
                if (bb.strengthSupported) bb.setStrength(clamped.toShort())
                bb.enabled = _state.value.enabled && clamped > 0
            }
        }
        _state.value = _state.value.copy(bassBoostStrength = clamped)
    }

    fun setVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.let { virt ->
                if (virt.strengthSupported) virt.setStrength(clamped.toShort())
                virt.enabled = _state.value.enabled && clamped > 0
            }
        }
        _state.value = _state.value.copy(virtualizerStrength = clamped)
    }

    private fun applyFromPreferences(prefs: AppPreferences) {
        setEnabled(prefs.eqEnabled)
        val updatedBands = _state.value.bands.mapIndexed { idx, band ->
            val level = prefs.eqBandLevels.getOrNull(idx)?.coerceIn(band.minMillibels, band.maxMillibels) ?: 0
            runCatching { equalizer?.setBandLevel(idx.toShort(), level.toShort()) }
            band.copy(levelMillibels = level)
        }
        setBassBoost(prefs.bassBoostStrength)
        setVirtualizer(prefs.virtualizerStrength)
        _state.value = _state.value.copy(
            preset = prefs.eqPreset,
            bands = updatedBands
        )
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
