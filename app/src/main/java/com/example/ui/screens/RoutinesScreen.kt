package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SessionRecordEntity
import com.example.model.ChoralCatalog
import com.example.model.ChoralMethodology
import com.example.model.NoteHelper
import com.example.model.RoutineStep
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.VocalRoutine
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.directionalBorder
import com.example.ui.theme.pressScale
import com.example.ui.theme.tabular
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RoutinesScreen(
    uiState: VocalCorUiState,
    onOpenPreview: (VocalRoutine) -> Unit,
    onClosePreview: () -> Unit,
    onStartRoutine: (VocalRoutine) -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onOpenImportDialog: () -> Unit,
    onShareRoutine: (VocalRoutine) -> Unit,
    onDeleteCustomRoutine: (String) -> Unit,
    onClearHistory: () -> Unit,
    onGenerateTimedRoutine: (Int) -> Unit = {},
    onOpenCustomPatternBuilder: () -> Unit = {},
    onDeleteCustomPattern: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Rutinas, 1 = Progreso

    val preview = uiState.previewRoutine
    if (preview != null) {
        BackHandler(onBack = onClosePreview)
        RoutinePreviewView(
            routine = preview,
            allExercises = uiState.allExercises,
            customExercises = uiState.customExercises,
            sovtDurationSec = uiState.sovtDurationSec,
            onBack = onClosePreview,
            onShare = { onShareRoutine(preview) },
            onStart = { onStartRoutine(preview) },
            modifier = modifier
        )
        return
    }

    val roleSummary = when (uiState.role) {
        UserRole.DIRECTOR -> "Vista Director SATB · 4 cuerdas activas"
        UserRole.SOLO -> "Corista general · Guía configurable"
        else -> {
            val v = uiState.voices[uiState.role.voiceIndex ?: 1]
            val lo = NoteHelper.noteName(v.loComfort, uiState.noteNotation)
            val hi = NoteHelper.noteName(v.hiComfort, uiState.noteNotation)
            "${v.fullName} · Cómodo $lo–$hi"
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val wideLayout = maxWidth >= 600.dp && subTab == 0
        val allRoutines = uiState.customRoutines + ChoralCatalog.routines
        var selectedRoutineId by rememberSaveable { mutableStateOf(ChoralCatalog.routines.first().id) }
        val selectedDetailRoutine = allRoutines.firstOrNull { it.id == selectedRoutineId }
            ?: ChoralCatalog.routines.first()

        if (wideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .testTag("routines_list"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        LibraryHeaderBlock(
                            roleSummary = roleSummary,
                            subTab = subTab,
                            sessionCount = uiState.sessionHistory.size,
                            onSelectSubTab = { subTab = it },
                            onStartQuick = { onStartRoutine(ChoralCatalog.routines.first()) },
                            onOpenCustomBuilder = onOpenCustomBuilder,
                            onOpenImportDialog = onOpenImportDialog
                        )
                    }
                    item {
                        TimedWarmupGeneratorCard(onGenerateTimedRoutine = onGenerateTimedRoutine)
                    }
                    item {
                        CustomPatternsSection(
                            customExercises = uiState.customExercises,
                            onCreatePattern = onOpenCustomPatternBuilder,
                            onDeletePattern = onDeleteCustomPattern
                        )
                    }
                    if (uiState.customRoutines.isNotEmpty()) {
                        item {
                            Text(
                                text = "Mis rutinas y compartidas",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.accentAmber
                            )
                        }
                        itemsIndexed(uiState.customRoutines, key = { _, r -> r.id }) { idx, routine ->
                            RoutineProgramRow(
                                programNumber = "P${idx + 1}",
                                staggerIndex = idx,
                                routine = routine,
                                isCustom = true,
                                allExercises = uiState.allExercises,
                                customExercises = uiState.customExercises,
                                sovtDurationSec = uiState.sovtDurationSec,
                                selected = selectedDetailRoutine.id == routine.id,
                                onSelectForWideDetail = { selectedRoutineId = routine.id },
                                onStart = { onStartRoutine(routine) },
                                onShare = { onShareRoutine(routine) },
                                onDelete = { onDeleteCustomRoutine(routine.id) }
                            )
                        }
                    }
                    item {
                        Text(
                            text = "Programa estándar",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.inkSecondary
                        )
                    }
                    itemsIndexed(ChoralCatalog.routines, key = { _, r -> r.id }) { idx, routine ->
                        RoutineProgramRow(
                            programNumber = "0${idx + 1}",
                            staggerIndex = idx,
                            routine = routine,
                            isCustom = false,
                            allExercises = uiState.allExercises,
                            customExercises = uiState.customExercises,
                            sovtDurationSec = uiState.sovtDurationSec,
                            selected = selectedDetailRoutine.id == routine.id,
                            onSelectForWideDetail = { selectedRoutineId = routine.id },
                            onStart = { onStartRoutine(routine) },
                            onShare = { onShareRoutine(routine) },
                            onDelete = null
                        )
                    }
                }

                // Right detail pane for tablet
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = directionalBorder(),
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                ) {
                    RoutineDetailColumn(
                        routine = selectedDetailRoutine,
                        allExercises = uiState.allExercises,
                        customExercises = uiState.customExercises,
                        sovtDurationSec = uiState.sovtDurationSec,
                        onShare = { onShareRoutine(selectedDetailRoutine) },
                        onStart = { onStartRoutine(selectedDetailRoutine) }
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 660.dp)
                    .testTag("routines_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LibraryHeaderBlock(
                        roleSummary = roleSummary,
                        subTab = subTab,
                        sessionCount = uiState.sessionHistory.size,
                        onSelectSubTab = { subTab = it },
                        onStartQuick = { onStartRoutine(ChoralCatalog.routines.first()) },
                        onOpenCustomBuilder = onOpenCustomBuilder,
                        onOpenImportDialog = onOpenImportDialog
                    )
                }

                if (subTab == 0) {
                    item {
                        TimedWarmupGeneratorCard(onGenerateTimedRoutine = onGenerateTimedRoutine)
                    }
                    item {
                        CustomPatternsSection(
                            customExercises = uiState.customExercises,
                            onCreatePattern = onOpenCustomPatternBuilder,
                            onDeletePattern = onDeleteCustomPattern
                        )
                    }
                    if (uiState.customRoutines.isNotEmpty()) {
                        item {
                            Text(
                                text = "Mis rutinas y compartidas",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.accentAmber
                            )
                        }
                        itemsIndexed(uiState.customRoutines, key = { _, r -> r.id }) { idx, routine ->
                            RoutineProgramRow(
                                programNumber = "P${idx + 1}",
                                staggerIndex = idx,
                                routine = routine,
                                isCustom = true,
                                allExercises = uiState.allExercises,
                                customExercises = uiState.customExercises,
                                sovtDurationSec = uiState.sovtDurationSec,
                                selected = false,
                                onSelectForWideDetail = { onOpenPreview(routine) },
                                onStart = { onStartRoutine(routine) },
                                onShare = { onShareRoutine(routine) },
                                onDelete = { onDeleteCustomRoutine(routine.id) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "Programa estándar",
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.inkSecondary
                        )
                    }

                    itemsIndexed(ChoralCatalog.routines, key = { _, r -> r.id }) { idx, routine ->
                        RoutineProgramRow(
                            programNumber = "0${idx + 1}",
                            staggerIndex = idx,
                            routine = routine,
                            isCustom = false,
                            allExercises = uiState.allExercises,
                            customExercises = uiState.customExercises,
                            sovtDurationSec = uiState.sovtDurationSec,
                            selected = false,
                            onSelectForWideDetail = { onOpenPreview(routine) },
                            onStart = { onStartRoutine(routine) },
                            onShare = { onShareRoutine(routine) },
                            onDelete = null
                        )
                    }
                } else {
                    item {
                        ProgressAnalyticsSection(
                            sessions = uiState.sessionHistory,
                            onClearHistory = onClearHistory
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryHeaderBlock(
    roleSummary: String,
    subTab: Int,
    sessionCount: Int,
    onSelectSubTab: (Int) -> Unit,
    onStartQuick: () -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onOpenImportDialog: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (subTab == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.90f),
                                0.45f to Color.Black.copy(alpha = 0.55f),
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.img_routines_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Biblioteca",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = roleSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = ext.inkSecondary
            )
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("routines_mode_segmented")
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { onSelectSubTab(0) },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
                modifier = Modifier.testTag("routines_subtab_list")
            ) {
                Text("Rutinas")
            }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { onSelectSubTab(1) },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
                modifier = Modifier.testTag("routines_subtab_history")
            ) {
                Text("Progreso ($sessionCount)")
            }
        }

        if (subTab == 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onStartQuick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("routines_quick_start_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Inicio rápido")
                }
                OutlinedButton(
                    onClick = onOpenCustomBuilder,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("routines_create_custom_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Crear")
                }
                OutlinedButton(
                    onClick = onOpenImportDialog,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("routines_import_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Código")
                }
            }
        }
    }
}

