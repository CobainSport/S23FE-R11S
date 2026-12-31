/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

object Presets {
    const val FLAT = "flat"
    const val CUSTOM = "custom"

    /** The engine's 15-point EQ axis (Hz). */
    val FREQS = floatArrayOf(
        25f, 40f, 63f, 100f, 160f, 250f, 400f, 630f, 1000f, 1600f, 2500f, 4000f, 6300f, 10000f, 16000f
    )

    /** How much of the treble slider reaches each band: a shelf from 2.5 kHz up. */
    val TREBLE_SHAPE = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.15f, 0.4f, 0.7f, 0.9f, 1f, 1f)

    val CURVES: Map<String, FloatArray> = linkedMapOf(
        FLAT to FloatArray(15),
        // Mild on purpose: at most +3 dB, so a good recording keeps its own balance.
        "bass" to floatArrayOf(3f, 3f, 2.5f, 2f, 1.25f, 0.5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "warm" to floatArrayOf(1.5f, 1.5f, 1.25f, 1f, 0.75f, 0.5f, 0.25f, 0f, 0f, -0.25f, -0.5f, -0.75f, -1f, -1.25f, -1.25f),
        "clear" to floatArrayOf(-0.5f, -0.5f, -0.5f, -0.25f, 0f, 0f, 0f, 0f, 0.25f, 0.5f, 1f, 1.5f, 1.75f, 1.75f, 1.5f),
        "vocal" to floatArrayOf(-1f, -1f, -0.75f, -0.5f, 0f, 0.25f, 0.75f, 1.25f, 1.5f, 1.5f, 1f, 0.5f, 0f, -0.25f, -0.5f),
        "vshape" to floatArrayOf(2.25f, 2.25f, 2f, 1.5f, 0.75f, 0f, -0.5f, -0.75f, -0.5f, 0f, 0.75f, 1.5f, 2f, 2.25f, 2f),
    )

    fun label(key: String) = when (key) {
        FLAT -> R.string.preset_flat
        "bass" -> R.string.preset_bass
        "warm" -> R.string.preset_warm
        "clear" -> R.string.preset_clear
        "vocal" -> R.string.preset_vocal
        "vshape" -> R.string.preset_vshape
        else -> R.string.preset_custom
    }
}
