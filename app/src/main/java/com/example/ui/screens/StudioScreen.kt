package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlertLevel
import com.example.model.CoachMode
import com.example.model.NoteHelper
import com.example.model.TimbreType
import com.example.model.VoiceZoneStatus
import com.example.ui.CoachStatus
import com.example.ui.VocalCorUiState
import com.example.ui.components.VocalStageCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors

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
    onToggleSatbVoice: (Int) -> Unit,
    onSoloSatbVoice: (Int) -> Unit,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayOnce: () -> Unit,
    onReverseHere: () -> Unit,
    onGiveReference: () -> Unit,
    onToggleLockPitch: () -> Unit,
    onToggleCoach: () -> Unit,
    onSetCoachMode: (CoachMode) -> Unit,
    onTogglePlaySelfRecording: () -> Unit,
    onOpenChordPad: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenPiano: () -> Unit,
    onOpenTools: () -> Unit,
    onNextRoutineStep: () -> Unit,
    onStopRoutine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var timbreMenuOpen by remember { mutableStateOf(false) }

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
            // 1. Anchored Top Context Bar (Wide un-truncated Exercise Selector + Pedagogy + Lectern)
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
                            shape = RoundedCornerShape(14.dp),
                            color = r.accentColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, r.accentColor.copy(alpha = 0.30f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("active_routine_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${r.name} · ${uiState.routineStepIndex + 1}/${r.steps.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = r.accentColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${step.label} (${uiState.routineStepRepeatCount + 1}/${step.steps})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(
                                            onClick = onNextRoutineStep,
                                            modifier = Modifier.testTag("routine_next_step_button")
                                        ) {
                                            Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text("Sig.")
                                        }
                                        IconButton(
                                            onClick = onStopRoutine,
                                            modifier = Modifier.testTag("routine_stop_button")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Salir de la rutina")
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        ((uiState.routineStepIndex + (uiState.routineStepRepeatCount / step.steps.toFloat())) / r.steps.size.toFloat())
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = r.accentColor,
                                    trackColor = r.accentColor.copy(alpha = 0.2f)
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
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.outlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.currentExercise.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.ExpandMore,
                                contentDescription = "Cambiar ejercicio",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Surface(
                        onClick = onTogglePedagogy,
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiState.pedagogyOpen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pedagogy_toggle_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = "Guía técnica",
                                tint = if (uiState.pedagogyOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenLectern,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_lectern_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Abrir modo atril",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Central Open Stage Area (flexible weight keeps Transport pinned at bottom!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(visible = uiState.pedagogyOpen) {
                    val ex = uiState.currentExercise
                    val dirMode = uiState.isDirectorView
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pedagogy_panel")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PedagogyLine("OBJETIVO", if (dirMode) ex.dirGoal else ex.goal, MaterialTheme.colorScheme.primary)
                            PedagogyLine("TÉCNICA", if (dirMode) ex.dirHow else ex.how, ext.ok)
                            PedagogyLine(if (dirMode) "GESTO" else "EVITA", if (dirMode) ex.dirAvoid else ex.avoid, ext.warn)
                        }
                    }
                }

                // Hero Acoustic Stage Card with Aurora, Equalizer Halo, Register Pill & Comet Stave
                VocalStageCard(
                    exercise = uiState.currentExercise,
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
                    topRightContent = {
                        Box {
                            Surface(
                                onClick = { timbreMenuOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                color = ext.concertMonitorElevated,
                                border = BorderStroke(1.dp, ext.concertMonitorOutline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("studio_timbre_dropdown")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = shortTimbreLabel(uiState.timbre),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.concertMonitorInk
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.ExpandMore,
                                        contentDescription = "Cambiar instrumento",
                                        modifier = Modifier.size(16.dp),
                                        tint = ext.concertMonitorGold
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

                // Director Alert Strip (Single clean card with generous legibility)
                AnimatedVisibility(
                    visible = uiState.dirAlertText.isNotEmpty(),
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val alertColor by animateColorAsState(
                        targetValue = when (uiState.dirAlertLevel) {
                            AlertLevel.WARN -> ext.warn
                            AlertLevel.STOP -> ext.stop
                            AlertLevel.ENTER -> MaterialTheme.colorScheme.primary
                            AlertLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(220),
                        label = "alertBannerColor"
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = alertColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, alertColor.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("director_alert_pill")
                    ) {
                        Text(
                            text = uiState.dirAlertText,
                            style = MaterialTheme.typography.bodySmall,
                            color = alertColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // Unified Single-Strip SATB Mixer (only in Director / SATB view)
                AnimatedVisibility(
                    visible = uiState.isDirectorView,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("satb_unified_strip")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            uiState.voices.forEachIndexed { idx, v ->
                                val enabled = uiState.satbEnabled[idx]
                                val fit = enabled && fitsVoice(idx)
                                val zone = if (fit) zoneOfVoice(idx) else VoiceZoneStatus.OUT
                                val vColor = v.color(ext)
                                val noteLabel = if (fit) NoteHelper.noteName(uiState.rootMidi + v.shift, uiState.noteNotation) else "—"
                                val isBridge = zone == VoiceZoneStatus.LOW_BRIDGE || zone == VoiceZoneStatus.HIGH_BRIDGE

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .combinedClickable(
                                            onClick = { onToggleSatbVoice(idx) },
                                            onLongClick = { onSoloSatbVoice(idx) }
                                        )
                                        .padding(vertical = 10.dp, horizontal = 4.dp)
                                        .testTag("satb_voice_card_$idx"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(24.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (fit) vColor else ext.outlineStrong.copy(alpha = 0.35f))
                                    )
                                    Text(
                                        text = v.shortName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (enabled) vColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                    Text(
                                        text = noteLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (fit) {
                                            if (isBridge) ext.warn else MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Coach Strip (visible only when vocal coach evaluation is active)
                AnimatedVisibility(
                    visible = uiState.coachEnabled,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(150)) + shrinkVertically()
                ) {
                    val coachColor = when (uiState.coachStatus) {
                        CoachStatus.OK -> ext.ok
                        CoachStatus.UP, CoachStatus.DOWN -> MaterialTheme.colorScheme.primary
                        CoachStatus.OCT -> ext.stop
                        CoachStatus.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = coachColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, coachColor.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_coach_strip")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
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
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (uiState.hasSelfRecording) {
                                    TextButton(
                                        onClick = onTogglePlaySelfRecording,
                                        modifier = Modifier.testTag("studio_self_listen_button")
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

            // 3. Clean Unified Studio Console (Tactile Spring Controls + Borderless Quick Actions + Luminous Transport)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = ext.outlineSubtle)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Row 1: 4 Sleek Tonal Module Tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioDockTile(
                                icon = Icons.Filled.GraphicEq,
                                label = "Acordes",
                                active = uiState.showChordPadSheet,
                                tag = "studio_chord_pad_button",
                                onClick = onOpenChordPad,
                                modifier = Modifier.weight(1f)
                            )
                            StudioDockTile(
                                icon = Icons.Filled.Piano,
                                label = "Piano",
                                active = uiState.showPianoSheet,
                                tag = "studio_piano_button",
                                onClick = onOpenPiano,
                                modifier = Modifier.weight(1f)
                            )
                            StudioDockTile(
                                icon = Icons.Filled.Mic,
                                label = "Voz",
                                active = uiState.coachEnabled,
                                tag = "studio_coach_button",
                                onClick = onToggleCoach,
                                modifier = Modifier.weight(1f)
                            )
                            StudioDockTile(
                                icon = Icons.Filled.Tune,
                                label = "${uiState.bpm} BPM",
                                active = uiState.showControlsSheet,
                                tag = "studio_controls_button",
                                onClick = onOpenControls,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Row 2: Unified Borderless Quick Action Strip
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StudioQuickChip(
                                    icon = Icons.Filled.MusicNote,
                                    label = "Nota",
                                    active = false,
                                    tag = "transport_reference_button",
                                    onClick = onGiveReference,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioQuickChip(
                                    icon = Icons.Filled.Replay,
                                    label = "Repetir",
                                    active = false,
                                    tag = "transport_repeat_button",
                                    onClick = onPlayOnce,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioQuickChip(
                                    icon = if (uiState.lockPitch) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    label = if (uiState.lockPitch) "Fijo" else "Fijar",
                                    active = uiState.lockPitch,
                                    tag = "transport_lock_button",
                                    onClick = onToggleLockPitch,
                                    modifier = Modifier.weight(1f)
                                )
                                val goingUp = uiState.currentDirection > 0
                                StudioQuickChip(
                                    icon = if (goingUp) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                    label = if (goingUp) "Bajar" else "Subir",
                                    active = uiState.isPlaying && uiState.currentDirection < 0,
                                    tag = "transport_reverse_button",
                                    onClick = onReverseHere,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioQuickChip(
                                    icon = Icons.Filled.MoreHoriz,
                                    label = "Más",
                                    active = uiState.showToolsSheet,
                                    tag = "studio_tools_button",
                                    onClick = onOpenTools,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Primary Transport Deck: Grave | Luminous Gradient Empezar/Parar | Agudo
                        val playInteraction = remember { MutableInteractionSource() }
                        val playPressed by playInteraction.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playPressed) 0.96f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "playPressScale"
                        )
                        val playBrush = if (uiState.isPlaying) {
                            Brush.horizontalGradient(
                                colors = listOf(ext.stop, ext.stop.copy(alpha = 0.85f))
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    ext.concertMonitorPrimary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { onStepPitch(-1) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("transport_grave_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Grave",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = onTogglePlay,
                                interactionSource = playInteraction,
                                modifier = Modifier
                                    .weight(1.45f)
                                    .heightIn(min = 52.dp)
                                    .scale(playScale)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(playBrush)
                                    .testTag("transport_play_button"),
                                shape = RoundedCornerShape(16.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = if (uiState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.isPlaying) "Parar" else "Empezar",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Surface(
                                onClick = { onStepPitch(1) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("transport_agudo_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Agudo",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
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

private fun shortTimbreLabel(timbre: TimbreType): String = when (timbre) {
    TimbreType.PIANO -> "Piano"
    TimbreType.CHOIR_VOICE -> "Coro"
    TimbreType.PIANO_AND_CHOIR -> "Piano+Coro"
    TimbreType.RHODES -> "Rhodes"
    TimbreType.ORGAN -> "Órgano"
}

@Composable
private fun StudioDockTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "dockPress"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
        animationSpec = tween(200),
        label = "dockBg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .scale(pressScale)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioQuickChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "chipBg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PedagogyLine(label: String, body: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}
