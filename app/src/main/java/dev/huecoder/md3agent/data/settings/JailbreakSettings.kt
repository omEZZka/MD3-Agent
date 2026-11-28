package dev.huecoder.md3agent.data.settings

import kotlinx.serialization.Serializable

@Serializable
data class JailbreakPreset(
    val id: String,
    val name: String,
    val prompt: String,
    val description: String = "",
    val tags: Set<String> = emptySet(),
    val builtIn: Boolean = false,
)

@Serializable
data class JailbreakSettings(
    val custom: List<JailbreakPreset> = emptyList(),
    val sessionPresets: Map<String, String> = emptyMap(),
    val hiddenBuiltIns: Set<String> = emptySet(),
) {
    fun available(): List<JailbreakPreset> =
        JailbreakCatalog.all.filterNot { it.id in hiddenBuiltIns } + custom

    fun find(id: String?): JailbreakPreset? = id?.let { key -> available().firstOrNull { it.id == key } }

    fun forSession(chatId: String?): JailbreakPreset? = chatId?.let { find(sessionPresets[it]) }

    fun upsert(preset: JailbreakPreset): JailbreakSettings = copy(
        custom = if (custom.any { it.id == preset.id }) {
            custom.map { if (it.id == preset.id) preset else it }
        } else {
            custom + preset
        },
        hiddenBuiltIns = hiddenBuiltIns - preset.id,
    )

    fun remove(id: String): JailbreakSettings = JailbreakSettings(
        custom = custom.filterNot { it.id == id },
        sessionPresets = sessionPresets.filterValues { it != id },
        hiddenBuiltIns = if (JailbreakCatalog.contains(id)) hiddenBuiltIns + id else hiddenBuiltIns,
    )

    fun applyToSession(chatId: String, presetId: String?): JailbreakSettings = copy(
        sessionPresets = if (presetId == null) sessionPresets - chatId else sessionPresets + (chatId to presetId),
    )
}
