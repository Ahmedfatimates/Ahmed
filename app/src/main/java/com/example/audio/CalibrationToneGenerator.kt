package com.example.audio

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object CalibrationToneGenerator {

    fun ensureCalibrationWavUri(context: Context): Uri {
        val outFile = File(context.cacheDir, "pulsewave_calibration_loop.wav")
        if (!outFile.exists() || outFile.length() < 1024L) {
            generateSynthBeatWav(outFile)
        }
        return Uri.fromFile(outFile)
    }

    private fun generateSynthBeatWav(file: File) {
        val sampleRate = 44100
        val durationSec = 16
        val numSamples = sampleRate * durationSec
        val numChannels = 2
        val bitsPerSample = 16
        val dataSize = numSamples * numChannels * (bitsPerSample / 8)

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1) // PCM
            putShort(numChannels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * numChannels * bitsPerSample / 8)
            putShort((numChannels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray())
            putInt(dataSize)
        }

        // 120 BPM warm harmonic synth + deep sub kick pulse for testing EQ bands & beat visualizer
        val chords = arrayOf(
            doubleArrayOf(110.0, 220.0, 261.63, 329.63, 440.0, 659.25), // Am7
            doubleArrayOf(87.31, 174.61, 220.0, 261.63, 349.23, 523.25), // Fmaj7
            doubleArrayOf(130.81, 261.63, 329.63, 392.0, 493.88, 783.99), // Cmaj7
            doubleArrayOf(98.0, 196.0, 246.94, 293.66, 392.0, 587.33) // G6
        )

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            val chunkSamples = 4096
            val buf = ByteBuffer.allocate(chunkSamples * 4).order(ByteOrder.LITTLE_ENDIAN)
            val beatLenSec = 0.5 // 120 BPM

            var i = 0
            while (i < numSamples) {
                buf.clear()
                val end = minOf(numSamples, i + chunkSamples)
                for (s in i until end) {
                    val t = s.toDouble() / sampleRate
                    val chordIdx = ((t / 4.0).toInt()) % chords.size
                    val freqs = chords[chordIdx]

                    val beatPhase = (t % beatLenSec)
                    val kickEnv = exp(-beatPhase * 11.0)
                    val kickFreq = 48.0 + 90.0 * exp(-beatPhase * 28.0)
                    val kick = sin(2.0 * PI * kickFreq * beatPhase) * kickEnv * 0.45

                    var pad = 0.0
                    for (fIdx in freqs.indices) {
                        val detune = if (fIdx % 2 == 0) 0.998 else 1.002
                        pad += sin(2.0 * PI * freqs[fIdx] * detune * t) * (0.09 / (1.0 + fIdx * 0.15))
                    }
                    // Gentle shimmer on off-beats
                    val shimmerPhase = ((t + 0.25) % beatLenSec)
                    val shimmerEnv = exp(-shimmerPhase * 16.0)
                    val shimmer = sin(2.0 * PI * freqs.last() * 2.0 * t) * shimmerEnv * 0.08

                    val left = ((kick + pad * 0.9 + shimmer) * 0.72).coerceIn(-0.98, 0.98)
                    val right = ((kick + pad * 1.05 - shimmer * 0.8) * 0.72).coerceIn(-0.98, 0.98)
                    buf.putShort((left * 32767.0).toInt().toShort())
                    buf.putShort((right * 32767.0).toInt().toShort())
                }
                fos.write(buf.array(), 0, buf.position())
                i = end
            }
        }
    }
}
