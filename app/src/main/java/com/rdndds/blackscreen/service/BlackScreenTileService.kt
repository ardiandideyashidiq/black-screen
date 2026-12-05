package com.rdndds.blackscreen.service

import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.rdndds.blackscreen.data.BlackScreenPrefs

class BlackScreenTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = BlackScreenPrefs.getInstance(this)
        if (prefs.settings.value.serviceEnabled) {
            BlackScreenService.stop(this)
        } else if (Settings.canDrawOverlays(this)) {
            BlackScreenService.start(this)
        }
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val enabled = BlackScreenPrefs.getInstance(this).settings.value.serviceEnabled
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (enabled) "Active" else "Off"
        tile.updateTile()
    }
}
