package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteHelper
import com.example.ui.CuePhase
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.OutfitFontFamily

@Composable
fun LecternModeView(
    uiState: VocalCorUiState,
    activeShift: Int,
    fitsVoice: (Int) -> Boolean,
    onStepPitch: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPlayOnce: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val ext = LocalVocalCorColors.current
    val phaseColor by animateColorAsState(
        targetValue = when (uiState.cuePhase) {
            CuePhase.BREATH -> ext.warn
            CuePhase.SING -> MaterialTheme.colorScheme.primary
            CuePhase.LISTEN -> ext.ok
            CuePhase.IDLE -> MaterialTheme.colorScheme.secondary
        },
        label = "lecternPhase"
    )

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            phaseColor.copy(alpha = 0.12f),
            MaterialTheme.colorScheme.background
        )
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .background(bgBrush)
            .systemBarsPadding()
            .padding(20.dp)
            .testTag("lectern_mode_view"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.currentExercise.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${uiState.bpm} BPM · ${if (uiState.currentDirection > 0) "Subiendo ↑" else "Bajando ↓"}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = NoteHelper.noteName(uiState.rootMidi + activeShift, uiState.noteNotation),
                fontSize = 62.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(phaseColor.copy(alpha = 0.16f))
                    .border(2.dp, phaseColor, CircleShape)
                    .padding(horizontal = 34.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = uiState.activeSyllable,
                    fontSize = 36.sp,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = phaseColor
                )
            }

            Text(
                text = uiState.cueText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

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
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) c.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, if (active) c else ext.outlineSubtle)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(v.shortName, style = MaterialTheme.typography.labelMedium, color = c)
                                Text(
                                    text = if (active) NoteHelper.noteName(uiState.rootMidi + v.shift, uiState.noteNotation) else "—",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            MelodyCanvasContent(
                exercise = uiState.currentExercise,
                rootMidi = uiState.rootMidi,
                shift = activeShift,
                notation = uiState.noteNotation,
                animActive = uiState.melodyAnimActive,
                currentBeat = uiState.melodyCurrentBeat,
                inSing = uiState.melodyInSing,
                prepProgress = uiState.melodyPrepProgress,
                coachSamples = uiState.coachSamples,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onStepPitch(-1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .testTag("lectern_grave_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                    Text("Grave", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 60.dp)
                        .testTag("lectern_play_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = if (uiState.isPlaying) ButtonDefaults.buttonColors(containerColor = ext.stop) else ButtonDefaults.buttonColors()
                ) {
                    Icon(if (uiState.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.isPlaying) "Parar" else "Empezar", style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                    onClick = { onStepPitch(1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .testTag("lectern_agudo_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Agudo", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }

            OutlinedButton(
                onClick = onPlayOnce,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("lectern_repeat_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Repetir frase actual")
            }
        }
    }
}
