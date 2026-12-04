package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChoralMethodology
import com.example.model.CoachMode
import com.example.model.DirectorFocus
import com.example.model.NoteHelper
import com.example.model.TimbreType
import com.example.model.VoiceZoneStatus
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BreathAnimState
import com.example.ui.CoachStatus
import com.example.ui.PlaybackAnimState
import com.example.ui.VocalCorUiState
import kotlinx.coroutines.flow.StateFlow
import com.example.ui.components.DirectorBriefingCard
import com.example.ui.components.FreePhaseTransitionCard
import com.example.ui.components.PinnedSatbHudRow
import com.example.ui.components.PredictiveAlertBanner
import com.example.ui.components.VocalStageCard
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.directionalBorder
import com.example.ui.theme.pressScale
import com.example.ui.theme.tabular

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioScreen(
    uiState: VocalCorUiState,
    activeShift: Int,
    fitsVoice: (Int) -> Boolean,
    zoneOfVoice: (Int) -> VoiceZoneStatus,
    onOpenExercisePicker: () -> Unit,
    onOpenRootPicker: () -> Unit,
    onOpenLectern: () -> Unit,
    onTogglePedagogy: () -> Unit,
    onSelectTimbre: (TimbreType) -> Unit,
    onToggleBridge: () -> Unit,
    onSetDirectorFocus: (DirectorFocus) -> Unit = {},
    onToggleSatbVoice: (Int) -> Unit,
    onSoloSatbVoice: (Int) -> Unit,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayOnce: () -> Unit,
    onGiveReference: () -> Unit,
    onToggleLockPitch: () -> Unit,
    onToggleCoach: () -> Unit,
    onSetCoachMode: (CoachMode) -> Unit,
    onTogglePlaySelfRecording: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenTools: () -> Unit,
    onNextRoutineStep: () -> Unit,
    onPrevRoutineStep: () -> Unit = {},
    onStopRoutine: () -> Unit,
    satbDisplayMidi: (Int) -> Int = { idx -> uiState.rootMidi + uiState.voices[idx].shift },
    onContinueBriefing: () -> Unit = {},
    onPlayBriefingDemo: () -> Unit = {},
    onSkipBriefingStep: () -> Unit = {},
    onTogglePauseBetweenSteps: (Boolean) -> Unit = {},
    onStartHoldReference: () -> Unit = {},
    onStopHoldReference: () -> Unit = {},
    onSetBreathInhale: (Int) -> Unit = {},
    onSetBreathHold: (Int) -> Unit = {},
    onSetBreathExhale: (Int) -> Unit = {},
    onSetBreathRest: (Int) -> Unit = {},
    onSetBreathContinuous: (Boolean) -> Unit = {},
    onApplyBreathPreset: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onAcceptBreathProgression: () -> Unit = {},
    onSetDirectorSessionNote: (String) -> Unit = {},
    onSaveCurrentSession: (String) -> Unit = {},
    onSetAutoDemoFirstRep: (Boolean) -> Unit = {},
    onSetSatbVoiceWeight: (Int, Float) -> Unit = { _, _ -> },
    onResetSatbVoiceWeights: () -> Unit = {},
    onOpenCustomPatternBuilder: () -> Unit = {},
    onStepPedagogicalExercise: (Int) -> Unit = {},
    onContinueRecommendedExercise: (Boolean) -> Unit = {},
    onRestartPedagogicalWarmup: () -> Unit = {},
    onDismissFreeCompletion: () -> Unit = {},
    onSelectSyllableOverride: (String?) -> Unit = {},
    onToggleVowelMod: (Boolean) -> Unit = {},
    playbackAnimFlow: StateFlow<PlaybackAnimState>? = null,
    breathAnimFlow: StateFlow<BreathAnimState>? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var timbreMenuOpen by remember { mutableStateOf(false) }
    var showSaveSessionDialog by remember { mutableStateOf(false) }
    var showSatbBalance by remember { mutableStateOf(false) }
    val ex = uiState.currentExercise

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .testTag("studio_console_root")
        ) {
            // 1. Barra contextual superior mínima (Fase X de 9 · Nombre + Guía + Atril)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = uiState.activeRoutine != null,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val r = uiState.activeRoutine
                    if (r != null) {
                        val step = r.steps[uiState.routineStepIndex]
                        val effReps = ChoralMethodology.effectiveRepsForStep(step, ex, uiState.sovtDurationSec)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ext.surfaceHigh,
                            border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_routine_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${r.name} · Fase ${uiState.routineStepIndex + 1} de ${r.steps.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ext.accentAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (ex.isGuidedOnly) {
                                                val secShown = if (uiState.guidedTimerRemainingSec > 0) {
                                                    uiState.guidedTimerRemainingSec
                                                } else {
                                                    step.durationSecOverride ?: ex.defaultGuidedSeconds
                                                }
                                                "${step.label} · ${secShown} s"
                                            } else {
                                                "${step.label} (${uiState.routineStepRepeatCount + 1}/$effReps)"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = onPrevRoutineStep,
                                            enabled = uiState.routineStepIndex > 0,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("routine_prev_step_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.SkipPrevious,
                                                contentDescription = "Fase anterior",
                                                tint = if (uiState.routineStepIndex > 0) MaterialTheme.colorScheme.onSurface else ext.inkSecondary.copy(alpha = 0.35f)
                                            )
                                        }
                                        TextButton(
                                            onClick = onNextRoutineStep,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("routine_next_step_button")
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Sig.")
                                        }
                                        IconButton(
                                            onClick = onStopRoutine,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("routine_stop_button")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Salir de la rutina")
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        ((uiState.routineStepIndex + (uiState.routineStepRepeatCount / effReps.coerceAtLeast(1).toFloat())) / r.steps.size.toFloat())
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    color = ext.accentAmber,
                                    trackColor = ext.lineSubtle
                                )
                            }
                        }
                    }
                }

                val prevPedagogical = remember(ex, uiState.allExercises, uiState.activeRoutine) {
                    if (uiState.activeRoutine != null) null
                    else ChoralMethodology.adjacentPedagogicalExercise(ex, uiState.allExercises, -1)
                }
                val nextPedagogical = remember(ex, uiState.allExercises, uiState.activeRoutine) {
                    if (uiState.activeRoutine != null) null
                    else ChoralMethodology.adjacentPedagogicalExercise(ex, uiState.allExercises, +1)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.activeRoutine == null) {
                                IconButton(
                                    onClick = { onStepPedagogicalExercise(-1) },
                                    enabled = prevPedagogical != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("studio_prev_phase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = prevPedagogical?.let { "Anterior: ${it.name}" } ?: "Sin ejercicio anterior",
                                        tint = if (prevPedagogical != null) MaterialTheme.colorScheme.onSurface else ext.inkSecondary.copy(alpha = 0.3f)
                                    )
                                }
                            }

                            Surface(
                                onClick = onOpenExercisePicker,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("exercise_selector_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = if (uiState.activeRoutine == null) 4.dp else 12.dp,
                                            vertical = 10.dp
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${ex.phase.order}/9 · ${ex.name}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = SerifFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Cambiar ejercicio",
                                        tint = ext.accentAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (uiState.activeRoutine == null) {
                                IconButton(
                                    onClick = { onStepPedagogicalExercise(+1) },
                                    enabled = nextPedagogical != null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("studio_next_phase_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = nextPedagogical?.let { "Siguiente: ${it.name}" } ?: "Fin de secuencia",
                                        tint = if (nextPedagogical != null) MaterialTheme.colorScheme.onSurface else ext.inkSecondary.copy(alpha = 0.3f)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onTogglePedagogy,
                        shape = RoundedCornerShape(8.dp),
                        color = if (uiState.pedagogyOpen) ext.accentAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (uiState.pedagogyOpen) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pedagogy_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = "Guía técnica",
                                tint = if (uiState.pedagogyOpen) ext.accentAmber else ext.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenLectern,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_lectern_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Abrir modo atril",
                                tint = ext.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Monitor predictivo SATB y avisos de modulación fijado (sin necesidad de hacer scroll)
                AnimatedVisibility(
                    visible = uiState.isDirectorView &&
                        !ex.isGuidedOnly &&
                        !uiState.routineWaitingForDirector &&
                        uiState.freeCompletionSummary == null,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    PinnedSatbHudRow(
                        uiState = uiState,
                        fitsVoice = fitsVoice,
                        zoneOfVoice = zoneOfVoice,
                        satbDisplayMidi = satbDisplayMidi,
                        onToggleSatbVoice = onToggleSatbVoice
                    )
                }

                AnimatedVisibility(
                    visible = !ex.isGuidedOnly &&
                        !uiState.routineWaitingForDirector &&
                        uiState.freeCompletionSummary == null &&
                        (uiState.dirAlertText.isNotEmpty() || uiState.nextForecastText.isNotEmpty()),
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    PredictiveAlertBanner(
                        dirAlertText = uiState.dirAlertText,
                        dirAlertLevel = uiState.dirAlertLevel,
                        nextForecastText = uiState.nextForecastText,
                        nextForecastLevel = uiState.nextForecastLevel
                    )
                }
            }

            // 2. Zona central despejada de partitura de ensayo
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = uiState.activeRoutine == null && uiState.freeCompletionSummary != null,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val rec = uiState.freeCompletionSummary
                    if (rec != null) {
                        FreePhaseTransitionCard(
                            recommendation = rec,
                            isDirectorView = uiState.isDirectorView,
                            onContinueAndStart = { onContinueRecommendedExercise(true) },
                            onPrepareAndExplain = { onContinueRecommendedExercise(false) },
                            onRestartSequence = onRestartPedagogicalWarmup,
                            onDismiss = onDismissFreeCompletion,
                            notation = uiState.noteNotation,
                            allowVowelMod = uiState.vowelModificationEnabled,
                            ipaPreference = uiState.vowelIpaPreference,
                            previewRootMidi = uiState.rootMidi,
                            previewShift = activeShift
                        )
                    }
                }

                AnimatedVisibility(visible = uiState.pedagogyOpen && !uiState.routineWaitingForDirector) {
                    val dirMode = uiState.isDirectorView
                    val nextSuggestion = remember(ex, uiState.allExercises, dirMode, uiState.activeRegister, uiState.activeRoutine) {
                        if (uiState.activeRoutine != null) null
                        else ChoralMethodology.recommendNextExercise(
                            current = ex,
                            allExercises = uiState.allExercises,
                            isDirectorView = dirMode,
                            activeRegister = uiState.activeRegister,
                            coachAccuracyPct = null,
                            isNaturalCompletion = false
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ext.surfaceHigh.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pedagogy_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.showEvidenceLevel) {
                                Text(
                                    text = ex.evidenceLevel.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.accentAmber
                                )
                            }
                            PedagogyLine("Por qué", if (dirMode) ex.dirGoal else ex.goal, MaterialTheme.colorScheme.onSurface)
                            PedagogyLine("Cómo", if (dirMode) ex.dirHow else ex.how, MaterialTheme.colorScheme.onSurface)
                            PedagogyLine(
                                "Qué vigilar",
                                if (dirMode) ex.effectiveDirWatchOut else ex.avoid,
                                ext.inkSecondary
                            )
                            if (dirMode && ex.dirAvoid.isNotBlank()) {
                                PedagogyLine("Gesto", ex.dirAvoid, ext.inkSecondary)
                            }
                            HorizontalDivider(color = ext.lineSubtle)
                            Text(
                                text = ex.safetyNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.inkSecondary
                            )
                            if (nextSuggestion?.targetExercise != null) {
                                HorizontalDivider(color = ext.lineSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Siguiente recomendado · Fase ${nextSuggestion.targetExercise.phase.order}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.accentAmber
                                        )
                                        Text(
                                            text = "${nextSuggestion.targetExercise.name}: ${nextSuggestion.rationale}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onContinueRecommendedExercise(false) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pedagogy_next_recommended_button")
                                    ) {
                                        Text("Ir →", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.routineWaitingForDirector && uiState.activeRoutine != null,
                    enter = fadeIn(tween(200)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    DirectorBriefingCard(
                        uiState = uiState,
                        activeShift = activeShift,
                        onContinuePhase = onContinueBriefing,
                        onPlayDemo = onPlayBriefingDemo,
                        onGiveReference = onGiveReference,
                        onStartHoldReference = onStartHoldReference,
                        onStopHoldReference = onStopHoldReference,
                        onSkipStep = onSkipBriefingStep,
                        onTogglePauseBetweenSteps = onTogglePauseBetweenSteps,
                        onSelectSyllableOverride = onSelectSyllableOverride,
                        onToggleVowelMod = onToggleVowelMod
                    )
                }

                val compassVoiceIdx = uiState.soloVoiceIndex
                    ?: uiState.role.voiceIndex
                    ?: when {
                        uiState.isDirectorView && uiState.directorFocus == DirectorFocus.WOMEN_ONLY -> 3
                        uiState.isDirectorView && uiState.directorFocus == DirectorFocus.MEN_ONLY -> 1
                        else -> null
                    }
                val compassZone = compassVoiceIdx?.let { uiState.passaggioZones.getOrNull(it) }

                // Partitura de ensayo protagonista
                VocalStageCard(
                    exercise = ex,
                    rootMidi = uiState.rootMidi,
                    shift = activeShift,
                    bpm = uiState.bpm,
                    notation = uiState.noteNotation,
                    tuningSystem = uiState.tuningSystem,
                    cueText = uiState.cueText,
                    cuePhase = uiState.cuePhase,
                    activeSyllable = uiState.activeSyllable,
                    beatDotsActive = uiState.beatDotsActive,
                    animActive = uiState.melodyAnimActive,
                    currentBeat = uiState.melodyCurrentBeat,
                    inSing = uiState.melodyInSing,
                    prepProgress = uiState.melodyPrepProgress,
                    coachSamples = uiState.coachSamples,
                    onRootNoteClick = onOpenRootPicker,
                    sweepMinRoot = uiState.sweepMinRoot,
                    sweepMaxRoot = uiState.sweepMaxRoot,
                    currentDirection = uiState.currentDirection,
                    isPlaying = uiState.isPlaying,
                    lockPitch = uiState.lockPitch,
                    sweepHasReversedDown = uiState.sweepHasReversedDown,
                    activeRegister = uiState.activeRegister,
                    bridgeEnabled = uiState.effectiveBridgeEnabled,
                    onToggleBridge = onToggleBridge,
                    ipaPreference = uiState.vowelIpaPreference,
                    allowVowelMod = uiState.vowelModificationEnabled,
                    guidedRemainingSec = uiState.guidedTimerRemainingSec,
                    guidedTotalSec = uiState.guidedTimerTotalSec,
                    soundLevel = uiState.studioSoundLevel,
                    beatDotsTotal = uiState.beatDotsTotal,
                    compassPassaggioZone = compassZone,
                    breathPhase = uiState.breathPhase,
                    breathPhaseBeat = uiState.breathPhaseBeat,
                    breathPhaseTotalBeats = uiState.breathPhaseTotalBeats,
                    breathPhaseProgress = uiState.breathPhaseProgress,
                    breathInhaleBeats = uiState.breathInhaleBeats,
                    breathHoldBeats = uiState.breathHoldBeats,
                    breathExhaleBeats = uiState.breathExhaleBeats,
                    breathRestBeats = uiState.breathRestBeats,
                    breathContinuousMode = uiState.breathContinuousMode,
                    breathCompletedCycles = uiState.breathCompletedCycles,
                    onSetInhaleBeats = onSetBreathInhale,
                    onSetHoldBeats = onSetBreathHold,
                    onSetExhaleBeats = onSetBreathExhale,
                    onSetRestBeats = onSetBreathRest,
                    onSetContinuousMode = onSetBreathContinuous,
                    onApplyBreathPreset = onApplyBreathPreset,
                    onAcceptBreathProgression = onAcceptBreathProgression,
                    onTempoClick = onOpenControls,
                    syllableOverride = uiState.syllableOverride,
                    onSelectSyllableOverride = onSelectSyllableOverride,
                    onToggleVowelMod = onToggleVowelMod,
                    playbackAnimFlow = playbackAnimFlow,
                    breathAnimFlow = breathAnimFlow,
                    topRightContent = if (ex.isGuidedOnly) null else {
                        {
                            Box {
                                Surface(
                                    onClick = { timbreMenuOpen = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.surfaceHigh,
                                    border = BorderStroke(1.dp, ext.lineSubtle),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_timbre_dropdown")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = shortTimbreLabel(uiState.timbre),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ExpandMore,
                                            contentDescription = "Cambiar instrumento",
                                            modifier = Modifier.size(16.dp),
                                            tint = ext.accentAmber
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = timbreMenuOpen,
                                    onDismissRequest = { timbreMenuOpen = false }
                                ) {
                                    TimbreType.entries.forEach { t ->
                                        DropdownMenuItem(
                                            text = { Text(t.label) },
                                            onClick = {
                                                onSelectTimbre(t)
                                                timbreMenuOpen = false
                                            },
                                            modifier = Modifier.testTag("studio_timbre_${t.key}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                )

                // Controles detallados SATB y referencia de octava para Director
                AnimatedVisibility(
                    visible = uiState.isDirectorView && !ex.isGuidedOnly,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("director_focus_row")
                        ) {
                            DirectorFocus.entries.forEachIndexed { idx, focus ->
                                val isFocusSelected = uiState.soloVoiceIndex == null && uiState.directorFocus == focus
                                SegmentedButton(
                                    selected = isFocusSelected,
                                    onClick = { onSetDirectorFocus(focus) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, DirectorFocus.entries.size),
                                    modifier = Modifier.testTag("director_focus_${focus.key}")
                                ) {
                                    Text(
                                        text = focus.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = directionalBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("satb_unified_strip")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    uiState.voices.forEachIndexed { idx, v ->
                                        val enabled = uiState.satbEnabled[idx]
                                        val isSolo = uiState.soloVoiceIndex == idx
                                        val fit = enabled && fitsVoice(idx)
                                        val zone = if (fit) zoneOfVoice(idx) else VoiceZoneStatus.OUT
                                        val vColor = v.color(ext)
                                        val noteLabel = if (fit) NoteHelper.noteName(satbDisplayMidi(idx), uiState.noteNotation) else "—"
                                        val isBridge = zone == VoiceZoneStatus.LOW_BRIDGE || zone == VoiceZoneStatus.HIGH_BRIDGE
                                        val voiceInteraction = remember { MutableInteractionSource() }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSolo) vColor.copy(alpha = 0.14f) else Color.Transparent),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                onClick = { onToggleSatbVoice(idx) },
                                                interactionSource = voiceInteraction,
                                                color = Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .pressScale(voiceInteraction, 0.95f)
                                                    .testTag("satb_voice_card_$idx")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(if (isSolo) 32.dp else 24.dp)
                                                            .height(if (isSolo) 4.dp else 3.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(if (fit) vColor else ext.lineSubtle)
                                                    )
                                                    Text(
                                                        text = v.shortName,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (enabled) vColor else ext.inkSecondary.copy(alpha = 0.5f)
                                                    )
                                                    Text(
                                                        text = noteLabel,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (fit) {
                                                            if (isBridge) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                                        } else {
                                                            ext.inkSecondary.copy(alpha = 0.45f)
                                                        }
                                                    )
                                                }
                                            }
                                            Surface(
                                                onClick = { onSoloSatbVoice(idx) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSolo) vColor else ext.surfaceHigh,
                                                border = BorderStroke(1.dp, if (isSolo) vColor else ext.lineSubtle),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 4.dp)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("satb_solo_chip_$idx")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isSolo) "Solo ●" else "Solo",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSolo) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSolo) MaterialTheme.colorScheme.surface else ext.inkSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = ext.lineSubtle.copy(alpha = 0.6f))
                                Text(
                                    text = "Toca una cuerda para activar/silenciar · «Solo» para oírla aislada",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { onSetAutoDemoFirstRep(!uiState.autoDemoFirstRep) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (uiState.autoDemoFirstRep) ext.accentAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (uiState.autoDemoFirstRep) ext.accentAmber else ext.lineSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("director_auto_demo_chip")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (uiState.autoDemoFirstRep) "Auto-demo 1ª · ON" else "Auto-demo 1ª",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (uiState.autoDemoFirstRep) ext.accentAmber else ext.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = { showSatbBalance = !showSatbBalance },
                                shape = RoundedCornerShape(10.dp),
                                color = if (showSatbBalance) ext.accentAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (showSatbBalance) ext.accentAmber else ext.lineSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("director_balance_toggle_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (showSatbBalance) ext.accentAmber else ext.inkSecondary
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Balance SATB",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (showSatbBalance) ext.accentAmber else ext.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = onOpenCustomPatternBuilder,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.lineSubtle),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_create_pattern_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ext.accentAmber
                                    )
                                    Text(
                                        text = "Patrón",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showSatbBalance) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ext.surfaceHigh.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, ext.lineSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("director_satb_balance_panel")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Balance por cuerda (ganancia)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        TextButton(
                                            onClick = onResetSatbVoiceWeights,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("director_balance_reset_button")
                                        ) {
                                            Text("Restaurar")
                                        }
                                    }
                                    uiState.voices.forEachIndexed { idx, voice ->
                                        val weight = uiState.satbVoiceWeights.getOrElse(idx) { 1f }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = voice.shortName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = voice.color(ext),
                                                modifier = Modifier.width(24.dp)
                                            )
                                            Slider(
                                                value = weight,
                                                onValueChange = { onSetSatbVoiceWeight(idx, it) },
                                                valueRange = 0.25f..1.35f,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("director_balance_slider_$idx")
                                            )
                                            Text(
                                                text = "${(weight * 100f).roundToInt()}%",
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                color = ext.inkSecondary,
                                                modifier = Modifier.width(42.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Tira de evaluación por micrófono (solo si está activa)
                AnimatedVisibility(
                    visible = uiState.coachEnabled,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val coachColor = when (uiState.coachStatus) {
                        CoachStatus.OK -> ext.inTune
                        CoachStatus.UP, CoachStatus.DOWN -> ext.accentAmber
                        CoachStatus.OCT -> ext.outOfTune
                        CoachStatus.NEUTRAL -> ext.inkSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, coachColor.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_coach_strip")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.coachText,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = coachColor
                                    )
                                    uiState.coachArticulationFeedback?.let { art ->
                                        Text(
                                            text = art,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.inkSecondary
                                        )
                                    }
                                }
                                if (uiState.hasSelfRecording) {
                                    TextButton(
                                        onClick = onTogglePlaySelfRecording,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("studio_self_listen_button")
                                    ) {
                                        Text(if (uiState.isPlayingSelfRecording) "Parar" else "Escúchate")
                                    }
                                }
                            }
                            if (uiState.bluetoothSpeakerMode || uiState.bluetoothOutputDetected) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ext.accentAmber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("coach_bt_warning")
                                ) {
                                    Text(
                                        text = "Corneta Bluetooth activa: se recomienda el modo Demo visual si no usas auriculares para evitar acoples.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.accentAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                CoachMode.entries.forEachIndexed { i, mode ->
                                    SegmentedButton(
                                        selected = uiState.coachMode == mode,
                                        onClick = { onSetCoachMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(i, CoachMode.entries.size),
                                        modifier = Modifier.testTag("coach_mode_${mode.key}")
                                    ) {
                                        Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                // Nota rápida de sesión + Guardar ensayo actual como rutina
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSaveSessionDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_save_session_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.directorSessionNote.isNotBlank()) Icons.Filled.EditNote else Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ext.accentAmber
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.directorSessionNote.isNotBlank()) {
                                "Nota y guardar sesión"
                            } else {
                                "Guardar ensayo y nota"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (uiState.directorSessionNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ext.surfaceHigh.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_director_note_preview")
                    ) {
                        Text(
                            text = "Nota de ensayo: ${uiState.directorSessionNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.inkSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // 2b. Tira rápida de ensayo vocal (Nota ref., Repetir 1x, Fijar tono, Coach)
            AnimatedVisibility(
                visible = !ex.isGuidedOnly && !uiState.routineWaitingForDirector,
                enter = fadeIn(tween(180)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                val holding = uiState.isHoldingReference
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (holding) ext.accentAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (holding) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_quick_ref_button")
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "Nota de referencia. Toca para oír o mantén pulsado para sostener."
                                onClick {
                                    onGiveReference()
                                    true
                                }
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    val quickRelease = withTimeoutOrNull(220L) {
                                        waitForUpOrCancellation()
                                    }
                                    if (quickRelease != null) {
                                        onGiveReference()
                                    } else {
                                        onStartHoldReference()
                                        waitForUpOrCancellation()
                                        onStopHoldReference()
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = if (holding) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (holding) "Sonando" else "Nota",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (holding) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPlayOnce,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_quick_repeat_button")
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1 vez", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Surface(
                        onClick = onToggleLockPitch,
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.lockPitch) ext.accentAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (uiState.lockPitch) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_quick_lock_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (uiState.lockPitch) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = if (uiState.lockPitch) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Fijar",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.lockPitch) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleCoach,
                        shape = RoundedCornerShape(12.dp),
                        color = if (uiState.coachEnabled) ext.accentAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (uiState.coachEnabled) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("studio_quick_coach_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                tint = if (uiState.coachEnabled) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Coach",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.coachEnabled) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3. Barra inferior única de transporte elevada (< Grave | Empezar/Parar | Agudo > | Más)
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, ext.lineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                val graveInteraction = remember { MutableInteractionSource() }
                val playInteraction = remember { MutableInteractionSource() }
                val agudoInteraction = remember { MutableInteractionSource() }
                val toolsInteraction = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onStepPitch(-1) },
                        enabled = !ex.isGuidedOnly,
                        interactionSource = graveInteraction,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .pressScale(graveInteraction)
                            .testTag("transport_grave_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Grave",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    StudioPlayPulseButton(
                        isPlaying = uiState.isPlaying,
                        routineWaitingForDirector = uiState.routineWaitingForDirector,
                        fallbackSoundLevel = uiState.studioSoundLevel,
                        playbackAnimFlow = playbackAnimFlow,
                        breathAnimFlow = breathAnimFlow,
                        playInteraction = playInteraction,
                        onClick = if (uiState.routineWaitingForDirector) onContinueBriefing else onTogglePlay,
                        modifier = Modifier.weight(1.35f)
                    )

                    OutlinedButton(
                        onClick = { onStepPitch(1) },
                        enabled = !ex.isGuidedOnly,
                        interactionSource = agudoInteraction,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .pressScale(agudoInteraction)
                            .testTag("transport_agudo_button")
                    ) {
                        Text(
                            text = "Agudo",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenTools,
                        interactionSource = toolsInteraction,
                        shape = RoundedCornerShape(16.dp),
                        color = if (uiState.showToolsSheet) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh,
                        border = BorderStroke(1.dp, if (uiState.showToolsSheet) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .size(56.dp)
                            .pressScale(toolsInteraction)
                            .testTag("studio_tools_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "Más herramientas",
                                tint = if (uiState.showToolsSheet) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveSessionDialog) {
        BackHandler { showSaveSessionDialog = false }
        var routineName by remember(uiState.activeRoutine, ex) {
            mutableStateOf(uiState.activeRoutine?.name?.plus(" (copia)") ?: "Ensayo: ${ex.name}")
        }
        var sessionNote by remember(uiState.directorSessionNote) {
            mutableStateOf(uiState.directorSessionNote)
        }
        AlertDialog(
            onDismissRequest = { showSaveSessionDialog = false },
            title = { Text("Guardar ensayo y nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = routineName,
                        onValueChange = { routineName = it },
                        label = { Text("Nombre en Biblioteca") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_session_name_input")
                    )
                    OutlinedTextField(
                        value = sessionNote,
                        onValueChange = { sessionNote = it },
                        label = { Text("Nota de director / repertorio") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_session_note_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetDirectorSessionNote(sessionNote)
                        onSaveCurrentSession(routineName)
                        showSaveSessionDialog = false
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_session_confirm_button")
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onSetDirectorSessionNote(sessionNote)
                        showSaveSessionDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Solo nota")
                }
            }
        )
    }
}

private fun shortTimbreLabel(timbre: TimbreType): String = when (timbre) {
    TimbreType.PIANO -> "Piano"
    TimbreType.CHOIR_VOICE -> "Coro"
    TimbreType.PIANO_AND_CHOIR -> "Piano+Coro"
    TimbreType.RHODES -> "Rhodes"
    TimbreType.ORGAN -> "Órgano"
}

@Composable
private fun StudioPlayPulseButton(
    isPlaying: Boolean,
    routineWaitingForDirector: Boolean,
    fallbackSoundLevel: Float,
    playbackAnimFlow: StateFlow<PlaybackAnimState>?,
    breathAnimFlow: StateFlow<BreathAnimState>?,
    playInteraction: MutableInteractionSource,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val livePlayback = playbackAnimFlow?.collectAsStateWithLifecycle()?.value
    val liveBreath = breathAnimFlow?.collectAsStateWithLifecycle()?.value
    val effectiveSoundLevel = maxOf(
        livePlayback?.soundLevel ?: 0f,
        liveBreath?.soundLevel ?: 0f,
        fallbackSoundLevel
    )
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f + effectiveSoundLevel * 0.028f else 1f,
        animationSpec = tween(110),
        label = "playButtonPulse"
    )
    Button(
        onClick = onClick,
        interactionSource = playInteraction,
        modifier = modifier
            .heightIn(min = 56.dp)
            .scale(playScale)
            .pressScale(playInteraction, 0.95f)
            .testTag("transport_play_button"),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = if (isPlaying) {
            ButtonDefaults.buttonColors(
                containerColor = ext.outOfTune,
                contentColor = MaterialTheme.colorScheme.onError
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = ext.accentAmber,
                contentColor = ext.onAccentAmber
            )
        }
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (isPlaying) "Parar" else if (routineWaitingForDirector) "Iniciar fase" else "Empezar",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1
        )
    }
}

@Composable
private fun PedagogyLine(label: String, body: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = LocalVocalCorColors.current.accentAmber
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = color
        )
    }
}
