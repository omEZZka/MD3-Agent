package dev.omma.md3agent.data.settings

import kotlinx.serialization.Serializable

@Serializable
data class IpRotationSettings(
    val enabled: Boolean = false,
    val changeUrl: String = "",
    val intervalMinutes: Int = DEFAULT_INTERVAL_MINUTES,
    val lastRotatedAt: Long = 0L,
    val currentIp: String = "",
    val ipSince: Long = 0L,
    val lastError: String = "",
) {
    val intervalMs: Long get() = intervalMinutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES) * 60_000L

    companion object {
        const val DEFAULT_INTERVAL_MINUTES = 7
        const val MIN_INTERVAL_MINUTES = 1
        const val MAX_INTERVAL_MINUTES = 180

        val PRESETS = listOf(1, 3, 5, 7, 10, 15, 30, 60)
    }
}