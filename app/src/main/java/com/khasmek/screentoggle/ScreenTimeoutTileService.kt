package com.khasmek.screentoggle

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Quick Settings tile that toggles screen timeout between the user's
 * original system value and "stay on forever" (Integer.MAX_VALUE).
 *
 * State is persisted in SharedPreferences so it survives process death.
 *
 * Flow:
 * - First tap: saves the current timeout, sets it to MAX_VALUE, tile goes ACTIVE.
 * - Second tap: restores the saved timeout, tile goes INACTIVE.
 */
class ScreenTimeoutTileService : TileService() {

    companion object {
        private const val PREFS_NAME = "screen_toggle_prefs"
        private const val KEY_ORIGINAL_TIMEOUT = "original_timeout"
        private const val KEY_IS_KEEPING_ON = "is_keeping_on"
        private const val DEFAULT_TIMEOUT = 30_000 // 30 seconds fallback
        private const val STAY_ON_TIMEOUT = Int.MAX_VALUE
    }

    private val prefs: SharedPreferences by lazy {
        applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Called when the tile becomes visible in the Quick Settings panel.
     * We sync the tile state to reflect the actual current timeout.
     */
    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    /**
     * Called when the user taps the tile.
     */
    override fun onClick() {
        super.onClick()

        if (!Settings.System.canWrite(this)) {
            // Can't modify settings without permission — show the app to request it
            showPermissionDialog()
            return
        }

        val isCurrentlyKeepingOn = prefs.getBoolean(KEY_IS_KEEPING_ON, false)

        if (isCurrentlyKeepingOn) {
            // Restore original timeout
            val originalTimeout = prefs.getInt(KEY_ORIGINAL_TIMEOUT, DEFAULT_TIMEOUT)
            setScreenTimeout(originalTimeout)
            prefs.edit().putBoolean(KEY_IS_KEEPING_ON, false).apply()
        } else {
            // Save current timeout and set to max
            val currentTimeout = getScreenTimeout()
            prefs.edit()
                .putInt(KEY_ORIGINAL_TIMEOUT, currentTimeout)
                .putBoolean(KEY_IS_KEEPING_ON, true)
                .apply()
            setScreenTimeout(STAY_ON_TIMEOUT)
        }

        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val isKeepingOn = prefs.getBoolean(KEY_IS_KEEPING_ON, false)

        // Also verify against the actual system setting in case something
        // else changed the timeout externally
        val actualTimeout = getScreenTimeout()
        val effectivelyOn = isKeepingOn && actualTimeout >= STAY_ON_TIMEOUT

        if (isKeepingOn && !effectivelyOn) {
            // External change detected — sync our state
            prefs.edit().putBoolean(KEY_IS_KEEPING_ON, false).apply()
        }

        tile.state = if (effectivelyOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(this, R.drawable.ic_screen_timeout)
        tile.label = getString(R.string.tile_label)
        tile.contentDescription = if (effectivelyOn) {
            getString(R.string.tile_desc_on)
        } else {
            getString(R.string.tile_desc_off)
        }

        tile.updateTile()
    }

    private fun getScreenTimeout(): Int {
        return try {
            Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
        } catch (_: Settings.SettingNotFoundException) {
            DEFAULT_TIMEOUT
        }
    }

    private fun setScreenTimeout(timeout: Int) {
        Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun showPermissionDialog() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
