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
import com.example.model.NoteHelper
import com.example.model.VocalRegister
import com.example.ui.CuePhase
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.NoteHeroStyle
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.paperGrainBackground
import com.example.ui.theme.tabular

@Composable
fun LecternModeView(
    uiState: VocalCorUiState,
    activeShift: Int,
    fitsVoice: (Int) -> Boolean,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayOnce: () -> Unit,
    onGiveReference: () -> Unit = {},
    onExit: () -> Unit,
    satbDisplayMidi: (Int) -> Int = { idx -> uiState.rootMidi + uiState.voices[idx].shift },
    onContinueBriefing: () -> Unit = {},
    onPlayBriefingDemo: () -> Unit = {},
    onSkipBriefingStep: () -> Unit = {},
    onTogglePauseBetweenSteps: (Boolean) -> Unit = {},
    onNextRoutineStep: () -> Unit = {},
    onReverseHere: () -> Unit = {},
    onToggleLockPitch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val ext = LocalVocalCorColors.current
    val ex = uiState.currentExercise
    val isSounding = uiState.isPlaying || uiState.cuePhase == CuePhase.SING || uiState.cuePhase == CuePhase.LISTEN
    val heroColor = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onBackground
    val currentEv = ex.events.firstOrNull { it.syllable == uiState.activeSyllable } ?: ex.events.firstOrNull()
    val abovePassaggio = uiState.activeRegister == VocalRegister.PASSAGGIO || uiState.activeRegister == VocalRegister.HEAD
    val vowelDisplay = currentEv?.displayVowel(uiState.vowelModificationEnabled && uiState.isDirectorView, abovePassaggio) ?: uiState.activeSyllable
    val ipaDisplay = currentEv?.displayIpa(uiState.vowelIpaPreference).orEmpty()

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
                            !ex.isGuidedOnly && step != null -> " (${uiState.routineStepRepeatCount + 1}/${step.steps})"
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
            if (uiState.routineWaitingForDirector && uiState.activeRoutine != null) {
                DirectorBriefingCard(
                    uiState = uiState,
                    activeShift = activeShift,
                    onContinuePhase = onContinueBriefing,
                    onPlayDemo = onPlayBriefingDemo,
                    onGiveReference = onGiveReference,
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
                    compact = true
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

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSounding) ext.accentAmber.copy(alpha = 0.12f) else ext.surfaceHigh)
                            .border(1.dp, if (isSounding) ext.accentAmber else ext.lineSubtle, RoundedCornerShape(16.dp))
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = vowelDisplay,
                                style = TextStyle(
                                    fontFamily = SerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 38.sp,
                                    lineHeight = 42.sp
                                ),
                                color = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                            )
                            if (ipaDisplay.isNotEmpty()) {
                                Text(
                                    text = ipaDisplay,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.inkSecondary
                                )
                            }
                        }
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

                if (uiState.isDirectorView) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.voices.forEachIndexed { idx, v ->
                            val active = uiState.satbEnabled[idx] && fitsVoice(idx)
                            val c = v.color(ext)
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) c.copy(alpha = 0.12f) else ext.surfaceHigh,
                                border = BorderStroke(1.dp, if (active) c else ext.lineSubtle)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(v.shortName, style = MaterialTheme.typography.labelMedium, color = c)
                                    Text(
                                        text = if (active) NoteHelper.noteName(satbDisplayMidi(idx), uiState.noteNotation) else "—",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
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
                    OutlinedButton(
                        onClick = onGiveReference,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lectern_reference_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nota", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
