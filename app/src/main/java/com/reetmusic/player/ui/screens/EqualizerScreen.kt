package com.reetmusic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reetmusic.player.data.model.EqualizerPreset
import com.reetmusic.player.data.model.EqualizerState
import com.reetmusic.player.ui.components.GlassCard
import com.reetmusic.player.ui.components.GlassIconButton
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    state: EqualizerState,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassPalette = LocalReetGlassPalette.current

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = ReetColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Equalizer & DSP", style = MaterialTheme.typography.titleLarge, color = ReetColors.TextPrimary)
                Text("Shape your offline sound signature", style = MaterialTheme.typography.bodyMedium, color = ReetColors.TextSecondary)
            }
            Switch(
                checked = state.enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ReetColors.DeepNavy,
                    checkedTrackColor = glassPalette.accent
                )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Presets Card
            item {
                GlassCard(highlighted = state.enabled, shape = RoundedCornerShape(22.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = glassPalette.accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Preset Modes", style = MaterialTheme.typography.titleMedium, color = ReetColors.TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EqualizerPreset.entries.forEach { preset ->
                                val selected = state.preset == preset
                                Surface(
                                    onClick = { onSelectPreset(preset) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) glassPalette.accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) glassPalette.accent else ReetColors.GlassBorder
                                    )
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) glassPalette.accent else ReetColors.TextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Frequency Bands
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Frequency Bands", style = MaterialTheme.typography.titleMedium, color = ReetColors.TextPrimary)
                        state.bands.forEach { band ->
                            val freqText = if (band.centerFreqHz >= 1000) {
                                String.format("%.1f kHz", band.centerFreqHz / 1000f)
                            } else {
                                "${band.centerFreqHz} Hz"
                            }
                            val dbText = String.format("%+.1f dB", band.levelMillibels / 100f)

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(freqText, style = MaterialTheme.typography.labelMedium, color = ReetColors.TextSecondary)
                                    Text(dbText, style = MaterialTheme.typography.labelMedium, color = glassPalette.accent)
                                }
                                Slider(
                                    value = band.levelMillibels.toFloat(),
                                    onValueChange = { onBandLevelChange(band.index, it.toInt()) },
                                    valueRange = band.minMillibels.toFloat()..band.maxMillibels.toFloat(),
                                    enabled = state.enabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = glassPalette.accent,
                                        activeTrackColor = glassPalette.accent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Bass Boost & Virtualizer
            item {
                GlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Acoustic Enhancement", style = MaterialTheme.typography.titleMedium, color = ReetColors.TextPrimary)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Bass Boost", style = MaterialTheme.typography.bodyLarge, color = ReetColors.TextPrimary)
                                Text("${state.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = glassPalette.accent)
                            }
                            Slider(
                                value = state.bassBoostStrength.toFloat(),
                                onValueChange = { onBassBoostChange(it.toInt()) },
                                valueRange = 0f..1000f,
                                enabled = state.enabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = glassPalette.accent,
                                    activeTrackColor = glassPalette.accent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                                )
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Spatial Virtualizer", style = MaterialTheme.typography.bodyLarge, color = ReetColors.TextPrimary)
                                Text("${state.virtualizerStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = glassPalette.accent)
                            }
                            Slider(
                                value = state.virtualizerStrength.toFloat(),
                                onValueChange = { onVirtualizerChange(it.toInt()) },
                                valueRange = 0f..1000f,
                                enabled = state.enabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = glassPalette.accent,
                                    activeTrackColor = glassPalette.accent,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
