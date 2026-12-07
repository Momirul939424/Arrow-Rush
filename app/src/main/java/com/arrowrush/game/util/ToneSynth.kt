package com.arrowrush.game.util

import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Generates all sounds from math (sine waves and noise): no audio files, no copyright.
 * Every function returns 16-bit mono samples at [RATE] Hz.
 */
object ToneSynth {
    const val RATE = 22050

    private fun toShorts(buf: DoubleArray, peak: Double): ShortArray {
        var max = 1e-9
        for (v in buf) {
            val a = abs(v)
            if (a > max) max = a
        }
        val g = peak / max
        return ShortArray(buf.size) { (buf[it] * g * 32767.0).toInt().coerceIn(-32767, 32767).toShort() }
    }

    /** Adds a soft bell-like note (sine + two quiet overtones) to the buffer. */
    private fun note(buf: DoubleArray, start: Int, freq: Double, durSec: Double, amp: Double, decay: Double) {
        val n = (durSec * RATE).toInt()
        for (i in 0 until n) {
            val idx = start + i
            if (idx >= buf.size) break
            val t = i.toDouble() / RATE
            val attack = minOf(1.0, i / (0.01 * RATE))
            val env = attack * exp(-decay * t)
            val s = sin(2 * PI * freq * t) + 0.3 * sin(4 * PI * freq * t) + 0.1 * sin(6 * PI * freq * t)
            buf[idx] += amp * env * s
        }
    }

    /** Arrow slides out: filtered noise that opens up. */
    fun swoosh(): ShortArray {
        val n = (0.24 * RATE).toInt()
        val buf = DoubleArray(n)
        val rnd = Random(7)
        var y = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val env = sin(PI * t).pow(1.5)
            val a = 0.04 + 0.5 * t
            y += a * ((rnd.nextDouble() * 2.0 - 1.0) - y)
            buf[i] = y * env
        }
        return toShorts(buf, 0.7)
    }

    /** Blocked arrow: short low thud. */
    fun bump(): ShortArray {
        val n = (0.2 * RATE).toInt()
        val buf = DoubleArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            buf[i] = sin(2 * PI * (140.0 * t - 150.0 * t * t)) * exp(-18.0 * t)
        }
        return toShorts(buf, 0.9)
    }

    fun click(): ShortArray {
        val n = (0.05 * RATE).toInt()
        val buf = DoubleArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            buf[i] = sin(2 * PI * 1500.0 * t) * exp(-90.0 * t)
        }
        return toShorts(buf, 0.5)
    }

    /** Star pop: quick rising blip. */
    fun pop(): ShortArray {
        val n = (0.1 * RATE).toInt()
        val buf = DoubleArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            buf[i] = sin(2 * PI * (700.0 * t + 2000.0 * t * t)) * sin(PI * i / n)
        }
        return toShorts(buf, 0.6)
    }

    /** Praise ding. */
    fun ding(): ShortArray {
        val buf = DoubleArray((0.4 * RATE).toInt())
        note(buf, 0, 1318.5, 0.35, 1.0, 9.0)
        return toShorts(buf, 0.6)
    }

    /** Level cleared: happy rising arpeggio. */
    fun win(): ShortArray {
        val buf = DoubleArray((0.9 * RATE).toInt())
        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        for (k in freqs.indices) {
            note(buf, (k * 0.11 * RATE).toInt(), freqs[k], 0.45, 1.0, 6.0)
        }
        return toShorts(buf, 0.7)
    }

    /** Level failed: sad falling notes. */
    fun fail(): ShortArray {
        val buf = DoubleArray((0.8 * RATE).toInt())
        val freqs = doubleArrayOf(392.0, 329.63, 261.63)
        for (k in freqs.indices) {
            note(buf, (k * 0.16 * RATE).toInt(), freqs[k], 0.4, 1.0, 7.0)
        }
        return toShorts(buf, 0.7)
    }

    /** 16 second calm background loop (pentatonic notes over a slow bass). */
    fun music(): ShortArray {
        val seconds = 16
        val buf = DoubleArray(seconds * RATE)
        val bass = doubleArrayOf(130.81, 110.0, 87.31, 98.0)
        for (k in bass.indices) {
            note(buf, k * 4 * RATE, bass[k], 4.2, 0.5, 0.15)
        }
        val scale = doubleArrayOf(261.63, 293.66, 329.63, 392.0, 440.0, 523.25)
        val rnd = Random(2026)
        for (k in 0 until seconds) {
            if (rnd.nextInt(4) == 0) continue
            val f = scale[rnd.nextInt(scale.size)]
            note(buf, k * RATE, f, 1.6, 0.35, 2.2)
        }
        val fade = (0.1 * RATE).toInt()
        for (i in 0 until fade) {
            val g = i.toDouble() / fade
            buf[i] *= g
            buf[buf.size - 1 - i] *= g
        }
        return toShorts(buf, 0.35)
    }

    /** Wraps samples in a minimal WAV file (16-bit PCM, mono). */
    fun wavBytes(samples: ShortArray, rate: Int = RATE): ByteArray {
        val dataLen = samples.size * 2
        val out = ByteArray(44 + dataLen)

        fun putInt(off: Int, v: Int) {
            out[off] = (v and 0xFF).toByte()
            out[off + 1] = ((v shr 8) and 0xFF).toByte()
            out[off + 2] = ((v shr 16) and 0xFF).toByte()
            out[off + 3] = ((v shr 24) and 0xFF).toByte()
        }

        fun putShort(off: Int, v: Int) {
            out[off] = (v and 0xFF).toByte()
            out[off + 1] = ((v shr 8) and 0xFF).toByte()
        }

        fun putText(off: Int, s: String) {
            for (i in s.indices) out[off + i] = s[i].code.toByte()
        }

        putText(0, "RIFF")
        putInt(4, 36 + dataLen)
        putText(8, "WAVE")
        putText(12, "fmt ")
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, rate)
        putInt(28, rate * 2)
        putShort(32, 2)
        putShort(34, 16)
        putText(36, "data")
        putInt(40, dataLen)
        for (i in samples.indices) putShort(44 + i * 2, samples[i].toInt())
        return out
    }
}
