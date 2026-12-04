package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChoralMethodology
import com.example.model.DirectorFocus
import com.example.model.NoteHelper
import com.example.model.VoiceZoneStatus
import com.example.ui.BreathAnimState
import com.example.ui.CuePhase
import com.example.ui.PlaybackAnimState
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.NoteHeroStyle
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.paperGrainBackground
import com.example.ui.theme.tabular
import kotlinx.coroutines.flow.StateFlow

@Composable
fun LecternModeView(
    uiState: VocalCorUiState,
    activeShift: Int,
    fitsVoice: (Int) -> Boolean,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayOnce: () -> Unit,
    onGiveReference: () -> Unit = {},
    onStartHoldReference: () -> Unit = {},
    onStopHoldReference: () -> Unit = {},
    onExit: () -> Unit,
    satbDisplayMidi: (Int) -> Int = { idx -> uiState.rootMidi + uiState.voices[idx].shift },
    onContinueBriefing: () -> Unit = {},
    onPlayBriefingDemo: () -> Unit = {},
    onSkipBriefingStep: () -> Unit = {},
    onTogglePauseBetweenSteps: (Boolean) -> Unit = {},
    onNextRoutineStep: () -> Unit = {},
    onReverseHere: () -> Unit = {},
    onToggleLockPitch: () -> Unit = {},
    zoneOfVoice: (Int) -> VoiceZoneStatus = { VoiceZoneStatus.OK },
    onToggleSatbVoice: (Int) -> Unit = {},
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
    BackHandler(onBack = onExit)

    DisposableEffect(Unit) {
        onDispose {
            if (uiState.isHoldingReference) onStopHoldReference()
        }
    }

    val ext = LocalVocalCorColors.current
    val ex = uiState.currentExercise
    var syllableMenuOpen by remember { mutableStateOf(false) }
    val isSounding = uiState.isPlaying || uiState.cuePhase == CuePhase.SING || uiState.cuePhase == CuePhase.LISTEN
    val heroColor = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onBackground

    val lecternVoiceIdx = uiState.soloVoiceIndex
        ?: uiState.role.voiceIndex
        ?: when {
            uiState.isDirectorView && uiState.directorFocus == DirectorFocus.WOMEN_ONLY -> 3
            uiState.isDirectorView && uiState.directorFocus == DirectorFocus.MEN_ONLY -> 1
            else -> null
        }
    val lecternPassaggioZone = lecternVoiceIdx?.let { uiState.passaggioZones.getOrNull(it) }

    val animStateHolder = playbackAnimFlow?.collectAsStateWithLifecycle()
    val currentEventIndex by remember(ex.events, uiState.melodyAnimActive, uiState.melodyCurrentBeat, uiState.activeSyllable, animStateHolder) {
        derivedStateOf {
            val anim = animStateHolder?.value
            val effAnimActive = if (anim != null) (uiState.melodyAnimActive || anim.animActive) else uiState.melodyAnimActive
            val effBeat = anim?.currentBeat ?: uiState.melodyCurrentBeat
            if (effAnimActive && effBeat >= 0f) {
                var acc = 0f
                val hitIdx = ex.events.indexOfFirst { ev ->
                    val hit = effBeat >= acc && effBeat < acc + ev.beats
                    acc += ev.beats
                    hit
                }
                if (hitIdx >= 0) hitIdx else 0
            } else {
                val hitIdx = ex.events.indexOfFirst { it.syllable == uiState.activeSyllable }
                if (hitIdx >= 0) hitIdx else 0
            }
        }
    }

    val resolvedEvents = remember(
        ex.events,
        uiState.rootMidi,
        activeShift,
        uiState.vowelModificationEnabled,
        lecternPassaggioZone,
        uiState.activeRegister,
        uiState.vowelIpaPreference,
        uiState.syllableOverride
    ) {
        ex.events.map { ev ->
            ChoralMethodology.resolveEventPhonetics(
                event = ev,
                rootMidi = uiState.rootMidi,
                shift = activeShift,
                allowVowelMod = uiState.vowelModificationEnabled,
                passaggioZone = lecternPassaggioZone,
                activeRegister = uiState.activeRegister,
                ipaPreference = uiState.vowelIpaPreference,
                syllableOverride = uiState.syllableOverride
            )
        }
    }
    val resolvedSyllables = remember(resolvedEvents) { resolvedEvents.map { it.syllable } }
    val currentResolved = resolvedEvents.getOrNull(currentEventIndex)
    val vowelDisplay = currentResolved?.syllable ?: (uiState.syllableOverride ?: uiState.activeSyllable)
    val ipaDisplay = when {
        uiState.syllableOverride != null -> "Fija · Toca para cambiar"
        currentResolved != null -> currentResolved.ipa
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .paperGrainBackground(ext.isDark)
            .systemBarsPadding()
            .padding(20.dp)
            .testTag("lectern_mode_view"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val prevPed = remember(ex, uiState.allExercises, uiState.activeRoutine) {
                if (uiState.activeRoutine != null) null
                else ChoralMethodology.adjacentPedagogicalExercise(ex, uiState.allExercises, -1)
            }
            val nextPed = remember(ex, uiState.allExercises, uiState.activeRoutine) {
                if (uiState.activeRoutine != null) null
                else ChoralMethodology.adjacentPedagogicalExercise(ex, uiState.allExercises, +1)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Fase ${ex.phase.order} de 9 · ${ex.name}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${uiState.bpm} ppm · ${ex.dynamicMarking} · ${if (uiState.currentDirection > 0) "Subiendo" else "Bajando"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.inkSecondary
                    )
                }
                if (uiState.activeRoutine == null) {
                    IconButton(
                        onClick = { onStepPedagogicalExercise(-1) },
                        enabled = prevPed != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lectern_free_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = prevPed?.let { "Anterior: ${it.name}" } ?: "Sin ejercicio anterior",
                            tint = if (prevPed != null) MaterialTheme.colorScheme.onBackground else ext.inkSecondary.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(
                        onClick = { onStepPedagogicalExercise(+1) },
                        enabled = nextPed != null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lectern_free_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = nextPed?.let { "Siguiente: ${it.name}" } ?: "Fin de secuencia",
                            tint = if (nextPed != null) MaterialTheme.colorScheme.onBackground else ext.inkSecondary.copy(alpha = 0.3f)
                        )
                    }
                }
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("lectern_exit_button")
                ) {
                    Icon(Icons.Filled.FullscreenExit, contentDescription = "Salir de modo atril")
                }
            }

            val routine = uiState.activeRoutine
            if (routine != null) {
                val step = routine.steps.getOrNull(uiState.routineStepIndex)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.surfaceHigh,
                    border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val routineInfoSuffix = when {
                            ex.isGuidedOnly && uiState.guidedTimerRemainingSec > 0 -> " · ${uiState.guidedTimerRemainingSec} s"
                            ex.isGuidedOnly && step != null -> " · ${step.durationSecOverride ?: ex.defaultGuidedSeconds} s"
                            !ex.isGuidedOnly && step != null -> {
                                val effReps = ChoralMethodology.effectiveRepsForStep(step, ex, uiState.sovtDurationSec)
                                " (${uiState.routineStepRepeatCount + 1}/$effReps)"
                            }
                            else -> ""
                        }
                        Text(
                            text = "${routine.name} · ${uiState.routineStepIndex + 1}/${routine.steps.size}$routineInfoSuffix",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = ext.accentAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onNextRoutineStep,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("lectern_next_phase_button")
                        ) {
                            Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sig. fase")
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val freeRec = uiState.freeCompletionSummary
            if (uiState.activeRoutine == null && freeRec != null) {
                FreePhaseTransitionCard(
                    recommendation = freeRec,
                    isDirectorView = uiState.isDirectorView,
                    onContinueAndStart = { onContinueRecommendedExercise(true) },
                    onPrepareAndExplain = { onContinueRecommendedExercise(false) },
                    onRestartSequence = onRestartPedagogicalWarmup,
                    onDismiss = onDismissFreeCompletion
                )
            }
            if (uiState.routineWaitingForDirector && uiState.activeRoutine != null) {
                DirectorBriefingCard(
                    uiState = uiState,
                    activeShift = activeShift,
                    onContinuePhase = onContinueBriefing,
                    onPlayDemo = onPlayBriefingDemo,
                    onGiveReference = onGiveReference,
                    onStartHoldReference = onStartHoldReference,
                    onStopHoldReference = onStopHoldReference,
                    onSkipStep = onSkipBriefingStep,
                    onTogglePauseBetweenSteps = onTogglePauseBetweenSteps
                )
            } else if (ex.isGuidedOnly) {
                BreathGuidedPanel(
                    exercise = ex,
                    cueText = uiState.cueText,
                    activeSyllable = uiState.activeSyllable,
                    beatDotsActive = uiState.beatDotsActive,
                    isPlaying = uiState.isPlaying,
                    remainingSec = uiState.guidedTimerRemainingSec,
                    totalSec = uiState.guidedTimerTotalSec,
                    breathPhase = uiState.breathPhase,
                    breathPhaseBeat = uiState.breathPhaseBeat,
                    breathPhaseTotalBeats = uiState.breathPhaseTotalBeats,
                    breathPhaseProgress = uiState.breathPhaseProgress,
                    breathInhaleBeats = uiState.breathInhaleBeats,
                    breathHoldBeats = uiState.breathHoldBeats,
                    breathExhaleBeats = uiState.breathExhaleBeats,
                    breathRestBeats = uiState.breathRestBeats,
                    breathContinuousMode = uiState.breathContinuousMode,
                    compact = true,
                    breathAnimFlow = breathAnimFlow
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = NoteHelper.noteName(uiState.rootMidi + activeShift, uiState.noteNotation),
                        style = NoteHeroStyle,
                        color = heroColor
                    )

                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSounding || uiState.syllableOverride != null) ext.accentAmber.copy(alpha = 0.12f)
                                    else ext.surfaceHigh
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSounding || uiState.syllableOverride != null) ext.accentAmber else ext.lineSubtle,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .heightIn(min = 48.dp)
                                .clickable { syllableMenuOpen = true }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .testTag("lectern_syllable_override_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val lecternSylSize = when {
                                        vowelDisplay.length >= 4 -> 28.sp
                                        vowelDisplay.length == 3 -> 33.sp
                                        else -> 38.sp
                                    }
                                    Text(
                                        text = vowelDisplay,
                                        style = TextStyle(
                                            fontFamily = SerifFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = lecternSylSize,
                                            lineHeight = 42.sp
                                        ),
                                        color = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Cambiar sílaba o vocal",
                                        tint = ext.accentAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (ipaDisplay.isNotEmpty()) {
                                    Text(
                                        text = ipaDisplay,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (currentResolved?.isVowelModified == true) ext.accentAmber else ext.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        SyllableOverrideMenu(
                            expanded = syllableMenuOpen,
                            onDismissRequest = { syllableMenuOpen = false },
                            syllableOverride = uiState.syllableOverride,
                            allowVowelMod = uiState.vowelModificationEnabled,
                            onSelectSyllableOverride = onSelectSyllableOverride,
                            onToggleVowelMod = onToggleVowelMod
                        )
                    }
                }

                ExerciseSequenceStrip(
                    exercise = ex,
                    rootMidi = uiState.rootMidi,
                    shift = activeShift,
                    notation = uiState.noteNotation,
                    allowVowelMod = uiState.vowelModificationEnabled,
                    passaggioZone = lecternPassaggioZone,
                    activeRegister = uiState.activeRegister,
                    ipaPreference = uiState.vowelIpaPreference,
                    syllableOverride = uiState.syllableOverride,
                    activeIndex = if (uiState.melodyAnimActive || isSounding) currentEventIndex else -1,
                    compact = true,
                    onSyllableMenuClick = { syllableMenuOpen = true }
                )

                val nextPreview = ChoralMethodology.nextSweepRootPreview(
                    rootMidi = uiState.rootMidi,
                    currentDirection = uiState.currentDirection,
                    stepSemitones = uiState.stepSemitones,
                    sweepDirection = uiState.sweepDirection,
                    bridgeEnabled = uiState.effectiveBridgeEnabled,
                    voices = uiState.voices,
                    satbEnabled = uiState.satbEnabled,
                    isDirectorView = uiState.isDirectorView,
                    role = uiState.role,
                    guideMode = uiState.guideMode,
                    exercise = ex,
                    lockPitch = uiState.lockPitch
                )
                if (nextPreview != null) {
                    val (nextRoot, nextDir) = nextPreview
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ext.surfaceHigh,
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier.testTag("lectern_next_preview_pill")
                    ) {
                        Text(
                            text = "Sigue: ${NoteHelper.noteName(nextRoot + activeShift, uiState.noteNotation)} ${if (nextDir > 0) "↑" else "↓"}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = ext.inkSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = uiState.cueText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onBackground
                    )
                    if (uiState.beatDotsActive >= 0) {
                        val dotCount = uiState.beatDotsTotal.coerceIn(1, 4)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            repeat(dotCount) { idx ->
                                val isCurrent = idx == uiState.beatDotsActive
                                val isDone = idx <= uiState.beatDotsActive
                                val dotScale by animateFloatAsState(
                                    targetValue = if (isCurrent) 1.4f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "lecternDot$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .scale(dotScale)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isCurrent -> ext.accentAmber
                                                isDone -> ext.accentAmber.copy(alpha = 0.55f)
                                                else -> ext.lineSubtle
                                            }
                                        )
                                )
                            }
                        }
                    }
                }

                if (uiState.dirAlertText.isNotEmpty() || uiState.nextForecastText.isNotEmpty()) {
                    PredictiveAlertBanner(
                        dirAlertText = uiState.dirAlertText,
                        dirAlertLevel = uiState.dirAlertLevel,
                        nextForecastText = uiState.nextForecastText,
                        nextForecastLevel = uiState.nextForecastLevel,
                        pillTag = "lectern_alert_pill",
                        forecastTag = "lectern_predictive_forecast_pill"
                    )
                }

                if (uiState.isDirectorView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.voices.forEachIndexed { idx, v ->
                            val enabled = uiState.satbEnabled.getOrElse(idx) { false }
                            val active = enabled && fitsVoice(idx)
                            val zone = if (active) zoneOfVoice(idx) else VoiceZoneStatus.OUT
                            val pred = uiState.satbPredictiveStatuses.getOrNull(idx)
                            val badge = voiceTransitionBadge(enabled, active, zone, pred)
                            val c = v.color(ext)
                            val borderColor = when {
                                pred?.transition == ChoralMethodology.VoiceTransition.LEAVING_NEXT -> ext.outOfTune.copy(alpha = 0.75f)
                                pred?.transition == ChoralMethodology.VoiceTransition.ENTERING_NEXT -> ext.inTune.copy(alpha = 0.75f)
                                active -> c
                                else -> ext.lineSubtle
                            }
                            Surface(
                                onClick = { onToggleSatbVoice(idx) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("lectern_satb_card_$idx"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) c.copy(alpha = 0.12f) else ext.surfaceHigh,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = v.shortName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (enabled) c else ext.inkSecondary.copy(alpha = 0.5f)
                                    )
                                    Text(
                                        text = if (active) NoteHelper.noteName(satbDisplayMidi(idx), uiState.noteNotation) else "—",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        color = if (active) MaterialTheme.colorScheme.onSurface else ext.inkSecondary.copy(alpha = 0.5f)
                                    )
                                    if (badge != null) {
                                        Text(
                                            text = badge.first,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = badge.second,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("lectern_satb_badge_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.lineSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp)
                ) {
                    MelodyCanvasContent(
                        exercise = ex,
                        rootMidi = uiState.rootMidi,
                        shift = activeShift,
                        notation = uiState.noteNotation,
                        animActive = uiState.melodyAnimActive,
                        currentBeat = uiState.melodyCurrentBeat,
                        inSing = uiState.melodyInSing,
                        prepProgress = uiState.melodyPrepProgress,
                        coachSamples = uiState.coachSamples,
                        isPlaying = uiState.isPlaying,
                        soundLevel = uiState.studioSoundLevel,
                        resolvedSyllables = resolvedSyllables,
                        playbackAnimFlow = playbackAnimFlow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp)
                            .padding(16.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onStepPitch(-1) },
                    enabled = !ex.isGuidedOnly,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("lectern_grave_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    Text("Grave", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = if (uiState.routineWaitingForDirector) onContinueBriefing else onTogglePlay,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 56.dp)
                        .testTag("lectern_play_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = if (uiState.isPlaying) {
                        ButtonDefaults.buttonColors(containerColor = ext.stop, contentColor = MaterialTheme.colorScheme.onError)
                    } else {
                        ButtonDefaults.buttonColors(containerColor = ext.accentAmber, contentColor = ext.onAccentAmber)
                    }
                ) {
                    Icon(if (uiState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            uiState.isPlaying -> "Parar"
                            uiState.routineWaitingForDirector -> "Iniciar fase"
                            else -> "Empezar"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                OutlinedButton(
                    onClick = { onStepPitch(1) },
                    enabled = !ex.isGuidedOnly,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("lectern_agudo_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Agudo", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }

            if (!ex.isGuidedOnly) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val holdingRef = uiState.isHoldingReference
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (holdingRef) ext.accentAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (holdingRef) ext.accentAmber else ext.lineAccessible),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lectern_reference_button")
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
                                    val quickRelease = withTimeoutOrNull(200L) {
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
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = if (holdingRef) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (holdingRef) "Sonando" else "Nota",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (holdingRef) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onPlayOnce,
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("lectern_repeat_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Repetir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onReverseHere,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lectern_reverse_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            if (uiState.currentDirection > 0) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Invertir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onToggleLockPitch,
                        border = BorderStroke(1.dp, if (uiState.lockPitch) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 48.dp)
                            .testTag("lectern_lock_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            if (uiState.lockPitch) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            tint = if (uiState.lockPitch) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (uiState.lockPitch) "Fijo" else "Fijar",
                            color = if (uiState.lockPitch) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
