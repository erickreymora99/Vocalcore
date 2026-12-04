package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChoralMethodology
import com.example.model.NoteHelper
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.SerifFontFamily

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.example.model.DirectorFocus

@Composable
fun DirectorBriefingCard(
    uiState: VocalCorUiState,
    activeShift: Int,
    onContinuePhase: () -> Unit,
    onPlayDemo: () -> Unit,
    onGiveReference: () -> Unit,
    onStartHoldReference: () -> Unit = {},
    onStopHoldReference: () -> Unit = {},
    onSkipStep: () -> Unit,
    onTogglePauseBetweenSteps: (Boolean) -> Unit,
    onSelectSyllableOverride: ((String?) -> Unit)? = null,
    onToggleVowelMod: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val routine = uiState.activeRoutine ?: return
    val step = routine.steps.getOrNull(uiState.routineStepIndex) ?: return
    val ex = uiState.currentExercise
    var syllableMenuOpen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (uiState.isHoldingReference) onStopHoldReference()
        }
    }

    val effectiveReps = ChoralMethodology.effectiveRepsForStep(step, ex, uiState.sovtDurationSec)
    val toneLabel = if (ex.isGuidedOnly) {
        val sec = step.durationSecOverride ?: if (ex.usesSovtTimer) uiState.sovtDurationSec else ex.defaultGuidedSeconds
        "Sin tono · $sec s"
    } else {
        "Inicio en ${NoteHelper.noteName(uiState.rootMidi + activeShift, uiState.noteNotation)} · $effectiveReps tonos"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("director_briefing_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, ext.accentAmber)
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = ext.accentAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (uiState.isDirectorView) "Explica esta fase al coro" else "Prepárate para esta fase",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.accentAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Fase ${uiState.routineStepIndex + 1} de ${routine.steps.size} · $toneLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.inkSecondary
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Pausa",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.inkSecondary
                    )
                    Switch(
                        checked = uiState.directorStepPauseEnabled,
                        onCheckedChange = onTogglePauseBetweenSteps,
                        modifier = Modifier.testTag("briefing_pause_switch")
                    )
                }
            }

            Text(
                text = ex.name,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = SerifFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            if (uiState.isDirectorView && !ex.isGuidedOnly) {
                val firstOffset = ex.events.firstOrNull()?.notes?.firstOrNull() ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.voices.forEachIndexed { idx, voice ->
                        val enabled = uiState.satbEnabled.getOrElse(idx) { false } &&
                            ChoralMethodology.fitsVoicePart(voice, uiState.rootMidi, ex, uiState.effectiveBridgeEnabled)
                        val vColor = voice.color(ext)
                        val noteText = if (enabled) {
                            NoteHelper.noteName(uiState.rootMidi + voice.shift + firstOffset, uiState.noteNotation)
                        } else {
                            "—"
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = if (enabled) vColor.copy(alpha = 0.12f) else ext.surfaceHigh,
                            border = BorderStroke(1.dp, if (enabled) vColor.copy(alpha = 0.65f) else ext.lineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = voice.shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enabled) vColor else ext.inkSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = noteText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (enabled) MaterialTheme.colorScheme.onSurface else ext.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!ex.isGuidedOnly) {
                val briefingVoiceIdx = uiState.soloVoiceIndex
                    ?: uiState.role.voiceIndex
                    ?: when {
                        uiState.isDirectorView && uiState.directorFocus == DirectorFocus.WOMEN_ONLY -> 3
                        uiState.isDirectorView && uiState.directorFocus == DirectorFocus.MEN_ONLY -> 1
                        else -> null
                    }
                val briefingPassaggioZone = briefingVoiceIdx?.let { uiState.passaggioZones.getOrNull(it) }
                Box {
                    ExerciseSequenceStrip(
                        exercise = ex,
                        rootMidi = uiState.rootMidi,
                        shift = activeShift,
                        notation = uiState.noteNotation,
                        allowVowelMod = uiState.vowelModificationEnabled,
                        passaggioZone = briefingPassaggioZone,
                        activeRegister = uiState.activeRegister,
                        ipaPreference = uiState.vowelIpaPreference,
                        syllableOverride = uiState.syllableOverride,
                        compact = true,
                        onSyllableMenuClick = if (onSelectSyllableOverride != null) {
                            { syllableMenuOpen = true }
                        } else null
                    )
                    if (onSelectSyllableOverride != null) {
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
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.surfaceHigh.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ext.lineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BriefingLine(
                        label = "Qué hacer",
                        body = if (uiState.isDirectorView) ex.dirHow else ex.how
                    )
                    BriefingLine(
                        label = "Objetivo",
                        body = if (uiState.isDirectorView) ex.dirGoal else ex.goal
                    )
                    BriefingLine(
                        label = if (uiState.isDirectorView) "Gesto de dirección" else "Cuida",
                        body = if (uiState.isDirectorView) ex.dirAvoid else ex.avoid
                    )
                    if (uiState.isDirectorView && ex.dirWatchOut.isNotBlank()) {
                        BriefingLine(
                            label = "Qué vigilar",
                            body = ex.effectiveDirWatchOut
                        )
                    }
                }
            }

            HorizontalDivider(color = ext.lineSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!ex.isGuidedOnly) {
                    val holding = uiState.isHoldingReference
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (holding) ext.accentAmber.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (holding) ext.accentAmber else ext.lineAccessible),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("briefing_reference_button")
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = if (holding) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (holding) "Sonando…" else "Nota ref.",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (holding) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onPlayDemo,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("briefing_demo_button")
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Muestra (1 vez)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSkipStep,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .heightIn(min = 48.dp)
                        .testTag("briefing_skip_button")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Saltar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Button(
                onClick = onContinuePhase,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ext.accentAmber,
                    contentColor = ext.onAccentAmber
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("briefing_start_phase_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Iniciar fase ${uiState.routineStepIndex + 1} (${uiState.bpm} ppm)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BriefingLine(label: String, body: String) {
    val ext = LocalVocalCorColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ext.accentAmber,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
