package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ExerciseEvent
import com.example.model.ExerciseStyle
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.tabular

private data class DegreeOption(
    val offset: Int,
    val label: String,
    val degree: String
)

private val DEGREE_OPTIONS = listOf(
    DegreeOption(-5, "-5ª", "-5"),
    DegreeOption(-3, "-3ª", "-3"),
    DegreeOption(0, "1", "1"),
    DegreeOption(2, "2", "2"),
    DegreeOption(3, "♭3", "♭3"),
    DegreeOption(4, "3", "3"),
    DegreeOption(5, "4", "4"),
    DegreeOption(7, "5", "5"),
    DegreeOption(9, "6", "6"),
    DegreeOption(12, "8", "8"),
    DegreeOption(14, "9", "9")
)

private val SYLLABLE_OPTIONS = listOf("ma", "me", "mi", "mo", "mu", "brrr", "ng", "zzz", "va")
private val BEAT_OPTIONS = listOf(0.5f, 1f, 1.5f, 2f, 4f)

private data class PatternPreset(
    val id: String,
    val label: String,
    val suggestedName: String,
    val bpm: Int,
    val style: ExerciseStyle,
    val isGlide: Boolean,
    val notes: List<Triple<Int, Float, String>>
)

private val WARMUP_PRESETS = listOf(
    PatternPreset(
        id = "arp5",
        label = "Arpegio 5ª",
        suggestedName = "Arpegio coral 5ª",
        bpm = 88,
        style = ExerciseStyle.LEGATO,
        isGlide = false,
        notes = listOf(Triple(0, 1f, "ma"), Triple(4, 1f, "me"), Triple(7, 1f, "mi"), Triple(4, 1f, "mo"), Triple(0, 2f, "mu"))
    ),
    PatternPreset(
        id = "scale5",
        label = "Escala 5",
        suggestedName = "Escala ligada 5 notas",
        bpm = 100,
        style = ExerciseStyle.LEGATO,
        isGlide = false,
        notes = listOf(
            Triple(0, 0.5f, "ma"), Triple(2, 0.5f, "ma"), Triple(4, 0.5f, "ma"), Triple(5, 0.5f, "ma"),
            Triple(7, 1f, "ma"), Triple(5, 0.5f, "ma"), Triple(4, 0.5f, "ma"), Triple(2, 0.5f, "ma"), Triple(0, 2f, "ma")
        )
    ),
    PatternPreset(
        id = "rossini9",
        label = "Rossini 9ª",
        suggestedName = "Mi escala Rossini 9ª",
        bpm = 94,
        style = ExerciseStyle.LEGATO,
        isGlide = false,
        notes = listOf(
            Triple(0, 1f, "mo"), Triple(4, 1f, "mo"), Triple(7, 1f, "mo"), Triple(12, 1f, "mo"),
            Triple(14, 1f, "ma"), Triple(12, 0.5f, "ma"), Triple(7, 0.5f, "ma"), Triple(4, 0.5f, "ma"), Triple(0, 2f, "mo")
        )
    ),
    PatternPreset(
        id = "siren8",
        label = "Sirena 8ª",
        suggestedName = "Sirena continua de octava",
        bpm = 72,
        style = ExerciseStyle.SUSTAIN,
        isGlide = true,
        notes = listOf(Triple(0, 1f, "brrr"), Triple(12, 2f, "brrr"), Triple(0, 2f, "brrr"))
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomPatternDialog(
    onSave: (
        name: String,
        events: List<ExerciseEvent>,
        defaultBpm: Int,
        style: ExerciseStyle,
        isGlide: Boolean
    ) -> Unit,
    onPreviewPattern: ((events: List<ExerciseEvent>, defaultBpm: Int, isGlide: Boolean) -> Unit)? = null,
    onStopPreview: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    var name by remember { mutableStateOf("") }
    var bpm by remember { mutableIntStateOf(88) }
    var style by remember { mutableStateOf(ExerciseStyle.LEGATO) }
    var isGlide by remember { mutableStateOf(false) }

    val events = remember {
        mutableStateListOf(
            buildPatternEvent(0, 1f, "ma"),
            buildPatternEvent(4, 1f, "ma"),
            buildPatternEvent(7, 1f, "ma"),
            buildPatternEvent(4, 1f, "ma"),
            buildPatternEvent(0, 2f, "ma")
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val safeSelectedIdx = selectedIdx.coerceIn(0, (events.size - 1).coerceAtLeast(0))
    val activeEvent = events.getOrNull(safeSelectedIdx)

    BackHandler {
        onStopPreview?.invoke()
        onDismiss()
    }
    DisposableEffect(Unit) {
        onDispose { onStopPreview?.invoke() }
    }

    Dialog(
        onDismissRequest = {
            onStopPreview?.invoke()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
                .testTag("custom_pattern_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Crear patrón melódico",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Arma una frase nota por nota (hasta 10 notas) con sílabas, duración y estilo propio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.inkSecondary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 36) name = it },
                    label = { Text("Nombre del patrón") },
                    placeholder = { Text("Ej. Mi arpegio de tercias") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_pattern_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tempo sugerido", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { bpm = (bpm - 4).coerceAtLeast(56) },
                            enabled = bpm > 56,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("custom_pattern_bpm_minus")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Bajar tempo")
                        }
                        Text(
                            text = "$bpm ppm",
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = ext.accentAmber,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { bpm = (bpm + 4).coerceAtMost(152) },
                            enabled = bpm < 152,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("custom_pattern_bpm_plus")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Subir tempo")
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ExerciseStyle.entries.forEachIndexed { idx, st ->
                        SegmentedButton(
                            selected = style == st,
                            onClick = { style = st },
                            shape = SegmentedButtonDefaults.itemShape(idx, ExerciseStyle.entries.size),
                            modifier = Modifier.testTag("custom_pattern_style_${st.name.lowercase()}")
                        ) {
                            Text(st.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ext.surfaceHigh.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, ext.lineSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sirena continua (glissando)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Une las notas deslizando continuamente sin cortes",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.inkSecondary
                            )
                        }
                        Switch(
                            checked = isGlide,
                            onCheckedChange = { glide ->
                                isGlide = glide
                                for (i in events.indices) {
                                    events[i] = events[i].copy(isContinuousGlide = glide)
                                }
                            },
                            modifier = Modifier.testTag("custom_pattern_glide_switch")
                        )
                    }
                }

                Text("Plantillas rápidas", style = MaterialTheme.typography.labelLarge, color = ext.accentAmber)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WARMUP_PRESETS.forEach { preset ->
                        OutlinedButton(
                            onClick = {
                                if (name.isBlank()) name = preset.suggestedName
                                bpm = preset.bpm
                                style = preset.style
                                isGlide = preset.isGlide
                                events.clear()
                                preset.notes.forEach { (deg, b, syl) ->
                                    events.add(buildPatternEvent(deg, b, syl, preset.isGlide))
                                }
                                selectedIdx = 0
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_preset_${preset.id}")
                        ) {
                            Text(preset.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                HorizontalDivider(color = ext.lineSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NOTAS (${events.size}/10)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.accentAmber
                    )
                    if (events.size < 10) {
                        OutlinedButton(
                            onClick = {
                                val template = activeEvent ?: buildPatternEvent(0, 1f, "ma", isGlide)
                                events.add(template.copy(isContinuousGlide = isGlide))
                                selectedIdx = events.lastIndex
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_add_note")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Añadir nota")
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    events.forEachIndexed { idx, ev ->
                        val isSel = idx == safeSelectedIdx
                        val degLabel = DEGREE_OPTIONS.firstOrNull { it.offset == ev.notes.firstOrNull() }?.label
                            ?: "${ev.notes.firstOrNull() ?: 0}"
                        Surface(
                            onClick = { selectedIdx = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) ext.accentAmber.copy(alpha = 0.18f) else ext.surfaceHigh,
                            border = BorderStroke(1.dp, if (isSel) ext.accentAmber else ext.lineSubtle),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_note_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, top = 6.dp, end = if (events.size > 1) 2.dp else 10.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "$degLabel · ${ev.syllable} (${formatBeatLabel(ev.beats)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSel) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                )
                                if (events.size > 1) {
                                    IconButton(
                                        onClick = {
                                            events.removeAt(idx)
                                            if (selectedIdx >= events.size) {
                                                selectedIdx = (events.size - 1).coerceAtLeast(0)
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Quitar nota ${idx + 1}",
                                            tint = ext.inkSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeEvent != null) {
                    val curOffset = activeEvent.notes.firstOrNull() ?: 0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ext.surfaceHigh.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, ext.lineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Editando nota ${safeSelectedIdx + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ext.accentAmber
                            )

                            Text("Grado de la escala", style = MaterialTheme.typography.labelMedium, color = ext.inkSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DEGREE_OPTIONS.forEach { deg ->
                                    val chosen = curOffset == deg.offset
                                    OutlinedButton(
                                        onClick = {
                                            events[safeSelectedIdx] = buildPatternEvent(
                                                offset = deg.offset,
                                                beats = activeEvent.beats,
                                                syllable = activeEvent.syllable,
                                                isGlide = isGlide
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, if (chosen) ext.accentAmber else ext.lineSubtle),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = deg.label,
                                            color = if (chosen) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Text("Duración (tiempos)", style = MaterialTheme.typography.labelMedium, color = ext.inkSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BEAT_OPTIONS.forEach { b ->
                                    val chosen = activeEvent.beats == b
                                    OutlinedButton(
                                        onClick = {
                                            events[safeSelectedIdx] = activeEvent.copy(beats = b)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, if (chosen) ext.accentAmber else ext.lineSubtle),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = formatBeatLabel(b),
                                            color = if (chosen) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Text("Sílaba / Vocal", style = MaterialTheme.typography.labelMedium, color = ext.inkSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SYLLABLE_OPTIONS.forEach { syl ->
                                    val chosen = activeEvent.syllable.equals(syl, ignoreCase = true)
                                    OutlinedButton(
                                        onClick = {
                                            events[safeSelectedIdx] = buildPatternEvent(
                                                offset = curOffset,
                                                beats = activeEvent.beats,
                                                syllable = syl,
                                                isGlide = isGlide
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, if (chosen) ext.accentAmber else ext.lineSubtle),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = syl,
                                            color = if (chosen) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onPreviewPattern != null) {
                        OutlinedButton(
                            onClick = { onPreviewPattern(events.toList(), bpm, isGlide) },
                            enabled = events.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_preview_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Probar")
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                onStopPreview?.invoke()
                                onDismiss()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_cancel_button")
                        ) {
                            Text("Cancelar")
                        }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = {
                                onSave(name.trim(), events.toList(), bpm, style, isGlide)
                            },
                            enabled = name.isNotBlank() && events.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.accentAmber,
                                contentColor = ext.onAccentAmber
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_pattern_save_button")
                        ) {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}

private fun formatBeatLabel(beats: Float): String = when (beats) {
    0.5f -> "½t"
    1.5f -> "1½t"
    else -> "${beats.toInt()}t"
}

private fun buildPatternEvent(
    offset: Int,
    beats: Float,
    syllable: String,
    isGlide: Boolean = false
): ExerciseEvent {
    val vowel = when (syllable.lowercase()) {
        "ma", "va" -> "a"
        "me" -> "e"
        "mi" -> "i"
        "mo" -> "o"
        "mu" -> "u"
        else -> syllable.uppercase()
    }
    val ipa = when (vowel) {
        "a" -> "[a]"
        "e" -> "[e]"
        "i" -> "[i]"
        "o" -> "[o]"
        "u" -> "[u]"
        else -> ""
    }
    val deg = DEGREE_OPTIONS.firstOrNull { it.offset == offset }?.degree ?: "$offset"
    return ExerciseEvent(
        notes = listOf(offset),
        beats = beats,
        syllable = syllable,
        vowel = vowel,
        ipaEs = ipa,
        ipaAnglo = ipa,
        modVowel = if (vowel == "a" || vowel == "i") "o" else vowel,
        scaleDegree = deg,
        isContinuousGlide = isGlide
    )
}
