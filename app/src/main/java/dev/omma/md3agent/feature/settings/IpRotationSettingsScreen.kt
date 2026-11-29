package dev.omma.md3agent.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Language
import com.composables.icons.materialsymbols.rounded.Refresh
import com.composables.icons.materialsymbols.rounded.Timer
import dev.omma.md3agent.App
import dev.omma.md3agent.R
import dev.omma.md3agent.data.settings.IpRotationSettings
import dev.omma.md3agent.ui.components.DropdownOption
import dev.omma.md3agent.ui.components.FormField
import dev.omma.md3agent.ui.components.SaveAction
import dev.omma.md3agent.ui.components.SettingsScaffold
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.max

@Composable
fun IpRotationSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as App).container
    val scope = rememberCoroutineScope()
    val live by container.settings.ipRotation.collectAsStateWithLifecycle(initialValue = IpRotationSettings())
    var draft by remember { mutableStateOf<IpRotationSettings?>(null) }
    var saved by remember { mutableStateOf<IpRotationSettings?>(null) }
    var busy by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        val initial = container.settings.ipRotation.first()
        draft = initial
        saved = initial
        container.ipRotation.refreshIp()
        while (true) {
            delay(1_000L)
            now = System.currentTimeMillis()
        }
    }

    val save = draft?.let { current ->
        val cleaned = current.copy(changeUrl = current.changeUrl.trim())
        SaveAction(isDirty = cleaned != saved, canSave = !cleaned.enabled || cleaned.changeUrl.isNotBlank()) {
            scope.launch {
                container.settings.updateIpRotation { stored ->
                    stored.copy(enabled = cleaned.enabled, changeUrl = cleaned.changeUrl, intervalMinutes = cleaned.intervalMinutes)
                }
                saved = cleaned
                onBack()
            }
        }
    }

    SettingsScaffold(stringResource(R.string.settings_ip_rotation), onBack, save = save) { padding ->
        val current = draft ?: return@SettingsScaffold
        Column(Modifier.settingsPage(padding)) {
            CardGroup {
                card { shape ->
                    SettingCard(
                        icon = MaterialSymbols.Rounded.Language,
                        title = stringResource(R.string.ip_rotation_current_ip),
                        summary = live.currentIp.ifBlank { stringResource(R.string.ip_rotation_unknown) },
                        shape = shape,
                        below = {
                            Text(
                                stringResource(R.string.ip_rotation_ip_since, formatDuration(live.ipSince, now)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (live.lastRotatedAt > 0L) {
                                Text(
                                    stringResource(R.string.ip_rotation_last_rotated, formatTime(live.lastRotatedAt, context)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    busy = true
                                    container.ipRotation.refreshIp()
                                    busy = false
                                }
                            }, enabled = !busy) {
                                Text(stringResource(R.string.ip_rotation_refresh))
                            }
                        },
                    )
                }
                card { shape ->
                    SwitchCard(
                        icon = MaterialSymbols.Rounded.Refresh,
                        title = stringResource(R.string.ip_rotation_enabled),
                        summary = stringResource(R.string.ip_rotation_enabled_summary),
                        checked = current.enabled,
                        onCheckedChange = { draft = current.copy(enabled = it) },
                        shape = shape,
                    )
                }
                card { shape ->
                    MenuCard(
                        icon = MaterialSymbols.Rounded.Timer,
                        title = stringResource(R.string.ip_rotation_interval),
                        options = IpRotationSettings.PRESETS.map {
                            DropdownOption(it, stringResource(R.string.ip_rotation_minutes, it))
                        },
                        selected = current.intervalMinutes,
                        onSelect = { draft = current.copy(intervalMinutes = it) },
                        shape = shape,
                    )
                }
                card { shape ->
                    FieldsCard(shape) {
                        FormField(
                            value = current.changeUrl,
                            onValueChange = { draft = current.copy(changeUrl = it) },
                            label = stringResource(R.string.ip_rotation_url),
                            placeholder = stringResource(R.string.ip_rotation_url_placeholder),
                            enabled = current.enabled,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            if (live.lastError.isNotBlank()) {
                Text(
                    live.lastError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = CAPTION_TOP),
                )
            }
            FilledTonalButton(
                onClick = {
                    scope.launch {
                        busy = true
                        container.ipRotation.rotateNow()
                        busy = false
                    }
                },
                enabled = !busy && current.changeUrl.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().padding(top = CAPTION_TOP),
            ) {
                Text(if (busy) stringResource(R.string.ip_rotation_rotating) else stringResource(R.string.ip_rotation_rotate_now))
            }
            SectionCaption(stringResource(R.string.ip_rotation_hint), Modifier.padding(top = CAPTION_TOP))
        }
    }
}

private fun formatDuration(since: Long, now: Long): String {
    if (since <= 0L) return "—"
    val seconds = max(0L, (now - since) / 1_000L)
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val rest = seconds % 60
    return when {
        hours > 0 -> "%d:%02d:%02d".format(Locale.getDefault(), hours, minutes, rest)
        minutes > 0 -> "%d:%02d".format(Locale.getDefault(), minutes, rest)
        else -> "%d".format(Locale.getDefault(), rest)
    }
}

@Composable
private fun formatTime(epochMillis: Long, context: android.content.Context): String {
    val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()
    val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
    return Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(formatter)
}

private val CAPTION_TOP = 12.dp