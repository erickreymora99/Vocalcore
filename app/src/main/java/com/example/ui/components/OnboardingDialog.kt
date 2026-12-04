package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.model.ChoralCatalog
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.SweepDirection
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.WarmupPhase
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import kotlin.math.roundToInt

@Composable
fun OnboardingDialog(
    onPickRole: (UserRole) -> Unit,
    onPreviewRole: (UserRole) -> Unit,
    onOpenRangeTest: () -> Unit,
    onSkip: () -> Unit,
    notation: NoteNotation = NoteNotation.LATIN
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
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle)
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
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column {
                        Text(
                            text = "Bienvenido a VocalCor",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "¿Cómo vas a usar el ensayo hoy?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ext.inkSecondary
                        )
                    }
                }

                RoleOptionCard(
                    title = "Dirijo un coro",
                    subtitle = "Vista SATB completa con avisos por cuerda y puente",
                    dotColor = ext.accentAmber,
                    tag = "onboarding_role_director",
                    onClick = { onPickRole(UserRole.DIRECTOR) },
                    onPreview = null
                )

                Text(
                    text = "O elige tu cuerda (toca el altavoz para oír su registro)",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.inkSecondary
                )

                val sopRange = "${NoteHelper.noteName(60, notation)} – ${NoteHelper.noteName(77, notation)}+"
                val mezRange = "${NoteHelper.noteName(57, notation)} – ${NoteHelper.noteName(72, notation)}+"
                val tenRange = "${NoteHelper.noteName(48, notation)} – ${NoteHelper.noteName(65, notation)}+"
                val basRange = "${NoteHelper.noteName(45, notation)} – ${NoteHelper.noteName(60, notation)}+"

                RoleOptionCard("Soprano", "Registro agudo femenino ($sopRange)", ext.soprano, "onboarding_role_soprano", { onPickRole(UserRole.SOPRANO) }) {
                    onPreviewRole(UserRole.SOPRANO)
                }
                RoleOptionCard("Mezzo / Contralto", "Registro medio / grave femenino ($mezRange)", ext.mezzo, "onboarding_role_mezzo", { onPickRole(UserRole.MEZZO) }) {
                    onPreviewRole(UserRole.MEZZO)
                }
                RoleOptionCard("Tenor", "Registro agudo masculino ($tenRange)", ext.tenor, "onboarding_role_tenor", { onPickRole(UserRole.TENOR) }) {
                    onPreviewRole(UserRole.TENOR)
                }
                RoleOptionCard("Barítono / Bajo", "Registro medio / grave masculino ($basRange)", ext.bass, "onboarding_role_bass", { onPickRole(UserRole.BASS) }) {
                    onPreviewRole(UserRole.BASS)
                }

                Button(
                    onClick = onOpenRangeTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("onboarding_range_test_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentAmber,
                        contentColor = ext.onAccentAmber
                    )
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
        shape = RoundedCornerShape(8.dp),
        color = ext.surfaceHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ext.lineSubtle)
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
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.inkSecondary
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

