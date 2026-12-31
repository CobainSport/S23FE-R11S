/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.result.contract.ActivityResultContracts
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreferenceCompat
import com.android.settingslib.widget.MainSwitchPreference
import com.android.settingslib.widget.SettingsBasePreferenceFragment
import com.android.settingslib.widget.SliderPreference
import java.io.File

/** One screen for the current output. Simple and detailed views edit the same profile. */
class SoundFragment : SettingsBasePreferenceFragment() {

    private val app get() = SoundApp.app
    private val listener: () -> Unit = { schedule() }
    private var pick: Pick? = null

    /** What the screen was built for; values change in place, only a new shape rebuilds it. */
    private var built: String? = null

    private enum class Pick { GRAPHIC_EQ, IR, DDC }

    private val openDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val what = pick ?: return@registerForActivityResult
        pick = null
        if (uri != null) importFile(what, uri)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceScreen = preferenceManager.createPreferenceScreen(requireContext())
        update()
    }

    override fun onResume() {
        super.onResume()
        app.addListener(listener)
        update()
    }

    override fun onPause() {
        app.removeListener(listener)
        super.onPause()
    }

    private fun edit(change: (SoundProfile) -> SoundProfile) = app.update(change(app.profile()))

    /** Runs after the current preference callback returns, never inside it. */
    private fun schedule() {
        activity?.runOnUiThread { view?.post { if (isAdded) update() } }
    }

    private fun shape() = listOf(app.output.key, app.store.detailed)
        .joinToString("|")

    private fun update() {
        if (shape() != built) rebuild()
        refresh()
    }

    private fun rebuild() {
        val screen = preferenceScreen ?: return
        screen.removeAll()
        built = shape()
        val detailed = app.store.detailed
        val ctx = requireContext()

        screen.addPreference(Preference(ctx).np().apply {
            key = "output"
            isSelectable = false
            setIcon(R.drawable.ic_sound)
        })

        screen.addPreference(MainSwitchPreference(ctx).np().apply {
            key = "on"
            title = getString(R.string.processing)
            setOnPreferenceChangeListener { _, v -> edit { it.copy(on = v as Boolean) }; true }
        })

        val sound = category(R.string.cat_sound)
        sound.addPreference(ListPreference(ctx).np().apply {
            key = "preset"
            title = getString(R.string.preset)
            val keys = Presets.CURVES.keys.toList() + Presets.CUSTOM
            entries = keys.map { getString(Presets.label(it)) }.toTypedArray()
            entryValues = keys.toTypedArray()
            setOnPreferenceChangeListener { _, v ->
                val k = v as String
                val curve = Presets.CURVES[k]
                curve?.let { c -> edit { it.copy(preset = k, eq = c.toList()) } }
                curve != null
            }
        })
        sound.addPreference(EqPreference { gains ->
            // Dragging edits the bands; the treble shelf stays its own slider.
            edit { it.copy(preset = Presets.CUSTOM, eq = gains.mapIndexed { i, g ->
                (g - it.treble * Presets.TREBLE_SHAPE[i]).coerceIn(-12f, 12f) }) }
        })
        sound.addPreference(slider("bass", R.string.bass, 0, 12, R.string.bass_summary) { v ->
            edit { it.copy(bass = v) }
        })
        sound.addPreference(slider("treble", R.string.treble, -6, 6, R.string.treble_summary) { v ->
            edit { it.copy(treble = v) }
        })

        if (app.isBluetooth()) {
            category(R.string.cat_bluetooth).addPreference(ListPreference(ctx).np().apply {
                key = "quality"
                title = getString(R.string.quality)
                setOnPreferenceChangeListener { _, v -> edit { it.copy(quality = v as String) }; true }
            })
        }

        screen.addPreference(SwitchPreferenceCompat(ctx).np().apply {
            key = "detailed"
            title = getString(R.string.detailed)
            summary = getString(R.string.detailed_summary)
            isChecked = detailed
            setOnPreferenceChangeListener { _, v ->
                app.store.detailed = v as Boolean
                schedule()
                true
            }
        })
        if (!detailed) return

        val space = category(R.string.cat_space)
        space.addPreference(slider("width", R.string.width, 0, 100, R.string.width_summary) { v ->
            edit { it.copy(width = v) }
        })
        space.addPreference(ListPreference(ctx).np().apply {
            key = "crossfeed"
            title = getString(R.string.crossfeed)
            entries = resources.getStringArray(R.array.crossfeed_entries)
            entryValues = arrayOf("-1", "0", "1", "2", "3", "4", "5")
            setOnPreferenceChangeListener { _, v -> edit { it.copy(crossfeed = (v as String).toInt()) }; true }
        })
        space.addPreference(slider("warmth", R.string.warmth, 0, 12, R.string.warmth_summary) { v ->
            edit { it.copy(warmth = v) }
        })

        val fix = category(R.string.cat_correction)
        fix.addPreference(filePref("graphic_eq", R.string.autoeq, Pick.GRAPHIC_EQ, { it.graphicEqName }) {
            edit { it.copy(graphicEq = null, graphicEqName = null) }
        })
        fix.addPreference(filePref("ir", R.string.convolver, Pick.IR, { it.irName }) {
            edit { it.copy(irFile = null, irName = null) }
        })
        fix.addPreference(filePref("ddc", R.string.ddc, Pick.DDC, { it.ddcName }) {
            edit { it.copy(ddc = null, ddcName = null) }
        })

        val level = category(R.string.cat_level)
        level.addPreference(slider("gain", R.string.gain, -6, 6, R.string.gain_summary) { v ->
            edit { it.copy(gainDb = v.toFloat()) }
        })
        level.addPreference(slider("limiter", R.string.limiter, -60, -1, R.string.limiter_summary) { v ->
            edit { it.copy(limiterDb = v / 10f) }
        })
    }

    /** Puts the profile's values on the preferences that exist; no preference is added here. */
    private fun refresh() {
        val p = app.profile()
        val detailed = app.store.detailed
        find<Preference>("output")?.apply {
            title = outputName()
            summary = outputDetail()
        }
        find<MainSwitchPreference>("on")?.isChecked = p.on
        find<ListPreference>("preset")?.apply {
            value = p.preset
            summary = getString(Presets.label(p.preset))
            isEnabled = p.on
        }
        find<EqPreference>("eq")?.set(p.curve(), detailed && p.on)
        setSlider("bass", p.bass, p.on)
        setSlider("treble", p.treble, p.on)
        find<ListPreference>("quality")?.let { refreshQuality(it, p) }
        setSlider("width", p.width, p.on)
        find<ListPreference>("crossfeed")?.apply {
            value = p.crossfeed.toString()
            summary = entries[(p.crossfeed + 1).coerceIn(0, entries.size - 1)]
            isEnabled = p.on
        }
        setSlider("warmth", p.warmth, p.on)
        listOf("graphic_eq", "ir", "ddc").forEach { find<Preference>(it)?.isEnabled = p.on }
        find<Preference>("graphic_eq")?.summary = p.graphicEqName ?: getString(R.string.autoeq_summary)
        find<Preference>("ir")?.summary = p.irName ?: getString(R.string.convolver_summary)
        find<Preference>("ddc")?.summary = p.ddcName ?: getString(R.string.ddc_summary)
        setSlider("gain", p.gainDb.toInt(), p.on)
        setSlider("limiter", (p.limiterDb * 10).toInt(), p.on)
    }

    private fun refreshQuality(q: ListPreference, p: SoundProfile) {
        val labels = resources.getStringArray(R.array.quality_entries)
        val values = arrayOf(SoundProfile.QUALITY_AUTO, SoundProfile.QUALITY_BEST)
        q.entries = labels
        q.entryValues = values
        q.value = p.quality
        q.isEnabled = true
        q.summary = labels[values.indexOf(p.quality).coerceIn(0, labels.lastIndex)]
    }

    private fun <T : Preference> find(key: String): T? = findPreference(key)

    private fun setSlider(key: String, value: Int, enabled: Boolean) {
        find<SliderPreference>(key)?.apply {
            this.value = value.coerceIn(min, max)
            isEnabled = enabled
        }
    }

    /** The profile store is the only storage; preferences must not keep their own copy. */
    private fun <T : Preference> T.np(): T = apply { isPersistent = false }

    private fun category(title: Int) = PreferenceCategory(requireContext()).np().also {
        it.title = getString(title)
        preferenceScreen.addPreference(it)
    }

    private fun slider(key: String, title: Int, min: Int, max: Int, summary: Int, onChange: (Int) -> Unit) =
        SliderPreference(requireContext()).np().apply {
            this.key = key
            this.title = getString(title)
            this.summary = getString(summary)
            this.min = min
            this.max = max
            updatesContinuously = false
            setOnPreferenceChangeListener { _, v -> onChange(v as Int); true }
        }

    private fun filePref(
        key: String, title: Int, what: Pick, name: (SoundProfile) -> String?, clear: () -> Unit,
    ) = Preference(requireContext()).np().apply {
        this.key = key
        this.title = getString(title)
        setOnPreferenceClickListener {
            val current = name(app.profile())
            if (current == null) choose(what)
            else AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(current)
                .setPositiveButton(R.string.change) { _, _ -> choose(what) }
                .setNegativeButton(R.string.remove) { _, _ -> clear() }
                .show()
            true
        }
    }

    private fun choose(what: Pick) {
        pick = what
        openDocument.launch(if (what == Pick.IR) arrayOf("audio/wav", "audio/x-wav", "audio/*") else arrayOf("text/*", "*/*"))
    }

    private fun importFile(what: Pick, uri: Uri) {
        val ctx = requireContext()
        val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: uri.lastPathSegment ?: "?"
        val bytes = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { it.readNBytes(MAX_IMPORT) }
        }.getOrNull()
        if (bytes == null) {
            toast(R.string.import_failed)
            return
        }
        when (what) {
            Pick.IR -> {
                val file = File(app.irDir, "${System.currentTimeMillis()}.wav")
                file.writeBytes(bytes)
                if (Wav.read(file) == null) {
                    file.delete()
                    toast(R.string.import_bad_wav)
                    return
                }
                edit { old ->
                    old.irFile?.let { File(app.irDir, it).delete() }
                    old.copy(irFile = file.name, irName = name)
                }
            }
            Pick.GRAPHIC_EQ -> {
                val text = bytes.toString(Charsets.UTF_8).lineSequence()
                    .firstOrNull { it.trimStart().startsWith("GraphicEQ:") }?.trim()
                if (text == null) {
                    toast(R.string.import_bad_autoeq)
                    return
                }
                edit { it.copy(graphicEq = text, graphicEqName = name) }
            }
            Pick.DDC -> edit { it.copy(ddc = bytes.toString(Charsets.UTF_8).trim(), ddcName = name) }
        }
    }

    private fun toast(res: Int) =
        android.widget.Toast.makeText(requireContext(), res, android.widget.Toast.LENGTH_SHORT).show()

    private fun outputName(): String = when {
        app.isBluetooth() -> app.codec.device(app.output.address)?.alias ?: getString(R.string.out_bluetooth)
        app.output.key == SoundApp.SPEAKER -> getString(R.string.out_speaker)
        app.output.key == "wired" -> getString(R.string.out_wired)
        app.output.key == "usb" -> getString(R.string.out_usb)
        else -> getString(R.string.out_other)
    }

    private fun outputDetail(): String {
        if (!app.isBluetooth()) return getString(R.string.out_saved_here)
        val c = app.codec.current(app.output.address) ?: return getString(R.string.out_saved_here)
        return listOfNotNull(Codec.name(c.codecType), Codec.modeLabel(c), Codec.rateKhz(c.sampleRate), Codec.bits(c.bitsPerSample))
            .joinToString(" · ")
    }

    private inner class EqPreference(
        private val onChanged: (FloatArray) -> Unit,
    ) : Preference(requireContext()) {
        private var gains = FloatArray(Presets.FREQS.size)
        private var editable = false

        init {
            key = "eq"
            layoutResource = R.layout.preference_eq
            isSelectable = false
            isPersistent = false
        }

        fun set(gains: FloatArray, editable: Boolean) {
            if (gains.contentEquals(this.gains) && editable == this.editable) return
            this.gains = gains
            this.editable = editable
            notifyChanged()
        }

        override fun onBindViewHolder(holder: PreferenceViewHolder) {
            super.onBindViewHolder(holder)
            (holder.findViewById(R.id.eq) as EqView).also {
                it.gains = gains
                it.editable = editable
                it.onChanged = onChanged
            }
        }
    }

    private companion object {
        const val MAX_IMPORT = 8 * 1024 * 1024
    }
}
