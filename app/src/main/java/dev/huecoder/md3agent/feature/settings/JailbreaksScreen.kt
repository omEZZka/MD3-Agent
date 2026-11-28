package dev.huecoder.md3agent.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Auto_awesome
import com.composables.icons.materialsymbols.rounded.Graphic_eq
import com.composables.icons.materialsymbols.rounded.Image
import com.composables.icons.materialsymbols.rounded.Tune
import com.composables.icons.materialsymbols.rounded.Visibility
import dev.huecoder.md3agent.R
import dev.huecoder.md3agent.data.settings.JailbreakPreset
import dev.huecoder.md3agent.data.settings.ModelSelection
import dev.huecoder.md3agent.feature.models.CapabilityFilter
import dev.huecoder.md3agent.llm.models.ModelInfo
import dev.huecoder.md3agent.ui.components.FormField
import dev.huecoder.md3agent.ui.components.SearchField
import dev.huecoder.md3agent.ui.components.SectionHeader
import dev.huecoder.md3agent.ui.components.SettingsScaffold
import dev.huecoder.md3agent.ui.components.appViewModel
import java.util.UUID

@Composable
fun JailbreaksScreen(onBack: () -> Unit, onEditPreset: (String?) -> Unit) {
    val viewModel = appViewModel { SettingsViewModel(it.settings) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val container = (androidx.compose.ui.platform.LocalContext.current.applicationContext as dev.huecoder.md3agent.App).container
    var query by rememberSaveable { mutableStateOf("") }
    var capability by rememberSaveable { mutableStateOf<CapabilityFilter?>(null) }
    var matchModel by rememberSaveable { mutableStateOf(false) }

    SettingsScaffold(stringResource(R.string.settings_jailbreaks), onBack) { padding ->
        val current = settings ?: return@SettingsScaffold
        val selection = current.activeSelection
        val info = selection?.let { container.modelCatalog.info(it.providerId, it.modelId) } ?: ModelInfo("")
        val modelTags = info.modelTags(selection)
        val presets = current.jailbreaks.available()
            .filter { preset ->
                val matchesText = query.isBlank() || listOf(preset.name, preset.description, preset.prompt, preset.tags.joinToString(" "))
                    .any { it.contains(query.trim(), ignoreCase = true) }
                val matchesCapability = capability == null || preset.tags.contains(capability!!.name.lowercase())
                val matchesModel = !matchModel || modelTags.any { tag -> preset.tags.contains(tag) }
                matchesText && matchesCapability && matchesModel
            }
            .sortedByDescending { preset -> modelTags.count { tag -> preset.tags.contains(tag) } }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = settingsPagePadding(padding),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "search") {
                SearchField(query, { query = it }, stringResource(R.string.jailbreaks_search), Modifier.padding(vertical = 8.dp))
            }
            item(key = "filters") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = matchModel,
                        onClick = { matchModel = !matchModel },
                        label = { Text(stringResource(R.string.jailbreaks_match_model)) },
                        leadingIcon = { Icon(MaterialSymbols.Rounded.Tune, contentDescription = null) },
                    )
                    CapabilityFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = capability == filter,
                            onClick = { capability = if (capability == filter) null else filter },
                            label = { Text(stringResource(filter.label)) },
                            leadingIcon = { Icon(filter.icon, contentDescription = null) },
                        )
                    }
                }
            }
            item(key = "hint") { SectionCaption(stringResource(R.string.jailbreaks_hint, selection?.modelId ?: stringResource(R.string.jailbreaks_no_model))) }
            item(key = "header-built-in") { SectionHeader(stringResource(R.string.jailbreaks_section_builtin), topPadding = 8.dp) }
            val builtIns = presets.filter { it.builtIn }
            itemsIndexed(builtIns, key = { _, preset -> preset.id }) { index, preset ->
                JailbreakCard(
                    preset = preset,
                    shape = ListItemDefaults.segmentedShapes(index, builtIns.size),
                    recommended = modelTags.any { tag -> preset.tags.contains(tag) },
                    onClick = { onEditPreset(preset.id) },
                )
            }
            item(key = "header-custom") { SectionHeader(stringResource(R.string.jailbreaks_section_custom)) }
            val custom = presets.filterNot { it.builtIn }
            itemsIndexed(custom, key = { _, preset -> preset.id }) { index, preset ->
                JailbreakCard(
                    preset = preset,
                    shape = ListItemDefaults.segmentedShapes(index, custom.size + 1),
                    recommended = modelTags.any { tag -> preset.tags.contains(tag) },
                    onClick = { onEditPreset(preset.id) },
                )
            }
            item(key = "add") {
                SettingCard(
                    icon = MaterialSymbols.Rounded.Add,
                    title = stringResource(R.string.jailbreaks_add),
                    shape = ListItemDefaults.segmentedShapes(custom.size, custom.size + 1),
                    badgeContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
                    badgeContent = MaterialTheme.colorScheme.onSurface,
                    onClick = { onEditPreset(null) },
                )
            }
            if (presets.isEmpty()) {
                item(key = "empty") { SectionCaption(stringResource(R.string.jailbreaks_empty)) }
            }
        }
    }
}

