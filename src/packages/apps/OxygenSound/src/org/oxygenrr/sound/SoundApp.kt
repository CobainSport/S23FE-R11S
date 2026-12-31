/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.app.Application
import android.bluetooth.BluetoothA2dp
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioDeviceAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import java.io.File

/**
 * Persistent system process: follows the media output and applies that output's profile.
 * Everything here is event driven (route change, codec change, call start/end); nothing polls.
 */
class SoundApp : Application() {

    /** Where media plays now, as a profile key ("speaker", "wired", "usb", "bt:<address>"). */
    data class Output(val key: String, val type: Int, val address: String)

    lateinit var store: ProfileStore
        private set
    lateinit var codec: Codec
        private set
    private lateinit var engine: Engine
    private lateinit var audio: AudioManager

    var output = Output(SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "")
        private set
    private val listeners = mutableSetOf<() -> Unit>()

    val irDir: File get() = File(filesDir, "ir").apply { mkdirs() }

    override fun onCreate() {
        super.onCreate()
        app = this
        store = ProfileStore(this)
        engine = Engine(irDir)
        audio = getSystemService(AudioManager::class.java)
        codec = Codec(this).also {
            it.onReady = {
                mainExecutor.execute {
                    applyCodec()
                    notifyListeners()
                }
            }
        }

        audio.addOnDevicesForAttributesChangedListener(MEDIA, mainExecutor) { _, devices ->
            onRoute(devices)
        }
        audio.addOnModeChangedListener(mainExecutor) { onMode(it) }
        audio.setAudioServerStateCallback(mainExecutor, object : AudioManager.AudioServerStateCallback() {
            override fun onAudioServerDown() = engine.release()
            override fun onAudioServerUp() = applyEngine()
        })
        registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    applyCodec()
                    notifyListeners()
                }
            },
            IntentFilter(BluetoothA2dp.ACTION_CODEC_CONFIG_CHANGED),
            RECEIVER_EXPORTED, // protected broadcast, only the Bluetooth stack can send it
        )
        onMode(audio.mode)
        onRoute(audio.getDevicesForAttributes(MEDIA))
    }

    fun profile(): SoundProfile = store[output.key]

    fun update(profile: SoundProfile) {
        val old = store[output.key]
        store[output.key] = profile
        applyEngine()
        if (old.quality != profile.quality && isBluetooth()) {
            codec.forget()
            if (profile.quality == SoundProfile.QUALITY_AUTO) codec.reset(output.address) else applyCodec()
        }
        notifyListeners()
    }

    fun isBluetooth() = output.key.startsWith(BT)

    fun addListener(l: () -> Unit) = listeners.add(l)

    fun removeListener(l: () -> Unit) = listeners.remove(l)

    private fun notifyListeners() = listeners.toList().forEach { it() }

    private fun onRoute(devices: List<AudioDeviceAttributes>) {
        val d = devices.firstOrNull() ?: return
        val next = Output(keyOf(d), d.type, d.address ?: "")
        if (next == output) return
        output = next
        codec.forget()
        applyEngine()
        applyCodec()
        notifyListeners()
    }

    private fun onMode(mode: Int) {
        engine.allowed = mode != AudioManager.MODE_IN_CALL &&
            mode != AudioManager.MODE_IN_COMMUNICATION &&
            mode != AudioManager.MODE_CALL_SCREENING &&
            mode != AudioManager.MODE_CALL_REDIRECT &&
            mode != AudioManager.MODE_COMMUNICATION_REDIRECT
        applyEngine()
    }

    private fun applyEngine() = engine.apply(profile())

    private fun applyCodec() {
        if (!isBluetooth()) return
        val q = profile().quality
        if (q != SoundProfile.QUALITY_AUTO) codec.apply(output.address, q)
    }

    private fun keyOf(d: AudioDeviceAttributes) = when (d.type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "wired"
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> "usb"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER, AudioDeviceInfo.TYPE_BLE_BROADCAST ->
            BT + (d.address ?: "").uppercase()
        else -> "other"
    }

    companion object {
        const val SPEAKER = "speaker"
        const val BT = "bt:"
        private val MEDIA = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()

        lateinit var app: SoundApp
            private set
    }
}
