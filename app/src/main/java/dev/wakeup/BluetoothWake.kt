package dev.wakeup

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

internal const val BLUETOOTH_ADDRESS = "bluetooth_address"
private val wakeRequest = Semaphore(1)

internal fun requestBluetoothWake(context: Context, address: String) {
    if (Build.VERSION.SDK_INT >= 31 &&
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PERMISSION_GRANTED
    ) {
        error("Open the widget gear and grant Nearby devices permission")
    }

    val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        ?: error("Bluetooth is not available on this phone")
    check(adapter.isEnabled) { "Turn on Bluetooth to use Bluetooth Wake" }

    val laptop = adapter.getRemoteDevice(address)
    check(laptop.bondState == BluetoothDevice.BOND_BONDED) {
        "Pair the laptop in Android Bluetooth settings first"
    }

    if (!wakeRequest.tryAcquire()) {
        error("Bluetooth wake is already in progress")
    }

    try {
        val result = ArrayBlockingQueue<Pair<Int, Int>>(1)
        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                result.offer(status to newState)
            }
        }

        // Page the laptop on Classic Bluetooth. The connection attempt is the wake trigger.
        val connection = laptop.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_BREDR)
            ?: error("Android could not start the Classic Bluetooth connection")

        try {
            val (status, state) = result.poll(8, TimeUnit.SECONDS)
                ?: error("Classic Bluetooth connection timed out")

            check(status == BluetoothGatt.GATT_SUCCESS && state == BluetoothProfile.STATE_CONNECTED) {
                "Classic Bluetooth connection failed (status $status)"
            }
        } finally {
            connection.close()
        }
    } finally {
        wakeRequest.release()
    }
}
