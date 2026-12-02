package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlertLevel
import com.example.model.CoachMode
import com.example.model.DirectorFocus
import com.example.model.NoteHelper
import com.example.model.TimbreType
import com.example.model.VoiceZoneStatus
import com.example.ui.CoachStatus
import com.example.ui.VocalCorUiState
import com.example.ui.components.DirectorBriefingCard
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
    onSelectDirectorSection: (Int) -> Unit = {},
    onToggleSatbVoice: (Int) -> Unit,
    onSoloSatbVoice: (Int) -> Unit,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onPlayOnce: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onReverseHere: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onGiveReference: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleLockPitch: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleCoach: () -> Unit,
    onSetCoachMode: (CoachMode) -> Unit,
    onTogglePlaySelfRecording: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenChordPad: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenControls: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenPiano: () -> Unit,
    onOpenTools: () -> Unit,
    onNextRoutineStep: () -> Unit,
    onStopRoutine: () -> Unit,
    satbDisplayMidi: (Int) -> Int = { idx -> uiState.rootMidi + uiState.voices[idx].shift },
    onContinueBriefing: () -> Unit = {},
    onPlayBriefingDemo: () -> Unit = {},
    onSkipBriefingStep: () -> Unit = {},
    onTogglePauseBetweenSteps: (Boolean) -> Unit = {},
    onSetBreathInhale: (Int) -> Unit = {},
    onSetBreathHold: (Int) -> Unit = {},
    onSetBreathExhale: (Int) -> Unit = {},
    onSetBreathRest: (Int) -> Unit = {},
    onSetBreathContinuous: (Boolean) -> Unit = {},
    onApplyBreathPreset: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var timbreMenuOpen by remember { mutableStateOf(false) }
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
                                                "${step.label} (${uiState.routineStepRepeatCount + 1}/${step.steps})"
                                            },
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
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
                                        ((uiState.routineStepIndex + (uiState.routineStepRepeatCount / step.steps.coerceAtLeast(1).toFloat())) / r.steps.size.toFloat())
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenExercisePicker,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("exercise_selector_button"),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.lineSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Fase ${ex.phase.order} de 9 · ${ex.name}",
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
                                tint = ext.accentAmber
                            )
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
                                imageVector = Icons.Filled.MenuBook,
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
                AnimatedVisibility(visible = uiState.pedagogyOpen) {
                    val dirMode = uiState.isDirectorView
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.surfaceHigh.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pedagogy_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            PedagogyLine(if (dirMode) "Gesto" else "Cuida", if (dirMode) ex.dirAvoid else ex.avoid, ext.inkSecondary)
                            HorizontalDivider(color = ext.lineSubtle)
                            Text(
                                text = ex.safetyNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.inkSecondary
                            )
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
                        onSkipStep = onSkipBriefingStep,
                        onTogglePauseBetweenSteps = onTogglePauseBetweenSteps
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
                    bridgeEnabled = uiState.bridgeEnabled,
                    onToggleBridge = onToggleBridge,
                    ipaPreference = uiState.vowelIpaPreference,
                    allowVowelMod = uiState.vowelModificationEnabled && uiState.isDirectorView,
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
                    onSetInhaleBeats = onSetBreathInhale,
                    onSetHoldBeats = onSetBreathHold,
                    onSetExhaleBeats = onSetBreathExhale,
                    onSetRestBeats = onSetBreathRest,
                    onSetContinuousMode = onSetBreathContinuous,
                    onApplyBreathPreset = onApplyBreathPreset,
                    topRightContent = {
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
                )

                // Aviso de pasaje / dirección (solo cuando hay texto relevante)
                AnimatedVisibility(
                    visible = uiState.dirAlertText.isNotEmpty() && !ex.isGuidedOnly,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val alertColor by animateColorAsState(
                        targetValue = when (uiState.dirAlertLevel) {
                            AlertLevel.WARN -> ext.accentAmber
                            AlertLevel.STOP -> ext.outOfTune
                            AlertLevel.ENTER -> MaterialTheme.colorScheme.onSurface
                            AlertLevel.INFO -> ext.inkSecondary
                        },
                        animationSpec = tween(220),
                        label = "alertBannerColor"
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.surfaceHigh,
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("director_alert_pill")
                    ) {
                        Text(
                            text = uiState.dirAlertText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = alertColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Tira SATB y referencia de octava para Director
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
                                Row(modifier = Modifier.fillMaxWidth()) {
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
                                                .heightIn(min = 56.dp)
                                                .pressScale(voiceInteraction, 0.94f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isSolo) vColor.copy(alpha = 0.14f) else Color.Transparent)
                                                .combinedClickable(
                                                    interactionSource = voiceInteraction,
                                                    indication = null,
                                                    onClick = { onSelectDirectorSection(idx) },
                                                    onLongClick = { onToggleSatbVoice(idx) }
                                                )
                                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                                .testTag("satb_voice_card_$idx"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                                fontWeight = if (isSolo) FontWeight.Bold else FontWeight.Medium,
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
                                }
                                HorizontalDivider(color = ext.lineSubtle.copy(alpha = 0.6f))
                                Text(
                                    text = "Toca una cuerda para oír su octava sola · Mantén para combinar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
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

                Spacer(Modifier.height(4.dp))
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

                    val playScale by animateFloatAsState(
                        targetValue = if (uiState.isPlaying) 1f + uiState.studioSoundLevel * 0.028f else 1f,
                        animationSpec = tween(110),
                        label = "playButtonPulse"
                    )
                    Button(
                        onClick = if (uiState.routineWaitingForDirector) onContinueBriefing else onTogglePlay,
                        interactionSource = playInteraction,
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 56.dp)
                            .scale(playScale)
                            .pressScale(playInteraction, 0.95f)
                            .testTag("transport_play_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = if (uiState.isPlaying) {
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
                            imageVector = if (uiState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (uiState.isPlaying) "Parar" else if (uiState.routineWaitingForDirector) "Iniciar fase" else "Empezar",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                    }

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
}

private fun shortTimbreLabel(timbre: TimbreType): String = when (timbre) {
    TimbreType.PIANO -> "Piano"
    TimbreType.CHOIR_VOICE -> "Coro"
    TimbreType.PIANO_AND_CHOIR -> "Piano+Coro"
    TimbreType.RHODES -> "Rhodes"
    TimbreType.ORGAN -> "Órgano"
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
