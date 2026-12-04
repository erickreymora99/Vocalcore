package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.VoicePart
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.directionalBorder
import kotlinx.coroutines.launch

@Composable
fun PianoKeyboard(
    voices: List<VoicePart>,
    satbEnabled: List<Boolean>,
    rootMidi: Int,
    activeShift: Int,
    exerciseNoteOffsets: Set<Int>,
    notation: NoteNotation,
    litNotes: Set<Int>,
    heldKeys: Set<Int>,
    bridgeEnabled: Boolean,
    isDirectorView: Boolean,
    onKeyDown: (String, Int) -> Unit,
    onKeyUp: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
    showHeaderTitle: Boolean = true
) {
    val ext = LocalVocalCorColors.current
    val whiteKeyWidth = 40.dp
    val whiteKeyHeight = 132.dp
    val blackKeyWidth = 24.dp
    val blackKeyHeight = 80.dp

    val whiteMidis = remember {
        (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { !NoteHelper.isBlackKey(it) }
    }
    val blackMidis = remember {
        (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { NoteHelper.isBlackKey(it) }
    }
    val whiteIndexByMidi = remember { whiteMidis.withIndex().associate { it.value to it.index } }
    val totalWidth: Dp = whiteKeyWidth * whiteMidis.size

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val whiteKeyPx = with(density) { whiteKeyWidth.toPx() }
    val blackKeyHalfPx = with(density) { (blackKeyWidth / 2f).toPx() }
    val blackKeyHeightPx = with(density) { blackKeyHeight.toPx() }

    val activeScaleNotes = remember(rootMidi, activeShift, exerciseNoteOffsets) {
        exerciseNoteOffsets.map { rootMidi + activeShift + it }.toSet()
    }

    val centerMidi = rootMidi + activeShift

    LaunchedEffect(rootMidi, activeShift) {
        val approxWhite = whiteMidis.indexOfFirst { it >= centerMidi }.coerceAtLeast(0)
        val targetPx = ((approxWhite - 4).coerceAtLeast(0) * whiteKeyPx).toInt()
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(targetPx.coerceIn(0, scrollState.maxValue))
        }
    }

    fun hitTestMidi(pos: Offset): Int? {
        if (pos.x < 0f || pos.y < 0f || pos.y > with(density) { whiteKeyHeight.toPx() }) return null
        if (pos.y <= blackKeyHeightPx) {
            for (midi in blackMidis) {
                val leftWhiteIdx = whiteIndexByMidi[midi - 1] ?: continue
                val centerX = (leftWhiteIdx + 1) * whiteKeyPx
                if (pos.x >= centerX - blackKeyHalfPx && pos.x <= centerX + blackKeyHalfPx) {
                    return midi
                }
            }
        }
        val wIdx = (pos.x / whiteKeyPx).toInt().coerceIn(0, whiteMidis.lastIndex)
        return whiteMidis[wIdx]
    }

    val menRoot = rootMidi
    val womenRoot = rootMidi + 12
    val showMenRoot = if (isDirectorView) {
        satbEnabled.getOrElse(0) { false } || satbEnabled.getOrElse(1) { false }
    } else {
        centerMidi == menRoot
    }
    val showWomenRoot = if (isDirectorView) {
        satbEnabled.getOrElse(2) { false } || satbEnabled.getOrElse(3) { false }
    } else {
        centerMidi == womenRoot
    }
    val activePointers = remember { mutableMapOf<PointerId, Int>() }
    DisposableEffect(Unit) {
        onDispose {
            activePointers.forEach { (pid, midi) ->
                onKeyUp("ptr_${pid.value}", midi)
            }
            activePointers.clear()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("piano_keyboard_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = directionalBorder()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header with Octave Navigation & H/M Legend (Scroll buttons leave touch surface free for Glissando!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val next = (scrollState.value - (whiteKeyPx * 7).toInt()).coerceAtLeast(0)
                                scrollState.animateScrollTo(next)
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("piano_scroll_left")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Bajar octava teclado")
                    }
                    TextButton(
                        onClick = {
                            scope.launch {
                                val approxWhite = whiteMidis.indexOfFirst { it >= centerMidi }.coerceAtLeast(0)
                                val targetPx = ((approxWhite - 4).coerceAtLeast(0) * whiteKeyPx).toInt()
                                scrollState.animateScrollTo(targetPx.coerceIn(0, scrollState.maxValue))
                            }
                        },
                        modifier = Modifier.testTag("piano_scroll_center")
                    ) {
                        Text(
                            text = if (showHeaderTitle) "Teclado · Glissando" else "Centrar en guía",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                val next = (scrollState.value + (whiteKeyPx * 7).toInt()).coerceAtMost(scrollState.maxValue)
                                scrollState.animateScrollTo(next)
                            }
                        },
                        modifier = Modifier.size(48.dp).testTag("piano_scroll_right")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Subir octava teclado")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (isDirectorView) {
                        if (showMenRoot) {
                            RootLegendBadge("H", NoteHelper.noteName(menRoot, notation), ext.bass)
                        }
                        if (showWomenRoot) {
                            RootLegendBadge("M", NoteHelper.noteName(womenRoot, notation), ext.mezzo)
                        }
                    } else {
                        RootLegendBadge("Guía", NoteHelper.noteName(centerMidi, notation), ext.accentAmber)
                    }
                }
            }

            // Keyboard Scroll Container (userScrollEnabled = false so horizontal swipe performs true glissando!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState, enabled = false)
            ) {
                Column(modifier = Modifier.width(totalWidth)) {
                    Box(
                        modifier = Modifier
                            .width(totalWidth)
                            .height(whiteKeyHeight)
                            .pointerInput(whiteMidis) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        for (change in event.changes) {
                                            val pid = change.id
                                            val pointerKey = "ptr_${pid.value}"
                                            if (change.pressed) {
                                                val newMidi = hitTestMidi(change.position)
                                                val prevMidi = activePointers[pid]
                                                if (newMidi != prevMidi) {
                                                    if (prevMidi != null) {
                                                        onKeyUp(pointerKey, prevMidi)
                                                    }
                                                    if (newMidi != null) {
                                                        onKeyDown(pointerKey, newMidi)
                                                        activePointers[pid] = newMidi
                                                    } else {
                                                        activePointers.remove(pid)
                                                    }
                                                }
                                                change.consume()
                                            } else {
                                                val prevMidi = activePointers.remove(pid)
                                                if (prevMidi != null) {
                                                    onKeyUp(pointerKey, prevMidi)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        // White keys visual layer (with 3D front bevel & tactile press depth)
                        Row(modifier = Modifier.fillMaxSize()) {
                            whiteMidis.forEach { midi ->
                                val isLit = midi in litNotes
                                val isHeld = midi in heldKeys
                                val isPressed = isHeld || isLit
                                val isInScale = midi in activeScaleNotes
                                val isMenRoot = showMenRoot && midi == menRoot
                                val isWomenRoot = showWomenRoot && midi == womenRoot
                                val bgColor = when {
                                    isHeld -> MaterialTheme.colorScheme.primary
                                    isLit -> MaterialTheme.colorScheme.primaryContainer
                                    else -> ext.pianoIvory
                                }
                                val txtColor = when {
                                    isHeld -> Color.White
                                    isLit -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> ext.pianoIvoryInk
                                }
                                val lipHeight by animateDpAsState(
                                    targetValue = if (isPressed) 1.5.dp else 5.dp,
                                    animationSpec = tween(65),
                                    label = "whiteLip_$midi"
                                )
                                val keyDrop by animateDpAsState(
                                    targetValue = if (isPressed) 3.dp else 0.dp,
                                    animationSpec = tween(65),
                                    label = "whiteDrop_$midi"
                                )

                                Box(
                                    modifier = Modifier
                                        .width(whiteKeyWidth)
                                        .fillMaxHeight()
                                        .padding(horizontal = 1.dp)
                                        .offset(y = keyDrop)
                                        .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    bgColor,
                                                    if (isPressed) bgColor else bgColor.copy(alpha = 0.92f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            if (isPressed) MaterialTheme.colorScheme.primary else ext.pianoIvoryBorder,
                                            RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                                        )
                                        .testTag("piano_key_$midi"),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // 3D front ivory bevel lip
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(lipHeight)
                                            .background(
                                                if (isPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                                else ext.pianoIvoryBorder.copy(alpha = 0.42f)
                                            )
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    ) {
                                        if (isMenRoot) MiniKeyDot("H", ext.bass)
                                        if (isWomenRoot) MiniKeyDot("M", ext.mezzo)
                                        if (isInScale && !isMenRoot && !isWomenRoot) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isHeld) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                    )
                                            )
                                        }
                                        if (midi % 12 == 0 || isMenRoot || isWomenRoot) {
                                            Text(
                                                text = NoteHelper.noteName(midi, notation),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = txtColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Black keys visual layer (with 3D ebony slope & press depression)
                        blackMidis.forEach { midi ->
                            val leftWhiteIdx = whiteIndexByMidi[midi - 1] ?: return@forEach
                            val xOffset = whiteKeyWidth * (leftWhiteIdx + 1) - (blackKeyWidth / 2)
                            val isLit = midi in litNotes
                            val isHeld = midi in heldKeys
                            val isPressed = isHeld || isLit
                            val isInScale = midi in activeScaleNotes
                            val isMenRoot = showMenRoot && midi == menRoot
                            val isWomenRoot = showWomenRoot && midi == womenRoot

                            val bgColor = when {
                                isHeld -> MaterialTheme.colorScheme.primary
                                isLit -> MaterialTheme.colorScheme.secondary
                                else -> ext.pianoEbony
                            }
                            val ebonyDrop by animateDpAsState(
                                targetValue = if (isPressed) 2.5.dp else 0.dp,
                                animationSpec = tween(65),
                                label = "blackDrop_$midi"
                            )
                            val ebonyBevel by animateDpAsState(
                                targetValue = if (isPressed) 2.dp else 6.dp,
                                animationSpec = tween(65),
                                label = "blackBevel_$midi"
                            )

                            Box(
                                modifier = Modifier
                                    .offset(x = xOffset, y = ebonyDrop)
                                    .width(blackKeyWidth)
                                    .height(blackKeyHeight)
                                    .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                bgColor,
                                                if (isPressed) bgColor else ext.pianoEbonyBorder
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        if (isPressed) Color.White.copy(alpha = 0.85f) else ext.pianoEbonyBorder,
                                        RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                                    )
                                    .testTag("piano_key_$midi"),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                // Subtle 3D ebony front bevel
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(ebonyBevel)
                                        .background(
                                            if (isPressed) Color.White.copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.12f)
                                        )
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (isMenRoot) MiniKeyDot("H", ext.bass)
                                    if (isWomenRoot) MiniKeyDot("M", ext.mezzo)
                                    if (isInScale && !isMenRoot && !isWomenRoot) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.78f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // 4 SATB Range Indicator Bars
                    val semitoneSpan = (NoteHelper.MAX_MIDI - NoteHelper.MIN_MIDI).toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        voices.forEachIndexed { idx, v ->
                            val enabled = !isDirectorView || satbEnabled[idx]
                            val voiceColor = v.color(ext).copy(alpha = if (enabled) 1f else 0.28f)
                            val loFrac = ((v.effectiveLo(bridgeEnabled) - NoteHelper.MIN_MIDI) / semitoneSpan).coerceIn(0f, 1f)
                            val hiFrac = ((v.effectiveHi(bridgeEnabled) - NoteHelper.MIN_MIDI) / semitoneSpan).coerceIn(0f, 1f)
                            val comfLoFrac = ((v.loComfort - NoteHelper.MIN_MIDI) / semitoneSpan).coerceIn(0f, 1f)
                            val comfHiFrac = ((v.hiComfort - NoteHelper.MIN_MIDI) / semitoneSpan).coerceIn(0f, 1f)

                            Box(
                                modifier = Modifier
                                    .width(totalWidth)
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = totalWidth * loFrac)
                                        .width((totalWidth * (hiFrac - loFrac)).coerceAtLeast(8.dp))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(voiceColor.copy(alpha = if (enabled) 0.30f else 0.12f))
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = totalWidth * comfLoFrac)
                                        .width((totalWidth * (comfHiFrac - comfLoFrac)).coerceAtLeast(8.dp))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(voiceColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RootLegendBadge(tag: String, label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MiniKeyDot(letter: String, color: Color) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
}
