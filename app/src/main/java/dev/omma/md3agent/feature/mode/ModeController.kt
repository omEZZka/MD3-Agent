package dev.omma.md3agent.feature.mode

import dev.omma.md3agent.data.settings.ModeSettings
import dev.omma.md3agent.data.settings.SettingsRepository

class ModeController(private val settings: SettingsRepository) {
    suspend fun update(transform: (ModeSettings) -> ModeSettings) {
        val before = settings.current().mode
        val after = transform(before)
        settings.updateMode { after }
        if (before.phoneControl != after.phoneControl || before.shellAndFiles != after.shellAndFiles) {
            settings.updateTools { it.followingMode(before, after) }
        }
    }
}
