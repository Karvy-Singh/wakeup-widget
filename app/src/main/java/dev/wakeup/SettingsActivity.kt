package dev.wakeup

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import java.util.Locale

internal fun Context.prefs() = getSharedPreferences("laptop", Context.MODE_PRIVATE)

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.settings)

        val mac = findViewById<EditText>(R.id.mac)
        val broadcast = findViewById<EditText>(R.id.broadcast)
        val bluetooth = findViewById<EditText>(R.id.bluetooth)

        mac.setText(prefs().getString("mac", ""))
        broadcast.setText(prefs().getString("broadcast", ""))
        bluetooth.setText(prefs().getString(BLUETOOTH_ADDRESS, ""))

        findViewById<Button>(R.id.save).setOnClickListener {
            saveSettings(mac, broadcast, bluetooth)
        }
    }

    private fun saveSettings(mac: EditText, broadcast: EditText, bluetooth: EditText) {
        val address = mac.text.toString().trim()
        val destination = broadcast.text.toString().trim().ifEmpty { "255.255.255.255" }
        val bluetoothAddress = bluetooth.text.toString().trim().uppercase(Locale.ROOT)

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

        if (bluetoothAddress.isNotEmpty()) {
            if (!BluetoothAdapter.checkBluetoothAddress(bluetoothAddress)) {
                bluetooth.error = "Enter the laptop's Bluetooth MAC address"
                return
            }

            if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), BLUETOOTH_PERMISSION)
                return
            }
        }

        prefs().edit()
            .putString("mac", address)
            .putString("broadcast", destination)
            .putString(BLUETOOTH_ADDRESS, bluetoothAddress)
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

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == BLUETOOTH_PERMISSION) {
            if (grantResults.firstOrNull() == PERMISSION_GRANTED) {
                findViewById<Button>(R.id.save).performClick()
            } else {
                findViewById<EditText>(R.id.bluetooth).error =
                    "Allow Nearby devices or clear this field to use Wi-Fi Wake"
            }
        }
    }

    companion object {
        private const val BLUETOOTH_PERMISSION = 1
    }
}
