package dev.wakeup

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.RemoteViews
import android.widget.Toast
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import kotlin.concurrent.thread

class LaptopWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = RemoteViews(context.packageName, R.layout.widget)
        val settings = PendingIntent.getActivity(
            context,
            0,
            Intent(context, SettingsActivity::class.java),
            FLAGS
        )

        views.setOnClickPendingIntent(R.id.settings, settings)
        views.setOnClickPendingIntent(R.id.wake, buttonIntent(context, WAKE, settings))
        views.setOnClickPendingIntent(R.id.sleep, buttonIntent(context, SLEEP, settings))

        manager.updateAppWidget(ids, views)
    }

    private fun buttonIntent(
        context: Context,
        action: String,
        settings: PendingIntent
    ): PendingIntent {
        if (!context.prefs().contains("mac")) {
            return settings
        }

        val intent = Intent(context, LaptopWidget::class.java).setAction(action)
        return PendingIntent.getBroadcast(context, 0, intent, FLAGS)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        if (action != WAKE && action != SLEEP) {
            super.onReceive(context, intent)
            return
        }

        Log.i(TAG, "Widget action received: $action")
        val pending = goAsync()

        thread {
            try {
                val prefs = context.prefs()
                val bluetooth = prefs.getString(BLUETOOTH_ADDRESS, "").orEmpty()

                if (action == WAKE && bluetooth.isNotEmpty()) {
                    Log.i(TAG, "Connecting to $bluetooth over Classic Bluetooth (BR/EDR)")
                    requestBluetoothWake(context, bluetooth)
                    Log.i(TAG, "Classic Bluetooth connected")
                    notify(context, "Classic Bluetooth connected")
                    return@thread
                }

                val mac = prefs.getString("mac", "").orEmpty()
                val broadcast = prefs.getString("broadcast", "255.255.255.255").orEmpty()
                val wake = action == WAKE
                val packet = if (wake) Packets.wake(mac) else Packets.sleep(mac)

                sendPacket(packet, broadcast, if (wake) 9 else 40009)
                notify(context, if (wake) "Wake packet sent" else "Sleep request sent")
            } catch (error: Exception) {
                Log.e(TAG, "Could not send $action", error)
                notify(context, error.message ?: "Could not send packet")
            } finally {
                pending.finish()
            }
        }
    }

    private fun sendPacket(data: ByteArray, broadcast: String, port: Int) {
        val destination = InetAddress.getByName(broadcast)
        val localAddress = NetworkInterface.getNetworkInterfaces()
            .asSequence()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses.asSequence() }
            .firstOrNull { it.broadcast == destination }
            ?.address

        val packet = DatagramPacket(
            data,
            data.size,
            destination,
            port
        )

        Log.i(
            TAG,
            "Sending UDP to $broadcast:$port, binding to ${localAddress?.hostAddress ?: "default interface"}"
        )

        DatagramSocket(InetSocketAddress(localAddress, 0)).use { socket ->
            socket.broadcast = true
            socket.send(packet)
        }

        Log.i(TAG, "Sent ${data.size} bytes to $broadcast:$port")
    }

    private fun notify(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val TAG = "Wakeup"
        private const val WAKE = "dev.wakeup.WAKE"
        private const val SLEEP = "dev.wakeup.SLEEP"
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, LaptopWidget::class.java)
            val ids = manager.getAppWidgetIds(provider)

            LaptopWidget().onUpdate(context, manager, ids)
        }
    }
}
