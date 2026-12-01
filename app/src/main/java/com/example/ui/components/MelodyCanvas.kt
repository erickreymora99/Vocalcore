package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExerciseStyle
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.TuningSystem
import com.example.model.VocalExercise
import com.example.model.VocalRegister
import com.example.ui.CoachSample
import com.example.ui.CuePhase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VocalStageCard(
    exercise: VocalExercise,
    rootMidi: Int,
    shift: Int,
    bpm: Int,
    notation: NoteNotation,
    tuningSystem: TuningSystem,
    cueText: String,
    cuePhase: CuePhase,
    activeSyllable: String,
    beatDotsActive: Int,
    animActive: Boolean,
    currentBeat: Float,
    inSing: Boolean,
    prepProgress: Float,
    coachSamples: List<CoachSample>,
    onRootNoteClick: () -> Unit,
    modifier: Modifier = Modifier,
    sweepMinRoot: Int = 43,
    sweepMaxRoot: Int = 60,
    currentDirection: Int = 1,
    isPlaying: Boolean = false,
    lockPitch: Boolean = false,
    sweepHasReversedDown: Boolean = false,
    activeRegister: VocalRegister = VocalRegister.CHEST_MID,
    bridgeEnabled: Boolean = false,
    onToggleBridge: (() -> Unit)? = null,
    topRightContent: (@Composable () -> Unit)? = null
) {
    val ext = LocalVocalCorColors.current
    val registerTint = when (activeRegister) {
        VocalRegister.CHEST_LOW -> ext.concertMonitorOk
        VocalRegister.CHEST_MID -> ext.concertMonitorPrimary
        VocalRegister.MIXED -> ext.bass
        VocalRegister.PASSAGGIO -> ext.concertMonitorGold
        VocalRegister.HEAD -> ext.mezzo
        VocalRegister.OUT_OF_RANGE -> ext.stop
    }
    val haloColor by animateColorAsState(
        targetValue = when (cuePhase) {
            CuePhase.BREATH -> ext.concertMonitorGold
            CuePhase.SING -> ext.concertMonitorPrimary
            CuePhase.LISTEN -> ext.concertMonitorOk
            CuePhase.IDLE -> registerTint
        },
        animationSpec = tween(260),
        label = "stageHaloColor"
    )
    val haloScale by animateFloatAsState(
        targetValue = when (cuePhase) {
            CuePhase.BREATH -> 1.12f
            CuePhase.SING, CuePhase.LISTEN -> 1.07f
            CuePhase.IDLE -> 1.0f
        },
        animationSpec = tween(260),
        label = "stageHaloScale"
    )

    val stageInf = rememberInfiniteTransition(label = "stageHarmonicMotion")
    val pulsePhase by stageInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying || cuePhase != CuePhase.IDLE) 1400 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseWavePhase"
    )
    val wavePhase by stageInf.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying || cuePhase != CuePhase.IDLE) 2600 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stageWavePhase"
    )
    val breathOsc by stageInf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stageEqOsc"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vocal_stage_card"),
        shape = RoundedCornerShape(24.dp),
        color = ext.concertMonitorBg,
        border = BorderStroke(1.dp, haloColor.copy(alpha = if (isPlaying) 0.42f else 0.22f)),
        tonalElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Animated Concert Hall Ambient Aurora & Acoustic Wave Ribbons
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            haloColor.copy(alpha = if (cuePhase == CuePhase.IDLE) 0.16f else 0.28f),
                            ext.concertMonitorBg
                        ),
                        center = Offset(w * 0.28f, h * 0.26f),
                        radius = w * 0.95f
                    )
                )

                val waveAmpBase = if (isPlaying || cuePhase != CuePhase.IDLE) 11f else 5.5f
                for (layer in 0..1) {
                    val path = Path()
                    val baseY = h * (0.28f + layer * 0.09f)
                    val amp = waveAmpBase * (1f + layer * 0.35f)
                    val freq = if (layer == 0) 2.2f else 3.1f
                    var x = 0f
                    while (x <= w) {
                        val norm = x / w
                        val y = baseY + sin(norm * freq * 2f * PI.toFloat() + wavePhase + layer * 1.3f) * amp
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 10f
                    }
                    drawPath(
                        path = path,
                        color = (if (layer == 0) haloColor else ext.concertMonitorGold)
                            .copy(alpha = if (isPlaying) 0.20f else 0.09f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Top Meta Row: Tonal Root Pill + Register/Bridge Chip + Timbre Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onRootNoteClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stage_root_picker_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = ext.concertMonitorPrimary.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, ext.concertMonitorPrimary.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = NoteHelper.noteName(rootMidi + shift, notation),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ext.concertMonitorInk
                                )
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Elegir tonalidad inicial",
                                    tint = ext.concertMonitorPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (onToggleBridge != null) {
                            Surface(
                                onClick = onToggleBridge,
                                shape = RoundedCornerShape(12.dp),
                                color = if (bridgeEnabled) ext.concertMonitorGold.copy(alpha = 0.20f) else ext.concertMonitorElevated.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    1.dp,
                                    if (bridgeEnabled) ext.concertMonitorGold.copy(alpha = 0.65f) else ext.concertMonitorOutline
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("stage_bridge_toggle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (bridgeEnabled) ext.concertMonitorGold else registerTint)
                                    )
                                    Text(
                                        text = if (bridgeEnabled) "+ Puente" else activeRegister.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (bridgeEnabled) ext.concertMonitorGold else ext.concertMonitorInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (topRightContent != null) {
                        topRightContent()
                    } else {
                        val tuningShort = if (tuningSystem == TuningSystem.JUST) " · Justa" else ""
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.concertMonitorElevated,
                            border = BorderStroke(1.dp, ext.concertMonitorOutline)
                        ) {
                            Text(
                                text = "$bpm BPM · ${exercise.style.label}$tuningShort",
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = ext.concertMonitorMuted
                            )
                        }
                    }
                }

                // Central Resonance Halo with Radial Equalizer Petals + Live Cue Headline
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier.size(74.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val eqActive = isPlaying || cuePhase != CuePhase.IDLE
                            val tickCount = 24
                            val innerR = size.minDimension * 0.36f
                            for (i in 0 until tickCount) {
                                val angle = (i.toFloat() / tickCount) * 2f * PI.toFloat()
                                val barAmp = if (eqActive) {
                                    4f + 6.5f * abs(sin(wavePhase * 1.4f + i * 0.65f + breathOsc))
                                } else {
                                    2.5f + 1.5f * abs(sin(wavePhase + i * 0.5f))
                                }
                                val sx = cx + cos(angle) * innerR
                                val sy = cy + sin(angle) * innerR
                                val ex = cx + cos(angle) * (innerR + barAmp)
                                val ey = cy + sin(angle) * (innerR + barAmp)
                                drawLine(
                                    color = haloColor.copy(alpha = if (eqActive) 0.72f else 0.32f),
                                    start = Offset(sx, sy),
                                    end = Offset(ex, ey),
                                    strokeWidth = 2.4f,
                                    cap = StrokeCap.Round
                                )
                            }
                            if (eqActive) {
                                drawCircle(
                                    color = haloColor.copy(alpha = (1f - pulsePhase) * 0.45f),
                                    radius = size.minDimension * (0.34f + pulsePhase * 0.16f),
                                    style = Stroke(width = 2.2f)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            haloColor.copy(alpha = 0.36f),
                                            haloColor.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                                .border(2.dp, haloColor, CircleShape)
                        )
                        Text(
                            text = activeSyllable.take(4),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (cuePhase == CuePhase.IDLE) ext.concertMonitorInk else haloColor
                            )
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = cueText,
                            style = MaterialTheme.typography.titleLarge,
                            color = ext.concertMonitorInk
                        )
                        val tuningShort = if (tuningSystem == TuningSystem.JUST) " · Justa" else ""
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "«$activeSyllable» · ${activeRegister.label}$tuningShort",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cuePhase == CuePhase.IDLE) ext.concertMonitorMuted else haloColor.copy(alpha = 0.92f)
                            )
                            if (beatDotsActive >= 0) {
                                Spacer(Modifier.width(2.dp))
                                repeat(2) { idx ->
                                    val active = idx <= beatDotsActive
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (active) ext.concertMonitorGold else ext.concertMonitorOutline)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Vocal Compass / Warm-Up Arch Indicator
                VocalCompassBar(
                    rootMidi = rootMidi,
                    shift = shift,
                    minRoot = sweepMinRoot,
                    maxRoot = sweepMaxRoot,
                    currentDirection = currentDirection,
                    lockPitch = lockPitch,
                    isPlaying = isPlaying,
                    hasReversedDown = sweepHasReversedDown,
                    notation = notation
                )

                // 5-Line Dark Acoustic Stave Canvas with Traveling Luminous Comet
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.concertMonitorElevated.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ext.concertMonitorOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MelodyCanvasContent(
                        exercise = exercise,
                        rootMidi = rootMidi,
                        shift = shift,
                        notation = notation,
                        animActive = animActive,
                        currentBeat = currentBeat,
                        inSing = inSing,
                        prepProgress = prepProgress,
                        coachSamples = coachSamples,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("melody_canvas")
                    )
                }
            }
        }
    }
}

