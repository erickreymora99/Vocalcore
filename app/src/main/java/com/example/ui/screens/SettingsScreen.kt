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
import androidx.compose.material.icons.filled.PlayArrow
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
import com.example.model.ChoralCatalog
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.model.VowelIpaPreference
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import kotlin.math.roundToInt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onSelectTunerTolerance: (Int) -> Unit = {},
    onSelectSovtDuration: (Int) -> Unit = {},
    onToggleShowEvidence: (Boolean) -> Unit = {},
    onSelectVowelIpa: (VowelIpaPreference) -> Unit = {},
    onToggleVowelMod: (Boolean) -> Unit = {},
    onAdjustPassaggio: (Int, Boolean, Int) -> Unit = { _, _, _ -> },
    onToggleBridge: (Boolean) -> Unit,
    onToggleCadence: (Boolean) -> Unit,
    onToggleManualJumpAlert: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleWelcomeChime: (Boolean) -> Unit = {},
    onToggleWideStereoChoir: (Boolean) -> Unit = {},
    onTogglePortamento: (Boolean) -> Unit = {},
    onToggleBreathPulse: (Boolean) -> Unit = {},
    onReplayWelcomeIntro: () -> Unit = {},
    onToggleBackgroundPlayback: (Boolean) -> Unit,
    onToggleBluetoothSpeaker: (Boolean) -> Unit = {},
    onToggleMonoSpeaker: (Boolean) -> Unit = {},
    onSelectBluetoothLatencyMs: (Int) -> Unit = {},
    onCalibrateBluetoothLatency: () -> Unit = {},
    onToggleDirectorStepPause: (Boolean) -> Unit = {},
    onToggleAutoDemoFirstRep: (Boolean) -> Unit = {},
    onUpdateVoiceBound: (Int, Int?, Int?) -> Unit,
    onRestoreDefaults: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var activePicker by remember { mutableStateOf<SettingsPickerType?>(null) }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Grupo 1: Sonido
            item {
                SettingsGroupCard(title = "Sonido") {
                    SettingPickerRow(
                        label = "Timbre guía",
                        value = uiState.timbre.label,
                        tag = "settings_timbre_picker_row",
                        onClick = { activePicker = SettingsPickerType.TIMBRE }
                    )

                    HorizontalDivider(color = ext.lineSubtle)

                    SettingPickerRow(
                        label = "Acústica de sala",
                        value = uiState.ambience.label,
                        tag = "settings_ambience_picker_row",
                        onClick = { activePicker = SettingsPickerType.AMBIENCE }
                    )

                    HorizontalDivider(color = ext.lineSubtle)

                    // Diapasón La4 continuo 415–446 Hz
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Diapasón La4",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "De barroco (415 Hz) a orquestal brillante (446 Hz)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.inkSecondary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${uiState.a4Hz} Hz",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ext.accentAmber
                            )
                            if (uiState.a4Hz != 440) {
                                TextButton(
                                    onClick = { onSelectA4Hz(440) },
                                    modifier = Modifier.testTag("settings_a4_440")
                                ) {
                                    Text("440")
                                }
                            }
                        }
                    }
                    Slider(
                        value = uiState.a4Hz.toFloat(),
                        onValueChange = { onSelectA4Hz(it.roundToInt()) },
                        valueRange = 415f..446f,
                        steps = 30,
                        modifier = Modifier.testTag("settings_a4_slider")
                    )
                }
            }

            // Grupo 1B: Corneta Bluetooth y Dirección
            item {
                SettingsGroupCard(title = "Corneta Bluetooth y Dirección") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (uiState.bluetoothOutputDetected) ext.inTune.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (uiState.bluetoothOutputDetected) ext.inTune else ext.lineSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_bt_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.bluetoothOutputDetected) ext.inTune else ext.inkSecondary)
                            )
                            Text(
                                text = if (uiState.bluetoothOutputDetected) {
                                    "Audio Bluetooth detectado"
                                } else {
                                    "Sin altavoz Bluetooth conectado ahora"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Modo Corneta Bluetooth",
                        subtitle = "Pre-pulso silencioso anti-corte, refuerzo de sala y protección contra modo llamada",
                        checked = uiState.bluetoothSpeakerMode,
                        tag = "settings_switch_bt_mode",
                        onCheckedChange = onToggleBluetoothSpeaker
                    )

                    HorizontalDivider(color = ext.lineSubtle)

                    SettingsSwitchRow(
                        title = "Salida Mono para corneta",
                        subtitle = "Suma el coro SATB al centro para cornetas de un solo altavoz",
                        checked = uiState.monoSpeakerOutput,
                        tag = "settings_switch_mono_mode",
                        onCheckedChange = onToggleMonoSpeaker
                    )

                    HorizontalDivider(color = ext.lineSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Compensación latencia BT",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sincroniza el cursor visual y los pulsos con el retardo del altavoz",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.inkSecondary
                            )
                        }
                        Text(
                            text = "${uiState.bluetoothLatencyMs} ms",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ext.accentAmber
                        )
                    }
                    Slider(
                        value = uiState.bluetoothLatencyMs.toFloat(),
                        onValueChange = { onSelectBluetoothLatencyMs(((it / 15f).roundToInt() * 15).coerceIn(0, 450)) },
                        valueRange = 0f..450f,
                        steps = 29,
                        modifier = Modifier.testTag("settings_bt_latency_slider")
                    )

                    OutlinedButton(
                        onClick = onCalibrateBluetoothLatency,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_bt_calibrate_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.btLatencyCalibrating) Icons.Filled.Close else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (uiState.btLatencyCalibrating) "Cancelar medición"
                            else "Medir retardo automático (3 pings)"
                        )
                    }
                    uiState.btLatencyStatusText?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.btLatencyCalibrating) ext.accentAmber else ext.inkSecondary,
                            modifier = Modifier.testTag("settings_bt_calibration_status")
                        )
                    }

                    HorizontalDivider(color = ext.lineSubtle)

                    SettingsSwitchRow(
                        title = "Pausa entre fases para explicar",
                        subtitle = "Detiene la rutina al iniciar cada ejercicio para dar indicaciones al coro",
                        checked = uiState.directorStepPauseEnabled,
                        tag = "settings_switch_director_pause",
                        onCheckedChange = onToggleDirectorStepPause
                    )

                    HorizontalDivider(color = ext.lineSubtle)

                    SettingsSwitchRow(
                        title = "Auto-demo en 1ª repetición",
                        subtitle = "Suena la primera pasada como guía de ejemplo antes de activar el seguimiento",
                        checked = uiState.autoDemoFirstRep,
                        tag = "settings_switch_auto_demo",
                        onCheckedChange = onToggleAutoDemoFirstRep
                    )
                }
            }

            // Grupo 2: Voz (esencial)
            item {
                SettingsGroupCard(title = "Voz y Rol") {
                    SettingPickerRow(
                        label = "Cuerda o rol activo",
                        value = uiState.role.label,
                        tag = "settings_role_picker_row",
                        onClick = { activePicker = SettingsPickerType.ROLE }
                    )

                    OutlinedButton(
                        onClick = onOpenOnboarding,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_onboarding"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Descubrir mi voz · Asistente inicial")
                    }

                    HorizontalDivider(color = ext.lineSubtle)

                    SettingsSwitchRow(
                        title = "Activar extensión Puente (+ Puente)",
                        subtitle = "Permite subir al agudo completo y bajar al grave profundo",
                        checked = uiState.bridgeEnabled,
                        tag = "settings_switch_bridge",
                        onCheckedChange = onToggleBridge
                    )
                }
            }

            // Grupo 3: Apariencia y Reproducción (esencial)
            item {
                SettingsGroupCard(title = "Apariencia") {
                    Text(
                        text = "Tema visual",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.inkSecondary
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

                    Text(
                        text = "Notación musical",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.inkSecondary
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

                    HorizontalDivider(color = ext.lineSubtle)
                    SettingsSwitchRow(
                        title = "Vibración háptica",
                        subtitle = "Respuesta táctil suave al pulsar controles y fases de aire",
                        checked = uiState.hapticEnabled,
                        tag = "settings_switch_haptic",
                        onCheckedChange = onToggleHaptic
                    )
                    HorizontalDivider(color = ext.lineSubtle)
                    SettingsSwitchRow(
                        title = "Reproducir en segundo plano",
                        subtitle = "Sigue tocando la guía con pantalla bloqueada y control multimedia",
                        checked = uiState.backgroundPlaybackEnabled,
                        tag = "settings_switch_background_playback",
                        onCheckedChange = onToggleBackgroundPlayback
                    )
                }
            }

            // Grupo 3B: Ajustes avanzados y pedagogía (colapsable)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.lineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { advancedExpanded = !advancedExpanded },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_advanced_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ajustes avanzados y pedagogía",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "SoundFont .sf2, afinación, IPA, pasajes SATB y mezcla",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.inkSecondary
                                    )
                                }
                                Icon(
                                    imageVector = if (advancedExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (advancedExpanded) "Contraer" else "Expandir",
                                    tint = ext.accentAmber
                                )
                            }
                        }

                        AnimatedVisibility(visible = advancedExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = ext.lineSubtle)

                                Text(
                                    text = "Sistema de afinación",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.inkSecondary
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

                                HorizontalDivider(color = ext.lineSubtle)

                                // Banco .sf2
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
                                                color = if (uiState.customSoundFontName != null) ext.accentAmber else ext.inkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            uiState.customSoundFontSummary?.let { summary ->
                                                Text(
                                                    text = summary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ext.inkSecondary,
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
                                                Icon(Icons.Filled.Close, contentDescription = "Quitar SoundFont", tint = ext.outOfTune)
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onPickSoundFont,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_sf2_load_button"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (uiState.customSoundFontName != null) "Cambiar archivo .sf2" else "Cargar archivo .sf2")
                                    }
                                }

                                HorizontalDivider(color = ext.lineSubtle)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mezcla Guía / Piano",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.inkSecondary
                                    )
                                    Text(
                                        text = "Guía ${(uiState.guideMix * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.accentAmber
                                    )
                                }
                                Slider(
                                    value = uiState.guideMix,
                                    onValueChange = onSetGuideMix,
                                    valueRange = 0.15f..0.95f,
                                    modifier = Modifier.testTag("settings_guide_mix_slider")
                                )

                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Coro estéreo amplio",
                                    subtitle = "Panorama coral SATB espaciado (Bajos izq. · Sopranos der.)",
                                    checked = uiState.wideStereoChoirEnabled,
                                    tag = "settings_switch_wide_stereo",
                                    onCheckedChange = onToggleWideStereoChoir
                                )
                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Portamento legato natural",
                                    subtitle = "Deslizamiento vocal expresivo entre intervalos ligados",
                                    checked = uiState.portamentoEnabled,
                                    tag = "settings_switch_portamento",
                                    onCheckedChange = onTogglePortamento
                                )
                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Metrónomo de cuenta (4 y 2)",
                                    subtitle = "Marca 4 pulsos acústicos al empezar y 2 entre ejercicios",
                                    checked = uiState.breathPulseAudioEnabled,
                                    tag = "settings_switch_breath_pulse",
                                    onCheckedChange = onToggleBreathPulse
                                )
                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Acorde de bienvenida al abrir",
                                    subtitle = "Sonido tenue de diapasón tras pausas largas (cada 4 h)",
                                    checked = uiState.welcomeChimeEnabled,
                                    tag = "settings_switch_welcome_chime",
                                    onCheckedChange = onToggleWelcomeChime
                                )
                                OutlinedButton(
                                    onClick = onReplayWelcomeIntro,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_replay_intro_button"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Probar intro y acorde de bienvenida")
                                }

                                HorizontalDivider(color = ext.lineSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tolerancia del afinador",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Margen considerado afinado en verde",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.inkSecondary
                                        )
                                    }
                                    Text(
                                        text = "±${uiState.tunerToleranceCents} cents",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ext.accentAmber
                                    )
                                }
                                Slider(
                                    value = uiState.tunerToleranceCents.toFloat(),
                                    onValueChange = { onSelectTunerTolerance(((it / 5f).roundToInt() * 5).coerceIn(5, 50)) },
                                    valueRange = 5f..50f,
                                    steps = 8,
                                    modifier = Modifier.testTag("settings_tolerance_slider")
                                )

                                HorizontalDivider(color = ext.lineSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Duración de fases guiadas / SOVT",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Temporizador de encendido suave (30–180 s)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.inkSecondary
                                        )
                                    }
                                    Text(
                                        text = "${uiState.sovtDurationSec} s",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.accentAmber
                                    )
                                }
                                Slider(
                                    value = uiState.sovtDurationSec.toFloat(),
                                    onValueChange = { onSelectSovtDuration(((it / 5f).roundToInt() * 5).coerceIn(30, 180)) },
                                    valueRange = 30f..180f,
                                    steps = 29,
                                    modifier = Modifier.testTag("settings_sovt_duration_slider")
                                )

                                HorizontalDivider(color = ext.lineSubtle)
                                Text(
                                    text = "Pronunciación vocálica IPA",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ext.inkSecondary
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    VowelIpaPreference.entries.forEachIndexed { idx, pref ->
                                        SegmentedButton(
                                            selected = uiState.vowelIpaPreference == pref,
                                            onClick = { onSelectVowelIpa(pref) },
                                            shape = SegmentedButtonDefaults.itemShape(idx, VowelIpaPreference.entries.size),
                                            modifier = Modifier.testTag("settings_vowel_ipa_${pref.key}")
                                        ) {
                                            Text(pref.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }

                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Modificación vocálica automática",
                                    subtitle = "Sugiere cobertura vocálica suave al acercarse o superar la zona de pasaje",
                                    checked = uiState.vowelModificationEnabled,
                                    tag = "settings_switch_vowel_mod",
                                    onCheckedChange = onToggleVowelMod
                                )

                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Mostrar nivel de evidencia [A/B/C/D]",
                                    subtitle = "Etiqueta el respaldo bibliográfico en la ficha pedagógica",
                                    checked = uiState.showEvidenceLevel,
                                    tag = "settings_switch_evidence",
                                    onCheckedChange = onToggleShowEvidence
                                )
                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Enlace armónico al modular",
                                    subtitle = "Cadencia suave I–V–I antes de cada nueva tonalidad",
                                    checked = uiState.cadenceEnabled,
                                    tag = "settings_switch_cadence",
                                    onCheckedChange = onToggleCadence
                                )
                                HorizontalDivider(color = ext.lineSubtle)
                                SettingsSwitchRow(
                                    title = "Aviso armónico en saltos manuales",
                                    subtitle = "Prepara la nueva tonalidad al pulsar Grave o Agudo",
                                    checked = uiState.manualJumpAlert,
                                    tag = "settings_switch_manual_jump",
                                    onCheckedChange = onToggleManualJumpAlert
                                )

                                HorizontalDivider(color = ext.lineSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Límites SATB y zonas de pasaje",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onRestoreDefaults,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_restore_ranges_button")
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restaurar")
                                    }
                                }
                                Text(
                                    text = "Las zonas de pasaje son orientativas y editables según tu fisiología y repertorio.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.inkSecondary
                                )

                                uiState.voices.forEachIndexed { idx, v ->
                                    val vColor = v.color(ext)
                                    val zone = uiState.passaggioZones.getOrNull(idx)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.surfaceHigh.copy(alpha = 0.48f),
                                        border = BorderStroke(1.dp, ext.lineSubtle)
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
                                                    minMidi = NoteHelper.MIN_MIDI,
                                                    maxMidi = v.hiFull - 1,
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
                                                    minMidi = v.loFull + 1,
                                                    maxMidi = NoteHelper.MAX_MIDI,
                                                    notation = uiState.noteNotation,
                                                    onStep = { delta ->
                                                        val next = (v.hiFull + delta).coerceIn(v.loFull + 1, NoteHelper.MAX_MIDI)
                                                        onUpdateVoiceBound(idx, null, next)
                                                    },
                                                    tagPrefix = "satb_hi_$idx"
                                                )
                                            }

                                            if (zone != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    BoundStepper(
                                                        label = "1º pasaje",
                                                        midi = zone.firstPassaggioMidi,
                                                        minMidi = v.loFull,
                                                        maxMidi = zone.secondPassaggioMidi - 1,
                                                        notation = uiState.noteNotation,
                                                        onStep = { delta -> onAdjustPassaggio(idx, false, delta) },
                                                        tagPrefix = "passaggio_1_$idx"
                                                    )
                                                    BoundStepper(
                                                        label = "2º pasaje",
                                                        midi = zone.secondPassaggioMidi,
                                                        minMidi = zone.firstPassaggioMidi + 1,
                                                        maxMidi = v.hiFull,
                                                        notation = uiState.noteNotation,
                                                        onStep = { delta -> onAdjustPassaggio(idx, true, delta) },
                                                        tagPrefix = "passaggio_2_$idx"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.progressMilestones.isNotEmpty()) {
                item {
                    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.forLanguageTag("es-ES")) }
                    SettingsGroupCard(title = "Hitos de progreso") {
                        uiState.progressMilestones.take(5).forEachIndexed { idx, m ->
                            if (idx > 0) HorizontalDivider(color = ext.lineSubtle)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = m.detailText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.inkSecondary
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(m.timestampMs)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.accentAmber
                                )
                            }
                        }
                    }
                }
            }

            // Grupo 4: Datos y seguridad
            item {
                SettingsGroupCard(title = "Datos") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.accentAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Cuidado y seguridad vocal",
                                style = MaterialTheme.typography.titleSmall,
                                color = ext.accentAmber
                            )
                            Text(
                                text = ChoralCatalog.SAFETY_NOTICE,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text(
                        text = "El micrófono se analiza 100% en local. «Escúchate» utiliza únicamente memoria temporal y nunca envía grabaciones ni telemetría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.inkSecondary
                    )
                    OutlinedButton(
                        onClick = onOpenPrivacy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_privacy_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ver política de privacidad")
                    }
                }
            }
        }
    }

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
    val ext = LocalVocalCorColors.current
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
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
                    color = ext.accentAmber
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Seleccionar $label",
                    tint = ext.inkSecondary,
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
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle),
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
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSel) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (isSel) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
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
                                    tint = ext.accentAmber,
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
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content()
            }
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
    val ext = LocalVocalCorColors.current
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
                color = ext.inkSecondary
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
    tagPrefix: String,
    minMidi: Int = NoteHelper.MIN_MIDI,
    maxMidi: Int = NoteHelper.MAX_MIDI
) {
    val ext = LocalVocalCorColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = ext.inkSecondary
        )
        IconButton(
            onClick = { onStep(-1) },
            enabled = midi > minMidi,
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_minus")
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Bajar $label", modifier = Modifier.size(18.dp))
        }
        Text(
            text = NoteHelper.noteName(midi, notation),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = { onStep(1) },
            enabled = midi < maxMidi,
            modifier = Modifier
                .size(48.dp)
                .testTag("${tagPrefix}_plus")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Subir $label", modifier = Modifier.size(18.dp))
        }
    }
}
