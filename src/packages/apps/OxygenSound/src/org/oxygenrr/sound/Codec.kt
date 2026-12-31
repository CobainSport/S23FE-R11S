/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothCodecConfig
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log

/**
 * Bluetooth codec choice per headphone. The stack forgets a manual choice on reconnect,
 * so it is applied again each time the headphone becomes the media output.
 */
class Codec(context: Context) {
    private var a2dp: BluetoothA2dp? = null
    /** One request per connection and setting: a headphone may refuse it, and asking again would loop. */
    private var tried: String? = null
    var onReady: (() -> Unit)? = null

    init {
        BluetoothAdapter.getDefaultAdapter()?.getProfileProxy(
            context,
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    a2dp = proxy as BluetoothA2dp
                    onReady?.invoke()
                }

                override fun onServiceDisconnected(profile: Int) {
                    a2dp = null
                }
            },
            BluetoothProfile.A2DP,
        )
    }

    fun device(address: String): BluetoothDevice? =
        runCatching { BluetoothAdapter.getDefaultAdapter()?.getRemoteDevice(address) }.getOrNull()

    fun current(address: String): BluetoothCodecConfig? =
        device(address)?.let { d -> runCatching { a2dp?.getCodecStatus(d)?.codecConfig }.getOrNull() }

    fun forget() {
        tried = null
    }

    fun apply(address: String, quality: String) {
        val a = a2dp ?: return
        val d = device(address) ?: return
        val status = runCatching { a.getCodecStatus(d) }.getOrNull() ?: return
        val now = status.codecConfig ?: return
        val caps = status.codecsSelectableCapabilities
        // LHDC and Opus are outside the ranking: the stack picked them on purpose, keep them.
        if (now.codecType !in RANK) return
        val key = "$address/$quality"
        if (tried == key) return
        val target = when (quality) {
            SoundProfile.QUALITY_BEST -> {
                val best = RANK.firstNotNullOfOrNull { t -> caps.firstOrNull { it.codecType == t } } ?: return
                // LDAC uses ABR starting at 990 kbps (HQ) so weak links still adapt down;
                // SBC requests Dual Channel XQ with adaptive bitpool in the stack.
                val specific1 = when (best.codecType) {
                    BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> LDAC_ABR_HQ
                    BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC -> SBC_XQ
                    else -> 0L
                }
                config(best.codecType, musicRate(best.sampleRate), highestBit(best.bitsPerSample), specific1)
            }
            else -> return
        }
        if (target.codecType == now.codecType && target.sampleRate == now.sampleRate &&
            target.bitsPerSample == now.bitsPerSample && target.codecSpecific1 == now.codecSpecific1
        ) return
        tried = key
        Log.i(TAG, "codec ${target.codecType} rate ${target.sampleRate} bits ${target.bitsPerSample}")
        runCatching { a.setCodecConfigPreference(d, target) }
    }

    /** Puts the stack back to its own choice after leaving "best". */
    fun reset(address: String) {
        val a = a2dp ?: return
        val d = device(address) ?: return
        val now = runCatching { a.getCodecStatus(d)?.codecConfig }.getOrNull() ?: return
        runCatching {
            a.setCodecConfigPreference(
                d,
                BluetoothCodecConfig.Builder().setCodecType(now.codecType)
                    .setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_DEFAULT).build(),
            )
        }
    }

    private fun config(type: Int, rate: Int, bits: Int, specific1: Long) =
        BluetoothCodecConfig.Builder()
            .setCodecType(type)
            .setCodecPriority(BluetoothCodecConfig.CODEC_PRIORITY_HIGHEST)
            .setSampleRate(rate)
            .setBitsPerSample(bits)
            .setChannelMode(BluetoothCodecConfig.CHANNEL_MODE_STEREO)
            .setCodecSpecific1(specific1)
            .build()

    /**
     * 44.1 kHz first: the Bluetooth output's mixer runs at the codec's rate and most music is
     * 44.1 kHz, so it then reaches the encoder unconverted. Higher rates only add a conversion.
     */
    private fun musicRate(mask: Int) = when {
        mask and BluetoothCodecConfig.SAMPLE_RATE_44100 != 0 -> BluetoothCodecConfig.SAMPLE_RATE_44100
        mask and BluetoothCodecConfig.SAMPLE_RATE_48000 != 0 -> BluetoothCodecConfig.SAMPLE_RATE_48000
        else -> highestBit(mask)
    }

    private fun highestBit(mask: Int) = if (mask == 0) 0 else Integer.highestOneBit(mask)

    companion object {
        private const val TAG = "OxygenSound"
        // Must match A2DP_LDAC_CODEC_SPECIFIC_ABR_HQ in a2dp_vendor_ldac_constants.h
        private const val LDAC_ABR_HQ = 1013L
        // Must match A2DP_SBC_CODEC_SPECIFIC_XQ in a2dp_sbc_constants.h
        private const val SBC_XQ = 0x5851L

        private val RANK = listOf(
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC,
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD,
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX,
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC,
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC,
        )

        fun name(type: Int) = when (type) {
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC -> "SBC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_AAC -> "AAC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX -> "aptX"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_APTX_HD -> "aptX HD"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> "LDAC"
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_OPUS -> "Opus"
            else -> "LHDC"
        }

        fun rateKhz(rate: Int) = when (rate) {
            BluetoothCodecConfig.SAMPLE_RATE_44100 -> "44,1 kHz"
            BluetoothCodecConfig.SAMPLE_RATE_48000 -> "48 kHz"
            BluetoothCodecConfig.SAMPLE_RATE_88200 -> "88,2 kHz"
            BluetoothCodecConfig.SAMPLE_RATE_96000 -> "96 kHz"
            BluetoothCodecConfig.SAMPLE_RATE_176400 -> "176,4 kHz"
            BluetoothCodecConfig.SAMPLE_RATE_192000 -> "192 kHz"
            else -> null
        }

        fun bits(b: Int) = when (b) {
            BluetoothCodecConfig.BITS_PER_SAMPLE_16 -> "16 bit"
            BluetoothCodecConfig.BITS_PER_SAMPLE_24 -> "24 bit"
            BluetoothCodecConfig.BITS_PER_SAMPLE_32 -> "32 bit"
            else -> null
        }

        fun modeLabel(c: BluetoothCodecConfig) = when (c.codecType) {
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_LDAC -> when (c.codecSpecific1) {
                1000L -> "990 kbps"
                1001L -> "660 kbps"
                1002L -> "330 kbps"
                LDAC_ABR_HQ -> "ABR 990"
                else -> null
            }
            BluetoothCodecConfig.SOURCE_CODEC_TYPE_SBC ->
                if (c.codecSpecific1 == SBC_XQ) "XQ" else null
            else -> null
        }
    }
}
