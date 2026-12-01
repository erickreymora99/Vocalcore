package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AmbienceType
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import kotlin.math.roundToInt

private enum class SettingsPickerType {
    ROLE, TIMBRE, AMBIENCE
}

@Composable
fun SettingsScreen(
    uiState: VocalCorUiState,
    onSelectRole: (UserRole) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectNotation: (NoteNotation) -> Unit,
    onOpenOnboarding: () -> Unit,
    onSelectTimbre: (TimbreType) -> Unit,
    onSelectAmbience: (AmbienceType) -> Unit,
    onSelectTuningSystem: (TuningSystem) -> Unit,
    onPickSoundFont: () -> Unit,
    onClearSoundFont: () -> Unit,
    onSelectA4Hz: (Int) -> Unit,
    onSetGuideMix: (Float) -> Unit,
    onToggleBridge: (Boolean) -> Unit,
    onToggleCadence: (Boolean) -> Unit,
    onToggleManualJumpAlert: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleBackgroundPlayback: (Boolean) -> Unit,
    onUpdateVoiceBound: (Int, Int?, Int?) -> Unit,
    onRestoreDefaults: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var activePicker by remember { mutableStateOf<SettingsPickerType?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("settings_scroll_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Profile, Theme & Notation Card
            item {
                SettingsCard(title = "Perfil, apariencia y notación") {
                    SettingPickerRow(
                        label = "Cuerda o rol activo",
                        value = uiState.role.label,
                        tag = "settings_role_picker_row",
                        onClick = { activePicker = SettingsPickerType.ROLE }
                    )

                    HorizontalDivider(color = ext.outlineSubtle)

                    Text(
                        text = "Notación musical",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        NoteNotation.entries.forEachIndexed { idx, n ->
                            SegmentedButton(
                                selected = uiState.noteNotation == n,
                                onClick = { onSelectNotation(n) },
                                shape = SegmentedButtonDefaults.itemShape(idx, NoteNotation.entries.size),
                                modifier = Modifier.testTag("settings_notation_${n.key}")
                            ) {
                                Text(n.label, maxLines = 1)
                            }
                        }
                    }

                    Text(
                        text = "Tema visual",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = uiState.themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                modifier = Modifier.testTag("settings_theme_${mode.key}")
                            ) {
                                Text(mode.label, maxLines = 1)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_onboarding"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Abrir asistente de bienvenida")
                    }
                }
            }

            // 2. Audio, Acoustics & SoundFont Card
            item {
                SettingsCard(title = "Sonido y acústica") {
                    SettingPickerRow(
                        label = "Timbre guía",
                        value = uiState.timbre.label,
                        tag = "settings_timbre_picker_row",
                        onClick = { activePicker = SettingsPickerType.TIMBRE }
                    )

                    HorizontalDivider(color = ext.outlineSubtle)

                    SettingPickerRow(
                        label = "Acústica de sala",
                        value = uiState.ambience.label,
                        tag = "settings_ambience_picker_row",
                        onClick = { activePicker = SettingsPickerType.AMBIENCE }
                    )

                    HorizontalDivider(color = ext.outlineSubtle)

                    Text(
                        text = "Sistema de afinación",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        TuningSystem.entries.forEachIndexed { idx, ts ->
                            SegmentedButton(
                                selected = uiState.tuningSystem == ts,
                                onClick = { onSelectTuningSystem(ts) },
                                shape = SegmentedButtonDefaults.itemShape(idx, TuningSystem.entries.size),
                                modifier = Modifier.testTag("settings_tuning_${ts.key}")
                            ) {
                                Text(
                                    text = if (ts == TuningSystem.EQUAL) "Igual (12-TET)" else "Justa (a capella)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Text(
                        text = "Diapasón La4",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val a4Options = listOf(440, 442, 432)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        a4Options.forEachIndexed { idx, hz ->
                            SegmentedButton(
                                selected = uiState.a4Hz == hz,
                                onClick = { onSelectA4Hz(hz) },
                                shape = SegmentedButtonDefaults.itemShape(idx, a4Options.size),
                                modifier = Modifier.testTag("settings_a4_$hz")
                            ) {
                                Text("$hz Hz", maxLines = 1)
                            }
                        }
                    }

                    HorizontalDivider(color = ext.outlineSubtle)

                    // SoundFont .sf2 Loader
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Banco de sonidos (.sf2)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.customSoundFontName ?: "Motor acústico nativo VST",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (uiState.customSoundFontName != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                uiState.customSoundFontSummary?.let { summary ->
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (uiState.customSoundFontName != null) {
                                IconButton(
                                    onClick = onClearSoundFont,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("settings_sf2_clear_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Quitar SoundFont",
                                        tint = ext.stop
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onPickSoundFont,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_sf2_load_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (uiState.customSoundFontName != null) "Cambiar archivo .sf2" else "Cargar archivo .sf2")
                        }
                    }

                    HorizontalDivider(color = ext.outlineSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mezcla Guía / Piano",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Guía ${(uiState.guideMix * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = uiState.guideMix,
                        onValueChange = onSetGuideMix,
                        valueRange = 0.15f..0.95f,
                        modifier = Modifier.testTag("settings_guide_mix_slider")
                    )
                }
            }

            // 3. Behavior Switches
            item {
                SettingsCard(title = "Comportamiento del ensayo") {
                    SettingsSwitchRow(
                        title = "Activar extensión Puente (+ Puente)",
                        subtitle = "Permite subir al agudo completo y bajar al grave profundo",
                        checked = uiState.bridgeEnabled,
                        tag = "settings_switch_bridge",
                        onCheckedChange = onToggleBridge
                    )
                    HorizontalDivider(color = ext.outlineSubtle)
                    SettingsSwitchRow(
                        title = "Enlace armónico al modular",
                        subtitle = "Cadencia suave I–V–I antes de cada nueva tonalidad",
                        checked = uiState.cadenceEnabled,
                        tag = "settings_switch_cadence",
                        onCheckedChange = onToggleCadence
                    )
                    HorizontalDivider(color = ext.outlineSubtle)
                    SettingsSwitchRow(
                        title = "Aviso armónico en saltos manuales",
                        subtitle = "Prepara la nueva tonalidad al pulsar Grave o Agudo",
                        checked = uiState.manualJumpAlert,
                        tag = "settings_switch_manual_jump",
                        onCheckedChange = onToggleManualJumpAlert
                    )
                    HorizontalDivider(color = ext.outlineSubtle)
                    SettingsSwitchRow(
                        title = "Vibración háptica",
                        subtitle = "Respuesta táctil suave al pulsar controles y teclas",
                        checked = uiState.hapticEnabled,
                        tag = "settings_switch_haptic",
                        onCheckedChange = onToggleHaptic
                    )
                    HorizontalDivider(color = ext.outlineSubtle)
                    SettingsSwitchRow(
                        title = "Reproducir en segundo plano",
                        subtitle = "Sigue tocando la guía con pantalla bloqueada y control en notificación",
                        checked = uiState.backgroundPlaybackEnabled,
                        tag = "settings_switch_background_playback",
                        onCheckedChange = onToggleBackgroundPlayback
                    )
                }
            }

            // 4. SATB Voice Range Editor
            item {
                SettingsCard(title = "Límites SATB personalizados") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ajusta la extensión completa de cada cuerda",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRestoreDefaults,
                            modifier = Modifier.testTag("settings_restore_ranges_button")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Restaurar")
                        }
                    }

                    uiState.voices.forEachIndexed { idx, v ->
                        val vColor = v.color(ext)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(vColor)
                                    )
                                    Text(
                                        text = v.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BoundStepper(
                                        label = "Grave",
                                        midi = v.loFull,
                                        notation = uiState.noteNotation,
                                        onStep = { delta ->
                                            val next = (v.loFull + delta).coerceIn(NoteHelper.MIN_MIDI, v.hiFull - 1)
                                            onUpdateVoiceBound(idx, next, null)
                                        },
                                        tagPrefix = "satb_lo_$idx"
                                    )
                                    BoundStepper(
                                        label = "Agudo",
                                        midi = v.hiFull,
                                        notation = uiState.noteNotation,
                                        onStep = { delta ->
                                            val next = (v.hiFull + delta).coerceIn(v.loFull + 1, NoteHelper.MAX_MIDI)
                                            onUpdateVoiceBound(idx, null, next)
                                        },
                                        tagPrefix = "satb_hi_$idx"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Privacy Card
            item {
                SettingsCard(title = "Privacidad y procesamiento") {
                    Text(
                        text = "El micrófono se analiza 100% en local. «Escúchate» usa solo memoria RAM temporal y nunca guarda archivos ni envía datos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenPrivacy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_privacy_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ver política de privacidad")
                    }
                }
            }
        }
    }

    // Picker Dialogs
    when (activePicker) {
        SettingsPickerType.ROLE -> {
            SettingsOptionPickerDialog(
                title = "Cuerda o rol activo",
                options = UserRole.entries.map { Triple(it, it.label, "settings_role_${it.key}") },
                selected = uiState.role,
                onSelect = {
                    onSelectRole(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerType.TIMBRE -> {
            SettingsOptionPickerDialog(
                title = "Timbre guía",
                options = TimbreType.entries.map { Triple(it, it.label, "settings_timbre_${it.key}") },
                selected = uiState.timbre,
                onSelect = {
                    onSelectTimbre(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        SettingsPickerType.AMBIENCE -> {
            SettingsOptionPickerDialog(
                title = "Acústica de sala",
                options = AmbienceType.entries.map { Triple(it, it.label, "settings_ambience_${it.key}") },
                selected = uiState.ambience,
                onSelect = {
                    onSelectAmbience(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }
        null -> Unit
    }
}

@Composable
private fun SettingPickerRow(
    label: String,
    value: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Seleccionar $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun <T> SettingsOptionPickerDialog(
    title: String,
    options: List<Triple<T, String, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.size(4.dp))
                options.forEach { (item, label, tag) ->
                    val isSel = item == selected
                    Surface(
                        onClick = { onSelect(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.outlineSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isSel) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Seleccionado",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.outlineSubtle),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun BoundStepper(
    label: String,
    midi: Int,
    notation: NoteNotation,
    onStep: (Int) -> Unit,
    tagPrefix: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(
            onClick = { onStep(-1) },
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_minus")
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Bajar $label", modifier = Modifier.size(18.dp))
        }
        Text(
            text = NoteHelper.noteName(midi, notation),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = { onStep(1) },
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_plus")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Subir $label", modifier = Modifier.size(18.dp))
        }
    }
}
