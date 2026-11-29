package dev.omma.md3agent.system.ip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.omma.md3agent.App
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IpRotationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? App ?: return
        val manager = app.container.ipRotation
        val pending = goAsync()
        app.container.applicationScope.launch {
            try {
                when (intent.action) {
                    ACTION_ROTATE -> manager.onAlarm()
                    else -> manager.sync(app.container.settings.ipRotation.first())
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ROTATE = "dev.omma.md3agent.action.ROTATE_IP"

        fun scheduleBoot(context: Context) {
            val app = context.applicationContext as? App ?: return
            val manager = app.container.ipRotation
            app.container.applicationScope.launch {
                manager.sync(app.container.settings.ipRotation.first())
            }
        }
    }
}