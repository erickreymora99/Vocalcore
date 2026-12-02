package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BreathPhase
import com.example.model.ExerciseStyle
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.PassaggioZone
import com.example.model.TuningSystem
import com.example.model.VocalExercise
import com.example.model.VocalRegister
import com.example.model.VowelIpaPreference
import com.example.ui.CoachSample
import com.example.ui.CuePhase
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.NoteHeroStyle
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.directionalBorder
import com.example.ui.theme.tabular
import kotlin.math.abs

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
    topRightContent: (@Composable () -> Unit)? = null,
    ipaPreference: VowelIpaPreference = VowelIpaPreference.PURE_ES,
    allowVowelMod: Boolean = false,
    guidedRemainingSec: Int = 0,
    guidedTotalSec: Int = 0,
    soundLevel: Float = 0f,
    beatDotsTotal: Int = 2,
    compassPassaggioZone: PassaggioZone? = null,
    breathPhase: BreathPhase = BreathPhase.IDLE,
    breathPhaseBeat: Int = 0,
    breathPhaseTotalBeats: Int = 4,
    breathPhaseProgress: Float = 0f,
    breathInhaleBeats: Int = 4,
    breathHoldBeats: Int = 2,
    breathExhaleBeats: Int = 4,
    breathRestBeats: Int = 2,
    breathContinuousMode: Boolean = false,
    onSetInhaleBeats: (Int) -> Unit = {},
    onSetHoldBeats: (Int) -> Unit = {},
    onSetExhaleBeats: (Int) -> Unit = {},
    onSetRestBeats: (Int) -> Unit = {},
    onSetContinuousMode: (Boolean) -> Unit = {},
    onApplyBreathPreset: (Int, Int, Int, Int) -> Unit = { _, _, _, _ -> }
) {
    val ext = LocalVocalCorColors.current
    val isSounding = isPlaying || cuePhase == CuePhase.SING || cuePhase == CuePhase.LISTEN
    val reactiveLevel by animateFloatAsState(
        targetValue = if (isSounding) soundLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(90),
        label = "stageSoundLevel"
    )
    val noteDisplayColor by animateColorAsState(
        targetValue = if (isSounding && !exercise.isGuidedOnly) ext.accentAmber else MaterialTheme.colorScheme.onBackground,
        animationSpec = tween(220),
        label = "heroNoteColor"
    )

    val currentEvent = if (animActive && currentBeat >= 0f) {
        var acc = 0f
        exercise.events.firstOrNull { ev ->
            val hit = currentBeat >= acc && currentBeat < acc + ev.beats
            acc += ev.beats
            hit
        } ?: exercise.events.firstOrNull()
    } else {
        exercise.events.firstOrNull { it.syllable == activeSyllable } ?: exercise.events.firstOrNull()
    }

    val abovePassaggio = activeRegister == VocalRegister.PASSAGGIO || activeRegister == VocalRegister.HEAD
    val vowelDisplay = currentEvent?.displayVowel(allowVowelMod, abovePassaggio) ?: activeSyllable
    val ipaDisplay = currentEvent?.displayIpa(ipaPreference).orEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vocal_stage_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = directionalBorder(accentColor = if (isSounding) ext.accentAmber.copy(alpha = 0.55f) else null)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Fila superior: Tonalidad + Registro/+Puente + Timbre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!exercise.isGuidedOnly) {
                        Surface(
                            onClick = onRootNoteClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stage_root_picker_button"),
                            shape = RoundedCornerShape(8.dp),
                            color = ext.surfaceHigh,
                            border = BorderStroke(1.dp, ext.lineSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = NoteHelper.noteName(rootMidi + shift, notation),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SerifFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Elegir tonalidad inicial",
                                    tint = ext.inkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (onToggleBridge != null && !exercise.isGuidedOnly) {
                        Surface(
                            onClick = onToggleBridge,
                            shape = RoundedCornerShape(8.dp),
                            color = if (bridgeEnabled) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (bridgeEnabled) ext.accentAmber else ext.lineSubtle
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stage_bridge_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (bridgeEnabled) "+ Puente" else activeRegister.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (bridgeEnabled) ext.accentAmber else ext.inkSecondary,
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
                    Text(
                        text = "$bpm ppm · ${exercise.style.label}$tuningShort",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = ext.inkSecondary
                    )
                }
            }

            if (exercise.isGuidedOnly) {
                // Fases 1 y 2: vista guiada limpia con respiración ajustable y temporizador real
                BreathGuidedPanel(
                    exercise = exercise,
                    cueText = cueText,
                    activeSyllable = activeSyllable,
                    beatDotsActive = beatDotsActive,
                    isPlaying = isPlaying,
                    remainingSec = guidedRemainingSec,
                    totalSec = guidedTotalSec,
                    breathPhase = breathPhase,
                    breathPhaseBeat = breathPhaseBeat,
                    breathPhaseTotalBeats = breathPhaseTotalBeats,
                    breathPhaseProgress = breathPhaseProgress,
                    breathInhaleBeats = breathInhaleBeats,
                    breathHoldBeats = breathHoldBeats,
                    breathExhaleBeats = breathExhaleBeats,
                    breathRestBeats = breathRestBeats,
                    breathContinuousMode = breathContinuousMode,
                    onSetInhaleBeats = onSetInhaleBeats,
                    onSetHoldBeats = onSetHoldBeats,
                    onSetExhaleBeats = onSetExhaleBeats,
                    onSetRestBeats = onSetRestBeats,
                    onSetContinuousMode = onSetContinuousMode,
                    onApplyBreathPreset = onApplyBreathPreset
                )
            } else {
                // Centro protagonista de partitura: Nota 64.sp Serif Bold + Vocal grande + AFI + Subtítulo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val heroNote = NoteHelper.noteName(rootMidi + shift, notation)
                        AnimatedContent(
                            targetState = heroNote,
                            transitionSpec = {
                                (fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 5 })
                                    .togetherWith(fadeOut(tween(120)))
                            },
                            label = "heroNoteAnim"
                        ) { noteText ->
                            Text(
                                text = noteText,
                                style = NoteHeroStyle,
                                color = noteDisplayColor,
                                maxLines = 1
                            )
                        }
                        val tuningShort = if (tuningSystem == TuningSystem.JUST) " · Justa" else ""
                        Text(
                            text = "$bpm ppm · ${exercise.style.label} · ${exercise.dynamicMarking}$tuningShort",
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = ext.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = cueText,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                            )
                            if (beatDotsActive >= 0) {
                                val dotCount = beatDotsTotal.coerceIn(1, 4)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    repeat(dotCount) { idx ->
                                        val isCurrent = idx == beatDotsActive
                                        val isDoneOrCurrent = idx <= beatDotsActive
                                        val dotScale by animateFloatAsState(
                                            targetValue = if (isCurrent) 1.42f else 1f,
                                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                            label = "beatDotScale$idx"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .scale(dotScale)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isCurrent -> ext.accentAmber
                                                        isDoneOrCurrent -> ext.accentAmber.copy(alpha = 0.55f)
                                                        else -> ext.lineSubtle
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Vocal grande + AFI discreto
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSounding) ext.accentAmber.copy(alpha = 0.12f + reactiveLevel * 0.08f) else ext.surfaceHigh,
                        border = BorderStroke(
                            width = if (isSounding) (1.dp + (reactiveLevel * 1.2f).dp) else 1.dp,
                            color = if (isSounding) ext.accentAmber.copy(alpha = 0.72f + reactiveLevel * 0.28f) else ext.lineSubtle
                        )
                    ) {
                        AnimatedContent(
                            targetState = vowelDisplay to ipaDisplay,
                            transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
                            label = "vowelBadgeAnim"
                        ) { (vow, ipa) ->
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = vow,
                                    style = TextStyle(
                                        fontFamily = SerifFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 34.sp,
                                        lineHeight = 38.sp
                                    ),
                                    color = if (isSounding) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                )
                                if (ipa.isNotEmpty()) {
                                    Text(
                                        text = ipa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ext.inkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Brújula de recorrido vocal con bandas de pasaje
                VocalCompassBar(
                    rootMidi = rootMidi,
                    shift = shift,
                    minRoot = sweepMinRoot,
                    maxRoot = sweepMaxRoot,
                    currentDirection = currentDirection,
                    lockPitch = lockPitch,
                    isPlaying = isPlaying,
                    hasReversedDown = sweepHasReversedDown,
                    notation = notation,
                    passaggioZone = compassPassaggioZone
                )

                // Contorno melódico sobre pentagrama limpio de 5 líneas
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.surfaceHigh.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, ext.lineSubtle),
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
                        isPlaying = isPlaying,
                        soundLevel = reactiveLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp)
                            .height(172.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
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
    notation: NoteNotation,
    passaggioZone: PassaggioZone? = null
) {
    val ext = LocalVocalCorColors.current
    val safeMin = minRoot.coerceAtMost(maxRoot)
    val safeMax = maxRoot.coerceAtLeast(safeMin + 1)
    val progress = ((rootMidi - safeMin).toFloat() / (safeMax - safeMin).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(240),
        label = "compassProgress"
    )
    val indicatorColor = if (isPlaying) ext.accentAmber else MaterialTheme.colorScheme.onSurface
    val dirLabel = when {
        lockPitch -> "Tono fijo"
        currentDirection < 0 -> if (hasReversedDown) "Descendiendo a graves" else "Descenso"
        isPlaying -> "Subiendo"
        else -> "Sube y baja"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ext.surfaceHigh.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Grave ${NoteHelper.noteName(safeMin + shift, notation)}",
                style = MaterialTheme.typography.labelMedium,
                color = ext.inkSecondary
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
                    tint = indicatorColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = dirLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = indicatorColor
                )
            }

            Text(
                text = "Agudo ${NoteHelper.noteName(safeMax + shift, notation)}",
                style = MaterialTheme.typography.labelMedium,
                color = ext.inkSecondary
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val midY = size.height / 2f
            val trackStart = 6f
            val trackSpan = (size.width - 12f).coerceAtLeast(1f)

            drawLine(
                color = ext.lineSubtle,
                start = Offset(trackStart, midY),
                end = Offset(trackStart + trackSpan, midY),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )

            // Franja translúcida de zona de pasaje dentro del recorrido activo
            if (passaggioZone != null) {
                val p1Root = passaggioZone.firstPassaggioMidi - shift
                val p2Root = passaggioZone.secondPassaggioMidi - shift
                val pLo = ((p1Root - safeMin).toFloat() / (safeMax - safeMin).toFloat()).coerceIn(0f, 1f)
                val pHi = ((p2Root - safeMin).toFloat() / (safeMax - safeMin).toFloat()).coerceIn(0f, 1f)
                if (pHi > pLo) {
                    val xLo = trackStart + trackSpan * pLo
                    val xHi = trackStart + trackSpan * pHi
                    drawRoundRect(
                        color = ext.accentAmber.copy(alpha = 0.24f),
                        topLeft = Offset(xLo, midY - 5f),
                        size = Size((xHi - xLo).coerceAtLeast(4f), 10f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(
                        color = ext.accentAmber.copy(alpha = 0.65f),
                        start = Offset(xLo, midY - 6f),
                        end = Offset(xLo, midY + 6f),
                        strokeWidth = 1.6f
                    )
                    drawLine(
                        color = ext.accentAmber.copy(alpha = 0.65f),
                        start = Offset(xHi, midY - 6f),
                        end = Offset(xHi, midY + 6f),
                        strokeWidth = 1.6f
                    )
                }
            }

            val thumbX = trackStart + trackSpan * animatedProgress
            drawLine(
                color = indicatorColor.copy(alpha = 0.78f),
                start = Offset(trackStart, midY),
                end = Offset(thumbX, midY),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = indicatorColor,
                radius = 5.5f,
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
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    soundLevel: Float = 0f
) {
    val ext = LocalVocalCorColors.current
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkMuted = ext.inkSecondary
    val staveLineColor = ext.lineSubtle
    val activeAccent = ext.accentAmber
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topPad = 32f
        val bottomPad = 26f
        val drawH = (h - topPad - bottomPad).coerceAtLeast(24f)

        val minOff = exercise.minOffset
        val maxOff = exercise.maxOffset
        val span = (maxOff - minOff).coerceAtLeast(1)
        val totalB = exercise.totalBeats.coerceAtLeast(1f)

        fun yFor(offset: Float): Float {
            if (maxOff == minOff) return topPad + drawH / 2f
            val norm = (offset - minOff) / span.toFloat()
            return topPad + drawH * (1f - norm)
        }

        // Cinco líneas finas de pentagrama limpio (sin rellenos neón)
        for (g in 0..4) {
            val gy = topPad + drawH * (g / 4f)
            drawLine(
                color = staveLineColor.copy(alpha = if (g % 2 == 0) 0.9f else 0.45f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1.2f,
                pathEffect = if (g % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(6f, 8f)) else null
            )
        }

        if (animActive && currentBeat < 0f) {
            drawRoundRect(
                color = ext.lineSubtle,
                topLeft = Offset(0f, h - 5f),
                size = Size(w, 4f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = activeAccent,
                topLeft = Offset(0f, h - 5f),
                size = Size(w * prepProgress.coerceIn(0f, 1f), 4f),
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

        val midStaffY = topPad + drawH / 2f
        val cursorPx = if (animActive && currentBeat >= 0f) {
            (currentBeat / totalB).coerceIn(0f, 1f) * w
        } else 0f

        if (exercise.style == ExerciseStyle.STACCATO) {
            pts.forEach { p ->
                val active = animActive && currentBeat >= p.startBeat && currentBeat < p.endBeat
                val past = animActive && currentBeat >= p.endBeat
                val rx = if (active) 9.8f else 7.2f
                val ry = rx * 0.68f
                val c = when {
                    active -> activeAccent
                    past -> inkPrimary
                    else -> inkPrimary.copy(alpha = 0.58f)
                }
                if (active) {
                    drawCircle(color = activeAccent.copy(alpha = 0.24f), radius = 19f, center = Offset(p.xMid, p.y))
                }
                val stemUp = p.y >= midStaffY
                val stemX = if (stemUp) p.xMid + rx * 0.82f else p.xMid - rx * 0.82f
                val stemEndY = if (stemUp) p.y - 24f else p.y + 24f
                drawLine(
                    color = c.copy(alpha = if (active) 0.95f else 0.65f),
                    start = Offset(stemX, p.y),
                    end = Offset(stemX, stemEndY),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
                rotate(degrees = -18f, pivot = Offset(p.xMid, p.y)) {
                    drawOval(
                        color = c,
                        topLeft = Offset(p.xMid - rx, p.y - ry),
                        size = Size(rx * 2f, ry * 2f)
                    )
                }
                // Punto de staccato
                val dotY = if (stemUp) p.y + ry + 6f else p.y - ry - 6f
                drawCircle(color = c, radius = 2.6f, center = Offset(p.xMid, dotY))
                drawSyllable(textMeasurer, p.syllable, p.xMid, h - 20f, active, activeAccent, inkMuted)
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

            // Contorno melódico base en tinta suave
            drawPath(
                path = fullPath,
                color = inkPrimary.copy(alpha = 0.28f),
                style = Stroke(width = 2.8f, cap = StrokeCap.Round)
            )

            // Estela de tinta progresiva recortada hasta el cursor
            if (animActive && currentBeat >= 0f && pts.isNotEmpty() && cursorPx > 1f) {
                val fillPath = Path().apply {
                    addPath(fullPath)
                    lineTo(pts.last().xEnd - 4f, topPad + drawH + 4f)
                    lineTo(pts.first().xStart + 4f, topPad + drawH + 4f)
                    close()
                }
                clipRect(left = 0f, top = 0f, right = cursorPx, bottom = h) {
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(activeAccent.copy(alpha = 0.16f), Color.Transparent),
                            startY = topPad,
                            endY = topPad + drawH
                        )
                    )
                    drawPath(
                        path = fullPath,
                        color = activeAccent.copy(alpha = 0.85f),
                        style = Stroke(width = 3.6f, cap = StrokeCap.Round)
                    )
                }
            }

            pts.forEach { p ->
                val active = animActive && currentBeat >= p.startBeat && currentBeat < p.endBeat
                val past = animActive && currentBeat >= p.endBeat
                val barColor = when {
                    active -> activeAccent
                    past -> inkPrimary
                    else -> inkPrimary.copy(alpha = 0.65f)
                }
                drawLine(
                    color = barColor.copy(alpha = if (active) 0.88f else 0.45f),
                    start = Offset(p.xStart + 6f, p.y),
                    end = Offset(p.xEnd - 6f, p.y),
                    strokeWidth = if (active) 5.5f else 2.6f,
                    cap = StrokeCap.Round
                )
                if (active) {
                    drawCircle(
                        color = activeAccent.copy(alpha = 0.22f),
                        radius = 17f,
                        center = Offset(p.xMid, p.y)
                    )
                }
                val rx = if (active) 8.6f else 6.0f
                val ry = rx * 0.68f
                val stemUp = p.y >= midStaffY
                val stemX = if (stemUp) p.xMid + rx * 0.82f else p.xMid - rx * 0.82f
                val stemEndY = if (stemUp) p.y - 20f else p.y + 20f
                drawLine(
                    color = barColor.copy(alpha = if (active) 0.92f else 0.48f),
                    start = Offset(stemX, p.y),
                    end = Offset(stemX, stemEndY),
                    strokeWidth = 1.7f,
                    cap = StrokeCap.Round
                )
                rotate(degrees = -18f, pivot = Offset(p.xMid, p.y)) {
                    drawOval(
                        color = barColor,
                        topLeft = Offset(p.xMid - rx, p.y - ry),
                        size = Size(rx * 2f, ry * 2f)
                    )
                }
                drawSyllable(textMeasurer, p.syllable, p.xMid, h - 20f, active, activeAccent, inkMuted)
            }
        }

        // Cursor de lectura con pulso discreto solo al sonar
        if (animActive && currentBeat >= 0f && currentBeat <= totalB) {
            val px = (currentBeat / totalB).coerceIn(0f, 1f) * w
            val cursorColor = if (inSing) ext.inTune else activeAccent
            drawLine(
                color = cursorColor.copy(alpha = 0.72f),
                start = Offset(px, topPad - 6f),
                end = Offset(px, topPad + drawH + 4f),
                strokeWidth = 2.4f
            )
            val activePt = pts.firstOrNull { currentBeat >= it.startBeat && currentBeat < it.endBeat } ?: pts.lastOrNull()
            if (activePt != null) {
                val pulse = soundLevel.coerceIn(0f, 1f)
                if (pulse > 0.05f) {
                    drawCircle(
                        color = cursorColor.copy(alpha = 0.22f * pulse),
                        radius = 10f + pulse * 8f,
                        center = Offset(px, activePt.y)
                    )
                }
                drawCircle(
                    color = cursorColor,
                    radius = 5.5f + pulse * 1.5f,
                    center = Offset(px, activePt.y)
                )
            }
        }

        if (coachSamples.isNotEmpty()) {
            coachSamples.forEach { sample ->
                val sx = (sample.beat / totalB).coerceIn(0f, 1f) * w
                val sy = yFor(sample.relOffset.coerceIn(minOff - 2f, maxOff + 2f))
                val dotColor = when {
                    abs(sample.diffSemitones) <= 0.35f -> ext.inTune
                    abs(sample.diffSemitones) <= 1.2f -> activeAccent
                    else -> ext.outOfTune
                }
                drawCircle(color = dotColor, radius = 4.2f, center = Offset(sx, sy))
            }
        }

        // Etiqueta discreta de ámbito en tipografía Sans >= 12.sp (sin monoespaciada)
        val startNote = NoteHelper.noteName(rootMidi + shift + exercise.events.first().notes.first(), notation)
        val peakNote = NoteHelper.noteName(rootMidi + shift + maxOff, notation)
        val rangeText = if (startNote == peakNote) startNote else "$startNote → ↑$peakNote"
        val rangeMeasure = textMeasurer.measure(
            text = rangeText,
            style = TextStyle(
                fontFamily = SansFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPlaying) activeAccent else inkMuted
            )
        )
        drawText(
            textLayoutResult = rangeMeasure,
            topLeft = Offset(2f, 2f)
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
            fontFamily = SansFontFamily,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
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
