package com.khasmek.screentoggle

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Minimal activity that exists only to:
 * 1. Guide the user to grant WRITE_SETTINGS permission.
 * 2. Instruct them to add the Quick Settings tile.
 *
 * Once the tile is added and permission granted, this activity is no longer needed.
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val REQUEST_WRITE_SETTINGS = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            setPadding(48, 96, 48, 48)
            textSize = 16f
        }

        setContentView(textView)

        if (!Settings.System.canWrite(this)) {
            textView.text = getString(R.string.permission_prompt)
            requestWriteSettingsPermission()
        } else {
            textView.text = getString(R.string.setup_complete)
        }
    }

    override fun onResume() {
        super.onResume()
        if (Settings.System.canWrite(this)) {
            val textView = findViewById<TextView>(android.R.id.content)
                ?.let { (it as? android.view.ViewGroup)?.getChildAt(0) as? TextView }
            textView?.text = getString(R.string.setup_complete)
            Toast.makeText(this, R.string.permission_granted, Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivityForResult(intent, REQUEST_WRITE_SETTINGS)
    }
}
