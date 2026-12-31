/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One output's sound settings; both the simple and the detailed view edit this. */
data class SoundProfile(
    val on: Boolean = false,
    val preset: String = Presets.FLAT,
    val eq: List<Float> = List(Presets.FREQS.size) { 0f },
    val bass: Int = 0,
    val treble: Int = 0,
    val width: Int = 0,
    val warmth: Int = 0,
    val crossfeed: Int = -1,
    val limiterDb: Float = -0.1f,
    val gainDb: Float = 0f,
    val graphicEq: String? = null,
    val graphicEqName: String? = null,
    val irFile: String? = null,
    val irName: String? = null,
    val ddc: String? = null,
    val ddcName: String? = null,
    val quality: String = QUALITY_AUTO,
) {
    /** Off, or on with nothing to do: the engine is released so playback costs nothing. */
    val active: Boolean
        get() = on && (eq.any { it != 0f } || bass > 0 || treble != 0 || width > 0 ||
            warmth > 0 || crossfeed >= 0 || gainDb != 0f || graphicEq != null ||
            irFile != null || ddc != null)

    /** Curve actually sent to the engine: the bands plus the simple view's treble shelf. */
    fun curve(): FloatArray = FloatArray(eq.size) { i ->
        (eq[i] + treble * Presets.TREBLE_SHAPE[i]).coerceIn(-12f, 12f)
    }

    fun toJson(): String = JSONObject().apply {
        put("on", on)
        put("preset", preset)
        put("eq", JSONArray(eq.map { it.toDouble() }))
        put("bass", bass)
        put("treble", treble)
        put("width", width)
        put("warmth", warmth)
        put("crossfeed", crossfeed)
        put("limiterDb", limiterDb.toDouble())
        put("gainDb", gainDb.toDouble())
        putOpt("graphicEq", graphicEq)
        putOpt("graphicEqName", graphicEqName)
        putOpt("irFile", irFile)
        putOpt("irName", irName)
        putOpt("ddc", ddc)
        putOpt("ddcName", ddcName)
        put("quality", quality)
    }.toString()

    companion object {
        const val QUALITY_AUTO = "auto"
        const val QUALITY_BEST = "best"

        fun fromJson(json: String?): SoundProfile {
            val o = json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return SoundProfile()
            val arr = o.optJSONArray("eq")
            return SoundProfile(
                on = o.optBoolean("on"),
                preset = o.optString("preset", Presets.FLAT),
                eq = List(Presets.FREQS.size) { i ->
                    (arr?.optDouble(i, 0.0) ?: 0.0).toFloat().coerceIn(-12f, 12f)
                },
                bass = o.optInt("bass").coerceIn(0, 12),
                treble = o.optInt("treble").coerceIn(-6, 6),
                width = o.optInt("width").coerceIn(0, 100),
                warmth = o.optInt("warmth").coerceIn(0, 12),
                crossfeed = o.optInt("crossfeed", -1).coerceIn(-1, 5),
                limiterDb = o.optDouble("limiterDb", -0.1).toFloat().coerceIn(-6f, -0.1f),
                gainDb = o.optDouble("gainDb", 0.0).toFloat().coerceIn(-6f, 6f),
                graphicEq = o.optString("graphicEq").ifEmpty { null },
                graphicEqName = o.optString("graphicEqName").ifEmpty { null },
                irFile = o.optString("irFile").ifEmpty { null },
                irName = o.optString("irName").ifEmpty { null },
                ddc = o.optString("ddc").ifEmpty { null },
                ddcName = o.optString("ddcName").ifEmpty { null },
                // Legacy "stable" or unknown values fall back to "auto".
                quality = if (o.optString("quality", QUALITY_AUTO) == QUALITY_BEST) {
                    QUALITY_BEST
                } else {
                    QUALITY_AUTO
                },
            )
        }
    }
}

/** Profiles keyed by output; kept on device-protected storage so they apply before unlock. */
class ProfileStore(context: Context) {
    private val prefs = context.createDeviceProtectedStorageContext()
        .getSharedPreferences("profiles", Context.MODE_PRIVATE)

    operator fun get(key: String) = SoundProfile.fromJson(prefs.getString(key, null))

    operator fun set(key: String, profile: SoundProfile) {
        prefs.edit().putString(key, profile.toJson()).apply()
    }

    var detailed: Boolean
        get() = prefs.getBoolean("view_detailed", false)
        set(value) = prefs.edit().putBoolean("view_detailed", value).apply()
}
