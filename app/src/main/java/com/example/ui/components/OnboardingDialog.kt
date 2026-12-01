package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.ChoralCatalog
import com.example.model.ExerciseCategory
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.SweepDirection
import com.example.model.UserRole
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import kotlin.math.roundToInt

@Composable
fun OnboardingDialog(
    onPickRole: (UserRole) -> Unit,
    onPreviewRole: (UserRole) -> Unit,
    onOpenRangeTest: () -> Unit,
    onSkip: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp)
                .testTag("onboarding_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vocalcor_icon),
                        contentDescription = stringResource(R.string.cd_tuning_fork_logo),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = "Bienvenido a VocalCor",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "¿Cómo vas a usar el estudio hoy?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                RoleOptionCard(
                    title = "Dirijo un coro",
                    subtitle = "Vista SATB completa con avisos por cuerda y puente",
                    dotColor = MaterialTheme.colorScheme.primary,
                    tag = "onboarding_role_director",
                    onClick = { onPickRole(UserRole.DIRECTOR) },
                    onPreview = null
                )

                Text(
                    text = "O ELIGE TU CUERDA (TOCA EL ALTAVOZ PARA OÍR SU REGISTRO)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                RoleOptionCard("Soprano", "Registro agudo femenino (Do4 – Fa5+)", ext.soprano, "onboarding_role_soprano", { onPickRole(UserRole.SOPRANO) }) {
                    onPreviewRole(UserRole.SOPRANO)
                }
                RoleOptionCard("Mezzo / Contralto", "Registro medio / grave femenino (La3 – Do5+)", ext.mezzo, "onboarding_role_mezzo", { onPickRole(UserRole.MEZZO) }) {
                    onPreviewRole(UserRole.MEZZO)
                }
                RoleOptionCard("Tenor", "Registro agudo masculino (Do3 – Fa4+)", ext.tenor, "onboarding_role_tenor", { onPickRole(UserRole.TENOR) }) {
                    onPreviewRole(UserRole.TENOR)
                }
                RoleOptionCard("Barítono / Bajo", "Registro medio / grave masculino (La2 – Do4+)", ext.bass, "onboarding_role_bass", { onPickRole(UserRole.BASS) }) {
                    onPreviewRole(UserRole.BASS)
                }

                Button(
                    onClick = onOpenRangeTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("onboarding_range_test_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("No sé mi cuerda — Test vocal (3 pasos)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text("Saltar por ahora")
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    dotColor: Color,
    tag: String,
    onClick: () -> Unit,
    onPreview: (() -> Unit)?
) {
    val ext = LocalVocalCorColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, ext.outlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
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
            if (onPreview != null) {
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Escuchar nota guía de $title",
                        tint = dotColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    selectedIndex: Int,
    onSelectExercise: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("exercise_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Biblioteca de ejercicios",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            ExerciseCategory.entries.forEach { cat ->
                val list = ChoralCatalog.exercises.filter { it.category == cat }
                if (list.isNotEmpty()) {
                    Text(
                        text = cat.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    list.forEach { ex ->
                        val selected = ex.index == selectedIndex
                        Surface(
                            onClick = {
                                onSelectExercise(ex.index)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.outlineSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exercise_option_${ex.index}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ex.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = ex.goal,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = ex.style.label,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (selected) {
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
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RootNotePickerDialog(
    currentRootMidi: Int,
    activeShift: Int,
    notation: NoteNotation,
    fitsRoot: (Int) -> Boolean,
    onSelectRoot: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val validRoots = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter(fitsRoot)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("root_note_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Elegir tonalidad inicial",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Salta directamente a cualquier nota dentro del rango activo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    validRoots.forEach { r ->
                        val selected = r == currentRootMidi
                        Surface(
                            onClick = { onSelectRoot(r) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ext.outlineSubtle),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("root_pick_$r")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = NoteHelper.noteName(r + activeShift, notation),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlsBottomSheet(
    uiState: VocalCorUiState,
    onSetBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onSetStepSemitones: (Int) -> Unit,
    onSetSweepDirection: (SweepDirection) -> Unit,
    onSetGuideMix: (Float) -> Unit,
    onSetGuideMode: (GuideVoiceMode) -> Unit,
    onSetSatbChordMode: (Boolean) -> Unit,
    onToggleBridge: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("controls_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tempo, mezcla y recorrido",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Tempo Row + Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tempo", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(10.dp))
                    IconButton(
                        onClick = { onSetBpm((uiState.bpm - 4).coerceAtLeast(56)) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Bajar tempo")
                    }
                    Text(
                        text = "${uiState.bpm} BPM",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onSetBpm((uiState.bpm + 4).coerceAtMost(152)) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Subir tempo")
                    }
                }
                OutlinedButton(
                    onClick = onTapTempo,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("studio_tap_tempo_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tap")
                }
            }
            Slider(
                value = uiState.bpm.toFloat(),
                onValueChange = { onSetBpm(it.roundToInt()) },
                valueRange = 56f..152f,
                modifier = Modifier.testTag("studio_bpm_slider")
            )

            // Semitone Step
            Text("SALTO ENTRE FRASES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.stepSemitones == 1,
                    onClick = { onSetStepSemitones(1) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("studio_step_1")
                ) { Text("Semitono (1)") }
                SegmentedButton(
                    selected = uiState.stepSemitones == 2,
                    onClick = { onSetStepSemitones(2) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("studio_step_2")
                ) { Text("Tono entero (2)") }
            }

            // Sweep Direction
            Text("DIRECCIÓN AUTOMÁTICA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SweepDirection.entries.forEachIndexed { i, dir ->
                    SegmentedButton(
                        selected = uiState.sweepDirection == dir,
                        onClick = { onSetSweepDirection(dir) },
                        shape = SegmentedButtonDefaults.itemShape(i, SweepDirection.entries.size),
                        modifier = Modifier.testTag("studio_sweep_${dir.key}")
                    ) { Text(dir.label, maxLines = 1) }
                }
            }

            // Guide Voice (Director or Solo)
            if (uiState.role == UserRole.SOLO || uiState.isDirectorView) {
                Text("VOZ GUÍA / OCTAVA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                val modes = if (uiState.isDirectorView) {
                    GuideVoiceMode.entries
                } else {
                    listOf(GuideVoiceMode.MEN, GuideVoiceMode.WOMEN)
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { idx, gm ->
                        SegmentedButton(
                            selected = uiState.guideMode == gm,
                            onClick = { onSetGuideMode(gm) },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            modifier = Modifier.testTag("guide_mode_${gm.key}")
                        ) { Text(gm.label, maxLines = 1) }
                    }
                }
            }

            // Balance Guide vs Accompaniment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Balance Guía / Colchón", style = MaterialTheme.typography.titleMedium)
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
                modifier = Modifier.testTag("studio_guide_mix_slider")
            )

            // Bridge & SATB Chord switches
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, ext.outlineSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Extensión de puente (+ Puente)", style = MaterialTheme.typography.titleMedium)
                        Text("Amplía el recorrido hacia graves y agudos extremos", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = uiState.bridgeEnabled,
                        onCheckedChange = onToggleBridge,
                        modifier = Modifier.testTag("bridge_toggle_chip")
                    )
                }
            }

            if (uiState.isDirectorView) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, ext.outlineSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Referencia en acorde SATB", style = MaterialTheme.typography.titleMedium)
                            Text("Arpegia las 4 voces al dar la nota de entrada", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = uiState.satbChordMode,
                            onCheckedChange = onSetSatbChordMode,
                            modifier = Modifier.testTag("satb_chord_toggle")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PianoBottomSheet(
    uiState: VocalCorUiState,
    activeShift: Int,
    onKeyDown: (String, Int) -> Unit,
    onKeyUp: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val exerciseNoteOffsets = uiState.currentExercise.events.flatMap { it.notes }.toSet()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("piano_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Teclado de estudio · Glissando",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            PianoKeyboard(
                voices = uiState.voices,
                satbEnabled = uiState.satbEnabled,
                rootMidi = uiState.rootMidi,
                activeShift = activeShift,
                exerciseNoteOffsets = exerciseNoteOffsets,
                notation = uiState.noteNotation,
                litNotes = uiState.litNotes,
                heldKeys = uiState.heldKeys,
                bridgeEnabled = uiState.bridgeEnabled,
                isDirectorView = uiState.isDirectorView,
                onKeyDown = onKeyDown,
                onKeyUp = onKeyUp,
                showHeaderTitle = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsBottomSheet(
    uiState: VocalCorUiState,
    onDismiss: () -> Unit,
    onToggleCoach: () -> Unit,
    onOpenPiano: () -> Unit,
    onToggleSatb: (Boolean) -> Unit,
    onOpenControls: () -> Unit,
    onToggleAccompaniment: (Boolean) -> Unit,
    onToggleBackgroundPlayback: (Boolean) -> Unit,
    onOpenLectern: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("tools_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Herramientas del estudio",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Módulos avanzados de dirección, voz y acompañamiento.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))

            Surface(
                onClick = {
                    onDismiss()
                    onOpenLectern()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_open_lectern")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Modo Atril (Pantalla completa)", style = MaterialTheme.typography.titleMedium)
                        Text("Lectura gigante de sílaba, nota y transporte para ensayo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Surface(
                onClick = {
                    onDismiss()
                    onOpenPiano()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_open_piano")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Piano, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Teclado de Piano SATB", style = MaterialTheme.typography.titleMedium)
                        Text("Toca notas sueltas o desliza glissando", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Surface(
                onClick = {
                    onDismiss()
                    onOpenControls()
                },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tool_open_controls")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tempo, pulso y mezcla", style = MaterialTheme.typography.titleMedium)
                        Text("Ajusta BPM, tap tempo, salto y mezcla guía/piano", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            ToolSwitchRow(
                icon = Icons.Filled.Mic,
                title = "Evaluar voz con micrófono",
                subtitle = "Seguimiento de afinación en vivo sobre la melodía",
                checked = uiState.coachEnabled,
                tag = "tool_switch_coach",
                onCheckedChange = { onToggleCoach() }
            )
            ToolSwitchRow(
                icon = Icons.Filled.Groups,
                title = "Consola de Director (SATB)",
                subtitle = "Muestra las 4 cuerdas sobre el escenario (toque largo para solo)",
                checked = uiState.showSatb,
                tag = "tool_switch_satb",
                onCheckedChange = onToggleSatb
            )
            ToolSwitchRow(
                icon = Icons.Filled.MusicNote,
                title = "Acompañamiento armónico",
                subtitle = "Colchón suave de tónica y quinta bajo la guía",
                checked = uiState.accompanimentEnabled,
                tag = "tool_switch_accompaniment",
                onCheckedChange = onToggleAccompaniment
            )
            ToolSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Reproducir en segundo plano",
                subtitle = "Mantiene la guía activa con controles multimedia al apagar la pantalla",
                checked = uiState.backgroundPlaybackEnabled,
                tag = "tool_switch_background_playback",
                onCheckedChange = onToggleBackgroundPlayback
            )
        }
    }
}

@Composable
private fun ToolSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalVocalCorColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, ext.outlineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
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
}

@Composable
fun MicrophoneRationaleDialog(
    onGrant: () -> Unit,
    onUseDemo: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.mic_rationale_title)) },
        text = { Text(stringResource(R.string.mic_rationale_body)) },
        confirmButton = {
            Button(
                onClick = onGrant,
                modifier = Modifier.testTag("mic_rationale_allow")
            ) {
                Text(stringResource(R.string.mic_grant))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onUseDemo,
                modifier = Modifier.testTag("mic_rationale_demo")
            ) {
                Text(stringResource(R.string.mic_demo_fallback))
            }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.privacy_title)) },
        text = { Text(stringResource(R.string.privacy_body)) },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_close_button")
            ) {
                Text("Entendido")
            }
        }
    )
}