@Composable
private fun VocalCompassBar(
    rootMidi: Int,
    shift: Int,
    minRoot: Int,
    maxRoot: Int,
    currentDirection: Int,
    lockPitch: Boolean,
    isPlaying: Boolean,
    hasReversedDown: Boolean,
    notation: NoteNotation
) {
    val ext = LocalVocalCorColors.current
    val safeMin = minRoot.coerceAtMost(maxRoot)
    val safeMax = maxRoot.coerceAtLeast(safeMin + 1)
    val progress = ((rootMidi - safeMin).toFloat() / (safeMax - safeMin).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(260),
        label = "compassProgress"
    )
    val dirColor by animateColorAsState(
        targetValue = when {
            lockPitch -> ext.concertMonitorGold
            currentDirection < 0 -> ext.concertMonitorOk
            else -> ext.concertMonitorPrimary
        },
        animationSpec = tween(220),
        label = "compassDirColor"
    )
    val dirLabel = when {
        lockPitch -> "Tono fijo"
        currentDirection < 0 -> if (hasReversedDown) "Bajando a graves" else "Descenso"
        isPlaying -> "Subiendo"
        else -> "Sube y baja"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ext.concertMonitorElevated.copy(alpha = 0.58f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Grave ${NoteHelper.noteName(safeMin + shift, notation)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = ext.concertMonitorMuted
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = when {
                        lockPitch -> Icons.Filled.Lock
                        currentDirection < 0 -> Icons.Filled.ArrowDownward
                        else -> Icons.Filled.ArrowUpward
                    },
                    contentDescription = null,
                    tint = dirColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = dirLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = dirColor
                )
            }

            Text(
                text = "Agudo ${NoteHelper.noteName(safeMax + shift, notation)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = ext.concertMonitorMuted
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val midY = size.height / 2f
            drawLine(
                color = ext.concertMonitorOutline,
                start = Offset(4f, midY),
                end = Offset(size.width - 4f, midY),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            val thumbX = 6f + (size.width - 12f) * animatedProgress
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(ext.concertMonitorOk.copy(alpha = 0.72f), dirColor)
                ),
                start = Offset(4f, midY),
                end = Offset(thumbX, midY),
                strokeWidth = 4.8f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = dirColor.copy(alpha = 0.34f),
                radius = 8f,
                center = Offset(thumbX, midY)
            )
            drawCircle(
                color = dirColor,
                radius = 4.6f,
                center = Offset(thumbX, midY)
            )
        }
    }
}

