package dev.omma.md3agent.system.ip

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.omma.md3agent.data.settings.IpRotationSettings
import dev.omma.md3agent.data.settings.SettingsRepository
import dev.omma.md3agent.net.HttpClientProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

class IpRotationManager(
    private val context: Context,
    private val settings: SettingsRepository,
    private val httpClients: HttpClientProvider,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val mutex = Mutex()
    private val running = AtomicBoolean(false)

    suspend fun sync(config: IpRotationSettings) {
        val intent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, IpRotationReceiver::class.java).setAction(IpRotationReceiver.ACTION_ROTATE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(intent)
        if (!config.enabled || config.changeUrl.isBlank()) return
        val anchor = config.lastRotatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
        val next = anchor + config.intervalMs
        schedule(next, intent)
    }

    suspend fun onAlarm() {
        if (!running.compareAndSet(false, true)) return
        try {
            val config = settings.ipRotation.first()
            val intent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                Intent(context, IpRotationReceiver::class.java).setAction(IpRotationReceiver.ACTION_ROTATE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarms.cancel(intent)
            if (config.enabled && config.changeUrl.isNotBlank()) {
                rotateLocked(config)
            }
            schedule(System.currentTimeMillis() + config.intervalMs, intent)
        } finally {
            running.set(false)
        }
    }

    suspend fun rotateNow(): IpRotationSettings = mutex.withLock {
        if (!running.compareAndSet(false, true)) return settings.ipRotation.first()
        try {
            val config = settings.ipRotation.first()
            rotateLocked(config)
            val updated = settings.ipRotation.first()
            sync(updated)
            updated
        } finally {
            running.set(false)
        }
    }

    suspend fun refreshIp(): IpRotationSettings = mutex.withLock {
        val config = settings.ipRotation.first()
        val now = System.currentTimeMillis()
        val probe = probeIp()
        val updated = if (probe.isNullOrBlank()) {
            if (config.lastError.isBlank() || config.lastError == ERROR_IP) config else config.copy(lastError = ERROR_IP)
        } else if (probe == config.currentIp) {
            config.copy(lastError = "")
        } else {
            config.copy(currentIp = probe, ipSince = now, lastError = "")
        }
        settings.updateIpRotation { updated }
        updated
    }

    private suspend fun rotateLocked(config: IpRotationSettings) {
        if (config.changeUrl.isBlank()) {
            finishRotation(config, ERROR_URL)
            return
        }
        val previousIp = config.currentIp
        val called = callChangeUrl(config.changeUrl)
        if (!called) {
            finishRotation(config, ERROR_WEBHOOK)
            return
        }
        delay(COOLDOWN_MS)
        val newIp = probeIp()
        if (newIp.isNullOrBlank()) {
            finishRotation(config, ERROR_IP)
            return
        }
        val now = System.currentTimeMillis()
        val changed = newIp != previousIp
        settings.updateIpRotation { current ->
            current.copy(
                lastRotatedAt = now,
                currentIp = if (changed || current.currentIp.isBlank()) newIp else current.currentIp,
                ipSince = if (changed || current.ipSince == 0L) now else current.ipSince,
                lastError = if (changed) "" else ERROR_UNCHANGED,
            )
        }
    }

    private suspend fun finishRotation(config: IpRotationSettings, error: String) {
        settings.updateIpRotation { current ->
            current.copy(lastRotatedAt = System.currentTimeMillis(), lastError = error)
        }
    }

    private suspend fun callChangeUrl(url: String): Boolean = try {
        val request = Request.Builder().url(url).get().build()
        httpClients.current().newCall(request).execute().use { response ->
            response.isSuccessful
        }
    } catch (_: Exception) {
        false
    }

    private suspend fun probeIp(): String? {
        val traceIp = try {
            val request = Request.Builder().url(TRACE_URL).get().build()
            httpClients.current().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body.string()
                body.lineSequence().firstOrNull { it.startsWith("ip=") }
                    ?.removePrefix("ip=")?.trim()?.takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
        if (!traceIp.isNullOrBlank()) return traceIp
        return try {
            val request = Request.Builder().url(IPIFY_URL).get().build()
            httpClients.current().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                JSONObject(response.body.string()).optString("ip", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun schedule(triggerAt: Long, intent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
            }
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val ERROR_URL = "Укажите ссылку для смены IP"
        const val ERROR_WEBHOOK = "Ссылка для смены IP не ответила"
        const val ERROR_IP = "Не удалось узнать текущий IP"
        const val ERROR_UNCHANGED = "IP не изменился"

        private const val REQUEST_CODE = 7_400
        private const val COOLDOWN_MS = 2_000L
        private const val TRACE_URL = "https://www.cloudflare.com/cdn-cgi/trace"
        private const val IPIFY_URL = "https://api64.ipify.org?format=json"
    }
}