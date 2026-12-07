package com.arrowrush.game.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneSynthTest {

    private fun peak(s: ShortArray): Int {
        var m = 0
        for (v in s) {
            val a = Math.abs(v.toInt())
            if (a > m) m = a
        }
        return m
    }

    @Test
    fun everySoundHasSamplesAndIsNotSilent() {
        val all = listOf(
            ToneSynth.swoosh(), ToneSynth.bump(), ToneSynth.click(), ToneSynth.pop(),
            ToneSynth.ding(), ToneSynth.win(), ToneSynth.fail()
        )
        for (s in all) {
            assertTrue(s.size > 100)
            assertTrue(peak(s) > 1000)
        }
    }

    @Test
    fun musicIsSixteenSecondsAndQuieterThanEffects() {
        val m = ToneSynth.music()
        assertEquals(16 * ToneSynth.RATE, m.size)
        assertTrue(peak(m) in 1000..14000)
    }

    @Test
    fun soundsAreDeterministic() {
        assertTrue(ToneSynth.swoosh().contentEquals(ToneSynth.swoosh()))
        assertTrue(ToneSynth.music().contentEquals(ToneSynth.music()))
    }

    @Test
    fun wavHeaderIsCorrect() {
        val samples = ShortArray(100) { (it * 100).toShort() }
        val w = ToneSynth.wavBytes(samples)
        assertEquals(44 + 200, w.size)
        assertEquals("RIFF", String(w, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(w, 8, 4, Charsets.US_ASCII))
        assertEquals("data", String(w, 36, 4, Charsets.US_ASCII))
        // sample #1 = 100 stored little endian at offset 46
        assertEquals(100, (w[46].toInt() and 0xFF) or (w[47].toInt() shl 8))
    }
}
