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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChordQuality
import com.example.model.NoteHelper
import com.example.model.TuningSystem
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.DisposableEffect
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

private val CHORD_ROOT_MIDIS = (48..59).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordPadSheet(
    uiState: VocalCorUiState,
    chordNotes: List<Int>,
    onSelectRootMidi: (Int) -> Unit,
    onSelectQuality: (ChordQuality) -> Unit,
    onPlayFullChord: () -> Unit,
    onPlayArpeggiatedChord: () -> Unit = {},
    onStartHoldChord: () -> Unit = {},
    onStopHoldChord: () -> Unit = {},
    onPlayVoice: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rootLabel = NoteHelper.noteName(uiState.chordPadRootMidi, uiState.noteNotation)
    var isHoldingChord by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isHoldingChord) {
                onStopHoldChord()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("chord_pad_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Mesa de acordes SATB",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$rootLabel ${uiState.chordPadQuality.label} · " +
                            if (uiState.tuningSystem == TuningSystem.JUST) "Entonación justa" else "Temperamento igual",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = uiState.timbre.label,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // 12 Semitone Root Selector (starting around C3 = 48)
            Text(
                text = "TONALIDAD",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(CHORD_ROOT_MIDIS, key = { it }) { midi ->
                    val selected = (uiState.chordPadRootMidi % 12) == (midi % 12)
                    Surface(
                        onClick = { onSelectRootMidi(midi) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else ext.outlineSubtle
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chord_root_${midi % 12}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = NoteHelper.pitchClassName(midi, uiState.noteNotation),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Chord Quality Selector
            Text(
                text = "CALIDAD ARMÓNICA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(ChordQuality.entries, key = { it.name }) { quality ->
                    val selected = uiState.chordPadQuality == quality
                    Surface(
                        onClick = { onSelectQuality(quality) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.secondary else ext.outlineSubtle
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chord_quality_${quality.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quality.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // 4 Individual Voice Pads (Tap any section to isolate its harmonic pitch!)
            Text(
                text = "VOCES INDIVIDUALES (TOCA UNA CUERDA PARA OÍRLA SOLA)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.voices.forEachIndexed { idx, voice ->
                    val c = voice.color(ext)
                    val noteMidi = chordNotes.getOrElse(idx) { uiState.chordPadRootMidi }
                    val noteLabel = NoteHelper.noteName(noteMidi, uiState.noteNotation)
                    Surface(
                        onClick = { onPlayVoice(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = c.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, c.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .testTag("chord_voice_pad_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = voice.shortName,
                                style = MaterialTheme.typography.labelSmall,
                                color = c,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = noteLabel,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Oír voz ${voice.fullName}",
                                tint = c,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onPlayArpeggiatedChord,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("chord_play_arpeggio_button")
            ) {
                Icon(Icons.Filled.Stairs, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Entrada arpegiada (B → T → M → S)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlayFullChord,
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 54.dp)
                        .testTag("chord_play_full_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Tocar acorde",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isHoldingChord) ext.accentAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (isHoldingChord) ext.accentAmber else ext.outlineSubtle),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 54.dp)
                        .testTag("chord_hold_full_button")
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            contentDescription = "Mantener acorde SATB mientras pulsas"
                            onClick {
                                onPlayFullChord()
                                true
                            }
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isHoldingChord = true
                                onStartHoldChord()
                                waitForUpOrCancellation()
                                isHoldingChord = false
                                onStopHoldChord()
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.TouchApp,
                            contentDescription = null,
                            tint = if (isHoldingChord) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isHoldingChord) "Sonando…" else "Mantener",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isHoldingChord) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
