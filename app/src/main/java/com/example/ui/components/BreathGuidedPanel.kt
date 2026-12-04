package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BreathPhase
import com.example.model.VocalExercise
import com.example.ui.BreathAnimState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.NoteHeroStyle
import com.example.ui.theme.tabular
import kotlinx.coroutines.flow.StateFlow

@Composable
fun BreathGuidedPanel(
    exercise: VocalExercise,
    cueText: String,
    activeSyllable: String,
    beatDotsActive: Int,
    isPlaying: Boolean,
    remainingSec: Int,
    totalSec: Int,
    breathPhase: BreathPhase = BreathPhase.IDLE,
    breathPhaseBeat: Int = 0,
    breathPhaseTotalBeats: Int = 4,
    breathPhaseProgress: Float = 0f,
    breathInhaleBeats: Int = 4,
    breathHoldBeats: Int = 2,
    breathExhaleBeats: Int = 4,
    breathRestBeats: Int = 2,
    breathContinuousMode: Boolean = false,
    breathCompletedCycles: Int = 0,
    onSetInhaleBeats: (Int) -> Unit = {},
    onSetHoldBeats: (Int) -> Unit = {},
    onSetExhaleBeats: (Int) -> Unit = {},
    onSetRestBeats: (Int) -> Unit = {},
    onSetContinuousMode: (Boolean) -> Unit = {},
    onApplyBreathPreset: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onAcceptBreathProgression: () -> Unit = {},
    compact: Boolean = false,
    breathAnimFlow: StateFlow<BreathAnimState>? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val isBreathFlow = exercise.id == "breath_flow"
    val ringColor by animateColorAsState(
        targetValue = when (breathPhase) {
            BreathPhase.INHALE -> ext.inTune
            BreathPhase.HOLD -> ext.accentAmber
            BreathPhase.EXHALE -> ext.accentAmber
            BreathPhase.REST -> ext.inkSecondary
            BreathPhase.IDLE -> if (isPlaying) ext.accentAmber else ext.lineAccessible
        },
        animationSpec = tween(220),
        label = "breathRingColor"
    )

    val timerFrac = if (totalSec > 0 && remainingSec >= 0 && (isPlaying || breathPhase != BreathPhase.IDLE)) {
        ((totalSec - remainingSec).toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("breath_guided_panel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BreathPhaseRing(
            exercise = exercise,
            activeSyllable = activeSyllable,
            isPlaying = isPlaying,
            remainingSec = remainingSec,
            breathPhase = breathPhase,
            breathPhaseBeat = breathPhaseBeat,
            breathPhaseTotalBeats = breathPhaseTotalBeats,
            fallbackProgress = breathPhaseProgress,
            breathInhaleBeats = breathInhaleBeats,
            breathHoldBeats = breathHoldBeats,
            breathExhaleBeats = breathExhaleBeats,
            breathRestBeats = breathRestBeats,
            timerFrac = timerFrac,
            ringColor = ringColor,
            compact = compact,
            breathAnimFlow = breathAnimFlow
        )

        Text(
            text = cueText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        if (!isBreathFlow) {
            val activeStage = breathPhaseBeat.coerceIn(0, 3)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("1 · Pies", "2 · Pecho", "3 · Mandíbula").forEachIndexed { idx, lbl ->
                    val current = isPlaying && activeStage == idx + 1
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = if (current) ext.accentAmber.copy(alpha = 0.16f) else ext.surfaceHigh,
                        border = BorderStroke(1.dp, if (current) ext.accentAmber else ext.lineSubtle)
                    ) {
                        Text(
                            text = lbl,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (current) ext.accentAmber else ext.inkSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // Timeline del ciclo respiratorio (Inhala · Contén · Expulsa · Suelta)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val steps = listOf(
                    Triple(BreathPhase.INHALE, "Inhala", "${breathInhaleBeats}t"),
                    Triple(BreathPhase.HOLD, "Contén", if (breathHoldBeats <= 0) "Omitida" else "${breathHoldBeats}t"),
                    Triple(BreathPhase.EXHALE, if (breathContinuousMode) "/s/→/ʃ/" else "/s/·/ʃ/", "${breathExhaleBeats}t"),
                    Triple(BreathPhase.REST, "Suelta", "${breathRestBeats}t")
                )
                steps.forEach { (phase, label, count) ->
                    val isCurr = breathPhase == phase
                    val isOmittedHold = phase == BreathPhase.HOLD && breathHoldBeats <= 0
                    val c = when (phase) {
                        BreathPhase.INHALE -> ext.inTune
                        BreathPhase.HOLD, BreathPhase.EXHALE -> ext.accentAmber
                        else -> ext.inkSecondary
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurr) c.copy(alpha = 0.18f) else ext.surfaceHigh.copy(alpha = if (isOmittedHold) 0.55f else 1f),
                        border = BorderStroke(1.dp, if (isCurr) c else ext.lineSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurr) c else if (isOmittedHold) ext.inkSecondary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isCurr) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = count,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = if (isCurr) c else ext.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (breathPhase == BreathPhase.EXHALE && !breathContinuousMode) {
                val showBeats = breathExhaleBeats.coerceIn(4, 24)
                val activeBeat = beatDotsActive.coerceIn(-1, showBeats - 1)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    (0 until showBeats).chunked(8).forEach { rowIndices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            rowIndices.forEach { idx ->
                                val isFinalBeat = idx == showBeats - 1
                                val isSh = isFinalBeat && breathPhaseBeat >= showBeats
                                val active = activeBeat == idx
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (active) ext.accentAmber else ext.surfaceHigh,
                                    border = BorderStroke(1.dp, if (active) ext.accentAmber else ext.lineSubtle)
                                ) {
                                    Text(
                                        text = if (isFinalBeat) "/ʃ/" else "/s/",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) ext.onAccentAmber else if (isSh) ext.accentAmber else ext.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = exercise.how,
            style = MaterialTheme.typography.bodyMedium,
            color = ext.inkSecondary,
            textAlign = TextAlign.Center
        )

        if (totalSec > 0 && (isPlaying || remainingSec > 0)) {
            LinearProgressIndicator(
                progress = { timerFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = ringColor,
                trackColor = ext.lineSubtle
            )
        }

        // Controles de capacidad pulmonar personalizable (visibles en Studio cuando no es modo Atril compacto)
        if (isBreathFlow && !compact) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ext.surfaceHigh.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ext.lineSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("breath_capacity_controls")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Capacidad pulmonar (tiempos)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${breathInhaleBeats}·${breathHoldBeats}·${breathExhaleBeats}·${breathRestBeats}",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = ext.accentAmber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("4·2·8", intArrayOf(4, 2, 8, 2), "breath_preset_428"),
                            Triple("4·4·12", intArrayOf(4, 4, 12, 2), "breath_preset_4412"),
                            Triple("4·4·16", intArrayOf(4, 4, 16, 2), "breath_preset_4416"),
                            Triple("4·4·24", intArrayOf(4, 4, 24, 2), "breath_preset_4424")
                        ).forEach { (label, vals, tag) ->
                            val selected = breathInhaleBeats == vals[0] &&
                                breathHoldBeats == vals[1] &&
                                breathExhaleBeats == vals[2]
                            OutlinedButton(
                                onClick = { onApplyBreathPreset(vals[0], vals[1], vals[2], vals[3]) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, if (selected) ext.accentAmber else ext.lineSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(tag)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = if (selected) ext.accentAmber else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BreathBeatStepper(
                            label = "Inhala",
                            value = breathInhaleBeats,
                            minVal = 2,
                            maxVal = 8,
                            onStep = { onSetInhaleBeats(breathInhaleBeats + it) },
                            tagPrefix = "breath_inhale",
                            modifier = Modifier.weight(1f)
                        )
                        BreathBeatStepper(
                            label = "Contén",
                            value = breathHoldBeats,
                            minVal = 0,
                            maxVal = 8,
                            onStep = { onSetHoldBeats(breathHoldBeats + it) },
                            tagPrefix = "breath_hold",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BreathBeatStepper(
                            label = "Expulsa",
                            value = breathExhaleBeats,
                            minVal = 4,
                            maxVal = 24,
                            onStep = { onSetExhaleBeats(breathExhaleBeats + it) },
                            tagPrefix = "breath_exhale",
                            modifier = Modifier.weight(1f)
                        )
                        BreathBeatStepper(
                            label = "Suelta",
                            value = breathRestBeats,
                            minVal = 1,
                            maxVal = 4,
                            onStep = { onSetRestBeats(breathRestBeats + it) },
                            tagPrefix = "breath_rest",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = ext.lineSubtle)

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !breathContinuousMode,
                            onClick = { onSetContinuousMode(false) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("breath_mode_pulsed")
                        ) {
                            Text("Pulsos /s/ · /ʃ/", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        SegmentedButton(
                            selected = breathContinuousMode,
                            onClick = { onSetContinuousMode(true) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("breath_mode_continuous")
                        ) {
                            Text("Flujo continuo /s/", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (breathCompletedCycles >= 3 && breathExhaleBeats < 24) {
                        val nextTarget = (breathExhaleBeats + 2).coerceAtMost(24)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ext.inTune.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ext.inTune.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("breath_progression_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "$breathCompletedCycles ciclos listos · ¿Subir expulsión a ${nextTarget}t?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onAcceptBreathProgression,
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    border = BorderStroke(1.dp, ext.inTune),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("breath_progression_plus2_button")
                                ) {
                                    Text(
                                        text = "+2t",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.inTune,
                                        fontWeight = FontWeight.Bold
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

@Composable
private fun BreathBeatStepper(
    label: String,
    value: Int,
    minVal: Int,
    maxVal: Int,
    onStep: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.lineSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { if (value > minVal) onStep(-1) },
                enabled = value > minVal,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_minus")
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Menos $label", modifier = Modifier.size(16.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = ext.inkSecondary)
                Text(
                    text = "$value",
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = ext.accentAmber,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { if (value < maxVal) onStep(1) },
                enabled = value < maxVal,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_plus")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Más $label", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun BreathPhaseRing(
    exercise: VocalExercise,
    activeSyllable: String,
    isPlaying: Boolean,
    remainingSec: Int,
    breathPhase: BreathPhase,
    breathPhaseBeat: Int,
    breathPhaseTotalBeats: Int,
    fallbackProgress: Float,
    breathInhaleBeats: Int,
    breathHoldBeats: Int,
    breathExhaleBeats: Int,
    breathRestBeats: Int,
    timerFrac: Float,
    ringColor: Color,
    compact: Boolean,
    breathAnimFlow: StateFlow<BreathAnimState>?
) {
    val ext = LocalVocalCorColors.current
    val animState = breathAnimFlow?.collectAsStateWithLifecycle()?.value
    val effectiveProgress = animState?.phaseProgress ?: fallbackProgress
    val isBreathFlow = exercise.id == "breath_flow"
    val pulseTransition = rememberInfiniteTransition(label = "guidedIdleBreath")
    val idleBreath by pulseTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idleBreathScale"
    )
    val phaseTarget = when {
        !isBreathFlow -> if (isPlaying) 0.45f + 0.40f * idleBreath else idleBreath * 0.65f
        breathPhase == BreathPhase.INHALE -> 0.22f + effectiveProgress.coerceIn(0f, 1f) * 0.76f
        breathPhase == BreathPhase.HOLD -> 0.98f
        breathPhase == BreathPhase.EXHALE -> 0.98f - effectiveProgress.coerceIn(0f, 1f) * 0.76f
        breathPhase == BreathPhase.REST -> 0.22f
        else -> idleBreath * 0.60f
    }
    val breathScale by animateFloatAsState(
        targetValue = phaseTarget,
        animationSpec = tween(durationMillis = 120),
        label = "breathRingScale"
    )

    Box(
        modifier = Modifier.size(if (compact) 148.dp else 172.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f - 8f
            val haloR = maxR * (0.44f + breathScale * 0.50f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (breathPhase != BreathPhase.IDLE || isPlaying) 0.26f else 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloR
                ),
                radius = haloR,
                center = center
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.55f),
                radius = maxR * (0.42f + breathScale * 0.44f),
                center = center,
                style = Stroke(width = 2.6f)
            )
            drawCircle(
                color = ext.lineSubtle.copy(alpha = 0.65f),
                radius = maxR,
                center = center,
                style = Stroke(width = 4.5f)
            )
            val arcProgress = if (isBreathFlow && breathPhase != BreathPhase.IDLE) effectiveProgress else timerFrac
            if (arcProgress > 0.01f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * arcProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(center.x - maxR, center.y - maxR),
                    size = Size(maxR * 2f, maxR * 2f),
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isBreathFlow && breathPhase != BreathPhase.IDLE) {
                Text(
                    text = breathPhase.label.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = ringColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$breathPhaseBeat/$breathPhaseTotalBeats",
                    style = NoteHeroStyle.copy(fontSize = 36.sp, lineHeight = 40.sp).tabular(),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (breathPhase == BreathPhase.EXHALE) activeSyllable else "${remainingSec}s",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = ext.accentAmber
                )
            } else {
                Text(
                    text = if (isPlaying && remainingSec > 0) "${remainingSec} s" else "${exercise.defaultGuidedSeconds} s",
                    style = NoteHeroStyle.copy(fontSize = 40.sp, lineHeight = 44.sp).tabular(),
                    color = if (isPlaying) ext.accentAmber else MaterialTheme.colorScheme.onBackground
                )
                if (isBreathFlow) {
                    Text(
                        text = "${breathInhaleBeats}·${breathHoldBeats}·${breathExhaleBeats}·${breathRestBeats}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = ext.inkSecondary
                    )
                }
            }
        }
    }
}
