package com.tt990.launcher.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.view.KeyEvent
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Key-press sounds, synthesised on the phone (no audio files, nothing downloaded).
 * Each set gives every key its own sound. Sounds are written once as small WAVs in the
 * cache and played through SoundPool on the system (sonification) volume.
 */
class KeySounds(private val ctx: Context) {

    companion object {
        val NAMES = listOf("Off", "Keypad", "Beep", "Chiptune", "Bubble", "Click")
        private const val SR = 22050
        private val KEYS = listOf("0", "1", "2", "3", "4", "5", "6", "7", "8", "9",
            "star", "pound", "up", "down", "left", "right", "ok", "soft")
    }

    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()

    /** "set:key" -> sound id. */
    private val ids = HashMap<String, Int>()
    private val loaded = HashSet<Int>()
    /** Sound to play as soon as it has loaded (used for the settings preview). */
    private var waiting = -1

    init {
        pool.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) loaded += id
            if (id == waiting) { waiting = -1; pool.play(id, 1f, 1f, 1, 0, 1f) }
        }
    }

    fun release() = pool.release()

    /** Makes sure all sounds of [set] are generated and loading. */
    fun prepare(set: Int) {
        if (set <= 0 || set >= NAMES.size) return
        for (k in KEYS) {
            val key = "$set:$k"
            if (key in ids) continue
            val f = File(ctx.cacheDir, "ks_v1_${set}_$k.wav")
            if (!f.exists()) writeWav(f, synth(set, k))
            ids[key] = pool.load(f.path, 1)
        }
    }

    /** Plays the sound of [keyCode] in [set]. [whenReady]: if not loaded yet, play once it is. */
    fun play(set: Int, keyCode: Int, whenReady: Boolean = false) {
        if (set <= 0) return
        val k = keyName(keyCode) ?: return
        prepare(set)
        val id = ids["$set:$k"] ?: return
        if (id in loaded) pool.play(id, 1f, 1f, 1, 0, 1f)
        else if (whenReady) waiting = id
    }

    private fun keyName(keyCode: Int): String? = when (keyCode) {
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> (keyCode - KeyEvent.KEYCODE_0).toString()
        KeyEvent.KEYCODE_STAR -> "star"
        KeyEvent.KEYCODE_POUND -> "pound"
        KeyEvent.KEYCODE_DPAD_UP -> "up"
        KeyEvent.KEYCODE_DPAD_DOWN -> "down"
        KeyEvent.KEYCODE_DPAD_LEFT -> "left"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> "ok"
        KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_SOFT_RIGHT -> "soft"
        else -> null
    }

    // ---- synthesis ----------------------------------------------------------------------

    private fun midi(n: Double) = 440.0 * 2.0.pow((n - 69) / 12)

    /** Pentatonic note number for a digit key (1 = lowest ... 9, then 0 on top). */
    private fun digitNote(k: String, base: Int): Double {
        val steps = intArrayOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21)
        val i = if (k == "0") 9 else k.toInt() - 1
        return (base + steps[i]).toDouble()
    }

    private fun synth(set: Int, k: String): FloatArray = when (set) {
        1 -> dtmf(k)
        2 -> tone(listOf(1200.0), 0.05, square = 0.2)
        3 -> chip(k)
        4 -> bubble(k)
        else -> click(k)
    }

    private fun dtmf(k: String): FloatArray {
        val row = doubleArrayOf(697.0, 770.0, 852.0, 941.0)
        val col = doubleArrayOf(1209.0, 1336.0, 1477.0, 1633.0)
        val (r, c) = when (k) {
            "1" -> 0 to 0; "2" -> 0 to 1; "3" -> 0 to 2; "up" -> 0 to 3
            "4" -> 1 to 0; "5" -> 1 to 1; "6" -> 1 to 2; "down" -> 1 to 3
            "7" -> 2 to 0; "8" -> 2 to 1; "9" -> 2 to 2; "left", "right" -> 2 to 3
            "star" -> 3 to 0; "0" -> 3 to 1; "pound" -> 3 to 2; "ok" -> 3 to 3
            else -> 3 to 2   // soft keys: the # tone
        }
        return tone(listOf(row[r], col[c]), 0.09)
    }

    private fun chip(k: String): FloatArray = when (k) {
        "ok" -> notes(listOf(72.0, 76.0, 79.0), 0.03)            // C E G up
        "soft" -> notes(listOf(79.0, 72.0), 0.035)                // G C down
        "up" -> notes(listOf(84.0, 88.0), 0.025)
        "down" -> notes(listOf(88.0, 84.0), 0.025)
        "left", "right" -> notes(listOf(86.0), 0.035)
        "star" -> notes(listOf(96.0), 0.04)
        "pound" -> notes(listOf(60.0), 0.05)
        else -> notes(listOf(digitNote(k, 72)), 0.06)
    }

    /** Square-wave notes (12.5% duty, NES-ish), one after another. */
    private fun notes(ns: List<Double>, each: Double): FloatArray {
        val per = (SR * each).toInt()
        val out = FloatArray(per * ns.size)
        ns.forEachIndexed { j, n ->
            val f = midi(n)
            for (i in 0 until per) {
                val t = i.toDouble() / SR
                val ph = (t * f) % 1.0
                val v = if (ph < 0.25) 1.0 else -1.0
                val env = exp(-t * 18) * fade(i, per)
                out[j * per + i] = (v * env * 0.22).toFloat()
            }
        }
        return out
    }

    private fun bubble(k: String): FloatArray {
        val n = when (k) {
            "ok" -> 81.0; "soft" -> 64.0; "up" -> 79.0; "down" -> 74.0; "left", "right" -> 76.0
            "star" -> 86.0; "pound" -> 62.0
            else -> digitNote(k, 64)
        }
        val f0 = midi(n)
        val len = (SR * 0.08).toInt()
        val out = FloatArray(len)
        var ph = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val f = f0 * (1 + 0.9 * (1 - exp(-t * 60)))   // quick upward sweep: "pop"
            ph += 2 * PI * f / SR
            out[i] = (sin(ph) * exp(-t * 45) * fade(i, len) * 0.55).toFloat()
        }
        return out
    }

    private fun click(k: String): FloatArray {
        val len = (SR * 0.012).toInt()
        val out = FloatArray(len)
        val rnd = java.util.Random(k.hashCode().toLong())
        val pitch = if (k == "ok") 2200.0 else if (k == "soft") 1600.0 else 3000.0
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            val noise = rnd.nextDouble() * 2 - 1
            val tick = sin(2 * PI * pitch * t)
            out[i] = ((noise * 0.5 + tick * 0.5) * exp(-t * 600) * 0.7).toFloat()
        }
        return out
    }

    /** Sum of sines (optionally a bit square), flat with short fades. */
    private fun tone(freqs: List<Double>, secs: Double, square: Double = 0.0): FloatArray {
        val len = (SR * secs).toInt()
        val out = FloatArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (f in freqs) {
                val s = sin(2 * PI * f * t)
                v += s * (1 - square) + (if (s >= 0) 1.0 else -1.0) * square
            }
            out[i] = (v / freqs.size * 0.4 * fade(i, len)).toFloat()
        }
        return out
    }

    /** 3 ms fade in and out, so there are no clicks at the ends. */
    private fun fade(i: Int, len: Int): Double {
        val n = SR * 3 / 1000
        return minOf(1.0, i.toDouble() / n, (len - 1 - i).toDouble() / n).coerceAtLeast(0.0)
    }

    private fun writeWav(f: File, s: FloatArray) {
        val data = ByteBuffer.allocate(s.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in s) data.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt(36 + s.size * 2).put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(SR).putInt(SR * 2).putShort(2).putShort(16)
        h.put("data".toByteArray()).putInt(s.size * 2)
        FileOutputStream(f).use { it.write(h.array()); it.write(data.array()) }
    }
}
