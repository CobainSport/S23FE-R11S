/*
 * SPDX-FileCopyrightText: 2026 OxygenRR Project (S23FE-R11S)
 * SPDX-License-Identifier: Apache-2.0
 */

package org.oxygenrr.sound

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Turns processing on or off for whatever is playing now; long press opens the screen. */
class SoundTile : TileService() {
    private val listener: () -> Unit = { refresh() }

    override fun onStartListening() {
        SoundApp.app.addListener(listener)
        refresh()
    }

    override fun onStopListening() {
        SoundApp.app.removeListener(listener)
    }

    override fun onClick() {
        val app = SoundApp.app
        app.update(app.profile().let { it.copy(on = !it.on) })
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val p = SoundApp.app.profile()
        tile.state = if (p.on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = getString(Presets.label(p.preset))
        tile.updateTile()
    }
}
