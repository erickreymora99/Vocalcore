package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteHelper
import com.example.ui.EarInterval
import com.example.ui.VerdictState
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TunerScreen(
    uiState: VocalCorUiState,
    onStepTarget: (Int) -> Unit,
    onToggleMic: () -> Unit,
    onHearTarget: () -> Unit,
    onSetListenBeforeMeasure: (Boolean) -> Unit,
    onToggleDemo: () -> Unit,
    onTogglePlaySelfRecording: () -> Unit,
    onStartRangeTest: () -> Unit,
    onCaptureRangeStep: () -> Unit,
    onCancelRangeTest: () -> Unit,
    onPlayEarInterval: () -> Unit,
    onSubmitEarAnswer: (EarInterval) -> Unit,
    onNextEarQuestion: () -> Unit,
    onSetEarHarmonic: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Afinador, 1 = Tesitura, 2 = Oído

    LaunchedEffect(uiState.rangeTestActive) {
        if (uiState.rangeTestActive) subTab = 1
    }

    if (uiState.rangeTestActive) {
        BackHandler(onBack = onCancelRangeTest)
    }

    val targetNote = NoteHelper.noteName(uiState.tunerTargetMidi, uiState.noteNotation)
    val targetHz = NoteHelper.frequencyHz(uiState.tunerTargetMidi, uiState.a4Hz)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Top mode selector
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tuner_mode_segmented")
                ) {
                    SegmentedButton(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        modifier = Modifier.testTag("tuner_subtab_tuner")
                    ) { Text("Afinador", maxLines = 1) }
                    SegmentedButton(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        modifier = Modifier.testTag("tuner_subtab_range")
                    ) { Text("Tesitura", maxLines = 1) }
                    SegmentedButton(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        modifier = Modifier.testTag("tuner_subtab_ear")
                    ) { Text("Oído", maxLines = 1) }
                }
            }

            if (subTab == 0) {
                // Instrument-first Afinador: flexible center meter + bottom-anchored primary transport
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .testTag("tuner_scroll_list"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ext.concertMonitorBg,
                        border = BorderStroke(1.dp, ext.concertMonitorOutline),
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Target Note Stepper + Reactive Mic Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ext.concertMonitorElevated)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    IconButton(
                                        onClick = { onStepTarget(-1) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("tuner_target_down")
                                    ) {
                                        Icon(
                                            Icons.Filled.ArrowDropDown,
                                            contentDescription = "Bajar objetivo",
                                            tint = ext.concertMonitorInk,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = targetNote,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = ext.concertMonitorPrimary
                                        )
                                        Text(
                                            text = "$targetHz Hz",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = ext.concertMonitorMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onStepTarget(1) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("tuner_target_up")
                                    ) {
                                        Icon(
                                            Icons.Filled.ArrowDropUp,
                                            contentDescription = "Subir objetivo",
                                            tint = ext.concertMonitorInk,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                val active = uiState.tunerMicActive || uiState.tunerDemoActive
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) ext.concertMonitorOk.copy(alpha = 0.16f) else ext.concertMonitorElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) ext.concertMonitorOk.copy(alpha = 0.45f) else ext.concertMonitorOutline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size((8f + uiState.tunerVuLevel * 8f).dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) ext.concertMonitorOk
                                                    else ext.concertMonitorMuted.copy(alpha = 0.45f)
                                                )
                                        )
                                        Text(
                                            text = uiState.tunerMicStateLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) ext.concertMonitorOk else ext.concertMonitorMuted
                                        )
                                    }
                                }
                            }

                            // Progressive Cents Gauge with VU Glow
                            TunerGaugeCanvas(
                                cents = uiState.tunerCents,
                                detectedNote = uiState.tunerDetectedNote,
                                vuLevel = uiState.tunerVuLevel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(184.dp)
                            )

                            // Compact Pitch History Trail
                            PitchHistoryCanvas(
                                history = uiState.tunerHistory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp)
                            )

                            // Vibrato & Attack Scoop Metrics
                            if (uiState.tunerVibratoLabel != null || uiState.tunerScoopWarning != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    uiState.tunerVibratoLabel?.let { vib ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ext.concertMonitorPrimary.copy(alpha = 0.18f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = vib,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.concertMonitorPrimary
                                            )
                                        }
                                    }
                                    uiState.tunerScoopWarning?.let { scoop ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ext.concertMonitorGold.copy(alpha = 0.18f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = scoop,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.concertMonitorGold
                                            )
                                        }
                                    }
                                }
                            }

                            // Verdict Banner on Dark Monitor
                            val vColor = when (uiState.tunerVerdictState) {
                                VerdictState.OK -> ext.concertMonitorOk
                                VerdictState.BAD -> ext.stop
                                VerdictState.NEUTRAL -> ext.concertMonitorPrimary
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = vColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, vColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tuner_verdict_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = uiState.tunerVerdictTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.concertMonitorInk
                                    )
                                    Text(
                                        text = uiState.tunerVerdictSubtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.concertMonitorMuted
                                    )
                                }
                            }
                        }
                    }

                    // Secondary Options Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Oír nota antes de medir",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Switch(
                                    checked = uiState.tunerListenBeforeMeasure,
                                    onCheckedChange = onSetListenBeforeMeasure,
                                    modifier = Modifier.testTag("tuner_listen_before_switch")
                                )
                            }
                            HorizontalDivider(color = ext.outlineSubtle)
                            OutlinedButton(
                                onClick = onToggleDemo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("tuner_demo_button"),
                                shape = RoundedCornerShape(13.dp)
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (uiState.tunerDemoActive) "Detener demo visual" else "Probar demo visual")
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }

                // Bottom-anchored Primary Tuner Controls
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = ext.outlineSubtle)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.hasSelfRecording && !uiState.tunerMicActive) {
                                OutlinedButton(
                                    onClick = onTogglePlaySelfRecording,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("tuner_self_listen_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPlayingSelfRecording) Icons.Filled.Close else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (uiState.isPlayingSelfRecording) "Detener reproducción"
                                        else "Escúchate (toma en RAM)"
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onToggleMic,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .heightIn(min = 52.dp)
                                        .testTag("tuner_mic_button"),
                                    shape = RoundedCornerShape(15.dp),
                                    colors = if (uiState.tunerMicActive) {
                                        ButtonDefaults.buttonColors(containerColor = ext.stop)
                                    } else {
                                        ButtonDefaults.buttonColors()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (uiState.tunerMicActive) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (uiState.tunerMicActive) "Detener" else "Micrófono")
                                }

                                OutlinedButton(
                                    onClick = onHearTarget,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("tuner_hear_button"),
                                    shape = RoundedCornerShape(15.dp)
                                ) {
                                    Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Oír nota")
                                }
                            }
                        }
                    }
                }
            } else if (subTab == 1) {
                // Dedicated 3-Step Vocal Range Classifier Tab
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tuner_scroll_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ext.stageBackdrop,
                            border = BorderStroke(1.dp, ext.outlineSubtle),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("range_test_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = "Test de tesitura coral (3 pasos)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Mide tu nota grave cómoda, tu centro y tu agudo ligero para recomendar y calibrar automáticamente tu cuerda coral.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (uiState.rangeTestActive) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        RangeStepPill(
                                            label = "1. Grave",
                                            doneValue = uiState.rangeTestLow?.let { NoteHelper.noteName(it, uiState.noteNotation) },
                                            active = uiState.rangeTestStep == 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        RangeStepPill(
                                            label = "2. Centro",
                                            doneValue = uiState.rangeTestComfort?.let { NoteHelper.noteName(it, uiState.noteNotation) },
                                            active = uiState.rangeTestStep == 2,
                                            modifier = Modifier.weight(1f)
                                        )
                                        RangeStepPill(
                                            label = "3. Agudo",
                                            doneValue = null,
                                            active = uiState.rangeTestStep == 3,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    val stepPrompt = when (uiState.rangeTestStep) {
                                        1 -> "Canta una «oo» sostenida en tu nota grave sin apretar."
                                        2 -> "Canta una nota en tu centro más cómodo y natural."
                                        else -> "Sube a tu nota aguda cómoda y ligera."
                                    }
                                    Text(
                                        text = stepPrompt,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = uiState.rangeTestLiveNote,
                                            modifier = Modifier.padding(14.dp),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onCaptureRangeStep,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp)
                                                .testTag("range_test_capture_button"),
                                            shape = RoundedCornerShape(15.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Capturar nota")
                                        }
                                        OutlinedButton(
                                            onClick = onCancelRangeTest,
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .testTag("range_test_cancel_button"),
                                            shape = RoundedCornerShape(15.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Cancelar")
                                        }
                                    }
                                } else {
                                    if (uiState.rangeTestResultTitle != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = ext.ok.copy(alpha = 0.14f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = uiState.rangeTestResultTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = uiState.rangeTestResultSubtitle.orEmpty(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = onStartRangeTest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("range_test_start_button"),
                                        shape = RoundedCornerShape(15.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Iniciar test vocal (3 pasos)")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Interval Ear Training (Oído) with symmetric 2x4 grid
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("tuner_scroll_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        val rootName = NoteHelper.noteName(uiState.earRootMidi, uiState.noteNotation)
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ext.stageBackdrop,
                            border = BorderStroke(1.dp, ext.outlineSubtle),
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ear_training_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Hearing,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Entrenamiento de oído",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "${uiState.earCorrectCount}/${uiState.earTotalCount} · Racha ${uiState.earStreak}",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = "Escucha el intervalo desde $rootName e identifica su distancia para mejorar tu afinación coral.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = !uiState.earHarmonicMode,
                                        onClick = { onSetEarHarmonic(false) },
                                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                                        modifier = Modifier.testTag("ear_mode_melodic")
                                    ) { Text("Melódico", maxLines = 1) }
                                    SegmentedButton(
                                        selected = uiState.earHarmonicMode,
                                        onClick = { onSetEarHarmonic(true) },
                                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                                        modifier = Modifier.testTag("ear_mode_harmonic")
                                    ) { Text("Armónico", maxLines = 1) }
                                }

                                Button(
                                    onClick = onPlayEarInterval,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("ear_play_button"),
                                    shape = RoundedCornerShape(15.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Escuchar intervalo ($rootName)")
                                }

                                if (uiState.earLastGuess != null) {
                                    val ok = uiState.earLastCorrect == true
                                    val bannerColor = if (ok) ext.ok else ext.stop
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = bannerColor.copy(alpha = 0.13f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ear_feedback_banner")
                                    ) {
                                        Text(
                                            text = if (ok) {
                                                "✓ Correcto: ${uiState.earTargetInterval.label}"
                                            } else {
                                                "Era ${uiState.earTargetInterval.label} (${uiState.earTargetInterval.semitones} semitonos)"
                                            },
                                            modifier = Modifier.padding(12.dp),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Symmetric 2x4 grid of the 8 intervals
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EarInterval.entries.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { iv ->
                                                val answered = uiState.earLastGuess != null
                                                val isTarget = answered && iv == uiState.earTargetInterval
                                                val isWrongGuess = answered && iv == uiState.earLastGuess && uiState.earLastCorrect == false
                                                val bgColor = when {
                                                    isTarget -> ext.ok.copy(alpha = 0.16f)
                                                    isWrongGuess -> ext.stop.copy(alpha = 0.16f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                                val borderColor = when {
                                                    isTarget -> ext.ok
                                                    isWrongGuess -> ext.stop
                                                    else -> ext.outlineSubtle
                                                }

                                                Surface(
                                                    onClick = { onSubmitEarAnswer(iv) },
                                                    enabled = !answered,
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = bgColor,
                                                    border = BorderStroke(1.dp, borderColor),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 52.dp)
                                                        .testTag("ear_option_${iv.name}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = iv.shortLabel,
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = if (isTarget) ext.ok else if (isWrongGuess) ext.stop else MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = iv.label,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = onNextEarQuestion,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("ear_next_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (uiState.earLastGuess != null) "Siguiente intervalo" else "Cambiar intervalo")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TunerGaugeCanvas(
    cents: Float?,
    detectedNote: String?,
    vuLevel: Float,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val trackBg = ext.concertMonitorElevated
    val ink = ext.concertMonitorInk
    val muted = ext.concertMonitorMuted
    val okColor = ext.concertMonitorOk
    val goldColor = ext.concertMonitorGold
    val primaryColor = ext.concertMonitorPrimary
    val inTune = cents != null && abs(cents) <= 12f
    val smoothCents by animateFloatAsState(
        targetValue = (cents ?: 0f).coerceIn(-55f, 55f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "tunerNeedleSpring"
    )
    val smoothVu by animateFloatAsState(
        targetValue = vuLevel,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
        label = "tunerVuSpring"
    )
    val textMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (minOf(size.width * 0.42f, size.height * 0.80f)).coerceAtLeast(44f)
            val center = Offset(size.width / 2f, size.height * 0.88f)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            val domeColor = if (inTune) okColor else primaryColor
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        domeColor.copy(alpha = 0.14f + smoothVu * 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.15f
                ),
                radius = radius * 1.15f,
                center = center
            )

            if (smoothVu > 0.02f) {
                drawArc(
                    color = domeColor.copy(alpha = 0.16f + smoothVu * 0.24f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 32f + smoothVu * 12f, cap = StrokeCap.Round)
                )
            }

            drawArc(
                color = trackBg,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 20f, cap = StrokeCap.Round)
            )

            // Subtle inner technical ring
            val innerR = radius - 22f
            drawArc(
                color = muted.copy(alpha = 0.18f),
                startAngle = 184f,
                sweepAngle = 172f,
                useCenter = false,
                topLeft = Offset(center.x - innerR, center.y - innerR),
                size = Size(innerR * 2f, innerR * 2f),
                style = Stroke(width = 2f)
            )

            // Center in-tune sweet spot arc
            drawArc(
                color = if (inTune) okColor else okColor.copy(alpha = 0.55f),
                startAngle = 252f,
                sweepAngle = 36f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = if (inTune) 24f else 20f, cap = StrokeCap.Round)
            )

            for (c in listOf(-50, -25, 0, 25, 50)) {
                val deg = 270.0 + (c / 50.0) * 80.0
                val rad = deg * PI / 180.0
                val rIn = radius - 22f
                val rOut = radius + 8f
                drawLine(
                    color = if (c == 0) okColor else muted.copy(alpha = 0.60f),
                    start = Offset(center.x + (cos(rad) * rIn).toFloat(), center.y + (sin(rad) * rIn).toFloat()),
                    end = Offset(center.x + (cos(rad) * rOut).toFloat(), center.y + (sin(rad) * rOut).toFloat()),
                    strokeWidth = if (c == 0) 4.5f else 2.2f,
                    cap = StrokeCap.Round
                )

                if (c == -50 || c == 0 || c == 50) {
                    val lblText = if (c > 0) "+$c" else "$c"
                    val measured = textMeasurer.measure(
                        text = lblText,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (c == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (c == 0) okColor else muted
                        )
                    )
                    val labelR = radius + 21f
                    val lx = center.x + (cos(rad) * labelR).toFloat() - measured.size.width / 2f
                    val ly = center.y + (sin(rad) * labelR).toFloat() - measured.size.height / 2f
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = lx.coerceIn(2f, (size.width - measured.size.width - 2f).coerceAtLeast(2f)),
                            y = ly.coerceIn(0f, (size.height - measured.size.height).coerceAtLeast(0f))
                        )
                    )
                }
            }

            if (cents != null) {
                val deg = 270.0 + (smoothCents / 50.0) * 80.0
                val rad = deg * PI / 180.0
                val needleColor = when {
                    abs(cents) <= 15f -> okColor
                    abs(cents) <= 35f -> goldColor
                    else -> ext.stop
                }
                val tip = Offset(
                    center.x + (cos(rad) * (radius - 10f)).toFloat(),
                    center.y + (sin(rad) * (radius - 10f)).toFloat()
                )
                drawLine(
                    color = needleColor.copy(alpha = 0.25f),
                    start = center,
                    end = tip,
                    strokeWidth = 12f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = needleColor,
                    start = center,
                    end = tip,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = needleColor.copy(alpha = 0.30f), radius = 15f, center = center)
                drawCircle(color = needleColor, radius = 10f, center = center)
                drawCircle(color = ink, radius = 4f, center = center)
            } else {
                drawCircle(color = muted.copy(alpha = 0.25f), radius = 13f, center = center)
                drawCircle(color = muted.copy(alpha = 0.50f), radius = 8f, center = center)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 26.dp)
        ) {
            Text(
                text = detectedNote ?: "--",
                fontSize = 34.sp,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = if (inTune) okColor else ink
            )
            Text(
                text = if (cents != null) "${if (cents >= 0) "+" else ""}${cents.roundToInt()} cents" else "Silencio",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = muted
            )
        }
    }
}

@Composable
private fun PitchHistoryCanvas(
    history: List<Float?>,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val primary = ext.concertMonitorPrimary
    val okColor = ext.concertMonitorOk
    val bg = ext.concertMonitorElevated

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
    ) {
        val midY = size.height / 2f
        val bandHalf = (15f / 55f) * (size.height * 0.44f)
        drawRect(
            color = okColor.copy(alpha = 0.12f),
            topLeft = Offset(0f, midY - bandHalf),
            size = Size(size.width, bandHalf * 2f)
        )
        drawLine(
            color = okColor.copy(alpha = 0.65f),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.8f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        )

        if (history.size < 2) return@Canvas
        val path = Path()
        val areaPath = Path()
        var started = false
        var segStartX = 0f
        var lastX = 0f
        var lastY = midY
        val stepX = size.width / 64f
        history.forEachIndexed { idx, c ->
            if (c == null) {
                if (started) {
                    areaPath.lineTo(lastX, size.height)
                    areaPath.lineTo(segStartX, size.height)
                    areaPath.close()
                }
                started = false
            } else {
                val x = idx * stepX
                val y = (midY - (c / 55f) * (size.height * 0.44f)).coerceIn(4f, size.height - 4f)
                if (!started) {
                    path.moveTo(x, y)
                    areaPath.moveTo(x, y)
                    segStartX = x
                    started = true
                } else {
                    path.lineTo(x, y)
                    areaPath.lineTo(x, y)
                }
                lastX = x
                lastY = y
            }
        }
        if (started) {
            areaPath.lineTo(lastX, size.height)
            areaPath.lineTo(segStartX, size.height)
            areaPath.close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = primary,
            style = Stroke(width = 4.0f, cap = StrokeCap.Round)
        )
        if (started) {
            drawCircle(color = primary.copy(alpha = 0.30f), radius = 9f, center = Offset(lastX, lastY))
            drawCircle(color = primary, radius = 4.5f, center = Offset(lastX, lastY))
        }
    }
}

@Composable
private fun RangeStepPill(
    label: String,
    doneValue: String?,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val color = when {
        doneValue != null -> ext.ok
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = if (active || doneValue != null) 0.14f else 0.06f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = doneValue ?: if (active) "Activo" else "Pend.",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
