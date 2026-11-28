package dev.huecoder.md3agent.feature.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Auto_awesome
import com.composables.icons.materialsymbols.rounded.Check_circle
import com.composables.icons.materialsymbols.rounded.Restore_from_trash
import com.composables.icons.materialsymbols.roundedfilled.Check_circle
import dev.huecoder.md3agent.R
import dev.huecoder.md3agent.data.settings.JailbreakPreset
import dev.huecoder.md3agent.ui.components.AppBottomSheet
import dev.huecoder.md3agent.ui.components.SectionHeader
import dev.huecoder.md3agent.ui.components.ShapeBadge
import dev.huecoder.md3agent.ui.haptics.clickHaptics

@Composable
internal fun JailbreakPickerSheet(
    presets: List<JailbreakPreset>,
    selectedId: String?,
    onPick: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss, modifier = Modifier.clickHaptics()) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item(key = "hint") {
                SectionHeader(stringResource(R.string.chat_jailbreak_session), topPadding = 8.dp)
                Text(
                    stringResource(R.string.jailbreak_picker_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 12.dp, bottom = 8.dp),
                )
            }
            item(key = "reset") {
                SegmentedListItem(
                    onClick = { onPick(null); onDismiss() },
                    selected = selectedId == null,
                    shapes = ListItemDefaults.segmentedShapes(0, presets.size + 1),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    leadingContent = { ShapeBadge(MaterialSymbols.Rounded.Restore_from_trash) },
                    trailingContent = if (selectedId == null) {
                        { Icon(MaterialSymbols.RoundedFilled.Check_circle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    },
                ) { Text(stringResource(R.string.jailbreak_reset), style = MaterialTheme.typography.titleMediumEmphasized) }
            }
            itemsIndexed(presets, key = { _, preset -> preset.id }) { index, preset ->
                val selected = preset.id == selectedId
                SegmentedListItem(
                    onClick = { onPick(preset.id); onDismiss() },
                    selected = selected,
                    shapes = ListItemDefaults.segmentedShapes(index + 1, presets.size + 1),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                    leadingContent = { ShapeBadge(MaterialSymbols.Rounded.Auto_awesome) },
                    supportingContent = {
                        Text(
                            preset.description.ifBlank { preset.tags.joinToString(", ") },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingContent = if (selected) {
                        { Icon(MaterialSymbols.RoundedFilled.Check_circle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    },
                ) { Text(preset.name, style = MaterialTheme.typography.titleMediumEmphasized) }
            }
        }
    }
}
