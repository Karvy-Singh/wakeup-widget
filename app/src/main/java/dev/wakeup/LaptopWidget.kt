package dev.wakeup

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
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

        val pending = goAsync()

        thread {
            try {
                val prefs = context.prefs()
                val mac = prefs.getString("mac", "").orEmpty()
                val broadcast = prefs.getString("broadcast", "255.255.255.255").orEmpty()
                val wake = action == WAKE
                val packet = if (wake) Packets.wake(mac) else Packets.sleep(mac)

                sendPacket(packet, broadcast, if (wake) 9 else 40009)
                notify(context, if (wake) "Wake packet sent" else "Sleep request sent")
            } catch (error: Exception) {
                notify(context, error.message ?: "Could not send packet")
            } finally {
                pending.finish()
            }
        }
    }

    private fun sendPacket(data: ByteArray, broadcast: String, port: Int) {
        val packet = DatagramPacket(
            data,
            data.size,
            InetAddress.getByName(broadcast),
            port
        )

        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.send(packet)
        }
    }

    private fun notify(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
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
