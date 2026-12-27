package dev.wakeup

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText

internal fun Context.prefs() = getSharedPreferences("laptop", Context.MODE_PRIVATE)

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.settings)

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
}