private enum class PickerPhaseFilter(val label: String) {
    ALL("Todo"),
    WARMUP("Cuerpo / SOVT"),
    RESONANCE("Resonancia"),
    EXTENSION("Pasaje"),
    AGILITY("Agilidad / Empaste"),
    CUSTOM("Propios")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    selectedIndex: Int,
    onSelectExercise: (Int) -> Unit,
    onDismiss: () -> Unit,
    exercises: List<VocalExercise> = ChoralCatalog.exercises,
    onCreateCustomPattern: (() -> Unit)? = null,
    onDeleteCustomPattern: ((String) -> Unit)? = null
) {
    val ext = LocalVocalCorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val customPatterns = exercises.filter { it.id.startsWith("custom_pat_") }
    val catalogExercises = exercises.filterNot { it.id.startsWith("custom_pat_") }
    var activeFilter by remember { mutableStateOf(PickerPhaseFilter.ALL) }

    BackHandler(onBack = onDismiss)

    val visiblePhases = when (activeFilter) {
        PickerPhaseFilter.ALL -> WarmupPhase.entries
        PickerPhaseFilter.WARMUP -> listOf(WarmupPhase.BODY, WarmupPhase.BREATH, WarmupPhase.SOVT)
        PickerPhaseFilter.RESONANCE -> listOf(WarmupPhase.ONSET, WarmupPhase.RESONANCE)
        PickerPhaseFilter.EXTENSION -> listOf(WarmupPhase.EXTENSION)
        PickerPhaseFilter.AGILITY -> listOf(WarmupPhase.AGILITY, WarmupPhase.UNIFICATION, WarmupPhase.COOLDOWN)
        PickerPhaseFilter.CUSTOM -> emptyList()
    }
    val showCustomSection = (activeFilter == PickerPhaseFilter.ALL || activeFilter == PickerPhaseFilter.CUSTOM) && customPatterns.isNotEmpty()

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Secuencia de 9 fases",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (onCreateCustomPattern != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onCreateCustomPattern()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("picker_create_pattern_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Crear patrón")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PickerPhaseFilter.entries.forEach { filter ->
                    if (filter == PickerPhaseFilter.CUSTOM && customPatterns.isEmpty()) return@forEach
                    val selected = activeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ext.accentAmber.copy(alpha = 0.16f),
                            selectedLabelColor = ext.accentAmber
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("picker_filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (showCustomSection) {
                Text(
                    text = "Tus patrones propios",
                    style = MaterialTheme.typography.labelLarge,
                    color = ext.accentAmber
                )
                customPatterns.forEach { ex ->
                    val globalIdx = exercises.indexOfFirst { it.id == ex.id }
                    val selected = globalIdx == selectedIndex
                    Surface(
                        onClick = {
                            if (globalIdx >= 0) onSelectExercise(globalIdx)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) ext.accentAmber else ext.lineSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("exercise_option_${ex.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${ex.scalePatternLabel} · ${ex.defaultBpm} ppm",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.inkSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Seleccionado",
                                    tint = ext.accentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (onDeleteCustomPattern != null) {
                                IconButton(
                                    onClick = { onDeleteCustomPattern(ex.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_pattern_${ex.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar patrón ${ex.name}",
                                        tint = ext.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            visiblePhases.forEach { phase ->
                val list = catalogExercises.filter { it.phase == phase }
                if (list.isNotEmpty()) {
                    Text(
                        text = "Fase ${phase.order} · ${phase.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accentAmber
                    )
                    list.forEach { ex ->
                        val globalIdx = exercises.indexOfFirst { it.id == ex.id }.takeIf { it >= 0 } ?: ex.index
                        val selected = globalIdx == selectedIndex
                        Surface(
                            onClick = {
                                onSelectExercise(globalIdx)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) ext.accentAmber else ext.lineSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = ex.goal,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
                                    )
                                }
                                Text(
                                    text = ex.dynamicMarking,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.inkSecondary
                                )
                                if (selected) {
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
    BackHandler(onBack = onDismiss)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle),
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
                    color = ext.inkSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    validRoots.forEach { r ->
                        val selected = r == currentRootMidi
                        Surface(
                            onClick = { onSelectRoot(r) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) ext.accentAmber else ext.surfaceHigh,
                            border = BorderStroke(1.dp, if (selected) ext.accentAmber else ext.lineSubtle),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("root_pick_$r")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = NoteHelper.noteName(r + activeShift, notation),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) ext.onAccentAmber else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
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
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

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
                        text = "${uiState.bpm} ppm",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.accentAmber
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
                    shape = RoundedCornerShape(8.dp)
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

            Text("Salto entre frases", style = MaterialTheme.typography.labelLarge, color = ext.inkSecondary)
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

            Text("Dirección automática", style = MaterialTheme.typography.labelLarge, color = ext.inkSecondary)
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

            if (uiState.role == UserRole.SOLO || uiState.isDirectorView) {
                Text("Voz guía / octava", style = MaterialTheme.typography.labelLarge, color = ext.inkSecondary)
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Balance guía / piano", style = MaterialTheme.typography.titleMedium)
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
                modifier = Modifier.testTag("studio_guide_mix_slider")
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ext.surfaceHigh.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ext.lineSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Extensión de puente (+ Puente)", style = MaterialTheme.typography.titleSmall)
                        Text("Amplía el recorrido hacia graves y agudos", style = MaterialTheme.typography.bodyMedium, color = ext.inkSecondary)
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
                    shape = RoundedCornerShape(8.dp),
                    color = ext.surfaceHigh.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ext.lineSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Referencia en acorde SATB", style = MaterialTheme.typography.titleSmall)
                            Text("Arpegia las 4 voces al dar la nota de entrada", style = MaterialTheme.typography.bodyMedium, color = ext.inkSecondary)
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
                bridgeEnabled = uiState.effectiveBridgeEnabled,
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
    onOpenLectern: () -> Unit,
    onOpenChordPad: () -> Unit = {},
    onGiveReference: () -> Unit = {},
    onStartHoldReference: () -> Unit = {},
    onStopHoldReference: () -> Unit = {},
    onPlayOnce: () -> Unit = {},
    onToggleLockPitch: () -> Unit = {},
    onReverseHere: () -> Unit = {},
    onToggleVowelMod: (Boolean) -> Unit = {},
    onToggleBluetoothSpeaker: (Boolean) -> Unit = {},
    onToggleDirectorStepPause: (Boolean) -> Unit = {}
) {
    val ext = LocalVocalCorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val goingUp = uiState.currentDirection > 0

    DisposableEffect(Unit) {
        onDispose {
            if (uiState.isHoldingReference) onStopHoldReference()
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Más controles de ensayo",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Grupo 1: Sonido
            Text("Sonido", style = MaterialTheme.typography.labelLarge, color = ext.accentAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioActionTile(
                    icon = Icons.Filled.GraphicEq,
                    label = "Acordes",
                    active = uiState.showChordPadSheet,
                    tag = "studio_chord_pad_button",
                    onClick = {
                        onDismiss()
                        onOpenChordPad()
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioActionTile(
                    icon = Icons.Filled.Piano,
                    label = "Piano",
                    active = uiState.showPianoSheet,
                    tag = "studio_piano_button",
                    onClick = {
                        onDismiss()
                        onOpenPiano()
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioActionTile(
                    icon = Icons.Filled.Mic,
                    label = "Voz",
                    active = uiState.coachEnabled,
                    tag = "studio_coach_button",
                    onClick = { onToggleCoach() },
                    modifier = Modifier.weight(1f)
                )
            }

            ToolSwitchRow(
                icon = Icons.Filled.MusicNote,
                title = "Acompañamiento armónico",
                subtitle = "Colchón suave de tónica y quinta bajo la guía",
                checked = uiState.accompanimentEnabled,
                tag = "tool_switch_accompaniment",
                onCheckedChange = onToggleAccompaniment
            )

            ToolSwitchRow(
                icon = Icons.Filled.Tune,
                title = "Modificación vocálica en agudos",
                subtitle = "Sugiere ajuste de vocales al superar el pasaje",
                checked = uiState.vowelModificationEnabled,
                tag = "tool_switch_vowel_mod",
                onCheckedChange = onToggleVowelMod
            )

            HorizontalDivider(color = ext.lineSubtle)

            // Grupo 2: Tempo y vista
            Text("Tempo y vista", style = MaterialTheme.typography.labelLarge, color = ext.accentAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioActionTile(
                    icon = Icons.Filled.Tune,
                    label = "${uiState.bpm} ppm",
                    active = uiState.showControlsSheet,
                    tag = "studio_controls_button",
                    onClick = {
                        onDismiss()
                        onOpenControls()
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioActionTile(
                    icon = Icons.Filled.Fullscreen,
                    label = "Modo Atril",
                    active = uiState.isLecternMode,
                    tag = "tool_open_lectern",
                    onClick = {
                        onDismiss()
                        onOpenLectern()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            ToolSwitchRow(
                icon = Icons.Filled.PlayCircle,
                title = "Reproducir en segundo plano",
                subtitle = "Mantiene la guía activa con controles multimedia al apagar la pantalla",
                checked = uiState.backgroundPlaybackEnabled,
                tag = "tool_switch_background_playback",
                onCheckedChange = onToggleBackgroundPlayback
            )

            ToolSwitchRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Modo Corneta Bluetooth",
                subtitle = if (uiState.bluetoothOutputDetected) "Audio Bluetooth detectado · pre-pulso y proyección" else "Pre-pulso anti-corte y proyección para altavoz externo",
                checked = uiState.bluetoothSpeakerMode,
                tag = "tool_switch_bt_speaker",
                onCheckedChange = onToggleBluetoothSpeaker
            )

            ToolSwitchRow(
                icon = Icons.Filled.RecordVoiceOver,
                title = "Pausa entre fases para explicar",
                subtitle = "Espera tu señal antes de arrancar cada fase de la rutina",
                checked = uiState.directorStepPauseEnabled,
                tag = "tool_switch_director_pause",
                onCheckedChange = onToggleDirectorStepPause
            )

            HorizontalDivider(color = ext.lineSubtle)

            // Grupo 3: Pasos
            Text("Pasos", style = MaterialTheme.typography.labelLarge, color = ext.accentAmber)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val holdingRef = uiState.isHoldingReference
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (holdingRef) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (holdingRef) ext.accentAmber else ext.lineSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("transport_reference_button")
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Nota de referencia. Toca para oír o mantén pulsado para sostener."
                            onClick {
                                onDismiss()
                                onGiveReference()
                                true
                            }
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val quickRelease = withTimeoutOrNull(200L) {
                                    waitForUpOrCancellation()
                                }
                                if (quickRelease != null) {
                                    onDismiss()
                                    onGiveReference()
                                } else {
                                    onStartHoldReference()
                                    waitForUpOrCancellation()
                                    onStopHoldReference()
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (holdingRef) ext.accentAmber else ext.inkSecondary
                        )
                        Text(
                            text = if (holdingRef) "Sonando" else "Nota",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (holdingRef) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StudioActionTile(
                    icon = Icons.Filled.Replay,
                    label = "Repetir",
                    active = false,
                    tag = "transport_repeat_button",
                    onClick = {
                        onDismiss()
                        onPlayOnce()
                    },
                    modifier = Modifier.weight(1f)
                )
                StudioActionTile(
                    icon = if (uiState.lockPitch) Icons.Filled.Lock else Icons.Filled.LockOpen,
                    label = if (uiState.lockPitch) "Fijo" else "Fijar",
                    active = uiState.lockPitch,
                    tag = "transport_lock_button",
                    onClick = onToggleLockPitch,
                    modifier = Modifier.weight(1f)
                )
                StudioActionTile(
                    icon = if (goingUp) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    label = "Invertir",
                    active = uiState.isPlaying && !goingUp,
                    tag = "transport_reverse_button",
                    onClick = onReverseHere,
                    modifier = Modifier.weight(1f)
                )
            }

            ToolSwitchRow(
                icon = Icons.Filled.Groups,
                title = "Consola de Director (SATB)",
                subtitle = "Muestra las 4 cuerdas (toque largo para solo)",
                checked = uiState.showSatb,
                tag = "tool_switch_satb",
                onCheckedChange = onToggleSatb
            )
        }
    }
}

@Composable
private fun StudioActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (active) ext.accentAmber else ext.lineSubtle),
        modifier = modifier
            .heightIn(min = 56.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (active) ext.accentAmber else ext.inkSecondary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        shape = RoundedCornerShape(8.dp),
        color = ext.surfaceHigh.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, ext.lineSubtle)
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
                tint = if (checked) ext.accentAmber else ext.inkSecondary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_rationale_allow")
            ) {
                Text(stringResource(R.string.mic_grant))
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onUseDemo,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("mic_rationale_demo")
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
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("privacy_close_button")
            ) {
                Text("Entendido")
            }
        }
    )
}