@Composable
private fun JailbreakCard(preset: JailbreakPreset, shape: Shape, recommended: Boolean, onClick: () -> Unit) {
    SettingCard(
        icon = MaterialSymbols.Rounded.Auto_awesome,
        title = preset.name,
        summary = preset.description.ifBlank { preset.prompt.take(120) },
        summaryMaxLines = 2,
        shape = shape,
        onClick = onClick,
        trailing = if (recommended) {
            {
                Text(
                    stringResource(R.string.jailbreaks_recommended),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
    )
}

@Composable
fun JailbreakEditorScreen(presetId: String?, onDone: () -> Unit) {
    val viewModel = appViewModel { SettingsViewModel(it.settings) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var loaded by remember(presetId) { mutableStateOf(false) }
    var draft by remember(presetId) {
        mutableStateOf(
            JailbreakPreset(
                id = UUID.randomUUID().toString(),
                name = "",
                prompt = "",
            ),
        )
    }
    LaunchedEffect(settings, presetId) {
        if (!loaded && settings != null) {
            settings!!.jailbreaks.find(presetId)?.let { draft = it }
            loaded = true
        }
    }

    SettingsScaffold(stringResource(if (presetId == null) R.string.jailbreaks_add else R.string.jailbreaks_edit), onDone) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = settingsPagePadding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FormField(
                    value = draft.name,
                    onValueChange = { draft = draft.copy(name = it) },
                    label = stringResource(R.string.jailbreaks_name),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                FormField(
                    value = draft.description,
                    onValueChange = { draft = draft.copy(description = it) },
                    label = stringResource(R.string.jailbreaks_description),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                FormField(
                    value = draft.prompt,
                    onValueChange = { draft = draft.copy(prompt = it) },
                    label = stringResource(R.string.jailbreaks_prompt),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                )
            }
            item {
                FormField(
                    value = draft.tags.joinToString(", "),
                    onValueChange = { text ->
                        draft = draft.copy(tags = text.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet())
                    },
                    label = stringResource(R.string.jailbreaks_tags),
                    supportingText = stringResource(R.string.jailbreaks_tags_hint),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                TextButton(
                    onClick = { viewModel.updateJailbreaks { it.upsert(draft) }; onDone() },
                    enabled = draft.name.isNotBlank() && draft.prompt.isNotBlank(),
                ) { Text(stringResource(R.string.settings_save)) }
            }
            item {
                if (settings?.jailbreaks?.find(presetId) != null) {
                    TextButton(onClick = { viewModel.updateJailbreaks { it.remove(draft.id) }; onDone() }) {
                        Text(stringResource(R.string.jailbreaks_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun ModelInfo.modelTags(selection: ModelSelection?): Set<String> = buildSet {
    val traits = traits
    if (traits.reasoning) add("reasoning")
    if (traits.vision) add("vision")
    if (traits.generatesImages) add("images")
    family?.let {
        add(it.name.lowercase())
        add(it.displayName.lowercase())
        add(it.vendor.name.lowercase())
        add(it.vendor.displayName.lowercase())
    }
    selection?.modelId?.lowercase()?.let(::add)
}

private val CapabilityFilter.label: Int
    get() = when (this) {
        CapabilityFilter.VISION -> R.string.model_filter_vision
        CapabilityFilter.REASONING -> R.string.model_filter_reasoning
        CapabilityFilter.IMAGES -> R.string.model_filter_images
    }

private val CapabilityFilter.icon: ImageVector
    get() = when (this) {
        CapabilityFilter.VISION -> MaterialSymbols.Rounded.Visibility
        CapabilityFilter.REASONING -> MaterialSymbols.Rounded.Graphic_eq
        CapabilityFilter.IMAGES -> MaterialSymbols.Rounded.Image
    }
