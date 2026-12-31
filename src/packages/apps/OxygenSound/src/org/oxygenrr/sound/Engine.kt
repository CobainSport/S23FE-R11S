/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.media.audiofx.AudioEffect
import android.util.Log
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * The single system sound engine (vendor liboxygensound, JamesDSP core) on the output mix.
 * Parameter ids match vendor/oxygenrr/jamesdsp/oxygen_effect.c.
 */
class Engine(private val irDir: File) {
    private var fx: AudioEffect? = null
    private var sentIr: String? = null
    private var sentGraphicEq: String? = null
    private var sentDdc: String? = null
    private var last: SoundProfile? = null

    /** False while a call is up: the engine must never touch call audio. */
    var allowed = true

    @Synchronized
    fun apply(profile: SoundProfile?) {
        if (profile == null || !profile.active || !allowed) {
            release()
            return
        }
        val e = fx ?: create() ?: return
        sendAll(profile)
        if (!e.enabled) e.enabled = true
    }

    @Synchronized
    fun release() {
        fx?.let {
            runCatching { it.enabled = false }
            it.release()
        }
        fx = null
        sentIr = null
        sentGraphicEq = null
        sentDdc = null
        last = null
    }

    private fun create(): AudioEffect? = runCatching {
        AudioEffect(TYPE, IMPL, Int.MAX_VALUE, 0)
    }.onFailure { Log.e(TAG, "engine unavailable", it) }.getOrNull()?.also { fx = it }

    /** Sends only what differs from the last profile; every send rebuilds DSP state in the core. */
    private fun sendAll(p: SoundProfile) {
        val old = last
        val curve = p.curve()
        if (old == null || !curve.contentEquals(old.curve())) {
            val on = curve.any { it != 0f }
            // filter type 0 = FIR minimum phase, interpolation 1 = smooth curve between points
            if (on) setFloats(P_EQ, floatArrayOf(0f, 1f) + Presets.FREQS + curve)
            set16(P_EQ_ON, if (on) 1 else 0)
        }
        if (old == null || p.bass != old.bass) {
            if (p.bass > 0) set16(P_BASS_MAX_GAIN, p.bass)
            set16(P_BASS_ON, if (p.bass > 0) 1 else 0)
        }
        if (old == null || p.width != old.width) {
            // Core mix 50 = as recorded; it widens by lowering the centre, 70 costs it ~6 dB.
            if (p.width > 0) set16(P_STEREO_WIDTH, 50 + p.width / 5)
            set16(P_WIDTH_ON, if (p.width > 0) 1 else 0)
        }
        if (old == null || p.warmth != old.warmth) {
            if (p.warmth > 0) set16(P_TUBE_DRIVE, p.warmth * 1000)
            set16(P_TUBE_ON, if (p.warmth > 0) 1 else 0)
        }
        if (old == null || p.crossfeed != old.crossfeed) {
            if (p.crossfeed >= 0) set16(P_CROSSFEED_MODE, p.crossfeed)
            set16(P_CROSSFEED_ON, if (p.crossfeed >= 0) 1 else 0)
        }
        if (p.graphicEq != sentGraphicEq) {
            val ok = p.graphicEq?.let { sendString(it, P_GRAPHIC_EQ_COMMIT) } ?: true
            sentGraphicEq = if (ok) p.graphicEq else null
            set16(P_GRAPHIC_EQ_ON, if (sentGraphicEq != null) 1 else 0)
        }
        if (p.ddc != sentDdc) {
            val ok = p.ddc?.let { sendString(it, P_DDC_COMMIT) } ?: true
            sentDdc = if (ok) p.ddc else null
            set16(P_DDC_ON, if (sentDdc != null) 1 else 0)
        }
        if (p.irFile != sentIr) {
            val ok = p.irFile?.let { loadIr(File(irDir, it)) } ?: true
            sentIr = if (ok) p.irFile else null
            set16(P_CONVOLVER_ON, if (sentIr != null) 1 else 0)
        }
        val gain = postGain(p)
        if (old == null || p.limiterDb != old.limiterDb || gain != postGain(old)) {
            setFloats(P_LIMITER, floatArrayOf(p.limiterDb, 60f, gain))
        }
        last = p
    }

