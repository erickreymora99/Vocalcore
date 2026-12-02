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

@Composable
fun DirectorBriefingCard(
    uiState: VocalCorUiState,
    activeShift: Int,
    onContinuePhase: () -> Unit,
    onPlayDemo: () -> Unit,
    onGiveReference: () -> Unit,
    onSkipStep: () -> Unit,
    onTogglePauseBetweenSteps: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val routine = uiState.activeRoutine ?: return
    val step = routine.steps.getOrNull(uiState.routineStepIndex) ?: return
    val ex = uiState.currentExercise
    val toneLabel = if (ex.isGuidedOnly) {
        "Sin tono · ${step.durationSecOverride ?: ex.defaultGuidedSeconds} s"
    } else {
        "Inicio en ${NoteHelper.noteName(uiState.rootMidi + activeShift, uiState.noteNotation)} · ${step.steps} tonos"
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
                            text = "Explica esta fase al coro",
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
                            ChoralMethodology.fitsVoicePart(voice, uiState.rootMidi + activeShift, ex, uiState.bridgeEnabled)
                        val vColor = voice.color(ext)
                        val noteText = if (enabled) {
                            NoteHelper.noteName(uiState.rootMidi + activeShift + voice.shift + firstOffset, uiState.noteNotation)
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
                }
            }

            HorizontalDivider(color = ext.lineSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!ex.isGuidedOnly) {
                    OutlinedButton(
                        onClick = onGiveReference,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("briefing_reference_button")
                    ) {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nota ref.", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
