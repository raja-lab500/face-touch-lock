package com.arpit.facetouchlock.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.arpit.facetouchlock.data.LockPrefs

class FaceTouchTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val prefs = LockPrefs(this)
        val next = !prefs.isLockEnabled
        prefs.isLockEnabled = next
        if (prefs.isLockEnabled || prefs.appLockEnabled) {
            LockScreenService.start(this)
        } else {
            LockScreenService.stop(this)
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val prefs = LockPrefs(this)
        val active = prefs.isLockEnabled || prefs.appLockEnabled
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (prefs.isLockEnabled) "FaceTouch On" else if (prefs.appLockEnabled) "App Lock On" else "FaceTouch Off"
        tile.updateTile()
    }
}