    /** Lowers the level by the curve's highest boost, so the limiter only catches stray peaks. */
    private fun postGain(p: SoundProfile) = p.gainDb - maxOf(0f, p.curve().max())

    private fun loadIr(file: File): Boolean {
        val ir = Wav.read(file) ?: return false
        val total = ir.samples.size
        val chunks = (total + IR_CHUNK - 1) / IR_CHUNK
        if (!setInts(P_IR_BEGIN, intArrayOf(total, ir.channels, ir.sampleRate, chunks))) return false
        for (c in 0 until chunks) {
            val part = FloatArray(IR_CHUNK)
            val from = c * IR_CHUNK
            System.arraycopy(ir.samples, from, part, 0, minOf(IR_CHUNK, total - from))
            if (!setFloats(P_IR_CHUNK, part)) return false
        }
        return set16(P_IR_COMMIT, 1)
    }

    private fun sendString(text: String, commit: Int): Boolean {
        val bytes = text.toByteArray(Charsets.UTF_8) + 0
        val chunks = (bytes.size + STRING_CHUNK - 1) / STRING_CHUNK
        if (!setInts(P_STRING_BEGIN, intArrayOf(chunks, STRING_CHUNK))) return false
        for (c in 0 until chunks) {
            val part = ByteArray(STRING_CHUNK)
            val from = c * STRING_CHUNK
            System.arraycopy(bytes, from, part, 0, minOf(STRING_CHUNK, bytes.size - from))
            if (!send(P_STRING_CHUNK, part)) return false
        }
        return set16(commit, 1)
    }

    private fun set16(cmd: Int, v: Int) =
        send(cmd, buf(2).putShort(v.toShort()).array())

    private fun setInts(cmd: Int, v: IntArray) =
        send(cmd, buf(4 * v.size).apply { v.forEach { putInt(it) } }.array())

    private fun setFloats(cmd: Int, v: FloatArray) =
        send(cmd, buf(4 * v.size).apply { v.forEach { putFloat(it) } }.array())

    private fun send(cmd: Int, value: ByteArray): Boolean {
        val e = fx ?: return false
        val status = runCatching { e.setParameter(buf(4).putInt(cmd).array(), value) }
            .getOrDefault(AudioEffect.ERROR)
        if (status != AudioEffect.SUCCESS) Log.w(TAG, "param $cmd refused: $status")
        return status == AudioEffect.SUCCESS
    }

    private fun buf(n: Int) = ByteBuffer.allocate(n).order(ByteOrder.nativeOrder())

    companion object {
        private const val TAG = "OxygenSound"
        val TYPE: UUID = UUID.fromString("6f78796e-7272-4e67-8a3d-6f78736e6431")
        val IMPL: UUID = UUID.fromString("6f78796e-7272-4e67-8a3d-6f78736e6432")

        private const val P_STEREO_WIDTH = 137
        private const val P_CROSSFEED_MODE = 188
        private const val P_TUBE_DRIVE = 150
        private const val P_BASS_MAX_GAIN = 112
        private const val P_BASS_ON = 1201
        private const val P_EQ_ON = 1202
        private const val P_WIDTH_ON = 1204
        private const val P_CONVOLVER_ON = 1205
        private const val P_TUBE_ON = 1206
        private const val P_CROSSFEED_ON = 1208
        private const val P_GRAPHIC_EQ_ON = 1210
        private const val P_DDC_ON = 1212
        private const val P_LIMITER = 1500
        private const val P_EQ = 116
        private const val P_STRING_BEGIN = 8888
        private const val P_STRING_CHUNK = 12001
        private const val P_GRAPHIC_EQ_COMMIT = 10006
        private const val P_DDC_COMMIT = 10009
        private const val P_IR_BEGIN = 9999
        private const val P_IR_CHUNK = 12000
        private const val P_IR_COMMIT = 10004

        private const val STRING_CHUNK = 256
        private const val IR_CHUNK = 4096
    }
}
