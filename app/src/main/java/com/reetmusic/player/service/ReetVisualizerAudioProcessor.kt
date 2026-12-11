package com.reetmusic.player.service

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object VisualizerBridge {
    const val BAR_COUNT = 24
    private val _levels = MutableStateFlow(List(BAR_COUNT) { 0.08f })
    val levels: StateFlow<List<Float>> = _levels.asStateFlow()

    fun updateLevels(newLevels: List<Float>) {
        _levels.value = newLevels
    }

    fun reset() {
        _levels.value = List(BAR_COUNT) { 0.08f }
    }
}

@OptIn(UnstableApi::class)
class ReetVisualizerAudioProcessor : BaseAudioProcessor() {

    private var channelCount = 2
    private val smoothed = FloatArray(VisualizerBridge.BAR_COUNT) { 0.08f }
    private var frameCounter = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        channelCount = inputAudioFormat.channelCount.coerceAtLeast(1)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        frameCounter++
        if (frameCounter % 2 == 0) {
            analyzePcmBuffer(inputBuffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN))
        }

        val outputBuffer = replaceOutputBuffer(remaining)
        outputBuffer.put(inputBuffer)
        outputBuffer.flip()
    }

    override fun onReset() {
        smoothed.fill(0.08f)
        VisualizerBridge.reset()
    }

    private fun analyzePcmBuffer(buffer: ByteBuffer) {
        val totalShorts = buffer.remaining() / 2
        if (totalShorts < 32) return

        val sampleStep = (totalShorts / 128).coerceAtLeast(channelCount)
        val samples = FloatArray(64)
        var idx = 0
        var pos = 0
        while (idx < samples.size && pos < totalShorts) {
            val s = buffer.getShort(pos * 2).toFloat() / 32768f
            samples[idx++] = s
            pos += sampleStep
        }
        if (idx < 16) return

        // Compute spectral-like energy bands across the 24 visualizer bars using Goertzel-style projections
        val n = idx
        val bars = List(VisualizerBridge.BAR_COUNT) { band ->
            val targetFreqRatio = (band + 1).toFloat() / (VisualizerBridge.BAR_COUNT + 2)
            val omega = 2.0 * PI * (0.04 + targetFreqRatio * 0.42)
            val cosW = cos(omega)
            val sinW = sin(omega)
            var real = 0.0
            var imag = 0.0
            var energy = 0.0
            for (i in 0 until n) {
                val window = 0.54 - 0.46 * cos(2.0 * PI * i / (n - 1).coerceAtLeast(1))
                val v = samples[i] * window
                energy += abs(samples[i])
                val angle = omega * i
                real += v * cos(angle)
                imag -= v * sin(angle)
            }
            val mag = sqrt(real * real + imag * imag) / (n * 0.35)
            val rmsBoost = (energy / n) * 1.4
            val combined = ((mag * 0.72 + rmsBoost * 0.48).toFloat()).coerceIn(0.08f, 1.0f)
            // Smooth transitions
            val prev = smoothed[band]
            val next = if (combined > prev) {
                prev * 0.35f + combined * 0.65f
            } else {
                prev * 0.78f + combined * 0.22f
            }
            smoothed[band] = next
            next
        }
        VisualizerBridge.updateLevels(bars)
    }
}
