package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.SpatialAudioOff
import com.example.data.local.EqualizerPresetEntity
import com.example.model.AudioEffectsState
import com.example.model.EqBandInfo
import com.example.model.ReverbPreset
import com.example.ui.components.FrostedCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    effectsState: AudioEffectsState,
    customPresets: List<EqualizerPresetEntity>,
    isPlaying: Boolean,
    onToggleEq: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onSelectBuiltInPreset: (Int) -> Unit,
    onSelectCustomPreset: (EqualizerPresetEntity) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onResetFlat: () -> Unit,
    onVolumeBoostChange: (Boolean, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onSelectReverbPreset: (ReverbPreset) -> Unit,
    onStartCalibrationTone: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    val displayBands = if (effectsState.bands.size == 10) {
        effectsState.bands
    } else {
        listOf(
            EqBandInfo(0, 31, 0, -1500, 1500),
            EqBandInfo(1, 62, 0, -1500, 1500),
            EqBandInfo(2, 125, 0, -1500, 1500),
            EqBandInfo(3, 250, 0, -1500, 1500),
            EqBandInfo(4, 500, 0, -1500, 1500),
            EqBandInfo(5, 1000, 0, -1500, 1500),
            EqBandInfo(6, 2000, 0, -1500, 1500),
            EqBandInfo(7, 4000, 0, -1500, 1500),
            EqBandInfo(8, 8000, 0, -1500, 1500),
            EqBandInfo(9, 16000, 0, -1500, 1500)
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & Booster", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = if (effectsState.sessionId > 0) {
                                "Active audio session • ${effectsState.activePresetName}"
                            } else {
                                "Start playback or calibration tone to engage DSP"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!isPlaying) {
                        OutlinedButton(
                            onClick = onStartCalibrationTone,
                            modifier = Modifier.testTag("eq_test_tone_button")
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test EQ")
                        }
                    }
                }
            }

            // Real-Time Volume Booster Card
            item {
                val boostDb = effectsState.volumeBoostMb / 100f
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("Real-Time Volume Booster", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (effectsState.volumeBoostEnabled) {
                                            "+${String.format("%.1f", boostDb)} dB Loudness Gain"
                                        } else {
                                            "Bypassed (0.0 dB)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Switch(
                                checked = effectsState.volumeBoostEnabled,
                                onCheckedChange = { enabled ->
                                    val targetMb = if (enabled && effectsState.volumeBoostMb == 0) 600 else effectsState.volumeBoostMb
                                    onVolumeBoostChange(enabled, targetMb)
                                },
                                modifier = Modifier.testTag("volume_boost_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Slider(
                            value = effectsState.volumeBoostMb.toFloat(),
                            onValueChange = { mb ->
                                val rounded = mb.roundToInt()
                                onVolumeBoostChange(rounded > 0, rounded)
                            },
                            valueRange = 0f..effectsState.maxVolumeBoostMb.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = if (effectsState.volumeBoostMb > 1000) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("volume_boost_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Off", 300 to "+3dB", 600 to "+6dB", 1000 to "+10dB", 1500 to "+15dB").forEach { (mb, label) ->
                                FilterChip(
                                    selected = (mb == 0 && !effectsState.volumeBoostEnabled) ||
                                        (effectsState.volumeBoostEnabled && effectsState.volumeBoostMb == mb),
                                    onClick = { onVolumeBoostChange(mb > 0, mb) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }

                        if (effectsState.volumeBoostEnabled && effectsState.volumeBoostMb > 1000) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "High gain active (> +10 dB). Protect hearing & speakers.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }

            // Custom Multi-Band Equalizer Card
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Custom Equalizer", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${displayBands.size}-Band Parametric Curve",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onResetFlat,
                                    modifier = Modifier.testTag("eq_reset_button")
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Flat")
                                }
                                Switch(
                                    checked = effectsState.eqEnabled,
                                    onCheckedChange = onToggleEq,
                                    modifier = Modifier.testTag("eq_master_switch")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Live Frequency Response Curve
                        EqResponseCurveCanvas(
                            bands = displayBands,
                            enabled = effectsState.eqEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 10 Vertical Faders (responsive: full-width on wide screens, scrollable 48dp touch bars on phones)
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                        ) {
                            val fitsFullWidth = maxWidth >= 500.dp
                            if (fitsFullWidth) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    displayBands.forEach { band ->
                                        EqVerticalFader(
                                            band = band,
                                            enabled = effectsState.eqEnabled,
                                            onValueChange = { level -> onBandLevelChange(band.index, level) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("eq_band_${band.index}")
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    displayBands.forEach { band ->
                                        EqVerticalFader(
                                            band = band,
                                            enabled = effectsState.eqEnabled,
                                            onValueChange = { level -> onBandLevelChange(band.index, level) },
                                            modifier = Modifier
                                                .width(48.dp)
                                                .fillMaxHeight()
                                                .testTag("eq_band_${band.index}")
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Presets Row + Save Custom
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Presets", style = MaterialTheme.typography.titleSmall)
                            AssistChip(
                                onClick = { showSaveDialog = true },
                                label = { Text("Save Custom") },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.testTag("save_eq_preset_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customPresets.forEach { custom ->
                                FilterChip(
                                    selected = effectsState.activePresetName == custom.name,
                                    onClick = { onSelectCustomPreset(custom) },
                                    label = { Text(custom.name) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Delete preset",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteCustomPreset(custom.id) }
                                        )
                                    }
                                )
                            }

                            effectsState.builtInPresets.forEachIndexed { idx, name ->
                                FilterChip(
                                    selected = effectsState.activePresetName == name,
                                    onClick = { onSelectBuiltInPreset(idx) },
                                    label = { Text(name) }
                                )
                            }
                        }
                    }
                }
            }

            // Spatial & Bass Boost Card
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Sub-Bass & Spatial Depth", style = MaterialTheme.typography.titleMedium)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Sub-Bass Boost", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${effectsState.bassBoostStrength / 10}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = effectsState.bassBoostStrength.toFloat(),
                                onValueChange = { onBassBoostChange(it.roundToInt()) },
                                valueRange = 0f..1000f,
                                enabled = effectsState.bassBoostSupported || effectsState.sessionId == 0,
                                modifier = Modifier.testTag("bass_boost_slider")
                            )
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("3D Stage Virtualizer", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${effectsState.virtualizerStrength / 10}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Slider(
                                value = effectsState.virtualizerStrength.toFloat(),
                                onValueChange = { onVirtualizerChange(it.roundToInt()) },
                                valueRange = 0f..1000f,
                                enabled = effectsState.virtualizerSupported || effectsState.sessionId == 0,
                                modifier = Modifier.testTag("virtualizer_slider")
                            )
                        }
                    }
                }
            }

            // Sound Reverb Card (Small Hall, Medium Hall, Large Hall, Plate)
            item {
                FrostedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SpatialAudioOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sound Reverb", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = effectsState.reverbPreset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Add acoustic room & hall ambience to playback",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReverbPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = effectsState.reverbPreset == preset,
                                    onClick = { onSelectReverbPreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier.testTag("reverb_preset_${preset.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Equalizer Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset name (e.g., Night Bass)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetName.isNotBlank()) {
                            onSaveCustomPreset(presetName)
                            showSaveDialog = false
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun EqResponseCurveCanvas(
    bands: List<EqBandInfo>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // 0 dB centerline + +/- guide lines
        drawLine(
            color = outline.copy(alpha = 0.5f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )
        drawLine(
            color = outline.copy(alpha = 0.25f),
            start = Offset(0f, h * 0.2f),
            end = Offset(w, h * 0.2f),
            strokeWidth = 1f
        )
        drawLine(
            color = outline.copy(alpha = 0.25f),
            start = Offset(0f, h * 0.8f),
            end = Offset(w, h * 0.8f),
            strokeWidth = 1f
        )

        if (bands.isEmpty()) return@Canvas

        val pts = bands.mapIndexed { idx, band ->
            val x = if (bands.size == 1) w / 2f else (idx.toFloat() / (bands.size - 1)) * w
            val span = (band.maxMb - band.minMb).coerceAtLeast(1).toFloat()
            val norm = ((band.levelMb - band.minMb) / span).coerceIn(0f, 1f)
            val y = h * 0.88f - norm * (h * 0.76f)
            Offset(x, y)
        }

        val curvePath = Path()
        val fillPath = Path()

        curvePath.moveTo(pts.first().x, pts.first().y)
        fillPath.moveTo(pts.first().x, h)
        fillPath.lineTo(pts.first().x, pts.first().y)

        for (i in 1 until pts.size) {
            val prev = pts[i - 1]
            val curr = pts[i]
            val cx = (prev.x + curr.x) / 2f
            curvePath.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            fillPath.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
        }
        fillPath.lineTo(pts.last().x, h)
        fillPath.close()

        val activeAlpha = if (enabled) 1f else 0.35f
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primary.copy(alpha = 0.32f * activeAlpha),
                    Color.Transparent
                )
            )
        )
        drawPath(
            path = curvePath,
            brush = Brush.horizontalGradient(
                listOf(primary.copy(alpha = activeAlpha), secondary.copy(alpha = activeAlpha))
            ),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round)
        )
        pts.forEach { pt ->
            drawCircle(
                color = primary.copy(alpha = activeAlpha),
                radius = 5.5f,
                center = pt
            )
        }
    }
}

@Composable
fun EqVerticalFader(
    band: EqBandInfo,
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (band.maxMb - band.minMb).coerceAtLeast(1).toFloat()
    val norm = ((band.levelMb - band.minMb) / span).coerceIn(0f, 1f)
    val dbText = String.format("%+.1f", band.levelMb / 100f)
    val freqText = if (band.centerFreqHz >= 1000) {
        "${String.format("%.1f", band.centerFreqHz / 1000f).removeSuffix(".0")}k"
    } else {
        "${band.centerFreqHz}"
    }

    var trackHeightPx by remember { mutableStateOf(1f) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dbText,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .width(48.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(band.minMb, band.maxMb, enabled) {
                    detectTapGestures { offset ->
                        if (!enabled) return@detectTapGestures
                        val fraction = (1f - (offset.y / trackHeightPx)).coerceIn(0f, 1f)
                        val newMb = (band.minMb + fraction * span).roundToInt()
                        onValueChange(newMb)
                    }
                }
                .pointerInput(band.minMb, band.maxMb, enabled) {
                    detectVerticalDragGestures { change, _ ->
                        if (!enabled) return@detectVerticalDragGestures
                        change.consume()
                        val fraction = (1f - (change.position.y / trackHeightPx)).coerceIn(0f, 1f)
                        val newMb = (band.minMb + fraction * span).roundToInt()
                        onValueChange(newMb)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            val activeColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val thumbY = topPad + (1f - norm) * usableH
                val zeroY = topPad + usableH * 0.5f

                // Track background
                drawLine(
                    color = trackColor,
                    start = Offset(cx, topPad),
                    end = Offset(cx, topPad + usableH),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Active fill from center 0dB line to thumb
                drawLine(
                    color = activeColor,
                    start = Offset(cx, zeroY),
                    end = Offset(cx, thumbY),
                    strokeWidth = 6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Thumb
                drawCircle(
                    color = activeColor,
                    radius = 10.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${freqText}Hz",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFontFamily,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
