package com.example.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import com.example.model.AudioEffectsState
import com.example.model.EqBandInfo
import com.example.model.ReverbPreset
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AudioEffectsController {

    val TEN_BAND_FREQUENCIES_HZ = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null

    private var currentSessionId: Int = 0
    private var savedBandLevels: List<Int> = List(TEN_BAND_FREQUENCIES_HZ.size) { 0 }
    private var savedEqEnabled: Boolean = true
    private var savedPresetName: String = "Flat"
    private var savedBoostEnabled: Boolean = false
    private var savedBoostMb: Int = 0
    private var savedBassStrength: Int = 0
    private var savedVirtualizerStrength: Int = 0
    private var savedReverbPreset: ReverbPreset = ReverbPreset.OFF

    private var eqMinMb: Int = -1500
    private var eqMaxMb: Int = 1500

    private val _state = MutableStateFlow(
        AudioEffectsState(
            bands = buildTenBandInfos(savedBandLevels, eqMinMb, eqMaxMb)
        )
    )
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun attachToAudioSession(sessionId: Int) {
        if (sessionId <= 0 || sessionId == currentSessionId) return
        releaseEffects()
        currentSessionId = sessionId

        var eqSupported = false
        val presetsList = mutableListOf<String>()

        try {
            val eq = Equalizer(0, sessionId)
            equalizer = eq
            eqSupported = true
            val range = eq.bandLevelRange
            eqMinMb = range[0].toInt()
            eqMaxMb = range[1].toInt()

            val presetCount = eq.numberOfPresets.toInt()
            for (p in 0 until presetCount) {
                presetsList.add(eq.getPresetName(p.toShort()))
            }
            eq.enabled = savedEqEnabled
            applyTenBandsToHardware(eq, savedBandLevels)
        } catch (_: Throwable) {
            equalizer = null
            eqSupported = false
        }

        try {
            val enhancer = LoudnessEnhancer(sessionId)
            enhancer.setTargetGain(if (savedBoostEnabled) savedBoostMb else 0)
            enhancer.enabled = savedBoostEnabled
            loudnessEnhancer = enhancer
        } catch (_: Throwable) {
            loudnessEnhancer = null
        }

        var bassSupported = false
        try {
            val bb = BassBoost(0, sessionId)
            if (bb.strengthSupported) {
                bb.setStrength(savedBassStrength.toShort())
                bb.enabled = savedBassStrength > 0
                bassBoost = bb
                bassSupported = true
            } else {
                bb.release()
            }
        } catch (_: Throwable) {
            bassBoost = null
        }

        var virtSupported = false
        try {
            val virt = Virtualizer(0, sessionId)
            if (virt.strengthSupported) {
                virt.setStrength(savedVirtualizerStrength.toShort())
                virt.enabled = savedVirtualizerStrength > 0
                virtualizer = virt
                virtSupported = true
            } else {
                virt.release()
            }
        } catch (_: Throwable) {
            virtualizer = null
        }

        var reverbSupported = false
        var reverbAuxId = 0
        try {
            val reverb = PresetReverb(0, 0)
            reverb.preset = savedReverbPreset.androidPreset
            reverb.enabled = savedReverbPreset != ReverbPreset.OFF
            presetReverb = reverb
            reverbSupported = true
            reverbAuxId = reverb.id
        } catch (_: Throwable) {
            presetReverb = null
        }

        val bandsList = buildTenBandInfos(savedBandLevels, eqMinMb, eqMaxMb)
        _state.value = AudioEffectsState(
            sessionId = sessionId,
            eqSupported = eqSupported,
            eqEnabled = savedEqEnabled,
            bands = bandsList,
            builtInPresets = presetsList,
            activePresetName = savedPresetName,
            volumeBoostEnabled = savedBoostEnabled,
            volumeBoostMb = savedBoostMb,
            bassBoostSupported = bassSupported,
            bassBoostStrength = savedBassStrength,
            virtualizerSupported = virtSupported,
            virtualizerStrength = savedVirtualizerStrength,
            reverbSupported = reverbSupported,
            reverbPreset = savedReverbPreset,
            reverbAuxEffectId = reverbAuxId
        )
    }

    fun restorePersistedSettings(
        eqEnabled: Boolean,
        bandLevelsMb: List<Int>,
        presetName: String,
        boostEnabled: Boolean,
        boostMb: Int,
        bassStrength: Int,
        virtualizerStrength: Int,
        reverbPreset: ReverbPreset = ReverbPreset.OFF
    ) {
        savedEqEnabled = eqEnabled
        savedBandLevels = normalizeToTenBands(bandLevelsMb, eqMinMb, eqMaxMb)
        savedPresetName = presetName
        savedBoostEnabled = boostEnabled
        savedBoostMb = boostMb.coerceIn(0, 1500)
        savedBassStrength = bassStrength.coerceIn(0, 1000)
        savedVirtualizerStrength = virtualizerStrength.coerceIn(0, 1000)
        savedReverbPreset = reverbPreset

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = savedEqEnabled
                applyTenBandsToHardware(eq, savedBandLevels)
            }
        }

        _state.value = _state.value.copy(
            eqEnabled = savedEqEnabled,
            bands = buildTenBandInfos(savedBandLevels, eqMinMb, eqMaxMb),
            activePresetName = savedPresetName
        )

        applyVolumeBoost(savedBoostEnabled, savedBoostMb)
        setBassBoost(savedBassStrength)
        setVirtualizer(savedVirtualizerStrength)
        setReverbPreset(savedReverbPreset)
    }

    fun setEqEnabled(enabled: Boolean) {
        savedEqEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
        _state.value = _state.value.copy(eqEnabled = enabled)
    }

    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val bands = _state.value.bands.toMutableList()
        if (bandIndex !in bands.indices) return
        val clamped = levelMb.coerceIn(bands[bandIndex].minMb, bands[bandIndex].maxMb)
        bands[bandIndex] = bands[bandIndex].copy(levelMb = clamped)
        savedBandLevels = bands.map { it.levelMb }
        savedPresetName = "Custom"
        equalizer?.let { eq ->
            runCatching { applyTenBandsToHardware(eq, savedBandLevels) }
        }
        _state.value = _state.value.copy(
            bands = bands,
            activePresetName = "Custom"
        )
    }

    fun applyBuiltInPreset(presetIndex: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.usePreset(presetIndex.toShort())
            val presetName = eq.getPresetName(presetIndex.toShort())
            val hwCount = eq.numberOfBands.toInt()
            val hwFreqsAndLevels = (0 until hwCount).map { idx ->
                val band = idx.toShort()
                (eq.getCenterFreq(band) / 1000).coerceAtLeast(20) to eq.getBandLevel(band).toInt()
            }
            val interpolatedTen = TEN_BAND_FREQUENCIES_HZ.map { targetFreq ->
                interpolateFromHardwareBands(targetFreq, hwFreqsAndLevels, eqMinMb, eqMaxMb)
            }
            savedBandLevels = interpolatedTen
            savedPresetName = presetName
            _state.value = _state.value.copy(
                bands = buildTenBandInfos(interpolatedTen, eqMinMb, eqMaxMb),
                activePresetName = presetName
            )
        }
    }

    fun applyCustomLevels(presetName: String, levelsMb: List<Int>) {
        savedPresetName = presetName
        val normalized = normalizeToTenBands(levelsMb, eqMinMb, eqMaxMb)
        savedBandLevels = normalized
        equalizer?.let { eq ->
            runCatching { applyTenBandsToHardware(eq, normalized) }
        }
        _state.value = _state.value.copy(
            bands = buildTenBandInfos(normalized, eqMinMb, eqMaxMb),
            activePresetName = presetName
        )
    }

    fun applyVolumeBoost(enabled: Boolean, boostMb: Int) {
        savedBoostEnabled = enabled
        savedBoostMb = boostMb.coerceIn(0, _state.value.maxVolumeBoostMb)
        runCatching {
            loudnessEnhancer?.let { enhancer ->
                enhancer.setTargetGain(if (enabled) savedBoostMb else 0)
                enhancer.enabled = enabled
            }
        }
        _state.value = _state.value.copy(
            volumeBoostEnabled = enabled,
            volumeBoostMb = savedBoostMb
        )
    }

    fun setBassBoost(strength: Int) {
        savedBassStrength = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.let { bb ->
                bb.setStrength(savedBassStrength.toShort())
                bb.enabled = savedBassStrength > 0
            }
        }
        _state.value = _state.value.copy(bassBoostStrength = savedBassStrength)
    }

    fun setVirtualizer(strength: Int) {
        savedVirtualizerStrength = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.let { virt ->
                virt.setStrength(savedVirtualizerStrength.toShort())
                virt.enabled = savedVirtualizerStrength > 0
            }
        }
        _state.value = _state.value.copy(virtualizerStrength = savedVirtualizerStrength)
    }

    fun setReverbPreset(preset: ReverbPreset) {
        savedReverbPreset = preset
        runCatching {
            presetReverb?.let { rev ->
                rev.preset = preset.androidPreset
                rev.enabled = preset != ReverbPreset.OFF
            }
        }
        _state.value = _state.value.copy(reverbPreset = preset)
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        loudnessEnhancer = null
        bassBoost = null
        virtualizer = null
        presetReverb = null
        currentSessionId = 0
    }

    private fun buildTenBandInfos(levels: List<Int>, minMb: Int, maxMb: Int): List<EqBandInfo> {
        return TEN_BAND_FREQUENCIES_HZ.mapIndexed { idx, freq ->
            EqBandInfo(
                index = idx,
                centerFreqHz = freq,
                levelMb = levels.getOrElse(idx) { 0 }.coerceIn(minMb, maxMb),
                minMb = minMb,
                maxMb = maxMb
            )
        }
    }

    private fun normalizeToTenBands(levels: List<Int>, minMb: Int, maxMb: Int): List<Int> {
        if (levels.size == TEN_BAND_FREQUENCIES_HZ.size) {
            return levels.map { it.coerceIn(minMb, maxMb) }
        }
        if (levels.isEmpty()) {
            return List(TEN_BAND_FREQUENCIES_HZ.size) { 0 }
        }
        // Smoothly resample legacy 5-band (or N-band) saved presets to 10 bands
        return TEN_BAND_FREQUENCIES_HZ.indices.map { i ->
            val pos = i.toFloat() * (levels.size - 1).coerceAtLeast(0) / (TEN_BAND_FREQUENCIES_HZ.size - 1)
            val lo = pos.toInt().coerceIn(0, levels.lastIndex)
            val hi = (lo + 1).coerceIn(0, levels.lastIndex)
            val frac = pos - lo
            val lerped = levels[lo] * (1f - frac) + levels[hi] * frac
            lerped.roundToInt().coerceIn(minMb, maxMb)
        }
    }

    private fun applyTenBandsToHardware(eq: Equalizer, tenBandLevels: List<Int>) {
        val hwCount = eq.numberOfBands.toInt()
        if (hwCount <= 0) return
        val range = eq.bandLevelRange
        val minMb = range[0].toInt()
        val maxMb = range[1].toInt()
        for (h in 0 until hwCount) {
            val band = h.toShort()
            val hwFreq = (eq.getCenterFreq(band) / 1000).coerceAtLeast(20)
            val mapped = interpolateToHardwareBand(hwFreq, tenBandLevels, minMb, maxMb)
            eq.setBandLevel(band, mapped.toShort())
        }
    }

    internal fun interpolateToHardwareBand(
        hwFreqHz: Int,
        tenBandLevels: List<Int>,
        minMb: Int,
        maxMb: Int
    ): Int {
        val logHw = ln(hwFreqHz.toDouble().coerceAtLeast(20.0)) / ln(2.0)
        var weightedSum = 0.0
        var totalWeight = 0.0
        val sigma = 0.95
        TEN_BAND_FREQUENCIES_HZ.forEachIndexed { idx, freqHz ->
            val logBand = ln(freqHz.toDouble()) / ln(2.0)
            val diff = logHw - logBand
            val weight = exp(-(diff * diff) / (2.0 * sigma * sigma))
            weightedSum += weight * tenBandLevels.getOrElse(idx) { 0 }
            totalWeight += weight
        }
        val result = if (totalWeight > 0.0) (weightedSum / totalWeight).roundToInt() else 0
        return result.coerceIn(minMb, maxMb)
    }

    private fun interpolateFromHardwareBands(
        targetFreqHz: Int,
        hwBands: List<Pair<Int, Int>>,
        minMb: Int,
        maxMb: Int
    ): Int {
        if (hwBands.isEmpty()) return 0
        val logTarget = ln(targetFreqHz.toDouble().coerceAtLeast(20.0)) / ln(2.0)
        var weightedSum = 0.0
        var totalWeight = 0.0
        val sigma = 1.0
        hwBands.forEach { (freqHz, level) ->
            val logHw = ln(freqHz.toDouble().coerceAtLeast(20.0)) / ln(2.0)
            val diff = logTarget - logHw
            val weight = exp(-(diff * diff) / (2.0 * sigma * sigma))
            weightedSum += weight * level
            totalWeight += weight
        }
        val result = if (totalWeight > 0.0) (weightedSum / totalWeight).roundToInt() else 0
        return result.coerceIn(minMb, maxMb)
    }
}
