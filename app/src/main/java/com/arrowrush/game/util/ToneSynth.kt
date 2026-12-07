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

    // ------------------------------------------------------------------ music
    //
    // An original, slow, warm ambient loop: soft pads, a deep bass, gentle bell notes and
    // a soft echo. 70 BPM, C major, 16 bars (about 55 seconds). The loop is circular, so the
    // end flows into the start without a click.

    const val BPM = 70
    private const val BEAT = RATE * 60 / BPM
    private const val BAR = BEAT * 4
    private const val BARS = 16

    /** Number of samples in one music loop. */
    const val MUSIC_SAMPLES = BAR * BARS

    private class Chord(val bass: Int, val pad: IntArray)

    private val CHORDS = mapOf(
        "Cmaj9" to Chord(36, intArrayOf(55, 59, 62, 64)),
        "G6" to Chord(43, intArrayOf(59, 62, 64, 67)),
        "Am9" to Chord(45, intArrayOf(55, 60, 64, 71)),
        "Fmaj7" to Chord(41, intArrayOf(57, 60, 64, 69)),
        "Em7" to Chord(40, intArrayOf(55, 59, 62, 67)),
        "Am7" to Chord(45, intArrayOf(55, 60, 64, 67)),
        "G" to Chord(43, intArrayOf(55, 59, 62, 67)),
        "CE" to Chord(40, intArrayOf(55, 60, 64, 71))
    )

    private val PROG = arrayOf(
        "Cmaj9", "G6", "Am9", "Fmaj7", "Cmaj9", "G6", "Am9", "Fmaj7",
        "Fmaj7", "CE", "Am9", "G6", "Fmaj7", "G", "Am7", "G6"
    )

    private fun mtof(m: Int): Double = 440.0 * 2.0.pow((m - 69) / 12.0)

    private fun smooth(x: Double): Double {
        val c = if (x < 0.0) 0.0 else if (x > 1.0) 1.0 else x
        return c * c * (3.0 - 2.0 * c)
    }

    private fun wrap(i: Int): Int {
        var k = i % MUSIC_SAMPLES
        if (k < 0) k += MUSIC_SAMPLES
        return k
    }

    /** Warm pad: two slightly detuned sines plus a quiet sub-octave, slow fade in/out. */
    private fun addPad(buf: DoubleArray, start: Int, freq: Double, amp: Double) {
        val len = BAR + RATE
        val lenSec = len.toDouble() / RATE
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val env = smooth(t / 1.0) * smooth((lenSec - t) / 1.0)
            val w = 0.5 * (sin(2.0 * PI * freq * 0.997 * t) + sin(2.0 * PI * freq * 1.003 * t)) +
                0.10 * sin(PI * freq * t)
            buf[wrap(start - RATE / 2 + i)] += amp * env * w
        }
    }

    private fun addBass(buf: DoubleArray, start: Int, freq: Double, amp: Double) {
        val len = BAR + RATE / 2
        val lenSec = len.toDouble() / RATE
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val env = smooth(t / 0.15) * smooth((lenSec - t) / 0.5)
            val w = sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)
            buf[wrap(start + i)] += amp * env * w
        }
    }

    /** Soft low heartbeat on the beat. */
    private fun addThump(buf: DoubleArray, start: Int, freq: Double, amp: Double) {
        val len = (0.6 * RATE).toInt()
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            buf[wrap(start + i)] += amp * sin(2.0 * PI * freq * t) * exp(-6.0 * t) * smooth(t / 0.004)
        }
    }

    /** Gentle bell / marimba-like note. */
    private fun addBell(buf: DoubleArray, start: Int, freq: Double, amp: Double) {
        val len = (3.0 * RATE).toInt()
        for (i in 0 until len) {
            val t = i.toDouble() / RATE
            val e = exp(-2.0 * t)
            val w = e * (sin(2.0 * PI * freq * t) + 0.35 * e * sin(4.0 * PI * freq * t))
            buf[wrap(start + i)] += amp * smooth(t / 0.005) * w
        }
    }

    private fun echo(src: DoubleArray, dst: DoubleArray, delay: Int, gain: Double) {
        val n = src.size
        for (i in 0 until n) {
            dst[i] += gain * src[(i - delay + n) % n]
        }
    }

    /** Calm, deep and warm background loop, [MUSIC_SAMPLES] samples long. */
    fun music(): ShortArray {
        val main = DoubleArray(MUSIC_SAMPLES)
        val bells = DoubleArray(MUSIC_SAMPLES)

        for (bar in PROG.indices) {
            val chord = CHORDS[PROG[bar]] ?: continue
            val s = bar * BAR
            for (m in chord.pad) addPad(main, s, mtof(m), 0.22)
            addBass(main, s, mtof(chord.bass), 0.32)
            addThump(main, s, mtof(chord.bass), 0.20)
            addThump(main, s + 2 * BEAT, mtof(chord.bass), 0.10)
        }

        // Soft melody: chord tones and a pentatonic scale, always moving to a nearby note.
        val rnd = Random(2027L)
        val penta = intArrayOf(72, 74, 76, 79, 81)
        var last = 76
        for (bar in PROG.indices) {
            val chord = CHORDS[PROG[bar]] ?: continue
            val pool = IntArray(chord.pad.size + penta.size)
            for (i in chord.pad.indices) pool[i] = chord.pad[i] + 12
            for (i in penta.indices) pool[chord.pad.size + i] = penta[i]
            for (slot in 0 until 8) {
                val p = if (slot % 2 == 0) 0.75 else 0.35
                if (rnd.nextDouble() >= p) continue
                var best = -1
                var bd = 999
                for (k in 0 until 3) {
                    val c = pool[rnd.nextInt(pool.size)]
                    val d = abs(c - last)
                    if (d < bd) {
                        bd = d
                        best = c
                    }
                }
                last = best
                val amp = 0.22 + 0.16 * rnd.nextDouble()
                addBell(bells, bar * BAR + slot * BEAT / 2, mtof(best), amp)
            }
        }

        // Dreamy echo on the bells only (keeps the bass clean).
        val wet = bells.copyOf()
        echo(bells, wet, BEAT * 3 / 4, 0.35)
        echo(bells, wet, BEAT * 3 / 2, 0.22)
        echo(bells, wet, 8158, 0.14)
        for (i in main.indices) main[i] += wet[i]

        // Warm low-pass (two passes: the second starts from the end state, so the loop is seamless).
        val a = 1.0 - exp(-2.0 * PI * 1800.0 / RATE)
        var y = 0.0
        for (pass in 0..1) {
            for (i in main.indices) {
                y += a * (main[i] - y)
                wet[i] = y
            }
        }
        return toShorts(wet, 0.5)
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
