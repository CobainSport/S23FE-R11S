/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Reads an impulse response WAV (PCM 16/24/32 or float 32; 1, 2 or 4 channels) as interleaved floats. */
object Wav {
    class Ir(val channels: Int, val sampleRate: Int, val samples: FloatArray)

    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val MAX_SAMPLES = 4 * 48000 * 12

    fun read(file: File): Ir? {
        if (!file.isFile || file.length() > MAX_BYTES) return null
        return runCatching { parse(ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN)) }
            .getOrNull()
    }

    private fun parse(b: ByteBuffer): Ir? {
        if (b.remaining() < 12 || b.int != 0x46464952 /* RIFF */) return null
        b.int
        if (b.int != 0x45564157 /* WAVE */) return null
        var format = 0
        var channels = 0
        var rate = 0
        var bits = 0
        while (b.remaining() >= 8) {
            val id = b.int
            val size = b.int
            if (size < 0 || size > b.remaining()) return null
            val start = b.position()
            when (id) {
                0x20746d66 /* fmt */ -> {
                    format = b.short.toInt() and 0xffff
                    channels = b.short.toInt()
                    rate = b.int
                    b.int
                    b.short
                    bits = b.short.toInt()
                    if (format == 0xfffe && size >= 26) { // WAVE_FORMAT_EXTENSIBLE: real format in the subformat GUID
                        b.position(start + 24)
                        format = b.short.toInt() and 0xffff
                    }
                }
                0x61746164 /* data */ -> {
                    if (channels !in listOf(1, 2, 4)) return null
                    val bytesPer = bits / 8
                    if (bytesPer !in 2..4) return null
                    val count = size / bytesPer
                    if (count == 0 || count > MAX_SAMPLES || count % channels != 0) return null
                    val out = FloatArray(count)
                    for (i in 0 until count) {
                        out[i] = when {
                            format == 3 && bits == 32 -> b.float
                            format == 1 && bits == 16 -> b.short / 32768f
                            format == 1 && bits == 24 -> {
                                val lo = b.get().toInt() and 0xff
                                val mid = b.get().toInt() and 0xff
                                val hi = b.get().toInt()
                                ((hi shl 16) or (mid shl 8) or lo) / 8388608f
                            }
                            format == 1 && bits == 32 -> b.int / 2147483648f
                            else -> return null
                        }
                    }
                    return Ir(channels, rate, out)
                }
            }
            b.position(start + size + (size and 1))
        }
        return null
    }
}