@Composable
private fun TimedWarmupGeneratorCard(
    onGenerateTimedRoutine: (Int) -> Unit
) {
    val ext = LocalVocalCorColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ext.surfaceHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ext.lineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timed_warmup_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = ext.accentAmber,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Calentamiento por tiempo disponible",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ajusta automáticamente fases y repeticiones a tu ensayo",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 8, 12, 15).forEach { mins ->
                    OutlinedButton(
                        onClick = { onGenerateTimedRoutine(mins) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("timed_routine_$mins")
                    ) {
                        Text(
                            text = "$mins min",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = ext.accentAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomPatternsSection(
    customExercises: List<VocalExercise>,
    onCreatePattern: () -> Unit,
    onDeletePattern: (String) -> Unit
) {
    val ext = LocalVocalCorColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.lineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_patterns_section")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Patrones melódicos propios",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (customExercises.isEmpty()) "Crea vocalises nota por nota para tus ensayos"
                        else "${customExercises.size} patrón(es) guardado(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkSecondary
                    )
                }
                OutlinedButton(
                    onClick = onCreatePattern,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("routines_create_pattern_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Patrón")
                }
            }
            customExercises.forEach { pat ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.surfaceHigh.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, ext.lineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pat.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${pat.events.size} notas · ${pat.defaultBpm} ppm · ${pat.style.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.inkSecondary
                            )
                        }
                        IconButton(
                            onClick = { onDeletePattern(pat.id) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_pattern_${pat.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Eliminar patrón ${pat.name}",
                                tint = ext.outOfTune
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveStepExercise(
    step: RoutineStep,
    allExercises: List<VocalExercise>,
    customExercises: List<VocalExercise>
): VocalExercise {
    return step.customExerciseId?.let { id ->
        customExercises.firstOrNull { it.id == id }
    } ?: allExercises.getOrElse(step.exerciseIndex) { ChoralCatalog.exercises.first() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutineProgramRow(
    programNumber: String,
    staggerIndex: Int,
    routine: VocalRoutine,
    isCustom: Boolean,
    allExercises: List<VocalExercise>,
    customExercises: List<VocalExercise>,
    sovtDurationSec: Int,
    selected: Boolean,
    onSelectForWideDetail: () -> Unit,
    onStart: () -> Unit,
    onShare: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val ext = LocalVocalCorColors.current
    val mins = routine.estimatedMinutes(allExercises, sovtDurationSec, customExercises)
    var expanded by rememberSaveable(routine.id) { mutableStateOf(false) }
    val rowInteraction = remember { MutableInteractionSource() }
    val startInteraction = remember { MutableInteractionSource() }
    val entranceProgress = remember(routine.id) { Animatable(0f) }

    LaunchedEffect(routine.id) {
        delay((staggerIndex.coerceAtMost(5) * 45L))
        entranceProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
    }

    Surface(
        onClick = onSelectForWideDetail,
        interactionSource = rowInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entranceProgress.value
                translationY = (1f - entranceProgress.value) * 18f
            }
            .pressScale(rowInteraction, 0.985f)
            .testTag("routine_card_${routine.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = directionalBorder(accentColor = if (selected) ext.accentAmber else null)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.surfaceHigh
                    ) {
                        Text(
                            text = programNumber,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SerifFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = routine.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${routine.steps.size} fases · ~$mins min" + if (isCustom) " · Guardada" else "",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.inkSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("routine_share_${routine.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Compartir ${routine.name}",
                            tint = ext.inkSecondary
                        )
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("routine_delete_${routine.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Eliminar rutina ${routine.name}",
                                tint = ext.outOfTune
                            )
                        }
                    }
                }
            }

            // Thin 9-dot sequence indicator
            if (routine.steps.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    routine.steps.forEach { st ->
                        val ex = resolveStepExercise(st, allExercises, customExercises)
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (ex.isGuidedOnly) ext.inkSecondary.copy(alpha = 0.45f)
                                    else ext.accentAmber.copy(alpha = 0.85f)
                                )
                        )
                    }
                }
            }

            if (routine.description.isNotBlank()) {
                Text(
                    text = routine.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.inkSecondary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                routine.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.surfaceHigh.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = tag,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.inkSecondary
                        )
                    }
                }
            }

            // Single primary CTA + inline expandable phase list
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (expanded) "Ocultar fases" else "Ver fases (${routine.steps.size})")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Button(
                    onClick = onStart,
                    interactionSource = startInteraction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(startInteraction)
                        .testTag("routine_start_${routine.id}"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentAmber,
                        contentColor = ext.onAccentAmber
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Empezar")
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = ext.lineSubtle)
                    routine.steps.forEachIndexed { idx, step ->
                        val ex = resolveStepExercise(step, allExercises, customExercises)
                        val durationText = if (ex.isGuidedOnly) {
                            val sec = step.durationSecOverride ?: ex.defaultGuidedSeconds
                            "$sec s"
                        } else {
                            val effReps = ChoralMethodology.effectiveRepsForStep(step, ex, sovtDurationSec)
                            if (ex.usesSovtTimer) "${step.bpm} ppm · ${effReps} ciclos"
                            else "${step.bpm} ppm · $effReps mod."
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${ex.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = durationText,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineDetailColumn(
    routine: VocalRoutine,
    allExercises: List<VocalExercise>,
    customExercises: List<VocalExercise>,
    sovtDurationSec: Int,
    onShare: () -> Unit,
    onStart: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val mins = routine.estimatedMinutes(allExercises, sovtDurationSec, customExercises)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${routine.steps.size} fases · ~$mins minutos",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accentAmber
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Share, contentDescription = "Compartir rutina")
                }
            }
            if (routine.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = routine.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.inkSecondary
                )
            }
        }

        itemsIndexed(routine.steps, key = { idx, st -> "${st.customExerciseId ?: st.exerciseIndex}_$idx" }) { idx, st ->
            val ex = resolveStepExercise(st, allExercises, customExercises)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = ext.surfaceHigh.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, ext.lineSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${idx + 1}.",
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.accentAmber
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(ex.name, style = MaterialTheme.typography.titleMedium)
                        val effReps = ChoralMethodology.effectiveRepsForStep(st, ex, sovtDurationSec)
                        val meta = if (ex.isGuidedOnly) {
                            val sec = st.durationSecOverride ?: ex.defaultGuidedSeconds
                            "Fase guiada ($sec s) · ${ex.phase.label}"
                        } else {
                            "${st.bpm} ppm · $effReps modulaciones · ${st.mode.label}"
                        }
                        Text(meta, style = MaterialTheme.typography.labelMedium, color = ext.inkSecondary)
                        Text(ex.goal, style = MaterialTheme.typography.bodyMedium, color = ext.inkSecondary)
                    }
                }
            }
        }

        item {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accentAmber,
                    contentColor = ext.onAccentAmber
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Empezar rutina ahora", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun RoutinePreviewView(
    routine: VocalRoutine,
    allExercises: List<VocalExercise>,
    customExercises: List<VocalExercise>,
    sovtDurationSec: Int,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val mins = routine.estimatedMinutes(allExercises, sovtDurationSec, customExercises)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("routine_preview_view"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("routine_preview_back"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Biblioteca")
                    }
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("routine_preview_share"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = ext.accentAmber)
                        Text(
                            text = "${routine.steps.size} fases · ~$mins minutos",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.accentAmber
                        )
                    }
                    if (routine.description.isNotBlank()) {
                        Text(
                            text = routine.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = ext.inkSecondary
                        )
                    }
                }
            }

            itemsIndexed(routine.steps, key = { idx, st -> "${st.customExerciseId ?: st.exerciseIndex}_$idx" }) { idx, st ->
                val ex = resolveStepExercise(st, allExercises, customExercises)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.lineSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ext.accentAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.accentAmber
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(ex.name, style = MaterialTheme.typography.titleMedium)
                            val effReps = ChoralMethodology.effectiveRepsForStep(st, ex, sovtDurationSec)
                            val meta = if (ex.isGuidedOnly) {
                                val sec = st.durationSecOverride ?: ex.defaultGuidedSeconds
                                "Fase guiada ($sec s) · ${ex.phase.label}"
                            } else {
                                "${st.bpm} ppm · $effReps modulaciones · ${st.mode.label}"
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.inkSecondary
                            )
                            Text(
                                text = ex.goal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.inkSecondary
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("routine_preview_start_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ext.accentAmber,
                        contentColor = ext.onAccentAmber
                    )
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Empezar rutina ahora", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun ProgressAnalyticsSection(
    sessions: List<SessionRecordEntity>,
    onClearHistory: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val totalMinutes = remember(sessions) { (sessions.sumOf { it.durationSec } / 60).coerceAtLeast(if (sessions.isNotEmpty()) 1 else 0) }
    val accList = remember(sessions) { sessions.mapNotNull { it.accuracyPct } }
    val avgAcc = remember(accList) { if (accList.isNotEmpty()) accList.average().toInt() else null }
    val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-ES")) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatPill(Modifier.weight(1f), "${sessions.size}", "Sesiones", MaterialTheme.colorScheme.onSurface)
            StatPill(Modifier.weight(1f), "$totalMinutes min", "Tiempo total", ext.accentAmber)
            StatPill(
                Modifier.weight(1f),
                avgAcc?.let { "$it%" } ?: "—",
                "Afinación",
                ext.inTune
            )
        }

        if (accList.size >= 2) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.lineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Timeline, contentDescription = null, tint = ext.inTune, modifier = Modifier.size(18.dp))
                        Text("Tendencia de afinación (%)", style = MaterialTheme.typography.titleMedium)
                    }
                    AccuracyLineChart(
                        values = accList.take(16).reversed(),
                        lineColor = ext.inTune,
                        gridColor = ext.lineSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.History, contentDescription = null, tint = ext.inkSecondary, modifier = Modifier.size(18.dp))
                Text("Registro de ensayos", style = MaterialTheme.typography.titleMedium)
            }
            if (sessions.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("history_clear_button"),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Borrar")
                }
            }
        }

        if (sessions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.surfaceHigh.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, ext.lineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Aún no hay sesiones registradas",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cuando practiques un ejercicio o rutina durante al menos 10 segundos, verás aquí tu evolución.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.inkSecondary
                    )
                }
            }
        } else {
            sessions.forEach { rec ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.lineSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = rec.routineName ?: rec.exerciseName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${dateFmt.format(Date(rec.timestampMs))} · ${rec.durationSec} s · ${rec.rootNoteName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ext.inkSecondary
                            )
                        }
                        rec.accuracyPct?.let { pct ->
                            val badgeColor = if (pct >= 75) ext.inTune else ext.accentAmber
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "$pct%",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = badgeColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    modifier: Modifier,
    value: String,
    label: String,
    accent: Color
) {
    val ext = LocalVocalCorColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = directionalBorder()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SansFontFamily,
                    fontWeight = FontWeight.Bold
                ).tabular(),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ext.inkSecondary
            )
        }
    }
}

@Composable
private fun AccuracyLineChart(
    values: List<Int>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 10f
        for (i in 0..2) {
            val y = pad + (h - pad * 2) * (i / 2f)
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        if (values.size < 2) return@Canvas
        val path = Path()
        val pts = values.mapIndexed { idx, v ->
            val x = pad + (w - pad * 2) * (idx.toFloat() / (values.size - 1))
            val y = pad + (h - pad * 2) * (1f - (v.coerceIn(0, 100) / 100f))
            Offset(x, y)
        }
        pts.forEachIndexed { idx, p ->
            if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
        pts.forEach { p ->
            drawCircle(color = lineColor, radius = 5f, center = p)
        }
    }
}
