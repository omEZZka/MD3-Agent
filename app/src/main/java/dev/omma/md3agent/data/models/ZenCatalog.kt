package dev.omma.md3agent.data.models

import dev.omma.md3agent.llm.models.ModelInfo

object ZenCatalog {
    const val PROVIDER_ID = "opencode"
    const val BASE_URL = "https://opencode.ai/inference/openai/v1"

    val FREE_MODELS: List<ModelInfo> = listOf(
        ModelInfo(id = "big-pickle", name = "Big Pickle", contextLength = 200_000, reasoning = true, toolUse = true),
        ModelInfo(id = "deepseek-v4.1-flash-free", name = "DeepSeek V4.1 Flash Free", contextLength = 200_000, vision = true, reasoning = true, toolUse = true),
        ModelInfo(id = "mimo-v2.6-flash-free", name = "MiMo-V2.6-Flash Free", contextLength = 200_000, vision = true, reasoning = true, toolUse = true),
        ModelInfo(id = "nemotron-3.5-super-vl-free", name = "Nemotron 3.5 Super VL Free", contextLength = 1_048_576, vision = true, reasoning = true, toolUse = true),
        ModelInfo(id = "nemotron-3.5-lightning-free", name = "Nemotron 3.5 Lightning Free", contextLength = 262_144, reasoning = true, toolUse = true),
        ModelInfo(id = "hy4-flash-free", name = "Hy4 flash Free", contextLength = 1_048_576, vision = true, reasoning = true, toolUse = true),
        ModelInfo(id = "flint-40b-free", name = "Flint 40B Free", contextLength = 262_144, reasoning = true, toolUse = true),
        ModelInfo(id = "beam-free", name = "Beam Free", contextLength = 1_048_576, reasoning = true, toolUse = true),
        ModelInfo(id = "iceman-free", name = "Iceman Free", contextLength = 262_144, reasoning = true, toolUse = true),
        ModelInfo(id = "tidepool-alpha-free", name = "Tidepool Alpha Free", contextLength = 1_048_576, reasoning = true, toolUse = true),
        ModelInfo(id = "seaglass-alpha-free", name = "Seaglass Alpha Free", contextLength = 1_048_576, reasoning = true, toolUse = true),
    )

    fun isFreeModel(id: String): Boolean = id == "big-pickle" || id.endsWith("-free")
}