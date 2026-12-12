package com.doomsdayshield.app

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: tap to switch the shield on/off without opening the app. */
class ShieldTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refresh()
    }

    override fun onClick() {
        super.onClick()
        val p = Prefs.get(this)
        val on = Prefs.active(p)
        p.edit()
            .putBoolean(Prefs.KEY_ENABLED, !on)
            .putLong(Prefs.KEY_PAUSE_UNTIL, 0L)
            .apply()
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val p = Prefs.get(this)
        val on = Prefs.active(p)
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                when {
                    on -> R.string.tile_on
                    Prefs.isPaused(p) -> R.string.tile_paused
                    else -> R.string.tile_off
                }
            )
        }
        tile.updateTile()
    }
}
