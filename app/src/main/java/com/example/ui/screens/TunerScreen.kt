package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteHelper
import com.example.model.TunerConfidence
import com.example.model.TuningSystem
import com.example.ui.EarInterval
import com.example.ui.VerdictState
import com.example.ui.VocalCorUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.NoteHeroStyle
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.directionalBorder
import com.example.ui.theme.pressScale
import com.example.ui.theme.tabular
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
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
    onSetShowAfterPhrase: (Boolean) -> Unit = {},
    onToggleDemo: () -> Unit,
    onTogglePlaySelfRecording: () -> Unit,
    onStartRangeTest: () -> Unit,
    onCaptureRangeStep: () -> Unit,
    onCancelRangeTest: () -> Unit,
    onAdjustPassaggio: (Int, Boolean, Int) -> Unit = { _, _, _ -> },
    onPlayEarInterval: () -> Unit,
    onSubmitEarAnswer: (EarInterval) -> Unit,
    onNextEarQuestion: () -> Unit,
    onSetEarHarmonic: (Boolean) -> Unit,
    onToggleJustBlend: () -> Unit = {},
    onStepJustBlendRoot: (Int) -> Unit = {},
    onSetJustBlendMinor: (Boolean) -> Unit = {},
    tunerVuLevelFlow: StateFlow<Float>? = null,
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
                .widthIn(max = 680.dp)
        ) {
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

            when (subTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .testTag("tuner_scroll_list"),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val active = uiState.tunerMicActive || uiState.tunerDemoActive
                        val detectedCents = uiState.tunerCents
                        val tol = uiState.tunerToleranceCents.toFloat()
                        val hideLiveFeedback = uiState.tunerShowAfterPhrase && uiState.tunerMicActive
                        val centsColor = when {
                            detectedCents == null || hideLiveFeedback -> ext.inkSecondary
                            abs(detectedCents) <= tol -> ext.inTune
                            abs(detectedCents) <= 40f -> MaterialTheme.colorScheme.onSurface
                            else -> ext.outOfTune
                        }

                        // Paper & Ink Primary Tuner Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = directionalBorder(accentColor = if (active) ext.lineAccessible else null),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Target note stepper + mic live pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ext.surfaceHigh.copy(alpha = 0.7f))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        IconButton(
                                            onClick = { onStepTarget(-1) },
                                            enabled = uiState.tunerTargetMidi > NoteHelper.MIN_MIDI,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("tuner_target_down")
                                        ) {
                                            Icon(
                                                Icons.Filled.ArrowDropDown,
                                                contentDescription = "Bajar nota objetivo",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = targetNote,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = SerifFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "$targetHz Hz · La4 ${uiState.a4Hz} Hz",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily).tabular(),
                                                color = ext.inkSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = { onStepTarget(1) },
                                            enabled = uiState.tunerTargetMidi < NoteHelper.MAX_MIDI,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("tuner_target_up")
                                        ) {
                                            Icon(
                                                Icons.Filled.ArrowDropUp,
                                                contentDescription = "Subir nota objetivo",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }

                                    TunerMicStatusPill(
                                        active = active,
                                        micStateLabel = uiState.tunerMicStateLabel,
                                        fallbackVuLevel = uiState.tunerVuLevel,
                                        tunerVuLevelFlow = tunerVuLevelFlow
                                    )
                                }

                                // Hero Note + Live Cents Alongside
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column {
                                        Text(
                                            text = if (hideLiveFeedback) {
                                                "Escuchando…"
                                            } else {
                                                uiState.tunerDetectedNote ?: "—"
                                            },
                                            style = NoteHeroStyle,
                                            color = when {
                                                hideLiveFeedback -> ext.accentAmber
                                                detectedCents != null && abs(detectedCents) <= tol -> ext.inTune
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        val subCaption = when {
                                            hideLiveFeedback -> "Resumen al finalizar la frase"
                                            uiState.tunerDetectedNote == null -> "Silencio"
                                            else -> "Detectada · objetivo $targetNote"
                                        }
                                        Text(
                                            text = subCaption,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ext.inkSecondary
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        if (!hideLiveFeedback && detectedCents != null) {
                                            val cRounded = detectedCents.roundToInt()
                                            val cTxt = if (cRounded >= 0) "+$cRounded c" else "$cRounded c"
                                            Text(
                                                text = cTxt,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ).tabular(),
                                                color = centsColor
                                            )
                                        } else {
                                            Text(
                                                text = "±${uiState.tunerToleranceCents} c",
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                ).tabular(),
                                                color = ext.inkSecondary
                                            )
                                        }
                                        Text(
                                            text = "Tolerancia ±${uiState.tunerToleranceCents} c",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = ext.inkSecondary
                                        )
                                    }
                                }

                                // Semicircular analog ±50 cents needle gauge with steady lock-in glow
                                TunerArcGauge(
                                    cents = if (active && !hideLiveFeedback) detectedCents else null,
                                    toleranceCents = uiState.tunerToleranceCents,
                                    active = active && !hideLiveFeedback,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                        .testTag("tuner_analog_arc_gauge")
                                )

                                // Measurement confidence badge — ONLY shown when not HIGH and live feedback is visible
                                AnimatedVisibility(visible = active && !hideLiveFeedback && uiState.tunerConfidence != TunerConfidence.HIGH) {
                                    val confColor = if (uiState.tunerConfidence == TunerConfidence.LOW) ext.outOfTune else ext.accentAmber
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = confColor.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, confColor.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = uiState.tunerConfidence.label,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = confColor
                                        )
                                    }
                                }

                                // Rolling 5.5s Pitch-vs-Target Time Trace Canvas
                                PitchTimeTraceCanvas(
                                    series = if (hideLiveFeedback) emptyList() else uiState.tunerTimeSeries,
                                    toleranceCents = uiState.tunerToleranceCents,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(144.dp)
                                        .testTag("tuner_pitch_trace_canvas")
                                )

                                // Separate Note Accuracy + 8-note Rolling Drift Row
                                if (!hideLiveFeedback) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.surfaceHigh.copy(alpha = 0.65f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "Precisión por nota",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ext.inkSecondary
                                                )
                                                val accStr = uiState.tunerNoteAccuracyCents?.let {
                                                    "±${it.roundToInt()} cents"
                                                } ?: "—"
                                                Text(
                                                    text = accStr,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily).tabular(),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.surfaceHigh.copy(alpha = 0.65f),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "Deriva (8 notas)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ext.inkSecondary
                                                )
                                                val driftVal = uiState.tunerDriftCents?.roundToInt()
                                                val driftStr = when {
                                                    driftVal == null -> "—"
                                                    driftVal > 0 -> "+$driftVal cents"
                                                    else -> "$driftVal cents"
                                                }
                                                Text(
                                                    text = driftStr,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily).tabular(),
                                                    color = when {
                                                        driftVal == null -> MaterialTheme.colorScheme.onSurface
                                                        abs(driftVal) <= uiState.tunerToleranceCents -> ext.inTune
                                                        abs(driftVal) <= 40 -> MaterialTheme.colorScheme.onSurface
                                                        else -> ext.outOfTune
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Vibrato & scoop tags (Sans >= 12.sp)
                                if (!hideLiveFeedback && (uiState.tunerVibratoLabel != null || uiState.tunerScoopWarning != null)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.tunerVibratoLabel?.let { vib ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = ext.surfaceHigh,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = vib,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        uiState.tunerScoopWarning?.let { scoop ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = ext.outOfTune.copy(alpha = 0.14f),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    text = scoop,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ext.outOfTune
                                                )
                                            }
                                        }
                                    }
                                }

                                // Delayed phrase summary when toggled
                                uiState.tunerDelayedSummaryText?.takeIf { uiState.tunerShowAfterPhrase }?.let { summary ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.accentAmber.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = summary,
                                            modifier = Modifier.padding(12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Verdict Banner
                                val vColor = when (uiState.tunerVerdictState) {
                                    VerdictState.OK -> ext.inTune
                                    VerdictState.BAD -> ext.outOfTune
                                    VerdictState.NEUTRAL -> ext.inkSecondary
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = vColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, vColor.copy(alpha = 0.32f)),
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
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = uiState.tunerVerdictSubtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ext.inkSecondary
                                        )
                                    }
                                }

                                if (uiState.bluetoothSpeakerMode || uiState.bluetoothOutputDetected) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = ext.accentAmber.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tuner_bt_warning")
                                    ) {
                                        Text(
                                            text = "Corneta Bluetooth activa: al medir con el micrófono abierto frente al altavoz puede haber eco o retardo acústico.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.accentAmber,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (uiState.tuningSystem == TuningSystem.JUST) {
                                        "Referencia: entonación justa (3ª y 5ª puras respecto a $targetNote)."
                                    } else {
                                        "Referencia: temperamento igual (12-TET). Los coros ajustan las terceras."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.inkSecondary
                                )
                            }
                        }

                        // Secondary Options Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = directionalBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = "Mostrar después de la frase",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Oculta la corrección instantánea mientras cantas",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.inkSecondary
                                        )
                                    }
                                    Switch(
                                        checked = uiState.tunerShowAfterPhrase,
                                        onCheckedChange = onSetShowAfterPhrase,
                                        modifier = Modifier.testTag("tuner_show_after_phrase_switch")
                                    )
                                }
                                HorizontalDivider(color = ext.lineSubtle)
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
                                HorizontalDivider(color = ext.lineSubtle)
                                OutlinedButton(
                                    onClick = onToggleDemo,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("tuner_demo_button"),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (uiState.tunerDemoActive) "Detener demostración" else "Probar demostración visual")
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    // Bottom Transport
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = ext.lineSubtle)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.hasSelfRecording && !uiState.tunerMicActive) {
                                    OutlinedButton(
                                        onClick = onTogglePlaySelfRecording,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("tuner_self_listen_button"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isPlayingSelfRecording) Icons.Filled.Close else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (uiState.isPlayingSelfRecording) "Detener reproducción"
                                            else "Escúchate (toma en memoria)"
                                        )
                                    }
                                }
                                val micInteraction = remember { MutableInteractionSource() }
                                val hearInteraction = remember { MutableInteractionSource() }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TunerMicHaloButton(
                                        micActive = uiState.tunerMicActive,
                                        demoActive = uiState.tunerDemoActive,
                                        fallbackVuLevel = uiState.tunerVuLevel,
                                        tunerVuLevelFlow = tunerVuLevelFlow,
                                        micInteraction = micInteraction,
                                        onToggleMic = onToggleMic,
                                        modifier = Modifier.weight(1.4f)
                                    )

                                    OutlinedButton(
                                        onClick = onHearTarget,
                                        interactionSource = hearInteraction,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .pressScale(hearInteraction)
                                            .testTag("tuner_hear_button"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Oír nota")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Tesitura & Editable Passaggio Calibration
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("tuner_scroll_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.lineSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("range_test_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Test de tesitura coral (3 pasos)",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Mide tu nota grave cómoda, tu centro y tu agudo ligero para calibrar automáticamente tu cuerda y sus zonas de pasaje.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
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
                                            1 -> "Canta una «u» sostenida en tu nota grave sin apretar."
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
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.accentAmber.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = uiState.rangeTestLiveNote,
                                                modifier = Modifier.padding(14.dp),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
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
                                                    .heightIn(min = 48.dp)
                                                    .testTag("range_test_capture_button"),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = ext.accentAmber,
                                                    contentColor = ext.onAccentAmber
                                                )
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Capturar nota")
                                            }
                                            OutlinedButton(
                                                onClick = onCancelRangeTest,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("range_test_cancel_button"),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Cancelar")
                                            }
                                        }
                                    } else {
                                        if (uiState.rangeTestResultTitle != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = ext.inTune.copy(alpha = 0.14f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = uiState.rangeTestResultTitle,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = uiState.rangeTestResultSubtitle.orEmpty(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = ext.inkSecondary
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
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = ext.accentAmber,
                                                contentColor = ext.onAccentAmber
                                            )
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Iniciar test vocal (3 pasos)")
                                        }
                                    }
                                }
                            }
                        }

                        // Editable Passaggio Zones Card
                        item {
                            val activeVoiceIndices = uiState.role.voiceIndex?.let { listOf(it) }
                                ?: uiState.voices.indices.toList()
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.lineSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Zonas de pasaje orientativas",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Zonas orientativas (editables, varían según fisiología y repertorio).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
                                    )
                                    activeVoiceIndices.forEach { vIdx ->
                                        val voice = uiState.voices[vIdx]
                                        val zone = uiState.passaggioZones.getOrNull(vIdx) ?: return@forEach
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.surfaceHigh.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, ext.lineSubtle),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = voice.fullName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = voice.color(ext)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    PassaggioMiniStepper(
                                                        label = "1º pasaje",
                                                        noteName = NoteHelper.noteName(zone.firstPassaggioMidi, uiState.noteNotation),
                                                        onMinus = { onAdjustPassaggio(vIdx, false, -1) },
                                                        onPlus = { onAdjustPassaggio(vIdx, false, 1) }
                                                    )
                                                    PassaggioMiniStepper(
                                                        label = "2º pasaje",
                                                        noteName = NoteHelper.noteName(zone.secondPassaggioMidi, uiState.noteNotation),
                                                        onMinus = { onAdjustPassaggio(vIdx, true, -1) },
                                                        onPlus = { onAdjustPassaggio(vIdx, true, 1) }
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

                else -> {
                    // Ear Training (Oído)
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("tuner_scroll_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            val rootName = NoteHelper.noteName(uiState.earRootMidi, uiState.noteNotation)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, ext.lineSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ear_training_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                                tint = ext.accentAmber
                                            )
                                            Text(
                                                text = "Entrenamiento de oído",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ext.surfaceHigh
                                        ) {
                                            Text(
                                                text = "${uiState.earCorrectCount}/${uiState.earTotalCount} · Racha ${uiState.earStreak}",
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Text(
                                        text = "Escucha el intervalo desde $rootName e identifica su distancia para mejorar tu afinación coral.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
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
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ext.accentAmber,
                                            contentColor = ext.onAccentAmber
                                        )
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Escuchar intervalo ($rootName)")
                                    }

                                    if (uiState.earLastGuess != null) {
                                        val ok = uiState.earLastCorrect == true
                                        val bannerColor = if (ok) ext.inTune else ext.outOfTune
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = bannerColor.copy(alpha = 0.13f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ear_feedback_banner")
                                        ) {
                                            Text(
                                                text = if (ok) {
                                                    "Correcto: ${uiState.earTargetInterval.label}"
                                                } else {
                                                    "Era ${uiState.earTargetInterval.label} (${uiState.earTargetInterval.semitones} semitonos)"
                                                },
                                                modifier = Modifier.padding(12.dp),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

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
                                                        isTarget -> ext.inTune.copy(alpha = 0.16f)
                                                        isWrongGuess -> ext.outOfTune.copy(alpha = 0.16f)
                                                        else -> MaterialTheme.colorScheme.surface
                                                    }
                                                    val borderColor = when {
                                                        isTarget -> ext.inTune
                                                        isWrongGuess -> ext.outOfTune
                                                        else -> ext.lineSubtle
                                                    }

                                                    Surface(
                                                        onClick = { onSubmitEarAnswer(iv) },
                                                        enabled = !answered,
                                                        shape = RoundedCornerShape(8.dp),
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
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontFamily = SansFontFamily,
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                color = if (isTarget) ext.inTune else if (isWrongGuess) ext.outOfTune else ext.accentAmber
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
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(if (uiState.earLastGuess != null) "Siguiente intervalo" else "Cambiar intervalo")
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        // Entrenamiento de empaste justo (1+5 en órgano + 3ª pura sin batimentos)
                        item {
                            val rootName = NoteHelper.noteName(uiState.justBlendRootMidi, uiState.noteNotation)
                            val thirdSemis = if (uiState.justBlendMinor) 3 else 4
                            val thirdName = NoteHelper.noteName(uiState.justBlendRootMidi + thirdSemis, uiState.noteNotation)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.justBlendInTune) ext.inTune else ext.lineSubtle
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("just_blend_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Empaste justo (1+5 y 3ª pura)",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Suena el pedal 1+5 en $rootName. Canta la 3ª ($thirdName) afinando el batimento (${if (uiState.justBlendMinor) "+16 ¢" else "-14 ¢"} vs piano).",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = { onStepJustBlendRoot(-1) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("just_blend_root_down")
                                            ) {
                                                Icon(Icons.Filled.Remove, contentDescription = "Bajar tónica", modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = rootName,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = SerifFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = ext.accentAmber
                                            )
                                            IconButton(
                                                onClick = { onStepJustBlendRoot(1) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("just_blend_root_up")
                                            ) {
                                                Icon(Icons.Filled.Add, contentDescription = "Subir tónica", modifier = Modifier.size(18.dp))
                                            }
                                        }

                                        SingleChoiceSegmentedButtonRow {
                                            SegmentedButton(
                                                selected = !uiState.justBlendMinor,
                                                onClick = { onSetJustBlendMinor(false) },
                                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                                modifier = Modifier.testTag("just_blend_major_btn")
                                            ) { Text("3ª M", maxLines = 1) }
                                            SegmentedButton(
                                                selected = uiState.justBlendMinor,
                                                onClick = { onSetJustBlendMinor(true) },
                                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                                modifier = Modifier.testTag("just_blend_minor_btn")
                                            ) { Text("3ª m", maxLines = 1) }
                                        }
                                    }

                                    Button(
                                        onClick = onToggleJustBlend,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("just_blend_toggle_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (uiState.justBlendActive) ext.outOfTune else ext.accentAmber,
                                            contentColor = if (uiState.justBlendActive) MaterialTheme.colorScheme.onError else ext.onAccentAmber
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.justBlendActive) Icons.Filled.MicOff else Icons.Filled.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (uiState.justBlendActive) "Detener pedal 1+5"
                                            else "Sonar 1+5 y medir mi $thirdName"
                                        )
                                    }

                                    if (uiState.justBlendActive) {
                                        val c = uiState.justBlendCents
                                        val cText = when {
                                            c == null -> "Canta $thirdName sostenida…"
                                            uiState.justBlendInTune -> "✓ Empaste puro sin batimentos (${if (c >= 0) "+" else ""}${c.roundToInt()} ¢)"
                                            c < 0f -> "Sube un poco (${c.roundToInt()} ¢ respecto a 3ª justa)"
                                            else -> "Baja un poco (+${c.roundToInt()} ¢ respecto a 3ª justa)"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (uiState.justBlendInTune) ext.inTune.copy(alpha = 0.16f) else ext.surfaceHigh,
                                            border = BorderStroke(
                                                1.dp,
                                                if (uiState.justBlendInTune) ext.inTune else ext.lineSubtle
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("just_blend_feedback")
                                        ) {
                                            Text(
                                                text = cText,
                                                modifier = Modifier.padding(12.dp),
                                                style = MaterialTheme.typography.titleSmall.tabular(),
                                                color = if (uiState.justBlendInTune) ext.inTune else MaterialTheme.colorScheme.onSurface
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
    }
}

@Composable
private fun PitchTimeTraceCanvas(
    series: List<Pair<Long, Float?>>,
    toleranceCents: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val bg = ext.surfaceHigh.copy(alpha = 0.55f)
    val bandColor = ext.lineAccessible.copy(alpha = 0.14f)
    val targetColor = ext.accentAmber
    val inTuneColor = ext.inTune
    val inkColor = MaterialTheme.colorScheme.onSurface
    val outColor = ext.outOfTune
    val gridColor = ext.lineSubtle
    val tol = toleranceCents.toFloat()
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
    ) {
        val midY = size.height / 2f
        val maxScale = 60f
        val pxPerCent = (size.height * 0.44f) / maxScale
        val bandHalf = tol * pxPerCent

        // Tolerance band
        drawRect(
            color = bandColor,
            topLeft = Offset(0f, midY - bandHalf),
            size = Size(size.width, bandHalf * 2f)
        )
        // Upper and lower ±40c reference hairlines
        drawLine(
            color = gridColor,
            start = Offset(0f, midY - 40f * pxPerCent),
            end = Offset(size.width, midY - 40f * pxPerCent),
            strokeWidth = 1f,
            pathEffect = dashEffect
        )
        drawLine(
            color = gridColor,
            start = Offset(0f, midY + 40f * pxPerCent),
            end = Offset(size.width, midY + 40f * pxPerCent),
            strokeWidth = 1f,
            pathEffect = dashEffect
        )
        // Target center amber line (0 cents)
        drawLine(
            color = targetColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 2.2f
        )

        if (series.isEmpty()) return@Canvas
        val endMs = series.last().first
        val spanMs = 5500f

        var prevPt: Offset? = null
        var lastVal: Float? = null
        series.forEach { (ts, c) ->
            val ageMs = (endMs - ts).toFloat().coerceIn(0f, spanMs)
            val x = size.width * (1f - ageMs / spanMs)
            if (c == null) {
                prevPt = null
                lastVal = null
            } else {
                val y = (midY - c.coerceIn(-maxScale, maxScale) * pxPerCent).coerceIn(6f, size.height - 6f)
                val pt = Offset(x, y)
                val segColor = when {
                    abs(c) <= tol -> inTuneColor
                    abs(c) <= 40f -> inkColor
                    else -> outColor
                }
                val prev = prevPt
                if (prev != null) {
                    drawLine(
                        color = segColor,
                        start = prev,
                        end = pt,
                        strokeWidth = 4.2f,
                        cap = StrokeCap.Round
                    )
                }
                prevPt = pt
                lastVal = c
            }
        }
        val activePt = prevPt
        val activeVal = lastVal
        if (activePt != null && activeVal != null) {
            val dotColor = when {
                abs(activeVal) <= tol -> inTuneColor
                abs(activeVal) <= 40f -> inkColor
                else -> outColor
            }
            drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 10f, center = activePt)
            drawCircle(color = dotColor, radius = 5f, center = activePt)
        }
    }
}

@Composable
private fun TunerMicStatusPill(
    active: Boolean,
    micStateLabel: String,
    fallbackVuLevel: Float,
    tunerVuLevelFlow: StateFlow<Float>?
) {
    val ext = LocalVocalCorColors.current
    val liveVu = tunerVuLevelFlow?.collectAsStateWithLifecycle()?.value
    val vuLevel = if (active) (liveVu ?: fallbackVuLevel).coerceIn(0f, 1f) else 0f
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) ext.inTune.copy(alpha = 0.14f) else ext.surfaceHigh,
        border = BorderStroke(
            1.dp,
            if (active) ext.inTune.copy(alpha = 0.5f) else ext.lineSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size((8f + vuLevel * 6f).dp)
                    .clip(CircleShape)
                    .background(
                        if (active) ext.inTune else ext.inkSecondary.copy(alpha = 0.5f)
                    )
            )
            Text(
                text = micStateLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) ext.inTune else ext.inkSecondary
            )
        }
    }
}

@Composable
private fun TunerMicHaloButton(
    micActive: Boolean,
    demoActive: Boolean,
    fallbackVuLevel: Float,
    tunerVuLevelFlow: StateFlow<Float>?,
    micInteraction: MutableInteractionSource,
    onToggleMic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val liveVu = tunerVuLevelFlow?.collectAsStateWithLifecycle()?.value
    val rawVu = liveVu ?: fallbackVuLevel
    val animatedVu by animateFloatAsState(
        targetValue = if (micActive || demoActive) rawVu.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(75),
        label = "tunerMicVuHalo"
    )
    val micRingColor = if (micActive) ext.outOfTune else ext.accentAmber

    Box(
        modifier = modifier.drawBehind {
            if (animatedVu > 0.02f) {
                for (ring in 1..2) {
                    val pad = (ring * 5f) + animatedVu * (ring * 7f)
                    val alpha = (0.34f / ring) * (0.35f + animatedVu * 0.65f)
                    drawRoundRect(
                        color = micRingColor.copy(alpha = alpha),
                        topLeft = Offset(-pad, -pad),
                        size = Size(size.width + pad * 2f, size.height + pad * 2f),
                        cornerRadius = CornerRadius(8.dp.toPx() + pad, 8.dp.toPx() + pad),
                        style = Stroke(width = 2.2f)
                    )
                }
            }
        }
    ) {
        Button(
            onClick = onToggleMic,
            interactionSource = micInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .pressScale(micInteraction)
                .testTag("tuner_mic_button"),
            shape = RoundedCornerShape(8.dp),
            colors = if (micActive) {
                ButtonDefaults.buttonColors(containerColor = ext.outOfTune, contentColor = Color.White)
            } else {
                ButtonDefaults.buttonColors(containerColor = ext.accentAmber, contentColor = ext.onAccentAmber)
            }
        ) {
            Icon(
                imageVector = if (micActive) Icons.Filled.MicOff else Icons.Filled.Mic,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(if (micActive) "Detener" else "Micrófono")
        }
    }
}

@Composable
private fun TunerArcGauge(
    cents: Float?,
    toleranceCents: Int,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val tol = toleranceCents.toFloat()
    val inTuneNow = active && cents != null && abs(cents) <= tol
    val clampedCents = if (active && cents != null) cents.coerceIn(-50f, 50f) else 0f

    val needleCents by animateFloatAsState(
        targetValue = clampedCents,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tunerNeedleCents"
    )

    val lockGlow = remember { Animatable(0f) }
    LaunchedEffect(inTuneNow) {
        if (inTuneNow) {
            delay(400L)
            lockGlow.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
            lockGlow.animateTo(0.45f, tween(340, easing = FastOutSlowInEasing))
        } else {
            lockGlow.animateTo(0f, tween(160))
        }
    }

    val arcTrackColor = ext.lineSubtle
    val tickColor = ext.inkSecondary
    val inTuneColor = ext.inTune
    val accentColor = ext.accentAmber
    val outColor = ext.outOfTune
    val inkColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ext.surfaceHigh.copy(alpha = 0.42f))
    ) {
        val w = size.width
        val h = size.height
        val radius = minOf(w * 0.44f, h * 0.88f)
        val pivot = Offset(w / 2f, h * 0.90f)
        val startDeg = 205f
        val sweepDeg = 130f

        // Base semicircular track (-50c to +50c)
        drawArc(
            color = arcTrackColor.copy(alpha = 0.7f),
            startAngle = startDeg,
            sweepAngle = sweepDeg,
            useCenter = false,
            topLeft = Offset(pivot.x - radius, pivot.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )

        // Tolerance green center arc
        val tolFrac = (tol / 50f).coerceIn(0.08f, 0.7f)
        val tolSweep = sweepDeg * tolFrac
        val tolStart = 270f - tolSweep / 2f
        val glow = lockGlow.value
        if (glow > 0.02f) {
            drawArc(
                color = inTuneColor.copy(alpha = 0.35f * glow),
                startAngle = tolStart - 3f,
                sweepAngle = tolSweep + 6f,
                useCenter = false,
                topLeft = Offset(pivot.x - radius, pivot.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )
        }
        drawArc(
            color = inTuneColor.copy(alpha = 0.85f),
            startAngle = tolStart,
            sweepAngle = tolSweep,
            useCenter = false,
            topLeft = Offset(pivot.x - radius, pivot.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = 7f, cap = StrokeCap.Round)
        )

        // Precision tick marks every 10 cents
        for (cMark in -50..50 step 10) {
            val frac = (cMark + 50f) / 100f
            val deg = startDeg + sweepDeg * frac
            val rad = deg * (PI.toFloat() / 180f)
            val isMajor = cMark == 0 || abs(cMark) == 50 || abs(cMark) == 20
            val innerR = radius - if (isMajor) 14f else 9f
            val outerR = radius + if (cMark == 0) 6f else 2f
            drawLine(
                color = if (cMark == 0) inTuneColor else tickColor.copy(alpha = if (isMajor) 0.75f else 0.42f),
                start = Offset(pivot.x + cos(rad) * innerR, pivot.y + sin(rad) * innerR),
                end = Offset(pivot.x + cos(rad) * outerR, pivot.y + sin(rad) * outerR),
                strokeWidth = if (cMark == 0) 3.2f else if (isMajor) 2f else 1.2f,
                cap = StrokeCap.Round
            )
        }

        // Tapered spring-damped needle
        val needleColor = when {
            !active || cents == null -> tickColor.copy(alpha = 0.45f)
            abs(needleCents) <= tol -> inTuneColor
            abs(needleCents) <= 35f -> accentColor
            else -> outColor
        }
        val needleFrac = ((needleCents + 50f) / 100f).coerceIn(0f, 1f)
        val needleDeg = startDeg + sweepDeg * needleFrac
        val needleRad = needleDeg * (PI.toFloat() / 180f)
        val tipR = radius - 10f
        val tip = Offset(pivot.x + cos(needleRad) * tipR, pivot.y + sin(needleRad) * tipR)

        drawLine(
            color = needleColor.copy(alpha = 0.22f),
            start = pivot,
            end = tip,
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = needleColor,
            start = pivot,
            end = tip,
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
        drawCircle(color = inkColor, radius = 7.5f, center = pivot)
        drawCircle(color = needleColor, radius = 4f, center = pivot)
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
        doneValue != null -> ext.inTune
        active -> ext.accentAmber
        else -> ext.inkSecondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = if (active || doneValue != null) 0.14f else 0.06f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = doneValue ?: if (active) "Activo" else "Pendiente",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PassaggioMiniStepper(
    label: String,
    noteName: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = ext.inkSecondary
        )
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Bajar $label", modifier = Modifier.size(18.dp))
        }
        Text(
            text = noteName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Subir $label", modifier = Modifier.size(18.dp))
        }
    }
}
