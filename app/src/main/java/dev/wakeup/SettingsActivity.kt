package dev.wakeup

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText

internal fun Context.prefs() = getSharedPreferences("laptop", Context.MODE_PRIVATE)

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.settings)
        applyInsets()

        val mac = findViewById<EditText>(R.id.mac)
        val broadcast = findViewById<EditText>(R.id.broadcast)

        mac.setText(prefs().getString("mac", ""))
        broadcast.setText(prefs().getString("broadcast", ""))

        findViewById<Button>(R.id.save).setOnClickListener {
            saveSettings(mac, broadcast)
        }
    }

    private fun saveSettings(mac: EditText, broadcast: EditText) {
        val address = mac.text.toString().trim()
        val destination = broadcast.text.toString().trim().ifEmpty { "255.255.255.255" }

        try {
            Packets.mac(address)
        } catch (error: IllegalArgumentException) {
            mac.error = error.message
            return
        }

        if (!Packets.validBroadcast(destination)) {
            broadcast.error = "Use an IPv4 address like 192.168.1.255"
            return
        }

        prefs().edit()
            .putString("mac", address)
            .putString("broadcast", destination)
            .apply()

        LaptopWidget.refresh(this)

        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

        setResult(RESULT_OK, result)
        finish()
    }

    private fun applyInsets() {
        if (Build.VERSION.SDK_INT < 35) {
            return
        }

        val root = findViewById<View>(R.id.settings_root)
        val padding = (24 * resources.displayMetrics.density).toInt()

        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())

            view.setPadding(
                padding + bars.left,
                padding + bars.top,
                padding + bars.right,
                padding + bars.bottom
            )

            insets
        }
    }
}