@Composable
fun MelodyCanvasContent(
    exercise: VocalExercise,
    rootMidi: Int,
    shift: Int,
    notation: NoteNotation,
    animActive: Boolean,
    currentBeat: Float,
    inSing: Boolean,
    prepProgress: Float,
    coachSamples: List<CoachSample>,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val primary = ext.concertMonitorPrimary
    val secondary = ext.concertMonitorGold
    val okColor = ext.concertMonitorOk
    val staveLineColor = ext.concertMonitorOutline
    val labelColor = ext.concertMonitorMuted
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topPad = 36f
        val bottomPad = 24f
        val drawH = (h - topPad - bottomPad).coerceAtLeast(24f)

        val minOff = exercise.minOffset
        val maxOff = exercise.maxOffset
        val span = (maxOff - minOff).coerceAtLeast(1)
        val totalB = exercise.totalBeats.coerceAtLeast(1f)

        fun yFor(offset: Float): Float {
            val norm = (offset - minOff) / span.toFloat()
            return topPad + drawH * (1f - norm)
        }

        // Crisp architectural 5-line stave on dark monitor
        for (g in 0..4) {
            val gy = topPad + drawH * (g / 4f)
            drawLine(
                color = staveLineColor.copy(alpha = if (g % 2 == 0) 0.85f else 0.40f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1.25f,
                pathEffect = if (g % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(6f, 8f)) else null
            )
        }

        if (animActive && currentBeat < 0f) {
            drawRoundRect(
                color = ext.concertMonitorElevated,
                topLeft = Offset(0f, h - 5f),
                size = Size(w, 4.5f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = secondary,
                topLeft = Offset(0f, h - 5f),
                size = Size(w * prepProgress.coerceIn(0f, 1f), 4.5f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }

        data class EvPt(
            val xStart: Float,
            val xEnd: Float,
            val xMid: Float,
            val y: Float,
            val startBeat: Float,
            val endBeat: Float,
            val note: Int,
            val syllable: String
        )

        val pts = mutableListOf<EvPt>()
        var accB = 0f
        for (ev in exercise.events) {
            val n = ev.notes.first()
            val xs = (accB / totalB) * w
            val xe = ((accB + ev.beats) / totalB) * w
            val xm = (xs + xe) / 2f
            pts.add(EvPt(xs, xe, xm, yFor(n.toFloat()), accB, accB + ev.beats, n, ev.syllable))
            accB += ev.beats
        }

        if (exercise.style == ExerciseStyle.STACCATO) {
            pts.forEach { p ->
                val active = animActive && currentBeat >= p.startBeat && currentBeat < p.endBeat
                val past = animActive && currentBeat >= p.endBeat
                val r = if (active) 11f else 7.5f
                val c = when {
                    active -> secondary
                    past -> primary
                    else -> primary.copy(alpha = 0.65f)
                }
                if (active) {
                    drawCircle(color = secondary.copy(alpha = 0.30f), radius = 22f, center = Offset(p.xMid, p.y))
                }
                drawCircle(color = c, radius = r, center = Offset(p.xMid, p.y))
                drawSyllable(textMeasurer, p.syllable, p.xMid, h - 18f, active, ext.concertMonitorInk, labelColor)
            }
        } else {
            val fullPath = Path()
            pts.forEachIndexed { idx, p ->
                if (idx == 0) {
                    fullPath.moveTo(p.xStart + 4f, p.y)
                } else {
                    val prev = pts[idx - 1]
                    val cx = (prev.xMid + p.xMid) / 2f
                    fullPath.cubicTo(cx, prev.y, cx, p.y, p.xMid, p.y)
                }
                if (idx == pts.lastIndex) {
                    fullPath.lineTo(p.xEnd - 4f, p.y)
                }
            }

            val fillPath = Path().apply {
                addPath(fullPath)
                lineTo(w - 4f, topPad + drawH)
                lineTo(4f, topPad + drawH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent),
                    startY = topPad,
                    endY = topPad + drawH
                )
            )

            // Outer soft glow behind spline + crisp harmonic line
            drawPath(
                path = fullPath,
                color = primary.copy(alpha = 0.16f),
                style = Stroke(width = 11f, cap = StrokeCap.Round)
            )
            drawPath(
                path = fullPath,
                color = primary.copy(alpha = 0.52f),
                style = Stroke(width = 4.2f, cap = StrokeCap.Round)
            )

            pts.forEach { p ->
                val active = animActive && currentBeat >= p.startBeat && currentBeat < p.endBeat
                val past = animActive && currentBeat >= p.endBeat
                val barColor = when {
                    active -> if (inSing) okColor else secondary
                    past -> primary
                    else -> primary.copy(alpha = 0.72f)
                }
                drawLine(
                    color = barColor,
                    start = Offset(p.xStart + 6f, p.y),
                    end = Offset(p.xEnd - 6f, p.y),
                    strokeWidth = if (active) 7f else 4.2f,
                    cap = StrokeCap.Round
                )
                if (active) {
                    drawCircle(
                        color = barColor.copy(alpha = 0.30f),
                        radius = 19f,
                        center = Offset(p.xMid, p.y)
                    )
                }
                drawCircle(
                    color = barColor,
                    radius = if (active) 7.5f else 4.6f,
                    center = Offset(p.xMid, p.y)
                )
                drawSyllable(textMeasurer, p.syllable, p.xMid, h - 18f, active, ext.concertMonitorInk, labelColor)
            }
        }

        // Luminous Playhead Beam + Melodic Comet Orb riding along the active note
        if (animActive && currentBeat >= 0f && currentBeat <= totalB) {
            val px = (currentBeat / totalB).coerceIn(0f, 1f) * w
            val beamColor = if (inSing) okColor else secondary
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, beamColor.copy(alpha = 0.85f), Color.Transparent),
                    startY = topPad - 8f,
                    endY = topPad + drawH + 8f
                ),
                start = Offset(px, topPad - 6f),
                end = Offset(px, topPad + drawH + 4f),
                strokeWidth = 3.2f
            )
            val activePt = pts.firstOrNull { currentBeat >= it.startBeat && currentBeat < it.endBeat } ?: pts.lastOrNull()
            if (activePt != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(beamColor.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(px, activePt.y),
                        radius = 28f
                    ),
                    radius = 28f,
                    center = Offset(px, activePt.y)
                )
                drawCircle(
                    color = ext.concertMonitorInk,
                    radius = 5.5f,
                    center = Offset(px, activePt.y)
                )
            }
        }

        if (coachSamples.isNotEmpty()) {
            coachSamples.forEach { sample ->
                val sx = (sample.beat / totalB).coerceIn(0f, 1f) * w
                val sy = yFor(sample.relOffset.coerceIn(minOff - 2f, maxOff + 2f))
                val dotColor = when {
                    abs(sample.diffSemitones) <= 0.35f -> okColor
                    abs(sample.diffSemitones) <= 1.2f -> secondary
                    else -> ext.stop
                }
                drawCircle(color = dotColor, radius = 4.6f, center = Offset(sx, sy))
            }
        }

        val startNote = NoteHelper.noteName(rootMidi + shift + exercise.events.first().notes.first(), notation)
        val peakNote = NoteHelper.noteName(rootMidi + shift + maxOff, notation)
        val rangeText = if (startNote == peakNote) startNote else "$startNote → ↑$peakNote"
        val rangeMeasure = textMeasurer.measure(
            text = rangeText,
            style = TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = ext.concertMonitorGold
            )
        )
        drawRoundRect(
            color = ext.concertMonitorGold.copy(alpha = 0.14f),
            topLeft = Offset(0f, 1f),
            size = Size(rangeMeasure.size.width + 16f, rangeMeasure.size.height + 6f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawText(
            textLayoutResult = rangeMeasure,
            topLeft = Offset(8f, 4f)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSyllable(
    measurer: TextMeasurer,
    syllable: String,
    centerX: Float,
    topY: Float,
    active: Boolean,
    activeColor: Color,
    mutedColor: Color
) {
    val result = measurer.measure(
        text = syllable,
        style = TextStyle(
            fontFamily = PlusJakartaFontFamily,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (active) activeColor else mutedColor
        )
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            x = (centerX - result.size.width / 2f).coerceIn(0f, (size.width - result.size.width).coerceAtLeast(0f)),
            y = topY
        )
    )
}
